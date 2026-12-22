package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.student.StudentCurriculumCatalog
import com.example.model.AppLanguage
import com.example.model.CurriculumLevel
import com.example.model.QuizAttemptSummary
import com.example.model.QuizPolicy
import com.example.model.QuizQuestion
import com.example.model.QuizQuestionType
import com.example.ui.localization.LocalAppStrings
import com.example.ui.localization.student
import com.example.ui.theme.DuesAmber
import com.example.ui.theme.DuesContainer
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ExpenseContainer
import com.example.ui.theme.ExpenseRose

/**
 * Snapshot of a student's response to one question during a quiz session,
 * used on the Results screen to review incorrect answers with explanations.
 */
internal data class QuizResponseReview(
    val question: QuizQuestion,
    val userAnswerText: String,
    val correctAnswerText: String,
    val isCorrect: Boolean
)

@Composable
internal fun QuizResultsContent(
    totalQuestions: Int,
    correctCount: Int,
    reviews: List<QuizResponseReview>,
    chapterTitle: String?,
    language: AppLanguage,
    onViewHistory: () -> Unit,
    onRetake: () -> Unit,
    onAskAiTutor: (topicTitle: String, levelLabel: String, difficultyLabel: String, prompt: String) -> Unit
) {
    val studentStrings = LocalAppStrings.current.student
    val incorrectCount = (totalQuestions - correctCount).coerceAtLeast(0)
    val pct = QuizPolicy.scorePercent(correctCount, totalQuestions)
    val passed = QuizPolicy.isPassing(pct)
    val wrongReviews = remember(reviews) { reviews.filter { !it.isCorrect } }
    val statusColor = if (passed) EmeraldPrimary else ExpenseRose
    val statusBg = if (passed) EmeraldContainer else ExpenseContainer
    val statusDeep = if (passed) EmeraldDeep else ExpenseRose

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("quiz_results_list"),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.4f))
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = if (passed) Icons.Rounded.EmojiEvents else Icons.Rounded.Cancel,
                        contentDescription = null,
                        tint = statusColor,
                        modifier = Modifier.size(56.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = studentStrings.quizCompleteTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    if (!chapterTitle.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = chapterTitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = statusBg,
                        modifier = Modifier.testTag("quiz_pass_fail_badge")
                    ) {
                        Text(
                            text = if (passed) studentStrings.passStatusLabel else studentStrings.failStatusLabel,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = statusDeep,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "$correctCount / $totalQuestions ($pct%)",
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Bold,
                        color = statusColor,
                        modifier = Modifier.testTag("quiz_final_score")
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${studentStrings.passMarkNotePrefix} ${QuizPolicy.PASS_PERCENTAGE}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    // Metric Grid
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ResultStatChip(
                            label = studentStrings.totalQuestionsLabel,
                            value = "$totalQuestions",
                            bg = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            fg = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        ResultStatChip(
                            label = studentStrings.correctAnswersLabel,
                            value = "$correctCount",
                            bg = EmeraldContainer.copy(alpha = 0.7f),
                            fg = EmeraldDeep,
                            modifier = Modifier.weight(1f)
                        )
                        ResultStatChip(
                            label = studentStrings.incorrectAnswersLabel,
                            value = "$incorrectCount",
                            bg = ExpenseContainer.copy(alpha = 0.7f),
                            fg = ExpenseRose,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ResultStatChip(
                            label = studentStrings.obtainedMarksLabel,
                            value = "$correctCount / $totalQuestions",
                            bg = EmeraldContainer.copy(alpha = 0.45f),
                            fg = EmeraldDeep,
                            modifier = Modifier.weight(1f)
                        )
                        ResultStatChip(
                            label = studentStrings.percentageLabel,
                            value = "$pct%",
                            bg = statusBg.copy(alpha = 0.7f),
                            fg = statusDeep,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = onViewHistory,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("quiz_view_history_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                        ) {
                            Text(studentStrings.tabHistory)
                        }
                        FilledTonalButton(
                            onClick = onRetake,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("quiz_retake_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(studentStrings.retakeQuizLabel)
                        }
                    }
                }
            }
        }

        // Review Incorrect Answers Section
        item {
            Text(
                text = studentStrings.reviewIncorrectHeading,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        if (wrongReviews.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = EmeraldContainer.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.3f))
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = EmeraldPrimary)
                        Text(
                            text = studentStrings.allCorrectReviewMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = EmeraldDeep
                        )
                    }
                }
            }
        } else {
            items(wrongReviews, key = { it.question.id }) { item ->
                val q = item.question
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quiz_review_wrong_${q.id}"),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, ExpenseRose.copy(alpha = 0.35f))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = q.prompt.get(language),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${studentStrings.yourAnswerLabel}: ${item.userAnswerText.ifBlank { studentStrings.notAnsweredLabel }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = ExpenseRose,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${studentStrings.correctAnswerLabel}: ${item.correctAnswerText}",
                            style = MaterialTheme.typography.bodySmall,
                            color = EmeraldDeep,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = EmeraldContainer.copy(alpha = 0.45f)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = studentStrings.explanationLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = EmeraldDeep
                                )
                                Text(
                                    text = q.explanation.get(language),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                        FilledTonalButton(
                            onClick = {
                                val prompt = if (language == AppLanguage.BN) {
                                    "আমি এই প্রশ্নে ভুল করেছি, ধাপে ধাপে বুঝিয়ে দাও: ${q.prompt.bn}"
                                } else {
                                    "I missed this accounting question. Please explain step by step: ${q.prompt.en}"
                                }
                                onAskAiTutor(q.topicLabel.en, q.level.title.en, q.difficulty.label.en, prompt)
                            },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(studentStrings.askAiExplainMistake)
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
private fun ResultStatChip(
    label: String,
    value: String,
    bg: Color,
    fg: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = bg
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = fg
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
internal fun QuizHistoryContent(
    history: List<QuizAttemptSummary>,
    language: AppLanguage
) {
    val studentStrings = LocalAppStrings.current.student

    if (history.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = studentStrings.noQuizHistory,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    val byLevel = remember(history) {
        history.groupBy { it.levelName }.mapValues { (_, list) ->
            val totalQ = list.sumOf { it.totalQuestions }
            val rightQ = list.sumOf { it.correctCount }
            QuizPolicy.scorePercent(rightQ, totalQ)
        }
    }

    val byChapter = remember(history) {
        history
            .filter { StudentCurriculumCatalog.getLesson(it.topicId) != null }
            .groupBy { it.topicId }
            .mapValues { (_, list) ->
                val totalQ = list.sumOf { it.totalQuestions }
                val rightQ = list.sumOf { it.correctCount }
                QuizPolicy.scorePercent(rightQ, totalQ) to list.size
            }
    }

    LazyColumn(
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (byChapter.isNotEmpty()) {
            item {
                Text(
                    text = studentStrings.chapterPerformanceHeading,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            items(byChapter.entries.toList()) { (chapterId, stats) ->
                val lesson = StudentCurriculumCatalog.getLesson(chapterId)
                val (acc, attempts) = stats
                val passed = QuizPolicy.isPassing(acc)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = lesson?.title?.get(language) ?: chapterId,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (language == AppLanguage.BN) "$attempts বার চেষ্টা" else "$attempts attempt${if (attempts == 1) "" else "s"}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = "$acc%",
                                color = if (passed) EmeraldPrimary else DuesAmber,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        LinearProgressIndicator(
                            progress = { acc / 100f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(50)),
                            color = if (passed) EmeraldPrimary else DuesAmber,
                            trackColor = EmeraldContainer
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = studentStrings.topicPerformanceHeading,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
        items(byLevel.entries.toList()) { (levelKey, acc) ->
            val label = CurriculumLevel.entries.firstOrNull { it.name == levelKey }?.title?.get(language)
                ?: if (language == AppLanguage.BN) "মিশ্র স্তর (All)" else "All Levels (Mixed)"
            val passed = QuizPolicy.isPassing(acc)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        Text("$acc%", color = if (passed) EmeraldPrimary else DuesAmber, fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { acc / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50)),
                        color = if (passed) EmeraldPrimary else DuesAmber,
                        trackColor = EmeraldContainer
                    )
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = studentStrings.recentAttemptsHeading,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        items(items = history, key = { it.id }) { attempt ->
            val chapterTitle = StudentCurriculumCatalog.getLesson(attempt.topicId)?.title?.get(language)
            val levelLabel = CurriculumLevel.entries.firstOrNull { it.name == attempt.levelName }?.shortTitle?.get(language)
                ?: if (language == AppLanguage.BN) "মিশ্র" else "Mixed"
            val typeLabel = QuizQuestionType.entries.firstOrNull { it.name == attempt.topicId }?.label?.get(language)
            val displayTitle = when {
                chapterTitle != null -> "$levelLabel • $chapterTitle"
                typeLabel != null -> "$levelLabel • $typeLabel"
                else -> "$levelLabel • ${attempt.topicId}"
            }
            val passed = QuizPolicy.isPassing(attempt.scorePercent)

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = displayTitle,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "${attempt.correctCount} / ${attempt.totalQuestions} • ${if (passed) studentStrings.passStatusLabel else studentStrings.failStatusLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (passed) EmeraldContainer else DuesContainer
                    ) {
                        Text(
                            text = "${attempt.scorePercent}%",
                            color = if (passed) EmeraldDeep else DuesAmber,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

internal fun correctAnswerTextFor(question: QuizQuestion, language: AppLanguage): String {
    return if (question.type == QuizQuestionType.NUMERICAL) {
        question.expectedNumericalTaka?.let { "৳ $it" }.orEmpty()
    } else {
        question.options.getOrNull(question.correctOptionIndex)?.get(language).orEmpty()
    }
}
