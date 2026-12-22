package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.student.StudentCurriculumCatalog
import com.example.data.student.StudentQuizBank
import com.example.domain.CurrencyUtils
import com.example.model.AppLanguage
import com.example.model.CurriculumLevel
import com.example.model.DifficultyTier
import com.example.model.QuizAttemptSummary
import com.example.model.QuizPolicy
import com.example.model.QuizQuestion
import com.example.model.QuizQuestionType
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.localization.student
import com.example.ui.theme.DuesAmber
import com.example.ui.theme.DuesContainer
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ExpenseContainer
import com.example.ui.theme.ExpenseRose
import com.example.ui.theme.TealContainer
import com.example.ui.theme.TealSecondary

@Composable
fun StudentQuizScreen(
    activeLevel: CurriculumLevel?,
    activeChapterId: String? = null,
    difficultyFilter: DifficultyTier?,
    typeFilter: QuizQuestionType?,
    quizHistory: List<QuizAttemptSummary>,
    onSelectLevel: (CurriculumLevel?) -> Unit,
    onSelectChapter: (String?) -> Unit = {},
    onSelectDifficulty: (DifficultyTier?) -> Unit,
    onSelectType: (QuizQuestionType?) -> Unit,
    onSaveAttempt: (levelName: String, topicId: String, difficulty: String, total: Int, correct: Int) -> Unit,
    onAskAiTutor: (topicTitle: String, levelLabel: String, difficultyLabel: String, prompt: String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val studentStrings = strings.student
    val language = LocalAppLanguage.current

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var selectedQuestionCount by rememberSaveable { mutableIntStateOf(QuizPolicy.DEFAULT_QUESTION_COUNT) }
    var sessionQuestionIds by rememberSaveable { mutableStateOf<ArrayList<String>?>(null) }
    var currentIndex by rememberSaveable { mutableIntStateOf(0) }
    var selectedOption by rememberSaveable { mutableIntStateOf(-1) }
    var numericalInput by rememberSaveable { mutableStateOf("") }
    var checked by rememberSaveable { mutableStateOf(false) }
    var lastCorrect by rememberSaveable { mutableStateOf(false) }
    var correctCount by rememberSaveable { mutableIntStateOf(0) }
    var finished by rememberSaveable { mutableStateOf(false) }
    var recordedUserAnswers by rememberSaveable { mutableStateOf<ArrayList<String>>(arrayListOf()) }
    var recordedCorrectFlags by rememberSaveable { mutableStateOf<ArrayList<Boolean>>(arrayListOf()) }

    val activeChapter = remember(activeChapterId) {
        activeChapterId?.let { StudentCurriculumCatalog.getLesson(it) }
    }

    val filteredPool = remember(activeLevel, activeChapterId, typeFilter, difficultyFilter) {
        StudentQuizBank.filter(
            level = if (activeChapterId != null) null else activeLevel,
            type = typeFilter,
            difficulty = difficultyFilter,
            chapterId = activeChapterId
        )
    }

    val preparedQuestions = remember(filteredPool, selectedQuestionCount) {
        StudentQuizBank.selectBalancedQuestions(filteredPool, selectedQuestionCount)
    }

    val sessionQuestions = remember(sessionQuestionIds) {
        sessionQuestionIds?.mapNotNull { StudentQuizBank.getQuestionById(it) }
    }

    val backAction: () -> Unit = {
        if (sessionQuestions != null && !finished) {
            sessionQuestionIds = null
        } else {
            onBack()
        }
    }

    BackHandler(onBack = backAction)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = backAction,
                    modifier = Modifier.testTag("quiz_back_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(R.string.cd_back),
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
                Text(
                    text = if (activeChapter != null) {
                        studentStrings.chapterQuizSectionTitle
                    } else {
                        studentStrings.quizTitle
                    },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            if (sessionQuestions == null) {
                PrimaryTabRow(selectedTabIndex = selectedTab) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text(studentStrings.tabTakeQuiz) },
                        modifier = Modifier.testTag("quiz_tab_take")
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text(studentStrings.tabHistory) },
                        modifier = Modifier.testTag("quiz_tab_history")
                    )
                }

                if (selectedTab == 0) {
                    QuizSetupContent(
                        activeLevel = activeLevel,
                        activeChapterTitle = activeChapter?.title?.get(language),
                        difficultyFilter = difficultyFilter,
                        typeFilter = typeFilter,
                        selectedQuestionCount = selectedQuestionCount,
                        availablePoolSize = filteredPool.size,
                        preparedCount = preparedQuestions.size,
                        language = language,
                        onSelectLevel = onSelectLevel,
                        onClearChapter = { onSelectChapter(null) },
                        onSelectDifficulty = onSelectDifficulty,
                        onSelectType = onSelectType,
                        onSelectQuestionCount = { selectedQuestionCount = it },
                        onStart = {
                            if (preparedQuestions.isNotEmpty()) {
                                sessionQuestionIds = ArrayList(preparedQuestions.map { it.id })
                                currentIndex = 0
                                selectedOption = -1
                                numericalInput = ""
                                checked = false
                                lastCorrect = false
                                correctCount = 0
                                finished = false
                                recordedUserAnswers = arrayListOf()
                                recordedCorrectFlags = arrayListOf()
                            }
                        }
                    )
                } else {
                    QuizHistoryContent(
                        history = quizHistory,
                        language = language
                    )
                }
            } else if (finished) {
                val reviews = remember(sessionQuestions, recordedUserAnswers, recordedCorrectFlags, language) {
                    sessionQuestions.mapIndexed { idx, q ->
                        QuizResponseReview(
                            question = q,
                            userAnswerText = recordedUserAnswers.getOrElse(idx) { "" },
                            correctAnswerText = correctAnswerTextFor(q, language),
                            isCorrect = recordedCorrectFlags.getOrElse(idx) { false }
                        )
                    }
                }
                QuizResultsContent(
                    totalQuestions = sessionQuestions.size,
                    correctCount = correctCount,
                    reviews = reviews,
                    chapterTitle = activeChapter?.title?.get(language),
                    language = language,
                    onViewHistory = {
                        sessionQuestionIds = null
                        selectedTab = 1
                    },
                    onRetake = {
                        currentIndex = 0
                        selectedOption = -1
                        numericalInput = ""
                        checked = false
                        lastCorrect = false
                        correctCount = 0
                        finished = false
                        recordedUserAnswers = arrayListOf()
                        recordedCorrectFlags = arrayListOf()
                    },
                    onAskAiTutor = onAskAiTutor
                )
            } else if (sessionQuestions.isNotEmpty()) {
                val safeIndex = currentIndex.coerceIn(0, sessionQuestions.lastIndex)
                val q = sessionQuestions[safeIndex]
                val isNumerical = q.type == QuizQuestionType.NUMERICAL

                Column(modifier = Modifier.fillMaxSize()) {
                    LinearProgressIndicator(
                        progress = { (safeIndex + 1).toFloat() / sessionQuestions.size },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 6.dp)
                            .height(6.dp)
                            .clip(RoundedCornerShape(50)),
                        color = EmeraldPrimary,
                        trackColor = EmeraldContainer
                    )

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${studentStrings.questionProgressPrefix} ${safeIndex + 1} / ${sessionQuestions.size}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = EmeraldPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                // Difficulty labels are intentionally NOT shown during the quiz.
                                Surface(shape = RoundedCornerShape(50), color = TealContainer) {
                                    Text(
                                        text = q.type.label.get(language),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TealSecondary,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier
                                            .padding(horizontal = 10.dp, vertical = 4.dp)
                                            .testTag("quiz_question_type_badge")
                                    )
                                }
                            }
                        }

                        item {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Column(modifier = Modifier.padding(18.dp)) {
                                    Text(
                                        text = q.topicLabel.get(language),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.secondary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = q.prompt.get(language),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Rounded.Lightbulb, null, tint = DuesAmber, modifier = Modifier.size(16.dp))
                                        Text(
                                            text = q.hint.get(language),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }

                        if (isNumerical) {
                            item {
                                OutlinedTextField(
                                    value = numericalInput,
                                    onValueChange = { if (!checked) numericalInput = it },
                                    label = { Text(studentStrings.numericalPlaceholder) },
                                    singleLine = true,
                                    enabled = !checked,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("quiz_numerical_input")
                                )
                            }
                        } else {
                            items(q.options.indices.toList()) { idx ->
                                val optionText = q.options[idx].get(language)
                                val isSelected = selectedOption == idx
                                val isCorrectOpt = idx == q.correctOptionIndex
                                val bg = when {
                                    checked && isCorrectOpt -> EmeraldContainer
                                    checked && isSelected && !isCorrectOpt -> ExpenseContainer
                                    isSelected -> TealContainer
                                    else -> MaterialTheme.colorScheme.surface
                                }
                                val border = when {
                                    checked && isCorrectOpt -> EmeraldPrimary
                                    checked && isSelected && !isCorrectOpt -> ExpenseRose
                                    isSelected -> TealSecondary
                                    else -> MaterialTheme.colorScheme.outlineVariant
                                }
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("quiz_option_$idx")
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable(enabled = !checked) { selectedOption = idx },
                                    shape = RoundedCornerShape(14.dp),
                                    color = bg,
                                    border = BorderStroke(if (isSelected || (checked && isCorrectOpt)) 1.5.dp else 1.dp, border)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text(
                                            text = "${('A' + idx)}.",
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = optionText,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (checked && isCorrectOpt) {
                                            Icon(Icons.Rounded.CheckCircle, null, tint = EmeraldPrimary, modifier = Modifier.size(20.dp))
                                        } else if (checked && isSelected && !isCorrectOpt) {
                                            Icon(Icons.Rounded.Cancel, null, tint = ExpenseRose, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            if (!checked) {
                                val canCheck = if (isNumerical) numericalInput.trim().isNotEmpty() else selectedOption >= 0
                                Button(
                                    onClick = {
                                        val (isRight, userAnswerDisplay) = if (isNumerical) {
                                            val normalized = CurrencyUtils.normalizeDigits(numericalInput)
                                                .replace(",", "")
                                                .trim()
                                            val entered = normalized.toLongOrNull()
                                            (entered != null && entered == q.expectedNumericalTaka) to numericalInput.trim()
                                        } else {
                                            val chosenText = q.options.getOrNull(selectedOption)?.get(language).orEmpty()
                                            (selectedOption == q.correctOptionIndex) to chosenText
                                        }
                                        val nextAnswers = ArrayList(recordedUserAnswers).apply {
                                            while (size < safeIndex) add("")
                                            if (size == safeIndex) add(userAnswerDisplay) else set(safeIndex, userAnswerDisplay)
                                        }
                                        val nextFlags = ArrayList(recordedCorrectFlags).apply {
                                            while (size < safeIndex) add(false)
                                            if (size == safeIndex) add(isRight) else set(safeIndex, isRight)
                                        }
                                        recordedUserAnswers = nextAnswers
                                        recordedCorrectFlags = nextFlags
                                        lastCorrect = isRight
                                        if (isRight) correctCount++
                                        checked = true
                                    },
                                    enabled = canCheck,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("quiz_check_button"),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                                ) {
                                    Text(studentStrings.checkAnswerLabel, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        item {
                            AnimatedVisibility(visible = checked) {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (lastCorrect) EmeraldContainer.copy(alpha = 0.7f) else ExpenseContainer.copy(alpha = 0.7f),
                                    border = BorderStroke(
                                        1.dp,
                                        if (lastCorrect) EmeraldPrimary.copy(alpha = 0.4f) else ExpenseRose.copy(alpha = 0.4f)
                                    )
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Text(
                                            text = if (lastCorrect) studentStrings.correctBadge else studentStrings.incorrectBadge,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (lastCorrect) EmeraldDeep else ExpenseRose
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = q.explanation.get(language),
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(
                                                onClick = {
                                                    if (safeIndex + 1 < sessionQuestions.size) {
                                                        currentIndex = safeIndex + 1
                                                        selectedOption = -1
                                                        numericalInput = ""
                                                        checked = false
                                                    } else {
                                                        val saveLevel = activeChapter?.level?.name
                                                            ?: activeLevel?.name
                                                            ?: "ALL"
                                                        val saveTopic = activeChapterId
                                                            ?: typeFilter?.name
                                                            ?: "MIXED"
                                                        val saveDiff = if (activeChapterId != null) {
                                                            "BALANCED"
                                                        } else {
                                                            difficultyFilter?.name ?: "BALANCED"
                                                        }
                                                        onSaveAttempt(
                                                            saveLevel,
                                                            saveTopic,
                                                            saveDiff,
                                                            sessionQuestions.size,
                                                            correctCount
                                                        )
                                                        finished = true
                                                    }
                                                },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .testTag("quiz_next_button"),
                                                shape = RoundedCornerShape(12.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                                            ) {
                                                Text(
                                                    if (safeIndex + 1 < sessionQuestions.size) studentStrings.nextQuestionLabel
                                                    else studentStrings.finishQuizLabel
                                                )
                                            }
                                            if (!lastCorrect) {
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
                                                    Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(16.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuizSetupContent(
    activeLevel: CurriculumLevel?,
    activeChapterTitle: String?,
    difficultyFilter: DifficultyTier?,
    typeFilter: QuizQuestionType?,
    selectedQuestionCount: Int,
    availablePoolSize: Int,
    preparedCount: Int,
    language: AppLanguage,
    onSelectLevel: (CurriculumLevel?) -> Unit,
    onClearChapter: () -> Unit,
    onSelectDifficulty: (DifficultyTier?) -> Unit,
    onSelectType: (QuizQuestionType?) -> Unit,
    onSelectQuestionCount: (Int) -> Unit,
    onStart: () -> Unit
) {
    val studentStrings = LocalAppStrings.current.student

    LazyColumn(
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (activeChapterTitle != null) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quiz_chapter_context_banner"),
                    shape = RoundedCornerShape(16.dp),
                    color = EmeraldContainer.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = studentStrings.chapterQuizModeBanner,
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldDeep,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = activeChapterTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        TextButton(
                            onClick = onClearChapter,
                            modifier = Modifier.testTag("quiz_clear_chapter_button")
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(studentStrings.switchToAllQuestionsLabel)
                        }
                    }
                }
            }
        } else {
            item {
                Text(
                    text = if (language == AppLanguage.BN) "স্তর নির্বাচন করুন" else "Select Level",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = activeLevel == null,
                        onClick = { onSelectLevel(null) },
                        label = { Text(studentStrings.allLevelsChip) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = EmeraldContainer, selectedLabelColor = EmeraldDeep)
                    )
                    CurriculumLevel.entries.forEach { level ->
                        FilterChip(
                            selected = activeLevel == level,
                            onClick = { onSelectLevel(if (activeLevel == level) null else level) },
                            label = { Text(level.shortTitle.get(language)) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = EmeraldContainer, selectedLabelColor = EmeraldDeep)
                        )
                    }
                }
            }
        }

        // Question Count Selector: 10, 20, 30, 40, 50
        item {
            Text(
                text = studentStrings.questionCountHeading,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                QuizPolicy.QUESTION_COUNT_OPTIONS.forEach { count ->
                    FilterChip(
                        selected = selectedQuestionCount == count,
                        onClick = { onSelectQuestionCount(count) },
                        label = { Text("$count") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldContainer,
                            selectedLabelColor = EmeraldDeep
                        ),
                        modifier = Modifier.testTag("quiz_count_chip_$count")
                    )
                }
            }
        }

        if (activeChapterTitle == null) {
            item {
                Text(
                    text = if (language == AppLanguage.BN) "প্রশ্নের ধরন" else "Question Type",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = typeFilter == null,
                        onClick = { onSelectType(null) },
                        label = { Text(studentStrings.allTypesChip) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = TealContainer, selectedLabelColor = TealSecondary)
                    )
                    QuizQuestionType.entries.forEach { type ->
                        FilterChip(
                            selected = typeFilter == type,
                            onClick = { onSelectType(if (typeFilter == type) null else type) },
                            label = { Text(type.label.get(language)) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = TealContainer, selectedLabelColor = TealSecondary)
                        )
                    }
                }
            }

            item {
                Text(
                    text = if (language == AppLanguage.BN) "কঠিন্যের মান" else "Difficulty",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = difficultyFilter == null,
                        onClick = { onSelectDifficulty(null) },
                        label = { Text(studentStrings.allTiersChip) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = DuesContainer, selectedLabelColor = DuesAmber)
                    )
                    DifficultyTier.entries.forEach { tier ->
                        FilterChip(
                            selected = difficultyFilter == tier,
                            onClick = { onSelectDifficulty(if (difficultyFilter == tier) null else tier) },
                            label = { Text(tier.label.get(language)) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = DuesContainer, selectedLabelColor = DuesAmber)
                        )
                    }
                }
            }
        }

        // Honest availability notice when fewer verified questions exist than requested
        if (availablePoolSize < selectedQuestionCount) {
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quiz_limited_questions_notice"),
                    shape = RoundedCornerShape(14.dp),
                    color = DuesContainer.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, DuesAmber.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            Icons.Rounded.Info,
                            contentDescription = null,
                            tint = DuesAmber,
                            modifier = Modifier.size(18.dp)
                        )
                        Column {
                            Text(
                                text = studentStrings.limitedVerifiedNoticeTitle,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = DuesAmber
                            )
                            Text(
                                text = if (language == AppLanguage.BN) {
                                    "আপনি $selectedQuestionCount টি প্রশ্ন নির্বাচন করেছেন, কিন্তু বর্তমানে যাচাইকৃত প্রশ্ন আছে $availablePoolSize টি। অপ্রাসঙ্গিক প্রশ্ন যোগ করা হয়নি।"
                                } else {
                                    "You selected $selectedQuestionCount questions, but only $availablePoolSize verified question${if (availablePoolSize == 1) " is" else "s are"} currently available. No irrelevant filler questions are added."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.Quiz, null, tint = EmeraldPrimary)
                        Text(
                            text = if (language == AppLanguage.BN) {
                                "নির্বাচিত প্রশ্ন: $preparedCount টি"
                            } else {
                                "Questions in Quiz: $preparedCount"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(14.dp))
                    Button(
                        onClick = onStart,
                        enabled = preparedCount > 0,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("quiz_start_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                    ) {
                        Text(studentStrings.startQuizLabel, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
