package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.CurrencyUtils
import com.example.domain.FinancialReportsCalculator
import com.example.model.BusinessRecord
import com.example.model.DailyBreakdownRow
import com.example.model.FinancialReportsBundle
import com.example.model.PartyDueReport
import com.example.model.PartyType
import com.example.model.ReportDateRange
import com.example.model.ReportFilterState
import com.example.model.ReportTab
import com.example.ui.components.PartyDueReportCard
import com.example.ui.components.ReportCashVsProfitCard
import com.example.ui.components.ReportDateRangeCard
import com.example.ui.components.ReportEmptyStateCard
import com.example.ui.components.ReportMetricCard
import com.example.ui.components.ReportProfitLossHeroCard
import com.example.ui.components.ReportTransactionRowCard
import com.example.ui.components.localizedInt
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.localization.reports
import com.example.ui.theme.DuesAmber
import com.example.ui.theme.DuesContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ExpenseContainer
import com.example.ui.theme.ExpenseRose
import com.example.ui.theme.IncomeContainer
import com.example.ui.theme.IncomeGreen
import java.util.Calendar

private enum class ActiveDatePickerTarget {
    RANGE_START,
    RANGE_END,
    DAILY_DATE
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinancialReportsScreen(
    bundle: FinancialReportsBundle,
    filterState: ReportFilterState,
    onBack: () -> Unit,
    onTabSelected: (ReportTab) -> Unit,
    onDateRangeChange: (ReportDateRange) -> Unit,
    onDailyDateChange: (Long) -> Unit,
    onShiftMonth: (Int) -> Unit,
    onRecordClick: (BusinessRecord) -> Unit,
    onOpenParty: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val strings = LocalAppStrings.current
    val rs = strings.reports
    val language = LocalAppLanguage.current
    var pickerTarget by remember { mutableStateOf<ActiveDatePickerTarget?>(null) }

    val tabs = listOf(
        ReportTab.OVERVIEW to rs.tabOverview,
        ReportTab.DAILY to rs.tabDaily,
        ReportTab.MONTHLY to rs.tabMonthly,
        ReportTab.CUSTOMERS to rs.tabCustomers,
        ReportTab.SUPPLIERS to rs.tabSuppliers
    )

    val selectTodayRange = {
        val today = FinancialReportsCalculator.startOfDayMillis(System.currentTimeMillis())
        onDateRangeChange(ReportDateRange(today, FinancialReportsCalculator.endOfDayMillis(today)))
    }
    val selectLast7DaysRange = {
        val today = FinancialReportsCalculator.startOfDayMillis(System.currentTimeMillis())
        val start = FinancialReportsCalculator.shiftDay(today, -6)
        onDateRangeChange(ReportDateRange(start, FinancialReportsCalculator.endOfDayMillis(today)))
    }
    val selectThisMonthRange = {
        val now = Calendar.getInstance()
        val start = FinancialReportsCalculator.startOfMonthMillis(now.get(Calendar.YEAR), now.get(Calendar.MONTH))
        val end = FinancialReportsCalculator.endOfMonthMillis(now.get(Calendar.YEAR), now.get(Calendar.MONTH))
        onDateRangeChange(ReportDateRange(start, end))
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
                .widthIn(max = 680.dp)
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("reports_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(id = R.string.cd_back)
                    )
                }
                Text(
                    text = rs.screenTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f)
                )
            }

            // Tab Strip
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(tabs) { (tab, label) ->
                    val selected = filterState.activeTab == tab
                    FilterChip(
                        selected = selected,
                        onClick = { onTabSelected(tab) },
                        label = {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldPrimary,
                            selectedLabelColor = Color.White
                        ),
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.testTag("report_tab_${tab.name.lowercase()}")
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("financial_reports_list"),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (filterState.activeTab) {
                    ReportTab.OVERVIEW -> {
                        item {
                            ReportDateRangeCard(
                                dateRange = filterState.dateRange,
                                onPickStartDate = { pickerTarget = ActiveDatePickerTarget.RANGE_START },
                                onPickEndDate = { pickerTarget = ActiveDatePickerTarget.RANGE_END },
                                onClearRange = { onDateRangeChange(ReportDateRange()) },
                                onQuickSelectToday = selectTodayRange,
                                onQuickSelectLast7Days = selectLast7DaysRange,
                                onQuickSelectThisMonth = selectThisMonthRange
                            )
                        }

                        item {
                            ReportProfitLossHeroCard(
                                netProfitLossPaisa = bundle.overview.netProfitLossPaisa,
                                netCashFlowPaisa = bundle.overview.netCashFlowPaisa
                            )
                        }

                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ReportMetricCard(
                                    title = rs.totalIncomeLabel,
                                    amountPaisa = bundle.overview.totalIncomePaisa,
                                    subtitle = "${localizedInt(bundle.overview.incomeCount, language)}${rs.entriesCountSuffix}",
                                    icon = Icons.Rounded.TrendingUp,
                                    accentColor = IncomeGreen,
                                    containerColor = IncomeContainer,
                                    testTag = "report_metric_income",
                                    modifier = Modifier.weight(1f)
                                )
                                ReportMetricCard(
                                    title = rs.totalExpensesLabel,
                                    amountPaisa = bundle.overview.totalExpensePaisa,
                                    subtitle = "${localizedInt(bundle.overview.expenseCount, language)}${rs.entriesCountSuffix}",
                                    icon = Icons.Rounded.TrendingDown,
                                    accentColor = ExpenseRose,
                                    containerColor = ExpenseContainer,
                                    testTag = "report_metric_expense",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ReportMetricCard(
                                    title = rs.totalCustomerReceivablesLabel,
                                    amountPaisa = bundle.overview.totalCustomerReceivablesPaisa,
                                    subtitle = "${rs.partyCollectionsPeriodLabel}: ${CurrencyUtils.formatTaka(bundle.overview.partyPaymentsCollectedPaisa, language)}",
                                    icon = Icons.Rounded.AccountBalanceWallet,
                                    accentColor = IncomeGreen,
                                    containerColor = IncomeContainer,
                                    testTag = "report_metric_receivables",
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(18.dp))
                                        .clickable { onTabSelected(ReportTab.CUSTOMERS) }
                                )
                                ReportMetricCard(
                                    title = rs.totalSupplierPayablesLabel,
                                    amountPaisa = bundle.overview.totalSupplierPayablesPaisa,
                                    subtitle = "${rs.partyPaymentsPeriodLabel}: ${CurrencyUtils.formatTaka(bundle.overview.partyPaymentsMadePaisa, language)}",
                                    icon = Icons.Rounded.AccountBalanceWallet,
                                    accentColor = DuesAmber,
                                    containerColor = DuesContainer,
                                    testTag = "report_metric_payables",
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(18.dp))
                                        .clickable { onTabSelected(ReportTab.SUPPLIERS) }
                                )
                            }
                        }

                        item {
                            ReportCashVsProfitCard(overview = bundle.overview)
                        }

                        if (bundle.overview.inventoryValuationPaisa > 0L ||
                            bundle.overview.costOfGoodsSoldPaisa > 0L ||
                            bundle.overview.inventoryPurchasesCashOutflowPaisa > 0L
                        ) {
                            item {
                                ReportInventorySummaryCard(
                                    inventoryValuationPaisa = bundle.overview.inventoryValuationPaisa,
                                    cogsPaisa = bundle.overview.costOfGoodsSoldPaisa,
                                    grossProfitPaisa = bundle.overview.grossProfitPaisa,
                                    stockPurchasesOutflowPaisa = bundle.overview.inventoryPurchasesCashOutflowPaisa
                                )
                            }
                        }

                        item {
                            Text(
                                text = rs.totalPeriodTransactionsTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }

                        if (bundle.periodTransactions.isEmpty()) {
                            item {
                                ReportEmptyStateCard(
                                    title = rs.emptyReportTitle,
                                    subtitle = rs.emptyReportSubtitle
                                )
                            }
                        } else {
                            items(bundle.periodTransactions, key = { "ov_${it.record.id}" }) { item ->
                                ReportTransactionRowCard(
                                    item = item,
                                    onClick = { onRecordClick(item.record) }
                                )
                            }
                        }
                    }

                    ReportTab.DAILY -> {
                        val daily = bundle.dailyReport
                        item {
                            PeriodNavigatorCard(
                                title = rs.dailyReportTitle,
                                value = CurrencyUtils.formatDateLabel(daily.dateEpochMillis, language),
                                prevTestTag = "report_daily_prev_button",
                                nextTestTag = "report_daily_next_button",
                                pickerTestTag = "report_daily_picker_button",
                                onPrevious = { onDailyDateChange(FinancialReportsCalculator.shiftDay(daily.dateEpochMillis, -1)) },
                                onNext = { onDailyDateChange(FinancialReportsCalculator.shiftDay(daily.dateEpochMillis, 1)) },
                                onPick = { pickerTarget = ActiveDatePickerTarget.DAILY_DATE }
                            )
                        }

                        item {
                            ReportProfitLossHeroCard(
                                netProfitLossPaisa = daily.netProfitLossPaisa,
                                netCashFlowPaisa = daily.netCashFlowPaisa
                            )
                        }

                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ReportMetricCard(
                                    title = rs.totalIncomeLabel,
                                    amountPaisa = daily.totalIncomePaisa,
                                    subtitle = "",
                                    icon = Icons.Rounded.TrendingUp,
                                    accentColor = IncomeGreen,
                                    containerColor = IncomeContainer,
                                    testTag = "report_daily_income",
                                    modifier = Modifier.weight(1f)
                                )
                                ReportMetricCard(
                                    title = rs.totalExpensesLabel,
                                    amountPaisa = daily.totalExpensePaisa,
                                    subtitle = "",
                                    icon = Icons.Rounded.TrendingDown,
                                    accentColor = ExpenseRose,
                                    containerColor = ExpenseContainer,
                                    testTag = "report_daily_expense",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        item {
                            Text(
                                text = rs.dailyTransactionsTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }

                        if (daily.transactions.isEmpty()) {
                            item {
                                ReportEmptyStateCard(
                                    title = rs.emptyDailyTitle,
                                    subtitle = rs.emptyDailySubtitle
                                )
                            }
                        } else {
                            items(daily.transactions, key = { "day_${it.record.id}" }) { item ->
                                ReportTransactionRowCard(
                                    item = item,
                                    onClick = { onRecordClick(item.record) }
                                )
                            }
                        }
                    }

                    ReportTab.MONTHLY -> {
                        val monthly = bundle.monthlyReport
                        item {
                            PeriodNavigatorCard(
                                title = rs.monthlyReportTitle,
                                value = CurrencyUtils.formatMonthYearLabel(monthly.year, monthly.month, language),
                                prevTestTag = "report_monthly_prev_button",
                                nextTestTag = "report_monthly_next_button",
                                pickerTestTag = null,
                                onPrevious = { onShiftMonth(-1) },
                                onNext = { onShiftMonth(1) },
                                onPick = null
                            )
                        }

                        item {
                            ReportProfitLossHeroCard(
                                netProfitLossPaisa = monthly.netProfitLossPaisa,
                                netCashFlowPaisa = monthly.netCashFlowPaisa
                            )
                        }

                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ReportMetricCard(
                                    title = rs.totalIncomeLabel,
                                    amountPaisa = monthly.totalIncomePaisa,
                                    subtitle = "${localizedInt(monthly.incomeCount, language)}${rs.entriesCountSuffix}",
                                    icon = Icons.Rounded.TrendingUp,
                                    accentColor = IncomeGreen,
                                    containerColor = IncomeContainer,
                                    testTag = "report_monthly_income",
                                    modifier = Modifier.weight(1f)
                                )
                                ReportMetricCard(
                                    title = rs.totalExpensesLabel,
                                    amountPaisa = monthly.totalExpensePaisa,
                                    subtitle = "${localizedInt(monthly.expenseCount, language)}${rs.entriesCountSuffix}",
                                    icon = Icons.Rounded.TrendingDown,
                                    accentColor = ExpenseRose,
                                    containerColor = ExpenseContainer,
                                    testTag = "report_monthly_expense",
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        if (monthly.dailyBreakdown.isEmpty()) {
                            item {
                                ReportEmptyStateCard(
                                    title = rs.emptyMonthlyTitle,
                                    subtitle = rs.emptyMonthlySubtitle
                                )
                            }
                        } else {
                            item {
                                MonthlyBreakdownTableCard(
                                    rows = monthly.dailyBreakdown,
                                    onDayClick = { dayMillis ->
                                        onDailyDateChange(dayMillis)
                                        onTabSelected(ReportTab.DAILY)
                                    }
                                )
                            }

                            item {
                                Text(
                                    text = rs.monthlyTransactionsTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }

                            items(monthly.transactions, key = { "mon_${it.record.id}" }) { item ->
                                ReportTransactionRowCard(
                                    item = item,
                                    onClick = { onRecordClick(item.record) }
                                )
                            }
                        }
                    }

                    ReportTab.CUSTOMERS -> {
                        item {
                            ReportDateRangeCard(
                                dateRange = filterState.dateRange,
                                onPickStartDate = { pickerTarget = ActiveDatePickerTarget.RANGE_START },
                                onPickEndDate = { pickerTarget = ActiveDatePickerTarget.RANGE_END },
                                onClearRange = { onDateRangeChange(ReportDateRange()) },
                                onQuickSelectToday = selectTodayRange,
                                onQuickSelectLast7Days = selectLast7DaysRange,
                                onQuickSelectThisMonth = selectThisMonthRange
                            )
                        }
                        item {
                            PartyReportSummaryBanner(
                                title = rs.customerReportTitle,
                                totalLabel = rs.totalCustomerReceivablesLabel,
                                report = bundle.customerReport
                            )
                        }
                        if (bundle.customerReport.entries.isEmpty()) {
                            item {
                                ReportEmptyStateCard(
                                    title = rs.emptyCustomerReportTitle,
                                    subtitle = rs.emptyCustomerReportSubtitle
                                )
                            }
                        } else {
                            items(bundle.customerReport.entries, key = { "rcust_${it.party.id}" }) { entry ->
                                PartyDueReportCard(
                                    entry = entry,
                                    partyType = PartyType.CUSTOMER,
                                    onOpenLedger = { onOpenParty(entry.party.id) }
                                )
                            }
                        }
                    }

                    ReportTab.SUPPLIERS -> {
                        item {
                            ReportDateRangeCard(
                                dateRange = filterState.dateRange,
                                onPickStartDate = { pickerTarget = ActiveDatePickerTarget.RANGE_START },
                                onPickEndDate = { pickerTarget = ActiveDatePickerTarget.RANGE_END },
                                onClearRange = { onDateRangeChange(ReportDateRange()) },
                                onQuickSelectToday = selectTodayRange,
                                onQuickSelectLast7Days = selectLast7DaysRange,
                                onQuickSelectThisMonth = selectThisMonthRange
                            )
                        }
                        item {
                            PartyReportSummaryBanner(
                                title = rs.supplierReportTitle,
                                totalLabel = rs.totalSupplierPayablesLabel,
                                report = bundle.supplierReport
                            )
                        }
                        if (bundle.supplierReport.entries.isEmpty()) {
                            item {
                                ReportEmptyStateCard(
                                    title = rs.emptySupplierReportTitle,
                                    subtitle = rs.emptySupplierReportSubtitle
                                )
                            }
                        } else {
                            items(bundle.supplierReport.entries, key = { "rsup_${it.party.id}" }) { entry ->
                                PartyDueReportCard(
                                    entry = entry,
                                    partyType = PartyType.SUPPLIER,
                                    onOpenLedger = { onOpenParty(entry.party.id) }
                                )
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }

    pickerTarget?.let { target ->
        val initialMillis = when (target) {
            ActiveDatePickerTarget.RANGE_START -> filterState.dateRange.startDateEpochMillis ?: System.currentTimeMillis()
            ActiveDatePickerTarget.RANGE_END -> filterState.dateRange.endDateEpochMillis ?: System.currentTimeMillis()
            ActiveDatePickerTarget.DAILY_DATE -> filterState.selectedDailyDateMillis
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { pickerTarget = null },
            confirmButton = {
                TextButton(onClick = {
                    val picked = datePickerState.selectedDateMillis
                    if (picked != null) {
                        when (target) {
                            ActiveDatePickerTarget.RANGE_START -> {
                                onDateRangeChange(
                                    filterState.dateRange.copy(
                                        startDateEpochMillis = FinancialReportsCalculator.startOfDayMillis(picked)
                                    )
                                )
                            }
                            ActiveDatePickerTarget.RANGE_END -> {
                                onDateRangeChange(
                                    filterState.dateRange.copy(
                                        endDateEpochMillis = FinancialReportsCalculator.endOfDayMillis(picked)
                                    )
                                )
                            }
                            ActiveDatePickerTarget.DAILY_DATE -> onDailyDateChange(picked)
                        }
                    }
                    pickerTarget = null
                }) {
                    Text(strings.saveAction)
                }
            },
            dismissButton = {
                TextButton(onClick = { pickerTarget = null }) {
                    Text(strings.cancelAction)
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun PeriodNavigatorCard(
    title: String,
    value: String,
    prevTestTag: String,
    nextTestTag: String,
    pickerTestTag: String?,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onPick: (() -> Unit)?
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onPrevious,
                modifier = Modifier.testTag(prevTestTag)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                    contentDescription = "Previous"
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .then(
                        if (onPick != null && pickerTestTag != null) {
                            Modifier
                                .minimumInteractiveComponentSize()
                                .testTag(pickerTestTag)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(onClick = onPick)
                                .padding(vertical = 4.dp)
                        } else {
                            Modifier
                        }
                    ),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (onPick != null) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = null,
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = value,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            IconButton(
                onClick = onNext,
                modifier = Modifier.testTag(nextTestTag)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    contentDescription = "Next"
                )
            }
        }
    }
}

@Composable
private fun MonthlyBreakdownTableCard(
    rows: List<DailyBreakdownRow>,
    onDayClick: (Long) -> Unit
) {
    val rs = LocalAppStrings.current.reports
    val language = LocalAppLanguage.current

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("report_monthly_table"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = rs.monthlyBreakdownTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(10.dp))

            // Table Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = rs.dateColumnLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(0.9f)
                )
                Text(
                    text = rs.incomeColumnLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = IncomeGreen,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = rs.expenseColumnLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = ExpenseRose,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = rs.netColumnLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(1f)
                )
            }

            rows.forEachIndexed { idx, row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onDayClick(row.dateEpochMillis) }
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = CurrencyUtils.formatShortDate(row.dateEpochMillis, language),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = EmeraldPrimary,
                        modifier = Modifier.weight(0.9f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = CurrencyUtils.formatTaka(row.incomePaisa, language),
                        style = MaterialTheme.typography.labelSmall,
                        color = IncomeGreen,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = CurrencyUtils.formatTaka(row.expensePaisa, language),
                        style = MaterialTheme.typography.labelSmall,
                        color = ExpenseRose,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = CurrencyUtils.formatTaka(row.netPaisa, language),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (row.netPaisa < 0L) ExpenseRose else MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (idx < rows.lastIndex) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                }
            }
        }
    }
}

@Composable
private fun PartyReportSummaryBanner(
    title: String,
    totalLabel: String,
    report: PartyDueReport
) {
    val rs = LocalAppStrings.current.reports
    val language = LocalAppLanguage.current
    val accent = if (report.partyType == PartyType.CUSTOMER) IncomeGreen else DuesAmber
    val bg = if (report.partyType == PartyType.CUSTOMER) IncomeContainer else DuesContainer

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("report_party_summary_${report.partyType.name.lowercase()}"),
        shape = RoundedCornerShape(18.dp),
        color = bg.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${localizedInt(report.activeDueCount, language)}${rs.activeAccountsSuffix}",
                    style = MaterialTheme.typography.labelMedium,
                    color = accent,
                    fontWeight = FontWeight.SemiBold
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = totalLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = CurrencyUtils.formatTaka(report.totalOutstandingPaisa, language),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = accent
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "${rs.paidInPeriodLabel}: ${CurrencyUtils.formatTaka(report.totalPaidInPeriodPaisa, language)}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun ReportInventorySummaryCard(
    inventoryValuationPaisa: Long,
    cogsPaisa: Long,
    grossProfitPaisa: Long,
    stockPurchasesOutflowPaisa: Long
) {
    val rs = LocalAppStrings.current.reports
    val language = LocalAppLanguage.current

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("report_inventory_cogs_card"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.24f))
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Inventory2,
                    contentDescription = rs.inventoryValueLabel,
                    tint = EmeraldPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = rs.inventoryValueLabel,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            InventoryMetricRow(
                label = rs.inventoryValueLabel,
                value = CurrencyUtils.formatTaka(inventoryValuationPaisa, language),
                valueColor = EmeraldPrimary
            )
            InventoryMetricRow(
                label = rs.cogsLabel,
                value = CurrencyUtils.formatTaka(cogsPaisa, language),
                valueColor = ExpenseRose
            )
            InventoryMetricRow(
                label = rs.grossProfitLabel,
                value = CurrencyUtils.formatTaka(grossProfitPaisa, language),
                valueColor = if (grossProfitPaisa < 0L) ExpenseRose else IncomeGreen
            )
            if (stockPurchasesOutflowPaisa > 0L) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                InventoryMetricRow(
                    label = rs.stockPurchasesAssetLabel,
                    value = CurrencyUtils.formatTaka(stockPurchasesOutflowPaisa, language),
                    valueColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun InventoryMetricRow(
    label: String,
    value: String,
    valueColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = valueColor
        )
    }
}
