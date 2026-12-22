package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.SampleData
import com.example.model.DebitCreditRule
import com.example.model.JournalEntrySample
import com.example.model.StudentModuleId
import com.example.ui.components.SampleDataPill
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.ExpenseContainer
import com.example.ui.theme.ExpenseRose
import com.example.ui.theme.IncomeContainer
import com.example.ui.theme.IncomeGreen

@Composable
fun ModuleDetailScreen(
    moduleId: StudentModuleId,
    revealedExerciseIds: Set<String>,
    onToggleAnswer: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val moduleMeta = SampleData.studentModules.first { it.id == moduleId }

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
                .widthIn(max = 680.dp)
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("module_detail_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(id = R.string.cd_back),
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }

                Spacer(modifier = Modifier.width(4.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = moduleMeta.title.get(language),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = moduleMeta.lessonCount.get(language),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                SampleDataPill(text = strings.textbookExampleBadge)
                Spacer(modifier = Modifier.width(10.dp))
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("module_detail_content"),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (moduleId) {
                    StudentModuleId.DEBIT_CREDIT -> {
                        item {
                            Text(
                                text = strings.goldenRulesHeading,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                        }
                        items(SampleData.debitCreditRules) { rule ->
                            DebitCreditRuleCard(rule)
                        }
                    }

                    StudentModuleId.JOURNAL_ENTRIES -> {
                        items(SampleData.journalSamples) { entry ->
                            JournalSampleCard(entry)
                        }
                    }

                    StudentModuleId.LEDGER -> {
                        item {
                            LedgerTAccountCard()
                        }
                    }

                    StudentModuleId.TRIAL_BALANCE -> {
                        item {
                            TrialBalanceSheetCard()
                        }
                    }

                    StudentModuleId.PRACTICE_EXERCISES -> {
                        items(items = SampleData.practiceExercises, key = { it.id }) { exercise ->
                            PracticeExerciseCard(
                                exercise = exercise,
                                isRevealed = exercise.id in revealedExerciseIds,
                                onToggleAnswer = { onToggleAnswer(exercise.id) }
                            )
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun DebitCreditRuleCard(rule: DebitCreditRule) {
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = rule.accountType.get(language),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    color = IncomeContainer
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = strings.increaseLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = IncomeGreen
                        )
                        Text(
                            text = rule.increaseRule.get(language),
                            style = MaterialTheme.typography.titleSmall,
                            color = EmeraldDeep,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    color = ExpenseContainer
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = strings.decreaseLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = ExpenseRose
                        )
                        Text(
                            text = rule.decreaseRule.get(language),
                            style = MaterialTheme.typography.titleSmall,
                            color = ExpenseRose,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "${strings.exampleLabel}: ${rule.example.get(language)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun JournalSampleCard(entry: JournalEntrySample) {
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = EmeraldContainer
                ) {
                    Text(
                        text = entry.date.get(language),
                        style = MaterialTheme.typography.labelMedium,
                        color = EmeraldDeep,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = strings.debitShort,
                        style = MaterialTheme.typography.labelSmall,
                        color = IncomeGreen,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = strings.creditShort,
                        style = MaterialTheme.typography.labelSmall,
                        color = ExpenseRose,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = entry.debitTitle.get(language),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = entry.debitAmount.get(language),
                    style = MaterialTheme.typography.bodyMedium,
                    color = IncomeGreen,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 18.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = entry.creditTitle.get(language),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = entry.creditAmount.get(language),
                    style = MaterialTheme.typography.bodyMedium,
                    color = ExpenseRose,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = entry.narration.get(language),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun LedgerTAccountCard() {
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = strings.ledgerAccountHeading,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(thickness = 1.5.dp, color = MaterialTheme.colorScheme.primary)

            Row(modifier = Modifier.fillMaxWidth()) {
                // Debit side
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(end = 10.dp, top = 10.dp)
                ) {
                    Text(
                        text = strings.debitSideLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = IncomeGreen,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    SampleData.ledgerDebitRows.forEach { row ->
                        Column(modifier = Modifier.padding(vertical = 6.dp)) {
                            Text(
                                text = "${row.date.get(language)} • ${row.particular.get(language)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = row.amount.get(language),
                                style = MaterialTheme.typography.labelLarge,
                                color = IncomeGreen,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                VerticalDivider(
                    modifier = Modifier.height(130.dp),
                    thickness = 1.5.dp,
                    color = MaterialTheme.colorScheme.primary
                )

                // Credit side
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(start = 10.dp, top = 10.dp)
                ) {
                    Text(
                        text = strings.creditSideLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = ExpenseRose,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    SampleData.ledgerCreditRows.forEach { row ->
                        Column(modifier = Modifier.padding(vertical = 6.dp)) {
                            Text(
                                text = "${row.date.get(language)} • ${row.particular.get(language)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = row.amount.get(language),
                                style = MaterialTheme.typography.labelLarge,
                                color = ExpenseRose,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TrialBalanceSheetCard() {
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = strings.trialBalancePeriod,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            // Header row
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = EmeraldContainer.copy(alpha = 0.7f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = strings.labelCategory,
                        style = MaterialTheme.typography.labelMedium,
                        color = EmeraldDeep,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1.3f)
                    )
                    Text(
                        text = strings.debitColumnLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = EmeraldDeep,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(0.9f)
                    )
                    Text(
                        text = strings.creditColumnLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = EmeraldDeep,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(0.9f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            SampleData.trialBalanceRows.forEachIndexed { index, row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = row.accountName.get(language),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1.3f)
                    )
                    Text(
                        text = row.debitAmount.get(language),
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (row.debitAmount.get(language) == "—") MaterialTheme.colorScheme.outline else IncomeGreen,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(0.9f)
                    )
                    Text(
                        text = row.creditAmount.get(language),
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (row.creditAmount.get(language) == "—") MaterialTheme.colorScheme.outline else ExpenseRose,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(0.9f)
                    )
                }
                if (index < SampleData.trialBalanceRows.lastIndex) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            HorizontalDivider(thickness = 1.5.dp, color = MaterialTheme.colorScheme.primary)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 12.dp)
            ) {
                Text(
                    text = strings.trialBalanceTotalLabel,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1.3f)
                )
                Text(
                    text = SampleData.trialBalanceTotalDebit.get(language),
                    style = MaterialTheme.typography.titleSmall,
                    color = EmeraldDeep,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(0.9f)
                )
                Text(
                    text = SampleData.trialBalanceTotalCredit.get(language),
                    style = MaterialTheme.typography.titleSmall,
                    color = EmeraldDeep,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(0.9f)
                )
            }
        }
    }
}
