package com.example.data.student

import com.example.model.CurriculumLevel
import com.example.model.DifficultyTier
import com.example.model.LessonContent

/**
 * Unified catalog providing access to all 74 bilingual lessons across 6 progressive levels.
 */
object StudentCurriculumCatalog {

    val allLessons: List<LessonContent> by lazy {
        StudentCurriculumPart1.lessons + StudentCurriculumPart2.lessons
    }

    private val byId: Map<String, LessonContent> by lazy {
        allLessons.associateBy { it.id }
    }

    fun getLesson(id: String): LessonContent? = byId[id]

    fun lessonsForLevel(level: CurriculumLevel): List<LessonContent> =
        allLessons.filter { it.level == level }

    fun adjacentLessons(lessonId: String): Pair<LessonContent?, LessonContent?> {
        val idx = allLessons.indexOfFirst { it.id == lessonId }
        if (idx == -1) return null to null
        val prev = allLessons.getOrNull(idx - 1)
        val next = allLessons.getOrNull(idx + 1)
        return prev to next
    }

    fun filterLessons(
        query: String,
        level: CurriculumLevel? = null,
        difficulty: DifficultyTier? = null
    ): List<LessonContent> {
        val needle = query.trim().lowercase()
        return allLessons.filter { lesson ->
            val matchesLevel = level == null || lesson.level == level
            val matchesDifficulty = difficulty == null || lesson.difficulty == difficulty
            val matchesQuery = needle.isEmpty() ||
                lesson.title.bn.lowercase().contains(needle) ||
                lesson.title.en.lowercase().contains(needle) ||
                lesson.summary.bn.lowercase().contains(needle) ||
                lesson.summary.en.lowercase().contains(needle) ||
                lesson.keywords.lowercase().contains(needle)
            matchesLevel && matchesDifficulty && matchesQuery
        }
    }

    val totalLessonCount: Int get() = allLessons.size
}
