package com.example.data.student

import com.example.data.local.StudentLessonProgressEntity
import com.example.data.local.StudentPracticeDao
import com.example.data.local.StudentPracticeEntryEntity
import com.example.data.local.StudentQuizAttemptEntity
import com.example.model.PracticeJournalEntry
import com.example.model.PracticeJournalLine
import com.example.model.QuizAttemptSummary
import com.example.model.StudentProgressSnapshot
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

/**
 * Persists Student Mode curriculum progress, quiz history, and practice vouchers in Room.
 * Uses org.json serialization for journal lines to avoid extra runtime dependencies.
 * Strictly isolated from Business Mode tables and Firestore business sync collections.
 */
class StudentLearningRepository(
    private val dao: StudentPracticeDao
) {

    fun observeProgress(ownerScope: String): Flow<StudentProgressSnapshot> {
        return combine(
            dao.observeLessonProgress(ownerScope),
            dao.observeQuizAttempts(ownerScope),
            dao.observePracticeEntries(ownerScope)
        ) { lessons, attempts, entries ->
            val completedIds = lessons.filter { it.completed }.map { it.lessonId }.toSet()
            val lastOpened = lessons.maxByOrNull { it.lastOpenedAtMillis }
                ?.takeIf { it.lastOpenedAtMillis > 0L }
                ?.lessonId
            StudentProgressSnapshot(
                completedLessonIds = completedIds,
                lastOpenedLessonId = lastOpened,
                quizAttempts = attempts.map {
                    QuizAttemptSummary(
                        id = it.id,
                        levelName = it.levelName,
                        topicId = it.topicId,
                        difficulty = it.difficulty,
                        totalQuestions = it.totalQuestions,
                        correctCount = it.correctCount,
                        scorePercent = it.scorePercent,
                        completedAtMillis = it.completedAtMillis
                    )
                },
                practiceEntryCount = entries.size
            )
        }
    }

    fun observePracticeEntries(ownerScope: String): Flow<List<PracticeJournalEntry>> {
        return dao.observePracticeEntries(ownerScope).map { rows ->
            rows.map { row ->
                PracticeJournalEntry(
                    id = row.id,
                    dateLabel = row.dateLabel,
                    narration = row.narration,
                    entryTag = row.entryTag,
                    lines = decodeLines(row.linesJson),
                    createdAtMillis = row.createdAtMillis
                )
            }
        }
    }

    suspend fun markLessonOpened(ownerScope: String, lessonId: String, now: Long = System.currentTimeMillis()) {
        val existing = dao.getLessonProgress(ownerScope, lessonId)
        dao.upsertLessonProgress(
            StudentLessonProgressEntity(
                ownerScope = ownerScope,
                lessonId = lessonId,
                completed = existing?.completed ?: false,
                lastOpenedAtMillis = now,
                completedAtMillis = existing?.completedAtMillis ?: 0L
            )
        )
    }

    suspend fun setLessonCompleted(
        ownerScope: String,
        lessonId: String,
        completed: Boolean,
        now: Long = System.currentTimeMillis()
    ) {
        val existing = dao.getLessonProgress(ownerScope, lessonId)
        dao.upsertLessonProgress(
            StudentLessonProgressEntity(
                ownerScope = ownerScope,
                lessonId = lessonId,
                completed = completed,
                lastOpenedAtMillis = maxOf(existing?.lastOpenedAtMillis ?: 0L, now),
                completedAtMillis = if (completed) now else 0L
            )
        )
    }

    suspend fun saveQuizAttempt(
        ownerScope: String,
        levelName: String,
        topicId: String,
        difficulty: String,
        totalQuestions: Int,
        correctCount: Int,
        now: Long = System.currentTimeMillis()
    ): Long {
        val scorePercent = if (totalQuestions > 0) (correctCount * 100) / totalQuestions else 0
        return dao.insertQuizAttempt(
            StudentQuizAttemptEntity(
                ownerScope = ownerScope,
                levelName = levelName,
                topicId = topicId,
                difficulty = difficulty,
                totalQuestions = totalQuestions,
                correctCount = correctCount,
                scorePercent = scorePercent,
                completedAtMillis = now
            )
        )
    }

    suspend fun savePracticeEntry(ownerScope: String, entry: PracticeJournalEntry): Long {
        return dao.insertPracticeEntry(
            StudentPracticeEntryEntity(
                ownerScope = ownerScope,
                dateLabel = entry.dateLabel,
                narration = entry.narration,
                entryTag = entry.entryTag,
                linesJson = encodeLines(entry.lines),
                totalAmountPaisa = entry.totalDebitPaisa,
                createdAtMillis = entry.createdAtMillis
            )
        )
    }

    suspend fun loadSampleCycle(ownerScope: String) {
        dao.clearPracticeEntries(ownerScope)
        StudentAccountsCatalog.sampleBusinessCycle().forEach { entry ->
            savePracticeEntry(ownerScope, entry)
        }
    }

    suspend fun deletePracticeEntry(ownerScope: String, id: Long) {
        dao.deletePracticeEntry(id, ownerScope)
    }

    suspend fun clearPracticeEntries(ownerScope: String) {
        dao.clearPracticeEntries(ownerScope)
    }

    companion object {
        fun encodeLines(lines: List<PracticeJournalLine>): String {
            val arr = JSONArray()
            lines.forEach { line ->
                arr.put(
                    JSONObject()
                        .put("code", line.accountCode)
                        .put("dr", line.debitPaisa)
                        .put("cr", line.creditPaisa)
                )
            }
            return arr.toString()
        }

        fun decodeLines(json: String): List<PracticeJournalLine> {
            return runCatching {
                val arr = JSONArray(json)
                (0 until arr.length()).map { idx ->
                    val obj = arr.getJSONObject(idx)
                    PracticeJournalLine(
                        accountCode = obj.optString("code"),
                        debitPaisa = obj.optLong("dr", 0L),
                        creditPaisa = obj.optLong("cr", 0L)
                    )
                }
            }.getOrDefault(emptyList())
        }
    }
}
