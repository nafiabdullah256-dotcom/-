package com.example.ui.components

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.CurrencyUtils
import com.example.domain.DueManagementCalculator
import com.example.model.AppLanguage
import com.example.model.DateDueSummaryRow
import com.example.model.DueItem
import com.example.model.DueStatus
import com.example.model.PartyOutstandingReportRow
import com.example.model.PartyType
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.DuesAmber
import com.example.ui.theme.DuesContainer
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ExpenseContainer
import com.example.ui.theme.ExpenseRose
import com.example.ui.theme.IncomeContainer
import com.example.ui.theme.IncomeGreen

@Composable
fun DueStatusPill(
    status: DueStatus,
    isOverdue: Boolean,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val (label, textColor, bgColor) = when {
        isOverdue -> Triple(strings.overdueBadge, ExpenseRose, ExpenseContainer)
        status == DueStatus.PAID -> Triple(strings.statusPaid, IncomeGreen, IncomeContainer)
        status == DueStatus.PARTIAL -> Triple(strings.statusPartial, DuesAmber, DuesContainer)
        else -> Triple(strings.statusUnpaid, MaterialTheme.colorScheme.onSurfaceVariant, MaterialTheme.colorScheme.surfaceVariant)
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = bgColor
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = textColor,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun DueTrackerItemCard(
    item: DueItem,
    onOpenParty: () -> Unit,
    onRecordPayment: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val isCustomer = item.partyType == PartyType.CUSTOMER
    val borderColor = if (item.isOverdue) {
        ExpenseRose.copy(alpha = 0.55f)
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }
    val progress = if (item.originalAmountPaisa > 0L) {
        (item.paidAmountPaisa.toFloat() / item.originalAmountPaisa.toFloat()).coerceIn(0f, 1f)
    } else {
        1f
    }
    val progressColor = when {
        item.status == DueStatus.PAID -> IncomeGreen
        item.isOverdue -> ExpenseRose
        isCustomer -> EmeraldPrimary
        else -> DuesAmber
    }

    val localizedNumber: (Int) -> String = { n ->
        if (language == AppLanguage.BN) CurrencyUtils.toBengaliDigits(n.toString()) else n.toString()
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("due_item_card_${item.entryId}")
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onOpenParty),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(if (item.isOverdue) 1.5.dp else 1.dp, borderColor),
        shadowElevation = 0.5.dp
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isCustomer) EmeraldContainer else DuesContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (isCustomer) Icons.Rounded.Person else Icons.Rounded.LocalShipping,
                        contentDescription = if (isCustomer) strings.customerBadge else strings.supplierBadge,
                        tint = if (isCustomer) EmeraldPrimary else DuesAmber,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.partyName,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (item.note.isNotBlank()) item.note else if (isCustomer) strings.customerBadge else strings.supplierBadge,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))
                DueStatusPill(status = item.status, isOverdue = item.isOverdue)
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Progress bar showing paid vs original amount
            LinearProgressIndicator(
                progress = { progress },
                color = progressColor,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = strings.remainingLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = CurrencyUtils.formatTaka(item.remainingPaisa, language),
                        style = MaterialTheme.typography.titleMedium,
                        color = if (item.isOverdue) ExpenseRose else if (item.status == DueStatus.PAID) IncomeGreen else MaterialTheme.colorScheme.onSurface,
                        fontWeight = FontWeight.Bold
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = strings.paidOfTotalLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${CurrencyUtils.formatTaka(item.paidAmountPaisa, language)} / ${CurrencyUtils.formatTaka(item.originalAmountPaisa, language)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (item.isOverdue) Icons.Rounded.WarningAmber else Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        tint = if (item.isOverdue) ExpenseRose else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    val dueText = when {
                        item.dueDateEpochMillis == null -> strings.dueDateNotSet
                        item.isOverdue -> "${CurrencyUtils.formatShortDate(item.dueDateEpochMillis, language)} (${localizedNumber(item.daysOverdue)}${strings.daysOverdueSuffix})"
                        DueManagementCalculator.startOfDayMillis(item.dueDateEpochMillis) ==
                            DueManagementCalculator.startOfDayMillis(System.currentTimeMillis()) -> strings.dueTodayLabel
                        else -> CurrencyUtils.formatShortDate(item.dueDateEpochMillis, language)
                    }
                    Text(
                        text = dueText,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (item.isOverdue) ExpenseRose else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (item.isOverdue) FontWeight.SemiBold else FontWeight.Normal,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (item.remainingPaisa > 0L) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = onRecordPayment,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isCustomer) IncomeGreen else ExpenseRose,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("due_item_pay_button_${item.entryId}")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Payments,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (isCustomer) strings.receivePaymentAction else strings.paySupplierAction,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PartyOutstandingReportCard(
    row: PartyOutstandingReportRow,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val isCustomer = row.partyType == PartyType.CUSTOMER
    val hasOverdue = row.overduePaisa > 0L
    val progress = if (row.totalBilledPaisa > 0L) {
        (row.totalPaidPaisa.toFloat() / row.totalBilledPaisa.toFloat()).coerceIn(0f, 1f)
    } else {
        1f
    }

    val localizedNumber: (Int) -> String = { n ->
        if (language == AppLanguage.BN) CurrencyUtils.toBengaliDigits(n.toString()) else n.toString()
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("report_party_card_${row.partyId}")
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            if (hasOverdue) 1.5.dp else 1.dp,
            if (hasOverdue) ExpenseRose.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = row.partyName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (row.openItemCount > 0) {
                            "${localizedNumber(row.openItemCount)}${strings.openItemsSuffix}"
                        } else {
                            strings.clearAllSettledHint
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                DueStatusPill(status = row.status, isOverdue = hasOverdue)
            }

            Spacer(modifier = Modifier.height(10.dp))

            LinearProgressIndicator(
                progress = { progress },
                color = when {
                    row.status == DueStatus.PAID -> IncomeGreen
                    hasOverdue -> ExpenseRose
                    isCustomer -> EmeraldPrimary
                    else -> DuesAmber
                },
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MiniReportMetric(strings.totalBilledLabel, CurrencyUtils.formatTaka(row.totalBilledPaisa, language), MaterialTheme.colorScheme.onSurface)
                MiniReportMetric(strings.totalPaidLabel, CurrencyUtils.formatTaka(row.totalPaidPaisa, language), IncomeGreen)
                MiniReportMetric(
                    strings.remainingLabel,
                    CurrencyUtils.formatTaka(row.outstandingPaisa, language),
                    if (hasOverdue) ExpenseRose else if (isCustomer) EmeraldPrimary else DuesAmber
                )
            }

            if (hasOverdue) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ExpenseContainer.copy(alpha = 0.7f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.totalOverdueLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = ExpenseRose,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = CurrencyUtils.formatTaka(row.overduePaisa, language),
                            style = MaterialTheme.typography.labelMedium,
                            color = ExpenseRose,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DateDueSummaryCard(
    row: DateDueSummaryRow,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val localizedNumber: (Int) -> String = { n ->
        if (language == AppLanguage.BN) CurrencyUtils.toBengaliDigits(n.toString()) else n.toString()
    }
    val dateTitle = row.dateEpochMillis?.let {
        CurrencyUtils.formatDateLabel(it, language)
    } ?: strings.undatedBucketLabel

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("date_summary_card_${row.dateKey}"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            if (row.isOverdue) 1.5.dp else 1.dp,
            if (row.isOverdue) ExpenseRose.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (row.isOverdue) Icons.Rounded.WarningAmber else Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        tint = if (row.isOverdue) ExpenseRose else EmeraldPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Column {
                        Text(
                            text = dateTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${localizedNumber(row.itemCount)}${strings.filteredCountLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (row.isOverdue) {
                    DueStatusPill(status = DueStatus.UNPAID, isOverdue = true)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MiniReportMetric(strings.totalReceivablesLabel, CurrencyUtils.formatTaka(row.receivableRemainingPaisa, language), IncomeGreen)
                MiniReportMetric(strings.totalPayablesLabel, CurrencyUtils.formatTaka(row.payableRemainingPaisa, language), DuesAmber)
                MiniReportMetric(
                    strings.remainingLabel,
                    CurrencyUtils.formatTaka(row.totalRemainingPaisa, language),
                    if (row.isOverdue) ExpenseRose else MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun MiniReportMetric(
    label: String,
    value: String,
    valueColor: Color
) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = valueColor,
            fontWeight = FontWeight.Bold
        )
    }
}
