package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Balance
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.SampleData
import com.example.data.student.StudentCurriculumCatalog
import com.example.domain.CurrencyUtils
import com.example.model.AppLanguage
import com.example.model.CurriculumLevel
import com.example.model.DifficultyTier
import com.example.model.StudentLearningUiState
import com.example.model.StudentModuleId
import com.example.model.StudentModuleItem
import com.example.model.UserProfile
import com.example.model.WorkshopTab
import com.example.ui.components.ProfileAvatar
import com.example.ui.components.SampleDataPill
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.localization.ai
import com.example.ui.localization.profile
import com.example.ui.localization.student
import com.example.ui.theme.DuesAmber
import com.example.ui.theme.DuesContainer
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.TealContainer
import com.example.ui.theme.TealSecondary

@Composable
fun StudentDashboardScreen(
    onModuleClick: (StudentModuleId) -> Unit,
    onSwitchToBusinessMode: () -> Unit,
    userProfile: UserProfile = UserProfile(),
    onOpenAiAssistant: () -> Unit = {},
    studentState: StudentLearningUiState = StudentLearningUiState(),
    onOpenCurriculum: (CurriculumLevel?) -> Unit = {},
    onOpenLesson: (String) -> Unit = {},
    onOpenWorkshop: (WorkshopTab) -> Unit = {},
    onOpenQuiz: (CurriculumLevel?) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val studentStrings = strings.student
    val language = LocalAppLanguage.current

    val totalLessons = StudentCurriculumCatalog.totalLessonCount
    val progress = studentState.progress
    val completedCount = progress.completedLessonIds.size.coerceAtMost(totalLessons)
    val completionFraction = progress.completionFraction(totalLessons)
    val completionPercent = progress.completionPercent(totalLessons)

    val resumeLesson = remember(progress.lastOpenedLessonId, progress.completedLessonIds) {
        progress.lastOpenedLessonId?.let { StudentCurriculumCatalog.getLesson(it) }
            ?: StudentCurriculumCatalog.allLessons.firstOrNull { it.id !in progress.completedLessonIds }
            ?: StudentCurriculumCatalog.allLessons.firstOrNull()
    }

    val lessonsCompletedLabel = remember(completedCount, totalLessons, language) {
        val cText = localizeDigits(completedCount.toString(), language)
        val tText = localizeDigits(totalLessons.toString(), language)
        if (language == AppLanguage.BN) {
            "$cText / $tText টি পাঠ সম্পন্ন"
        } else {
            "$cText / $tText lessons completed"
        }
    }
    val percentLabel = remember(completionPercent, language) {
        "${localizeDigits(completionPercent.toString(), language)}%"
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .testTag("student_dashboard_list"),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val studentName = userProfile.personalName.ifBlank { strings.profile.studentDefaultGreetingName }
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ProfileAvatar(
                            imagePath = userProfile.profileImagePath,
                            displayName = studentName,
                            defaultAvatar = userProfile.defaultAvatar,
                            size = 44.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.studentGreeting,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = studentName,
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = strings.studentTrackLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("student_switch_mode_button")
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onSwitchToBusinessMode),
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SwapHoriz,
                                contentDescription = strings.switchModeLabel,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = strings.navBusiness,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // Live Learning Progress Hero Card
            item {
                LearningProgressCard(
                    title = strings.learningProgressTitle,
                    subtitle = resumeLesson?.title?.get(language) ?: strings.learningProgressSubtitle,
                    lessonsCompleted = lessonsCompletedLabel,
                    percentLabel = percentLabel,
                    targetProgress = completionFraction,
                    quizzesCount = progress.quizAttempts.size,
                    avgScore = progress.averageQuizScore,
                    practiceCount = progress.practiceEntryCount,
                    resumeLabel = studentStrings.resumeLearningLabel,
                    onResumeClick = {
                        resumeLesson?.let { onOpenLesson(it.id) } ?: onOpenCurriculum(null)
                    }
                )
            }

            // Quick Action Hub: Curriculum, Workshop, Quiz
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        QuickActionTile(
                            title = studentStrings.curriculumCardTitle,
                            subtitle = studentStrings.curriculumCardSubtitle,
                            icon = Icons.Rounded.LibraryBooks,
                            iconTint = EmeraldPrimary,
                            iconBg = EmeraldContainer,
                            testTag = "student_open_curriculum_card",
                            onClick = { onOpenCurriculum(null) },
                            modifier = Modifier.weight(1f)
                        )
                        QuickActionTile(
                            title = studentStrings.workshopCardTitle,
                            subtitle = studentStrings.workshopCardSubtitle,
                            icon = Icons.Rounded.Build,
                            iconTint = TealSecondary,
                            iconBg = TealContainer,
                            testTag = "student_open_workshop_card",
                            onClick = { onOpenWorkshop(WorkshopTab.JOURNAL) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    QuickActionWideCard(
                        title = studentStrings.quizCardTitle,
                        subtitle = studentStrings.quizCardSubtitle,
                        icon = Icons.Rounded.Quiz,
                        iconTint = DuesAmber,
                        iconBg = DuesContainer,
                        testTag = "student_open_quiz_card",
                        onClick = { onOpenQuiz(null) }
                    )
                }
            }

            // AI Accounting Tutor Entry Card
            item {
                val aiStrings = strings.ai
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("student_open_ai_card")
                        .clip(RoundedCornerShape(20.dp))
                        .clickable(onClick = onOpenAiAssistant),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, TealSecondary.copy(alpha = 0.35f)),
                    shadowElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        TealSecondary.copy(alpha = 0.10f),
                                        Color.Transparent
                                    )
                                )
                            )
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    Brush.linearGradient(listOf(TealSecondary, EmeraldPrimary))
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = aiStrings.studentCardTitle,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = aiStrings.studentCardTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = TealContainer
                                ) {
                                    Text(
                                        text = aiStrings.aiBadge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TealSecondary,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = aiStrings.studentCardSubtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                            contentDescription = aiStrings.studentCardTitle,
                            tint = TealSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            // 6 Progressive Curriculum Levels
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = studentStrings.levelsHeading,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = EmeraldContainer
                    ) {
                        Text(
                            text = if (language == AppLanguage.BN) "HSC • Honours • BBA" else "HSC • Honours • BBA",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldDeep,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            items(items = CurriculumLevel.entries, key = { it.name }) { level ->
                val levelLessons = remember(level) { StudentCurriculumCatalog.lessonsForLevel(level) }
                val levelDone = levelLessons.count { it.id in progress.completedLessonIds }
                CurriculumLevelCard(
                    level = level,
                    completedCount = levelDone,
                    totalCount = levelLessons.size,
                    onClick = { onOpenCurriculum(level) }
                )
            }

            // Preserved Quick-Reference Classic Modules Heading
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = studentStrings.classicModulesHeading,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    SampleDataPill(text = strings.textbookExampleBadge)
                }
            }

            items(items = SampleData.studentModules, key = { it.id.name }) { module ->
                StudentModuleCard(
                    item = module,
                    onClick = { onModuleClick(module.id) }
                )
            }

            item { Spacer(modifier = Modifier.height(8.dp)) }
        }
    }
}

@Composable
private fun LearningProgressCard(
    title: String,
    subtitle: String,
    lessonsCompleted: String,
    percentLabel: String,
    targetProgress: Float,
    quizzesCount: Int,
    avgScore: Int,
    practiceCount: Int,
    resumeLabel: String,
    onResumeClick: () -> Unit
) {
    val language = LocalAppLanguage.current
    val studentStrings = LocalAppStrings.current.student

    var animTarget by remember { mutableFloatStateOf(0f) }
    val animatedProgress by animateFloatAsState(
        targetValue = animTarget,
        animationSpec = tween(durationMillis = 800),
        label = "learning_progress_ring"
    )

    LaunchedEffect(targetProgress) {
        animTarget = targetProgress
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("learning_progress_card")
            .clip(RoundedCornerShape(26.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(EmeraldDeep, EmeraldPrimary, TealSecondary)
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.16f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.School,
                                contentDescription = null,
                                tint = Color(0xFFA7F3D0),
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = lessonsCompleted,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.86f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Box(
                    modifier = Modifier.size(88.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(82.dp)) {
                        val strokeWidth = 8.dp.toPx()
                        val inset = strokeWidth / 2f
                        val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                        drawArc(
                            color = Color.White.copy(alpha = 0.22f),
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = Color(0xFF6EE7B7),
                            startAngle = -90f,
                            sweepAngle = animatedProgress * 360f,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                        )
                    }
                    Text(
                        text = percentLabel,
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HeroStatChip(
                    value = localizeDigits(quizzesCount.toString(), language),
                    label = studentStrings.quizzesTakenLabel,
                    modifier = Modifier.weight(1f)
                )
                HeroStatChip(
                    value = "${localizeDigits(avgScore.toString(), language)}%",
                    label = studentStrings.avgScoreLabel,
                    modifier = Modifier.weight(1f)
                )
                HeroStatChip(
                    value = localizeDigits(practiceCount.toString(), language),
                    label = studentStrings.practiceVouchersLabel,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            FilledTonalButton(
                onClick = onResumeClick,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = Color.White,
                    contentColor = EmeraldDeep
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("student_resume_learning_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = resumeLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun HeroStatChip(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.14f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.82f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuickActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .testTag(testTag)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuickActionWideCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    iconBg: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                contentDescription = title,
                tint = iconTint,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun CurriculumLevelCard(
    level: CurriculumLevel,
    completedCount: Int,
    totalCount: Int,
    onClick: () -> Unit
) {
    val language = LocalAppLanguage.current
    val studentStrings = LocalAppStrings.current.student
    val fraction = if (totalCount > 0) (completedCount.toFloat() / totalCount).coerceIn(0f, 1f) else 0f
    val (tierBg, tierFg, accentColor) = when (level.tier) {
        DifficultyTier.BEGINNER -> Triple(EmeraldContainer, EmeraldDeep, EmeraldPrimary)
        DifficultyTier.INTERMEDIATE -> Triple(TealContainer, TealSecondary, TealSecondary)
        DifficultyTier.ADVANCED -> Triple(DuesContainer, DuesAmber, DuesAmber)
    }
    val allDone = totalCount > 0 && completedCount >= totalCount

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("student_level_${level.number}_card")
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(tierBg),
                    contentAlignment = Alignment.Center
                ) {
                    if (allDone) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = studentStrings.completedLabel,
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    } else {
                        Text(
                            text = localizeDigits(level.number.toString(), language),
                            style = MaterialTheme.typography.titleMedium,
                            color = tierFg,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = tierBg
                        ) {
                            Text(
                                text = level.tier.label.get(language),
                                style = MaterialTheme.typography.labelSmall,
                                color = tierFg,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = level.title.get(language),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = level.subtitle.get(language),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                    contentDescription = level.title.get(language),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(14.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LinearProgressIndicator(
                    progress = { fraction },
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(50)),
                    color = accentColor,
                    trackColor = tierBg
                )
                val doneStr = localizeDigits(completedCount.toString(), language)
                val totalStr = localizeDigits(totalCount.toString(), language)
                Text(
                    text = "$doneStr/$totalStr ${studentStrings.lessonsShort}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

private fun localizeDigits(value: String, language: AppLanguage): String {
    return if (language == AppLanguage.BN) CurrencyUtils.toBengaliDigits(value) else value
}

@Composable
private fun StudentModuleCard(
    item: StudentModuleItem,
    onClick: () -> Unit
) {
    val language = LocalAppLanguage.current
    val (icon, iconTint, iconBg) = moduleVisuals(item.id)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("student_module_${item.id.name.lowercase()}")
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(iconBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = item.title.get(language),
                        tint = iconTint,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title.get(language),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = item.subtitle.get(language),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForwardIos,
                        contentDescription = item.title.get(language),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LinearProgressIndicator(
                    progress = { item.progressFraction },
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(50)),
                    color = iconTint,
                    trackColor = iconBg
                )
                Text(
                    text = "${item.lessonCount.get(language)} • ${item.progressPercentLabel.get(language)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

private fun moduleVisuals(id: StudentModuleId): Triple<ImageVector, Color, Color> {
    return when (id) {
        StudentModuleId.DEBIT_CREDIT -> Triple(Icons.Rounded.Balance, EmeraldPrimary, EmeraldContainer)
        StudentModuleId.JOURNAL_ENTRIES -> Triple(Icons.Rounded.EditNote, TealSecondary, TealContainer)
        StudentModuleId.LEDGER -> Triple(Icons.Rounded.MenuBook, EmeraldPrimary, EmeraldContainer)
        StudentModuleId.TRIAL_BALANCE -> Triple(Icons.Rounded.AccountBalance, TealSecondary, TealContainer)
        StudentModuleId.PRACTICE_EXERCISES -> Triple(Icons.Rounded.Quiz, DuesAmber, DuesContainer)
    }
}
