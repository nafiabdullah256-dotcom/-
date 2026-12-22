package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.student.StudentAccountsCatalog
import com.example.domain.CurrencyUtils
import com.example.domain.StudentAccountingEngine
import com.example.model.AppLanguage
import com.example.model.EntrySide
import com.example.model.JournalValidationResult
import com.example.model.LocalizedText
import com.example.model.PracticeJournalEntry
import com.example.model.PracticeJournalLine
import com.example.model.WorkshopTab
import com.example.ui.components.AssetsAndDepreciationWorkshopTool
import com.example.ui.components.FinancialStatementsWorkshopTool
import com.example.ui.components.InventoryValuationWorkshopTool
import com.example.ui.components.LoansAndCapitalWorkshopTool
import com.example.ui.components.WorkshopCard
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.localization.student
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ExpenseContainer
import com.example.ui.theme.ExpenseRose
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.TealContainer
import com.example.ui.theme.TealSecondary

private data class DraftLine(
    val accountCode: String = "1010",
    val debitInput: String = "",
    val creditInput: String = ""
)

@Composable
fun StudentWorkshopScreen(
    activeTab: WorkshopTab,
    practiceEntries: List<PracticeJournalEntry>,
    onSelectTab: (WorkshopTab) -> Unit,
    onSaveEntry: (PracticeJournalEntry) -> Unit,
    onDeleteEntry: (Long) -> Unit,
    onLoadSampleCycle: () -> Unit,
    onClearEntries: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val studentStrings = LocalAppStrings.current.student
    val language = LocalAppLanguage.current

    val ledgers = remember(practiceEntries) {
        StudentAccountingEngine.buildLedgers(practiceEntries, StudentAccountsCatalog.byCode)
    }
    val trialBalance = remember(ledgers) {
        StudentAccountingEngine.buildTrialBalance(ledgers)
    }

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
                .widthIn(max = 760.dp)
        ) {
            // Top Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("workshop_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = studentStrings.workshopTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            // Isolation Banner
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
                shape = RoundedCornerShape(12.dp),
                color = TealContainer.copy(alpha = 0.65f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Rounded.Shield, null, tint = TealSecondary, modifier = Modifier.size(16.dp))
                    Text(
                        text = studentStrings.workshopIsolatedBadge,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = TealSecondary
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Workshop Tool Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WorkshopTab.entries.forEach { tab ->
                    FilterChip(
                        selected = activeTab == tab,
                        onClick = { onSelectTab(tab) },
                        label = { Text(tab.label.get(language)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldContainer,
                            selectedLabelColor = EmeraldDeep
                        ),
                        modifier = Modifier.testTag("workshop_tab_${tab.name.lowercase()}")
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            when (activeTab) {
                WorkshopTab.JOURNAL -> JournalVoucherWorkshopTab(
                    entries = practiceEntries,
                    language = language,
                    onSaveEntry = onSaveEntry,
                    onDeleteEntry = onDeleteEntry,
                    onLoadSampleCycle = onLoadSampleCycle,
                    onClearEntries = onClearEntries
                )
                WorkshopTab.LEDGER -> LedgerWorkshopTab(ledgers, language)
                WorkshopTab.TRIAL_BALANCE -> TrialBalanceWorkshopTab(trialBalance, language)
                WorkshopTab.ASSETS_DEP -> AssetsAndDepreciationWorkshopTool(language)
                WorkshopTab.LOANS_CAPITAL -> LoansAndCapitalWorkshopTool(language)
                WorkshopTab.STATEMENTS -> FinancialStatementsWorkshopTool(language)
                WorkshopTab.INVENTORY -> InventoryValuationWorkshopTool(language)
            }
        }
    }
}

@Composable
private fun JournalVoucherWorkshopTab(
    entries: List<PracticeJournalEntry>,
    language: AppLanguage,
    onSaveEntry: (PracticeJournalEntry) -> Unit,
    onDeleteEntry: (Long) -> Unit,
    onLoadSampleCycle: () -> Unit,
    onClearEntries: () -> Unit
) {
    val studentStrings = LocalAppStrings.current.student
    var dateLabel by rememberSaveable { mutableStateOf("01 Feb") }
    var narration by rememberSaveable { mutableStateOf("") }
    var lines by remember {
        mutableStateOf(
            listOf(
                DraftLine(accountCode = "1010"),
                DraftLine(accountCode = "4010")
            )
        )
    }
    var validationErrors by remember { mutableStateOf<List<LocalizedText>>(emptyList()) }

    fun toPaisa(raw: String): Long {
        val norm = CurrencyUtils.normalizeDigits(raw).replace(",", "").trim()
        val v = norm.toDoubleOrNull() ?: return 0L
        return if (v > 0.0) (v * 100.0).toLong() else 0L
    }

    val parsedLines = lines.map {
        PracticeJournalLine(
            accountCode = it.accountCode,
            debitPaisa = toPaisa(it.debitInput),
            creditPaisa = toPaisa(it.creditInput)
        )
    }
    val totalDr = parsedLines.sumOf { it.debitPaisa }
    val totalCr = parsedLines.sumOf { it.creditPaisa }
    val isLiveBalanced = totalDr > 0L && totalDr == totalCr

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(
                    onClick = onLoadSampleCycle,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("workshop_load_sample_button")
                ) {
                    Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(studentStrings.loadSampleCycleLabel)
                }
                if (entries.isNotEmpty()) {
                    OutlinedButton(
                        onClick = onClearEntries,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(studentStrings.clearVouchersLabel)
                    }
                }
            }
        }

        item {
            WorkshopCard(
                title = if (language == AppLanguage.BN) "নতুন জাবেদা ভাউচার" else "New Journal Voucher"
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = dateLabel,
                        onValueChange = { dateLabel = it },
                        label = { Text(studentStrings.dateLabel) },
                        singleLine = true,
                        modifier = Modifier.weight(0.4f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    OutlinedTextField(
                        value = narration,
                        onValueChange = { narration = it },
                        label = { Text(studentStrings.narrationLabel) },
                        singleLine = true,
                        modifier = Modifier.weight(0.6f),
                        shape = RoundedCornerShape(12.dp)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                lines.forEachIndexed { idx, draft ->
                    var menuOpen by remember { mutableStateOf(false) }
                    val acctLabel = StudentAccountsCatalog.byCode[draft.accountCode]?.name?.get(language) ?: draft.accountCode

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.background,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(modifier = Modifier.weight(1f)) {
                                    TextButton(onClick = { menuOpen = true }) {
                                        Text("${draft.accountCode} • $acctLabel", fontWeight = FontWeight.SemiBold)
                                    }
                                    DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                                        StudentAccountsCatalog.accounts.forEach { acc ->
                                            DropdownMenuItem(
                                                text = { Text("${acc.code} • ${acc.name.get(language)} (${acc.category.label.get(language)})") },
                                                onClick = {
                                                    lines = lines.toMutableList().apply { set(idx, draft.copy(accountCode = acc.code)) }
                                                    menuOpen = false
                                                }
                                            )
                                        }
                                    }
                                }
                                if (lines.size > 2) {
                                    IconButton(onClick = { lines = lines.toMutableList().apply { removeAt(idx) } }) {
                                        Icon(Icons.Rounded.DeleteOutline, null, tint = ExpenseRose)
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = draft.debitInput,
                                    onValueChange = { v ->
                                        lines = lines.toMutableList().apply { set(idx, draft.copy(debitInput = v)) }
                                        validationErrors = emptyList()
                                    },
                                    label = { Text(studentStrings.debitLabel) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("voucher_dr_$idx"),
                                    shape = RoundedCornerShape(10.dp)
                                )
                                OutlinedTextField(
                                    value = draft.creditInput,
                                    onValueChange = { v ->
                                        lines = lines.toMutableList().apply { set(idx, draft.copy(creditInput = v)) }
                                        validationErrors = emptyList()
                                    },
                                    label = { Text(studentStrings.creditLabel) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("voucher_cr_$idx"),
                                    shape = RoundedCornerShape(10.dp)
                                )
                            }
                        }
                    }
                }

                TextButton(
                    onClick = { lines = lines + DraftLine(accountCode = "5110") },
                    modifier = Modifier.testTag("voucher_add_line")
                ) {
                    Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(studentStrings.addLineLabel)
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Live Debit/Credit balance bar
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isLiveBalanced) EmeraldContainer else ExpenseContainer
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Dr: ${CurrencyUtils.formatTaka(totalDr, language)}", style = MaterialTheme.typography.labelLarge, color = IncomeGreen, fontWeight = FontWeight.Bold)
                            Text("Cr: ${CurrencyUtils.formatTaka(totalCr, language)}", style = MaterialTheme.typography.labelLarge, color = ExpenseRose, fontWeight = FontWeight.Bold)
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(
                                if (isLiveBalanced) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                                null,
                                tint = if (isLiveBalanced) EmeraldPrimary else ExpenseRose,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (isLiveBalanced) studentStrings.balancedLabel else studentStrings.outOfBalanceLabel,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isLiveBalanced) EmeraldDeep else ExpenseRose
                            )
                        }
                    }
                }

                if (validationErrors.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    validationErrors.forEach { err ->
                        Text("• ${err.get(language)}", style = MaterialTheme.typography.bodySmall, color = ExpenseRose)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Button(
                    onClick = {
                        when (val res = StudentAccountingEngine.validateJournalEntry(parsedLines, StudentAccountsCatalog.byCode)) {
                            is JournalValidationResult.Invalid -> validationErrors = res.reasons
                            is JournalValidationResult.Valid -> {
                                onSaveEntry(
                                    PracticeJournalEntry(
                                        dateLabel = dateLabel.ifBlank { "Today" },
                                        narration = narration.ifBlank { "Practice voucher" },
                                        lines = parsedLines.filter { it.debitPaisa > 0L || it.creditPaisa > 0L }
                                    )
                                )
                                narration = ""
                                lines = listOf(DraftLine("1010"), DraftLine("4010"))
                                validationErrors = emptyList()
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("voucher_save_button"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary)
                ) {
                    Text(studentStrings.saveVoucherLabel, fontWeight = FontWeight.Bold)
                }
            }
        }

        item {
            Text(
                text = "${studentStrings.savedVouchersHeading} (${entries.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        if (entries.isEmpty()) {
            item {
                Text(
                    text = studentStrings.noVouchersYet,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(items = entries, key = { it.id }) { entry ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${entry.dateLabel} • ${entry.entryTag}", style = MaterialTheme.typography.labelMedium, color = EmeraldPrimary, fontWeight = FontWeight.Bold)
                            IconButton(onClick = { onDeleteEntry(entry.id) }) {
                                Icon(Icons.Rounded.DeleteOutline, null, tint = ExpenseRose)
                            }
                        }
                        entry.lines.forEach { line ->
                            val name = StudentAccountsCatalog.byCode[line.accountCode]?.name?.get(language) ?: line.accountCode
                            val isDr = line.debitPaisa > 0L
                            Row(Modifier.fillMaxWidth().padding(start = if (isDr) 0.dp else 16.dp, top = 2.dp)) {
                                Text(
                                    text = if (isDr) "$name Dr." else "To $name Cr.",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = if (isDr) FontWeight.SemiBold else FontWeight.Normal,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = CurrencyUtils.formatTaka(if (isDr) line.debitPaisa else line.creditPaisa, language),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isDr) IncomeGreen else ExpenseRose,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(entry.narration, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun LedgerWorkshopTab(
    ledgers: List<com.example.model.PracticeLedgerAccount>,
    language: AppLanguage
) {
    val studentStrings = LocalAppStrings.current.student
    var selectedCode by remember(ledgers) { mutableStateOf(ledgers.firstOrNull()?.account?.code) }
    val active = ledgers.firstOrNull { it.account.code == selectedCode } ?: ledgers.firstOrNull()

    if (ledgers.isEmpty() || active == null) {
        Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Text(studentStrings.noVouchersYet, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ledgers.forEach { l ->
                    FilterChip(
                        selected = active.account.code == l.account.code,
                        onClick = { selectedCode = l.account.code },
                        label = { Text(l.account.name.get(language)) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = EmeraldContainer, selectedLabelColor = EmeraldDeep)
                    )
                }
            }
        }
        item {
            WorkshopCard(title = "${active.account.code} • ${active.account.name.get(language)}") {
                HorizontalDivider(thickness = 1.5.dp, color = EmeraldPrimary)
                Row(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp, top = 8.dp)) {
                        Text(if (language == AppLanguage.BN) "ডেবিট (Dr.)" else "Debit (Dr.)", style = MaterialTheme.typography.labelMedium, color = IncomeGreen, fontWeight = FontWeight.Bold)
                        active.debitPostings.forEach { p ->
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("${p.dateLabel} • ${p.counterParticular}", style = MaterialTheme.typography.bodySmall)
                            Text(CurrencyUtils.formatTaka(p.amountPaisa, language), style = MaterialTheme.typography.labelLarge, color = IncomeGreen, fontWeight = FontWeight.Bold)
                        }
                    }
                    VerticalDivider(modifier = Modifier.height(120.dp), thickness = 1.5.dp, color = EmeraldPrimary)
                    Column(modifier = Modifier.weight(1f).padding(start = 8.dp, top = 8.dp)) {
                        Text(if (language == AppLanguage.BN) "ক্রেডিট (Cr.)" else "Credit (Cr.)", style = MaterialTheme.typography.labelMedium, color = ExpenseRose, fontWeight = FontWeight.Bold)
                        active.creditPostings.forEach { p ->
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("${p.dateLabel} • ${p.counterParticular}", style = MaterialTheme.typography.bodySmall)
                            Text(CurrencyUtils.formatTaka(p.amountPaisa, language), style = MaterialTheme.typography.labelLarge, color = ExpenseRose, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                val sideLabel = active.closingSide?.label?.get(language) ?: "NIL"
                Text(
                    text = "${studentStrings.balanceCdLabel}: ${CurrencyUtils.formatTaka(active.closingBalancePaisa, language)} ($sideLabel)",
                    style = MaterialTheme.typography.titleSmall,
                    color = EmeraldPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun TrialBalanceWorkshopTab(
    tb: com.example.model.PracticeTrialBalance,
    language: AppLanguage
) {
    val studentStrings = LocalAppStrings.current.student

    if (tb.rows.isEmpty()) {
        Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
            Text(studentStrings.noVouchersYet, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = if (tb.isBalanced) EmeraldContainer else ExpenseContainer
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        if (tb.isBalanced) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                        null,
                        tint = if (tb.isBalanced) EmeraldPrimary else ExpenseRose
                    )
                    Text(
                        text = if (tb.isBalanced) studentStrings.trialBalanceBalanced else studentStrings.trialBalanceUnbalanced,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (tb.isBalanced) EmeraldDeep else ExpenseRose
                    )
                }
            }
        }

        item {
            WorkshopCard(title = if (language == AppLanguage.BN) "স্বয়ংক্রিয় রেওয়ামিল" else "Auto-Generated Trial Balance") {
                Row(Modifier.fillMaxWidth()) {
                    Text(if (language == AppLanguage.BN) "হিসাবের নাম" else "Account", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.4f))
                    Text("Dr.", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(0.9f))
                    Text("Cr.", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(0.9f))
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))
                tb.rows.forEach { row ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                        Text(row.account.name.get(language), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1.4f))
                        Text(
                            if (row.debitBalancePaisa > 0) CurrencyUtils.formatTaka(row.debitBalancePaisa, language) else "—",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (row.debitBalancePaisa > 0) IncomeGreen else MaterialTheme.colorScheme.outline,
                            textAlign = TextAlign.End,
                            modifier = Modifier.weight(0.9f)
                        )
                        Text(
                            if (row.creditBalancePaisa > 0) CurrencyUtils.formatTaka(row.creditBalancePaisa, language) else "—",
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (row.creditBalancePaisa > 0) ExpenseRose else MaterialTheme.colorScheme.outline,
                            textAlign = TextAlign.End,
                            modifier = Modifier.weight(0.9f)
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth()) {
                    Text(if (language == AppLanguage.BN) "মোট" else "Total", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.4f))
                    Text(CurrencyUtils.formatTaka(tb.totalDebitPaisa, language), style = MaterialTheme.typography.titleSmall, color = EmeraldDeep, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(0.9f))
                    Text(CurrencyUtils.formatTaka(tb.totalCreditPaisa, language), style = MaterialTheme.typography.titleSmall, color = EmeraldDeep, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(0.9f))
                }
            }
        }
    }
}
