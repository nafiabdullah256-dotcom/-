package com.example.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * Owner-scoped Student Mode lesson completion & resume tracking.
 * Strictly isolated from Business Mode tables and Firestore business collections.
 */
@Entity(
    tableName = "student_lesson_progress",
    primaryKeys = ["ownerScope", "lessonId"]
)
data class StudentLessonProgressEntity(
    val ownerScope: String,
    val lessonId: String,
    val completed: Boolean = false,
    val lastOpenedAtMillis: Long = 0L,
    val completedAtMillis: Long = 0L
)

/**
 * Owner-scoped Student Mode quiz attempt history for topic-wise analytics.
 */
@Entity(
    tableName = "student_quiz_attempts",
    indices = [
        Index(value = ["ownerScope", "completedAtMillis"]),
        Index(value = ["ownerScope", "levelName"])
    ]
)
data class StudentQuizAttemptEntity(
    @androidx.room.PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val ownerScope: String,
    val levelName: String,
    val topicId: String,
    val difficulty: String,
    val totalQuestions: Int,
    val correctCount: Int,
    val scorePercent: Int,
    val completedAtMillis: Long
)

/**
 * Owner-scoped Student Mode educational practice vouchers.
 * Never mixed with Business Mode `business_transactions`.
 */
@Entity(
    tableName = "student_practice_entries",
    indices = [
        Index(value = ["ownerScope", "createdAtMillis"])
    ]
)
data class StudentPracticeEntryEntity(
    @androidx.room.PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val ownerScope: String,
    val dateLabel: String,
    val narration: String,
    val entryTag: String,
    val linesJson: String,
    val totalAmountPaisa: Long,
    val createdAtMillis: Long
)

@Dao
interface StudentPracticeDao {

    // Lesson Progress
    @Query("SELECT * FROM student_lesson_progress WHERE ownerScope = :ownerScope")
    fun observeLessonProgress(ownerScope: String): Flow<List<StudentLessonProgressEntity>>

    @Query("SELECT * FROM student_lesson_progress WHERE ownerScope = :ownerScope AND lessonId = :lessonId LIMIT 1")
    suspend fun getLessonProgress(ownerScope: String, lessonId: String): StudentLessonProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLessonProgress(entity: StudentLessonProgressEntity)

    // Quiz Attempts
    @Query("SELECT * FROM student_quiz_attempts WHERE ownerScope = :ownerScope ORDER BY completedAtMillis DESC")
    fun observeQuizAttempts(ownerScope: String): Flow<List<StudentQuizAttemptEntity>>

    @Insert
    suspend fun insertQuizAttempt(entity: StudentQuizAttemptEntity): Long

    // Practice Journal Entries
    @Query("SELECT * FROM student_practice_entries WHERE ownerScope = :ownerScope ORDER BY id ASC")
    fun observePracticeEntries(ownerScope: String): Flow<List<StudentPracticeEntryEntity>>

    @Insert
    suspend fun insertPracticeEntry(entity: StudentPracticeEntryEntity): Long

    @Query("DELETE FROM student_practice_entries WHERE id = :id AND ownerScope = :ownerScope")
    suspend fun deletePracticeEntry(id: Long, ownerScope: String)

    @Query("DELETE FROM student_practice_entries WHERE ownerScope = :ownerScope")
    suspend fun clearPracticeEntries(ownerScope: String)
}
