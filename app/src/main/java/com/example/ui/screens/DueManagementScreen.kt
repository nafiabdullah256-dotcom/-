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
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.CurrencyUtils
import com.example.domain.DueManagementCalculator
import com.example.model.AppLanguage
import com.example.model.DueDateFilter
import com.example.model.DueFilterState
import com.example.model.DueItem
import com.example.model.DueManagementTab
import com.example.model.DueOverview
import com.example.model.DuePartyScope
import com.example.model.DueStatusFilter
import com.example.ui.components.DateDueSummaryCard
import com.example.ui.components.DueTrackerItemCard
import com.example.ui.components.PartyOutstandingReportCard
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.DuesAmber
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ExpenseContainer
import com.example.ui.theme.ExpenseRose
import com.example.ui.theme.IncomeContainer
import com.example.ui.theme.IncomeGreen

@Composable
fun DueManagementScreen(
    overview: DueOverview,
    activeTab: DueManagementTab,
    filterState: DueFilterState,
    onBack: () -> Unit,
    onTabSelected: (DueManagementTab) -> Unit,
    onPartyScopeChange: (DuePartyScope) -> Unit,
    onStatusFilterChange: (DueStatusFilter) -> Unit,
    onDateFilterChange: (DueDateFilter) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onResetFilters: () -> Unit,
    onOpenParty: (Long) -> Unit,
    onRecordPaymentForItem: (DueItem) -> Unit,
    snackbarHostState: SnackbarHostState? = null,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val summary = overview.summary

    val filteredItems = remember(overview.items, filterState) {
        DueManagementCalculator.filterItems(overview.items, filterState)
    }

    val localizedNumber: (Int) -> String = { n ->
        if (language == AppLanguage.BN) CurrencyUtils.toBengaliDigits(n.toString()) else n.toString()
    }

    val tabItems = listOf(
        DueManagementTab.TRACKER to strings.dueTabTracker,
        DueManagementTab.CUSTOMERS to strings.dueTabCustomers,
        DueManagementTab.SUPPLIERS to strings.dueTabSuppliers,
        DueManagementTab.BY_DATE to strings.dueTabByDate
    )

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
            // Top App Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("due_management_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = stringResource(id = R.string.cd_back)
                    )
                }
                Text(
                    text = strings.dueManagementTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.weight(1f)
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .testTag("due_management_list"),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. Due Dashboard Hero & Summary Cards
                item {
                    DueDashboardHeroCard(
                        totalReceivables = CurrencyUtils.formatTaka(summary.totalCustomerReceivablesPaisa, language),
                        totalPayables = CurrencyUtils.formatTaka(summary.totalSupplierPayablesPaisa, language),
                        totalOverdue = CurrencyUtils.formatTaka(summary.totalOverduePaisa, language),
                        overdueCountText = localizedNumber(summary.overdueCount),
                        hasOverdue = summary.totalOverduePaisa > 0L
                    )
                }

                // 2. Status Quick Stats Row (Unpaid / Partial / Paid)
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatusMiniCard(
                            label = strings.statusUnpaid,
                            count = localizedNumber(summary.unpaidCount),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            bg = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            onClick = {
                                onTabSelected(DueManagementTab.TRACKER)
                                onStatusFilterChange(DueStatusFilter.UNPAID)
                            },
                            modifier = Modifier.weight(1f)
                        )
                        StatusMiniCard(
                            label = strings.statusPartial,
                            count = localizedNumber(summary.partialCount),
                            color = DuesAmber,
                            bg = Color(0xFFFEF3C7),
                            onClick = {
                                onTabSelected(DueManagementTab.TRACKER)
                                onStatusFilterChange(DueStatusFilter.PARTIAL)
                            },
                            modifier = Modifier.weight(1f)
                        )
                        StatusMiniCard(
                            label = strings.statusPaid,
                            count = localizedNumber(summary.paidCount),
                            color = IncomeGreen,
                            bg = IncomeContainer,
                            onClick = {
                                onTabSelected(DueManagementTab.TRACKER)
                                onStatusFilterChange(DueStatusFilter.PAID)
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // 3. Tab Bar (Tracker / Customers / Suppliers / By Date)
                item {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(tabItems) { (tab, label) ->
                            val selected = tab == activeTab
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
                                    selectedLabelColor = Color.White,
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                shape = RoundedCornerShape(50),
                                modifier = Modifier.testTag("due_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }

                when (activeTab) {
                    DueManagementTab.TRACKER -> {
                        // Search & Filters
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = filterState.searchQuery,
                                    onValueChange = onSearchQueryChange,
                                    placeholder = { Text(strings.searchDuePlaceholder, style = MaterialTheme.typography.bodyMedium) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Search,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    trailingIcon = if (filterState.searchQuery.isNotEmpty()) {
                                        {
                                            IconButton(onClick = { onSearchQueryChange("") }) {
                                                Icon(Icons.Rounded.Close, contentDescription = stringResource(id = R.string.cd_close), modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    } else null,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Text,
                                        imeAction = ImeAction.Search
                                    ),
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("due_search_input")
                                )

                                // Customer / Supplier scope chips
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    val scopes = listOf(
                                        DuePartyScope.ALL to strings.filterAll,
                                        DuePartyScope.CUSTOMER to strings.customersTabLabel,
                                        DuePartyScope.SUPPLIER to strings.suppliersTabLabel
                                    )
                                    items(scopes) { (scope, label) ->
                                        FilterChip(
                                            selected = filterState.partyScope == scope,
                                            onClick = { onPartyScopeChange(scope) },
                                            label = { Text(label) },
                                            shape = RoundedCornerShape(50),
                                            modifier = Modifier.testTag("due_scope_${scope.name.lowercase()}")
                                        )
                                    }
                                }

                                // Status filter chips
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    val statuses = listOf(
                                        DueStatusFilter.ALL to strings.filterAll,
                                        DueStatusFilter.OVERDUE to strings.overdueBadge,
                                        DueStatusFilter.UNPAID to strings.statusUnpaid,
                                        DueStatusFilter.PARTIAL to strings.statusPartial,
                                        DueStatusFilter.PAID to strings.statusPaid
                                    )
                                    items(statuses) { (status, label) ->
                                        FilterChip(
                                            selected = filterState.statusFilter == status,
                                            onClick = { onStatusFilterChange(status) },
                                            label = { Text(label) },
                                            colors = if (status == DueStatusFilter.OVERDUE) {
                                                FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = ExpenseContainer,
                                                    selectedLabelColor = ExpenseRose
                                                )
                                            } else {
                                                FilterChipDefaults.filterChipColors()
                                            },
                                            shape = RoundedCornerShape(50),
                                            modifier = Modifier.testTag("due_status_${status.name.lowercase()}")
                                        )
                                    }
                                }

                                // Date filter chips
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    val dates = listOf(
                                        DueDateFilter.ALL to strings.filterDateAll,
                                        DueDateFilter.OVERDUE to strings.filterDateOverdue,
                                        DueDateFilter.TODAY to strings.filterDateToday,
                                        DueDateFilter.NEXT_7_DAYS to strings.filterDateNext7Days,
                                        DueDateFilter.THIS_MONTH to strings.filterDateThisMonth
                                    )
                                    items(dates) { (dateFilter, label) ->
                                        FilterChip(
                                            selected = filterState.dateFilter == dateFilter,
                                            onClick = { onDateFilterChange(dateFilter) },
                                            label = { Text(label) },
                                            shape = RoundedCornerShape(50),
                                            modifier = Modifier.testTag("due_date_${dateFilter.name.lowercase()}")
                                        )
                                    }
                                }
                            }
                        }

                        if (filteredItems.isEmpty()) {
                            item {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Text(
                                            text = strings.noDueItemsTitle,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = strings.noDueItemsSubtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        TextButton(onClick = onResetFilters) {
                                            Text(strings.resetFiltersAction)
                                        }
                                    }
                                }
                            }
                        } else {
                            items(items = filteredItems, key = { it.entryId }) { item ->
                                DueTrackerItemCard(
                                    item = item,
                                    onOpenParty = { onOpenParty(item.partyId) },
                                    onRecordPayment = { onRecordPaymentForItem(item) }
                                )
                            }
                        }
                    }

                    DueManagementTab.CUSTOMERS -> {
                        item {
                            Text(
                                text = strings.customerReportTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        if (overview.customerReport.isEmpty()) {
                            item { EmptyReportPlaceholder(strings.emptyCustomersTitle, strings.emptyCustomersSubtitle) }
                        } else {
                            items(items = overview.customerReport, key = { it.partyId }) { row ->
                                PartyOutstandingReportCard(
                                    row = row,
                                    onClick = { onOpenParty(row.partyId) }
                                )
                            }
                        }
                    }

                    DueManagementTab.SUPPLIERS -> {
                        item {
                            Text(
                                text = strings.supplierReportTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        if (overview.supplierReport.isEmpty()) {
                            item { EmptyReportPlaceholder(strings.emptySuppliersTitle, strings.emptySuppliersSubtitle) }
                        } else {
                            items(items = overview.supplierReport, key = { it.partyId }) { row ->
                                PartyOutstandingReportCard(
                                    row = row,
                                    onClick = { onOpenParty(row.partyId) }
                                )
                            }
                        }
                    }

                    DueManagementTab.BY_DATE -> {
                        item {
                            Text(
                                text = strings.dateReportTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                        }
                        if (overview.dateSummary.isEmpty()) {
                            item { EmptyReportPlaceholder(strings.noDueItemsTitle, strings.noDueItemsSubtitle) }
                        } else {
                            items(items = overview.dateSummary, key = { it.dateKey }) { row ->
                                DateDueSummaryCard(row = row)
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }

        if (snackbarHostState != null) {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp)
            )
        }
    }
}

@Composable
private fun DueDashboardHeroCard(
    totalReceivables: String,
    totalPayables: String,
    totalOverdue: String,
    overdueCountText: String,
    hasOverdue: Boolean
) {
    val strings = LocalAppStrings.current

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .testTag("due_summary_receivables"),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, IncomeGreen.copy(alpha = 0.25f))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Icon(Icons.Rounded.ArrowDownward, contentDescription = null, tint = IncomeGreen, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = strings.totalReceivablesLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = totalReceivables,
                        style = MaterialTheme.typography.titleLarge,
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
                    .testTag("due_summary_payables"),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, DuesAmber.copy(alpha = 0.3f))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Icon(Icons.Rounded.ArrowUpward, contentDescription = null, tint = DuesAmber, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = strings.totalPayablesLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = totalPayables,
                        style = MaterialTheme.typography.titleLarge,
                        color = DuesAmber,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Overdue Highlight Banner Card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("due_summary_overdue")
                .clip(RoundedCornerShape(18.dp))
                .background(
                    Brush.linearGradient(
                        if (hasOverdue) listOf(Color(0xFF881337), ExpenseRose)
                        else listOf(EmeraldDeep, EmeraldPrimary)
                    )
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (hasOverdue) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = strings.overdueBadge,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = strings.totalOverdueLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = totalOverdue,
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.2f)
                ) {
                    Text(
                        text = "$overdueCountText ${strings.overdueBadge}",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun StatusMiniCard(
    label: String,
    count: String,
    color: Color,
    bg: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = bg
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = count,
                style = MaterialTheme.typography.titleMedium,
                color = color,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun EmptyReportPlaceholder(title: String, subtitle: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(4.dp))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
