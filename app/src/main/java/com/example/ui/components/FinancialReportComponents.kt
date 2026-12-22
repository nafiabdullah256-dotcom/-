package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.CurrencyUtils
import com.example.model.AppLanguage
import com.example.model.BusinessCategories
import com.example.model.FinancialReportOverview
import com.example.model.PartyReportEntry
import com.example.model.PartyType
import com.example.model.ReportDateRange
import com.example.model.ReportTransactionItem
import com.example.model.TransactionType
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.localization.paymentMethodLabel
import com.example.ui.localization.reports
import com.example.ui.theme.DuesAmber
import com.example.ui.theme.DuesContainer
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldLight
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ExpenseContainer
import com.example.ui.theme.ExpenseRose
import com.example.ui.theme.IncomeContainer
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.TealContainer
import com.example.ui.theme.TealSecondary

@Composable
fun ReportProfitLossHeroCard(
    netProfitLossPaisa: Long,
    netCashFlowPaisa: Long,
    modifier: Modifier = Modifier
) {
    val rs = LocalAppStrings.current.reports
    val language = LocalAppLanguage.current
    val isLoss = netProfitLossPaisa < 0L
    val isBreakEven = netProfitLossPaisa == 0L
    val gradientColors = if (isLoss) {
        listOf(Color(0xFF7F1D1D), ExpenseRose, Color(0xFF9F1239))
    } else {
        listOf(EmeraldDeep, EmeraldPrimary, Color(0xFF0A8F66))
    }
    val statusBadge = when {
        isLoss -> rs.netLossLabel
        isBreakEven -> rs.breakEvenLabel
        else -> rs.netProfitLabel
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .testTag("report_net_profit_hero")
            .clip(RoundedCornerShape(24.dp))
            .background(Brush.linearGradient(gradientColors))
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                color = (if (isLoss) Color.White else EmeraldLight).copy(alpha = 0.16f),
                radius = size.minDimension * 0.72f,
                center = Offset(size.width * 0.92f, size.height * 0.1f)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.08f),
                radius = size.minDimension * 0.45f,
                center = Offset(size.width * 0.06f, size.height * 1.05f)
            )
        }

        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isLoss) Icons.Rounded.TrendingDown else Icons.Rounded.TrendingUp,
                            contentDescription = rs.netProfitLossCardTitle,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = rs.netProfitLossCardTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White.copy(alpha = 0.92f)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.18f)
                ) {
                    Text(
                        text = statusBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = CurrencyUtils.formatTaka(netProfitLossPaisa, language, showSign = false),
                style = MaterialTheme.typography.displaySmall,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color.White.copy(alpha = 0.14f)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Payments,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "${rs.netCashFlowLabel}: ${CurrencyUtils.formatTaka(netCashFlowPaisa, language, showSign = netCashFlowPaisa > 0L)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
fun ReportMetricCard(
    title: String,
    amountPaisa: Long,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    containerColor: Color,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val language = LocalAppLanguage.current
    Surface(
        modifier = modifier.testTag(testTag),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(containerColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = CurrencyUtils.formatTaka(amountPaisa, language),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = accentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun ReportDateRangeCard(
    dateRange: ReportDateRange,
    onPickStartDate: () -> Unit,
    onPickEndDate: () -> Unit,
    onClearRange: () -> Unit,
    onQuickSelectToday: () -> Unit,
    onQuickSelectLast7Days: () -> Unit,
    onQuickSelectThisMonth: () -> Unit,
    modifier: Modifier = Modifier
) {
    val rs = LocalAppStrings.current.reports
    val language = LocalAppLanguage.current

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("report_date_range_card"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = rs.dateRangeTitle,
                        tint = EmeraldPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = rs.dateRangeTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                if (dateRange.isActive) {
                    TextButton(
                        onClick = onClearRange,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("report_clear_date_range_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = rs.clearRangeAction,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(rs.clearRangeAction, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DatePickerTriggerBox(
                    label = rs.startDateLabel,
                    value = dateRange.startDateEpochMillis?.let { CurrencyUtils.formatDateLabel(it, language) }
                        ?: rs.allDatesLabel,
                    isSelected = dateRange.startDateEpochMillis != null,
                    testTag = "report_start_date_button",
                    onClick = onPickStartDate,
                    modifier = Modifier.weight(1f)
                )
                DatePickerTriggerBox(
                    label = rs.endDateLabel,
                    value = dateRange.endDateEpochMillis?.let { CurrencyUtils.formatDateLabel(it, language) }
                        ?: rs.allDatesLabel,
                    isSelected = dateRange.endDateEpochMillis != null,
                    testTag = "report_end_date_button",
                    onClick = onPickEndDate,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    QuickRangeChip(
                        label = rs.quickAllLabel,
                        selected = !dateRange.isActive,
                        testTag = "report_quick_all_chip",
                        onClick = onClearRange
                    )
                }
                item {
                    QuickRangeChip(
                        label = rs.quickTodayLabel,
                        selected = false,
                        testTag = "report_quick_today_chip",
                        onClick = onQuickSelectToday
                    )
                }
                item {
                    QuickRangeChip(
                        label = rs.quickLast7Label,
                        selected = false,
                        testTag = "report_quick_7d_chip",
                        onClick = onQuickSelectLast7Days
                    )
                }
                item {
                    QuickRangeChip(
                        label = rs.quickThisMonthLabel,
                        selected = false,
                        testTag = "report_quick_month_chip",
                        onClick = onQuickSelectThisMonth
                    )
                }
            }
        }
    }
}

@Composable
private fun DatePickerTriggerBox(
    label: String,
    value: String,
    isSelected: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .testTag(testTag)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) EmeraldPrimary.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(
            1.dp,
            if (isSelected) EmeraldPrimary.copy(alpha = 0.35f) else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge,
                color = if (isSelected) EmeraldPrimary else MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun QuickRangeChip(
    label: String,
    selected: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = EmeraldPrimary.copy(alpha = 0.14f),
            selectedLabelColor = EmeraldPrimary
        ),
        shape = RoundedCornerShape(50),
        modifier = Modifier.testTag(testTag)
    )
}

@Composable
fun ReportCashVsProfitCard(
    overview: FinancialReportOverview,
    modifier: Modifier = Modifier
) {
    val rs = LocalAppStrings.current.reports
    val language = LocalAppLanguage.current

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("report_cash_vs_profit_card"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(TealContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = TealSecondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = rs.cashFlowTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            ReconciliationRow(
                label = rs.cashInflowLabel,
                value = CurrencyUtils.formatTaka(overview.cashInflowPaisa, language),
                valueColor = IncomeGreen
            )
            ReconciliationRow(
                label = rs.cashOutflowLabel,
                value = CurrencyUtils.formatTaka(overview.cashOutflowPaisa, language),
                valueColor = ExpenseRose
            )
            HorizontalDivider(
                modifier = Modifier.padding(vertical = 8.dp),
                color = MaterialTheme.colorScheme.outlineVariant
            )
            ReconciliationRow(
                label = rs.netCashFlowLabel,
                value = CurrencyUtils.formatTaka(overview.netCashFlowPaisa, language),
                valueColor = if (overview.netCashFlowPaisa < 0L) ExpenseRose else EmeraldPrimary,
                bold = true
            )
            ReconciliationRow(
                label = rs.accountingProfitLabel,
                value = CurrencyUtils.formatTaka(overview.netProfitLossPaisa, language),
                valueColor = if (overview.netProfitLossPaisa < 0L) ExpenseRose else EmeraldPrimary,
                bold = true
            )

            if (overview.syncedDueCollectionsPaisa > 0L || overview.syncedSupplierPaymentsPaisa > 0L) {
                Spacer(modifier = Modifier.height(6.dp))
                if (overview.syncedDueCollectionsPaisa > 0L) {
                    ReconciliationRow(
                        label = rs.dueCollectionsExcludedLabel,
                        value = CurrencyUtils.formatTaka(overview.syncedDueCollectionsPaisa, language),
                        valueColor = TealSecondary
                    )
                }
                if (overview.syncedSupplierPaymentsPaisa > 0L) {
                    ReconciliationRow(
                        label = rs.supplierPaymentsExcludedLabel,
                        value = CurrencyUtils.formatTaka(overview.syncedSupplierPaymentsPaisa, language),
                        valueColor = DuesAmber
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
            ) {
                Text(
                    text = rs.profitVsCashNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }
    }
}

@Composable
private fun ReconciliationRow(
    label: String,
    value: String,
    valueColor: Color,
    bold: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.bodySmall,
            fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal,
            color = if (bold) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = value,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.SemiBold,
            color = valueColor
        )
    }
}

@Composable
fun ReportTransactionRowCard(
    item: ReportTransactionItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val rs = LocalAppStrings.current.reports
    val language = LocalAppLanguage.current
    val record = item.record
    val isIncome = record.type == TransactionType.INCOME
    val accent = if (isIncome) IncomeGreen else ExpenseRose
    val bg = if (isIncome) IncomeContainer else ExpenseContainer
    val categoryLabel = BusinessCategories.labelFor(record.categoryKey, record.type, language)
    val methodLabel = paymentMethodLabel(record.paymentMethod, language)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(bg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isIncome) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
                    contentDescription = categoryLabel,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = record.description.ifBlank { categoryLabel },
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "$categoryLabel • $methodLabel • ${CurrencyUtils.formatShortDate(record.dateEpochMillis, language)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (item.isDebtSettlement) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = TealContainer
                    ) {
                        Text(
                            text = rs.settlementBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = TealSecondary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Text(
                text = "${if (isIncome) "+" else "−"} ${CurrencyUtils.formatTaka(record.amountPaisa, language)}",
                style = MaterialTheme.typography.titleSmall,
                color = accent,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun PartyDueReportCard(
    entry: PartyReportEntry,
    partyType: PartyType,
    onOpenLedger: () -> Unit,
    modifier: Modifier = Modifier
) {
    val rs = LocalAppStrings.current.reports
    val language = LocalAppLanguage.current
    var expanded by remember(entry.party.id) { mutableStateOf(false) }

    val accent = if (partyType == PartyType.CUSTOMER) IncomeGreen else DuesAmber
    val softContainer = if (partyType == PartyType.CUSTOMER) IncomeContainer else DuesContainer
    val isSettled = entry.outstandingPaisa <= 0L

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("report_party_card_${entry.party.id}"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { expanded = !expanded },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = entry.party.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = entry.party.phone,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = CurrencyUtils.formatTaka(entry.outstandingPaisa, language),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (isSettled) MaterialTheme.colorScheme.onSurfaceVariant else accent
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (isSettled) MaterialTheme.colorScheme.surfaceVariant else softContainer.copy(alpha = 0.7f)
                    ) {
                        Text(
                            text = if (isSettled) rs.settledStatusLabel else rs.outstandingLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isSettled) MaterialTheme.colorScheme.onSurfaceVariant else accent,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.width(6.dp))

                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = rs.paymentHistoryTitle,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MiniStat(rs.openingBalanceLabel, CurrencyUtils.formatTaka(entry.openingBalancePaisa, language))
                MiniStat(rs.creditAddedLabel, CurrencyUtils.formatTaka(entry.totalCreditAddedPaisa, language))
                MiniStat(rs.paidAllTimeLabel, CurrencyUtils.formatTaka(entry.totalPaidAllTimePaisa, language), accent)
            }

            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 10.dp)) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = rs.paymentHistoryTitle,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${rs.paidInPeriodLabel}: ${CurrencyUtils.formatTaka(entry.periodPaymentsPaisa, language)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    if (entry.paymentHistory.isEmpty()) {
                        Text(
                            text = rs.noPaymentsInPeriod,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 4.dp)
                        )
                    } else {
                        entry.paymentHistory.forEach { tx ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = tx.note.ifBlank { rs.paymentHistoryTitle },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = CurrencyUtils.formatDateLabel(tx.dateEpochMillis, language),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = CurrencyUtils.formatTaka(tx.amountPaisa, language),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = accent
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
                            .clickable(onClick = onOpenLedger)
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = rs.viewLedgerHint,
                            style = MaterialTheme.typography.labelMedium,
                            color = EmeraldPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = rs.viewLedgerHint,
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniStat(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = valueColor
        )
    }
}

@Composable
fun ReportEmptyStateCard(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.ReceiptLong,
                    contentDescription = null,
                    tint = EmeraldPrimary,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

internal fun localizedInt(value: Int, language: AppLanguage): String =
    if (language == AppLanguage.BN) CurrencyUtils.toBengaliDigits(value.toString()) else value.toString()
