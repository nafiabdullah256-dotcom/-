package com.example.ui.screens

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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TrendingDown
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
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
import com.example.data.SampleData
import com.example.domain.CurrencyUtils
import com.example.model.AppLanguage
import com.example.model.BusinessRecord
import com.example.model.FinancialSummary
import com.example.model.InventorySummary
import com.example.model.PartySummary
import com.example.model.PartyType
import com.example.model.UserProfile
import com.example.ui.components.BusinessRecordRowCard
import com.example.ui.components.ProfileAvatar
import com.example.ui.components.SampleDataPill
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.localization.ai
import com.example.ui.localization.inventory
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
import java.math.BigDecimal

@Composable
fun BusinessDashboardScreen(
    records: List<BusinessRecord>,
    summary: FinancialSummary,
    partySummary: PartySummary,
    onAddIncome: () -> Unit,
    onAddExpense: () -> Unit,
    onRecordClick: (BusinessRecord) -> Unit,
    onSeeAllTransactions: () -> Unit,
    onOpenParties: (PartyType) -> Unit,
    onSwitchToStudentMode: () -> Unit,
    onOpenDueManager: () -> Unit = {},
    overduePaisa: Long = 0L,
    onOpenReports: () -> Unit = {},
    netProfitLossPaisa: Long = summary.balancePaisa,
    onOpenInventory: () -> Unit = {},
    inventorySummary: InventorySummary = InventorySummary(),
    userProfile: UserProfile = UserProfile(),
    onOpenAiAssistant: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val headerTitle = userProfile.businessName
        .ifBlank { userProfile.personalName }
        .ifBlank { strings.businessModeTitle }
    val recentRecords = records.take(5)

    val balanceFormatted = CurrencyUtils.formatTaka(summary.balancePaisa, language)
    val incomeFormatted = CurrencyUtils.formatTaka(summary.totalIncomePaisa, language)
    val expenseFormatted = CurrencyUtils.formatTaka(summary.totalExpensePaisa, language)
    val receivablesFormatted = CurrencyUtils.formatTaka(partySummary.totalReceivablesPaisa, language)
    val payablesFormatted = CurrencyUtils.formatTaka(partySummary.totalPayablesPaisa, language)

    val formatCount: (Int, String) -> String = { count, suffix ->
        val num = if (language == AppLanguage.BN) {
            CurrencyUtils.toBengaliDigits(count.toString())
        } else {
            count.toString()
        }
        "$num$suffix"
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
                .testTag("business_dashboard_list"),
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
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        ProfileAvatar(
                            imagePath = userProfile.profileImagePath,
                            displayName = headerTitle,
                            defaultAvatar = userProfile.defaultAvatar,
                            size = 44.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.greetingMorning,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = headerTitle,
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.testTag("business_dashboard_title")
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("business_switch_mode_button")
                            .clip(RoundedCornerShape(50))
                            .clickable(onClick = onSwitchToStudentMode),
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
                                text = strings.navStudy,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // Live Cash Balance Hero Card (Total Income - Total Expenses)
            item {
                CashBalanceHeroCard(
                    balanceLabel = strings.cashBalanceLabel,
                    balanceValue = balanceFormatted,
                    formulaLabel = strings.formulaHintLabel,
                    liveBadgeLabel = strings.liveBalanceBadge,
                    isNegative = summary.balancePaisa < 0L
                )
            }

            // Quick Actions: Add Income / Add Expense
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    QuickActionButton(
                        label = strings.addIncomeAction,
                        icon = Icons.Rounded.Add,
                        accentColor = IncomeGreen,
                        containerColor = IncomeContainer,
                        testTag = "quick_add_income_button",
                        onClick = onAddIncome,
                        modifier = Modifier.weight(1f)
                    )
                    QuickActionButton(
                        label = strings.addExpenseAction,
                        icon = Icons.Rounded.Remove,
                        accentColor = ExpenseRose,
                        containerColor = ExpenseContainer,
                        testTag = "quick_add_expense_button",
                        onClick = onAddExpense,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Income & Expense Side-by-Side Live Metric Cards
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CompactMetricCard(
                        title = strings.totalIncomeLabel,
                        value = incomeFormatted,
                        badge = formatCount(summary.incomeCount, strings.incomeEntriesCountSuffix),
                        icon = Icons.Rounded.TrendingUp,
                        accentColor = IncomeGreen,
                        containerColor = IncomeContainer,
                        testTag = "metric_total_income",
                        modifier = Modifier.weight(1f)
                    )
                    CompactMetricCard(
                        title = strings.totalExpensesLabel,
                        value = expenseFormatted,
                        badge = formatCount(summary.expenseCount, strings.expenseEntriesCountSuffix),
                        icon = Icons.Rounded.TrendingDown,
                        accentColor = ExpenseRose,
                        containerColor = ExpenseContainer,
                        testTag = "metric_total_expenses",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Live Receivables (Customers) & Payables (Suppliers) Cards
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("metric_outstanding_dues"),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shadowElevation = 1.dp
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.managePartiesLink,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("dashboard_open_parties_button")
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onOpenParties(PartyType.CUSTOMER) }
                                    .padding(horizontal = 6.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = strings.seeAllLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = strings.managePartiesLink,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("dashboard_receivables_card")
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onOpenParties(PartyType.CUSTOMER) },
                                shape = RoundedCornerShape(14.dp),
                                color = IncomeContainer.copy(alpha = 0.5f),
                                border = BorderStroke(1.dp, IncomeGreen.copy(alpha = 0.2f))
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = strings.totalReceivablesLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = IncomeGreen
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = receivablesFormatted,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = IncomeGreen,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("dashboard_payables_card")
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { onOpenParties(PartyType.SUPPLIER) },
                                shape = RoundedCornerShape(14.dp),
                                color = DuesContainer.copy(alpha = 0.6f),
                                border = BorderStroke(1.dp, DuesAmber.copy(alpha = 0.25f))
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = strings.totalPayablesLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = DuesAmber
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = payablesFormatted,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = DuesAmber,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("dashboard_open_due_manager_button")
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(onClick = onOpenDueManager),
                            shape = RoundedCornerShape(12.dp),
                            color = if (overduePaisa > 0L) ExpenseContainer.copy(alpha = 0.7f) else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                            border = BorderStroke(
                                1.dp,
                                if (overduePaisa > 0L) ExpenseRose.copy(alpha = 0.3f) else EmeraldPrimary.copy(alpha = 0.22f)
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (overduePaisa > 0L) {
                                        "${strings.openDueManagerAction} • ${strings.totalOverdueLabel}: ${CurrencyUtils.formatTaka(overduePaisa, language)}"
                                    } else {
                                        strings.openDueManagerAction
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (overduePaisa > 0L) ExpenseRose else EmeraldPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = strings.openDueManagerAction,
                                    tint = if (overduePaisa > 0L) ExpenseRose else EmeraldPrimary,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Phase 05: Financial Reports Entry Card (Net Profit/Loss + Quick Navigation)
            item {
                val rs = strings.reports
                val isLoss = netProfitLossPaisa < 0L
                val profitAccent = if (isLoss) ExpenseRose else EmeraldPrimary
                val profitLabel = when {
                    isLoss -> rs.netLossLabel
                    netProfitLossPaisa == 0L -> rs.breakEvenLabel
                    else -> rs.netProfitLabel
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dashboard_open_reports_card")
                        .clip(RoundedCornerShape(20.dp))
                        .clickable(onClick = onOpenReports),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.25f)),
                    shadowElevation = 1.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Assessment,
                                contentDescription = rs.screenTitle,
                                tint = EmeraldPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = rs.screenTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "$profitLabel: ${CurrencyUtils.formatTaka(netProfitLossPaisa, language)} • ${rs.openReportsSubtitle}",
                                style = MaterialTheme.typography.labelSmall,
                                color = profitAccent,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = rs.openReportsAction,
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Phase 06: Inventory & Stock Management Entry Card
            item {
                val inv = strings.inventory
                val alertCount = inventorySummary.lowStockCount + inventorySummary.outOfStockCount
                val hasOutOfStock = inventorySummary.outOfStockCount > 0
                val alertAccent = if (hasOutOfStock) ExpenseRose else DuesAmber
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dashboard_open_inventory_card")
                        .clip(RoundedCornerShape(20.dp))
                        .clickable(onClick = onOpenInventory),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        if (alertCount > 0) alertAccent.copy(alpha = 0.35f) else EmeraldPrimary.copy(alpha = 0.25f)
                    ),
                    shadowElevation = 1.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Inventory2,
                                contentDescription = inv.screenTitle,
                                tint = EmeraldPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = inv.screenTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (alertCount > 0) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (hasOutOfStock) ExpenseContainer else DuesContainer
                                    ) {
                                        Text(
                                            text = formatCount(alertCount, inv.alertsBadgeSuffix),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = alertAccent,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = "${CurrencyUtils.formatTaka(inventorySummary.totalStockValuePaisa, language)} • ${formatCount(inventorySummary.productCount, inv.itemsSuffix)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = inv.screenTitle,
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Gemini AI Accounting Assistant Entry Card
            item {
                val aiStrings = strings.ai
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dashboard_open_ai_card")
                        .clip(RoundedCornerShape(20.dp))
                        .clickable(onClick = onOpenAiAssistant),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.35f)),
                    shadowElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        EmeraldPrimary.copy(alpha = 0.08f),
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
                                    Brush.linearGradient(listOf(EmeraldDeep, EmeraldPrimary))
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = aiStrings.businessCardTitle,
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
                                    text = aiStrings.businessCardTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = aiStrings.aiBadge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = EmeraldPrimary,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = aiStrings.businessCardSubtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = aiStrings.businessCardTitle,
                            tint = EmeraldPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Live Financial Distribution Bar
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.cashflowSnapshotTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            SampleDataPill(text = strings.currencyLabel)
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        val incomeBd = BigDecimal.valueOf(summary.totalIncomePaisa.coerceAtLeast(0L))
                        val expenseBd = BigDecimal.valueOf(summary.totalExpensePaisa.coerceAtLeast(0L))
                        val receivablesBd = BigDecimal.valueOf(partySummary.totalReceivablesPaisa.coerceAtLeast(0L))
                        val totalBd = incomeBd.add(expenseBd).add(receivablesBd)
                        val totalFloat = totalBd.toFloat()
                        val incomeRatio = if (totalFloat > 0f) (incomeBd.toFloat() / totalFloat).coerceIn(0f, 1f) else 0f
                        val expenseRatio = if (totalFloat > 0f) (expenseBd.toFloat() / totalFloat).coerceIn(0f, 1f) else 0f
                        val duesRatio = if (totalFloat > 0f) (receivablesBd.toFloat() / totalFloat).coerceIn(0f, 1f) else 0f
                        val hasAny = (incomeRatio + expenseRatio + duesRatio) > 0f

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(50))
                                .background(MaterialTheme.colorScheme.surfaceVariant),
                            horizontalArrangement = Arrangement.spacedBy(if (hasAny) 3.dp else 0.dp)
                        ) {
                            if (incomeRatio > 0f) {
                                Box(
                                    modifier = Modifier
                                        .weight(incomeRatio)
                                        .height(10.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(IncomeGreen)
                                )
                            }
                            if (expenseRatio > 0f) {
                                Box(
                                    modifier = Modifier
                                        .weight(expenseRatio)
                                        .height(10.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(ExpenseRose)
                                )
                            }
                            if (duesRatio > 0f) {
                                Box(
                                    modifier = Modifier
                                        .weight(duesRatio)
                                        .height(10.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(DuesAmber)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            LegendDotLabel(color = IncomeGreen, label = strings.typeIncomeBadge)
                            LegendDotLabel(color = ExpenseRose, label = strings.typeExpenseBadge)
                            LegendDotLabel(color = DuesAmber, label = strings.typeDueBadge)
                        }
                    }
                }
            }

            // Recent Transactions Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.recentTransactionsTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onBackground
                    )

                    Row(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("see_all_transactions_button")
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onSeeAllTransactions)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = strings.seeAllLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = strings.seeAllLabel,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            if (recentRecords.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ReceiptLong,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(32.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = strings.emptyTransactionsTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = strings.emptyBusinessDashboardHint,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(items = recentRecords, key = { it.id }) { record ->
                    BusinessRecordRowCard(
                        record = record,
                        onClick = { onRecordClick(record) }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(8.dp)) }
        }
    }
}

@Composable
private fun CashBalanceHeroCard(
    balanceLabel: String,
    balanceValue: String,
    formulaLabel: String,
    liveBadgeLabel: String,
    isNegative: Boolean
) {
    val gradientColors = if (isNegative) {
        listOf(Color(0xFF7F1D1D), ExpenseRose, Color(0xFF9F1239))
    } else {
        listOf(EmeraldDeep, EmeraldPrimary, Color(0xFF0A8F66))
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("metric_cash_balance")
            .clip(RoundedCornerShape(26.dp))
            .background(Brush.linearGradient(colors = gradientColors))
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                color = (if (isNegative) Color.White else EmeraldLight).copy(alpha = 0.16f),
                radius = size.minDimension * 0.68f,
                center = Offset(size.width * 0.92f, size.height * 0.12f)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.08f),
                radius = size.minDimension * 0.44f,
                center = Offset(size.width * 0.08f, size.height * 1.05f)
            )
        }

        Column(modifier = Modifier.padding(22.dp)) {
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
                            imageVector = Icons.Rounded.AccountBalanceWallet,
                            contentDescription = balanceLabel,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Text(
                        text = balanceLabel,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White.copy(alpha = 0.92f)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.18f)
                ) {
                    Text(
                        text = liveBadgeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = balanceValue,
                style = MaterialTheme.typography.displaySmall,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = formulaLabel,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.80f)
            )
        }
    }
}

@Composable
private fun QuickActionButton(
    label: String,
    icon: ImageVector,
    accentColor: Color,
    containerColor: Color,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(52.dp)
            .testTag(testTag)
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = containerColor.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.28f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(accentColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = accentColor,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CompactMetricCard(
    title: String,
    value: String,
    badge: String,
    icon: ImageVector,
    accentColor: Color,
    containerColor: Color,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.testTag(testTag),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(containerColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = title,
                        tint = accentColor,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = containerColor.copy(alpha = 0.75f)
                ) {
                    Text(
                        text = badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = accentColor,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = title,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(2.dp))

            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun LegendDotLabel(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
