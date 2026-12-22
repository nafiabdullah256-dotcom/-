package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.model.AppLanguage
import com.example.model.PartyRecord
import com.example.model.PartySummary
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
fun PartiesScreen(
    parties: List<PartyRecord>,
    summary: PartySummary,
    activeTab: PartyType,
    searchQuery: String,
    onTabSelected: (PartyType) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onAddParty: (PartyType) -> Unit,
    onPartyClick: (PartyRecord) -> Unit,
    onOpenDueManager: () -> Unit = {},
    overduePaisa: Long = 0L,
    overdueCount: Int = 0,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current

    val displayedParties = remember(parties, activeTab, searchQuery) {
        val normalizedQuery = CurrencyUtils.normalizeForSearch(searchQuery)
        parties.filter { party ->
            party.type == activeTab && (
                normalizedQuery.isEmpty() ||
                    CurrencyUtils.normalizeForSearch(party.name).contains(normalizedQuery) ||
                    CurrencyUtils.normalizeDigits(party.phone).contains(normalizedQuery)
                )
        }
    }

    val localizedCount: (Int) -> String = { count ->
        if (language == AppLanguage.BN) CurrencyUtils.toBengaliDigits(count.toString()) else count.toString()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp)
            ) {
                Text(
                    text = strings.partiesScreenTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Total Receivables & Total Payables Summary Cards
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    PartySummaryCard(
                        label = strings.totalReceivablesLabel,
                        amount = CurrencyUtils.formatTaka(summary.totalReceivablesPaisa, language),
                        icon = Icons.Rounded.ArrowDownward,
                        accentColor = IncomeGreen,
                        containerColor = IncomeContainer,
                        selected = activeTab == PartyType.CUSTOMER,
                        onClick = { onTabSelected(PartyType.CUSTOMER) },
                        testTag = "summary_total_receivables",
                        modifier = Modifier.weight(1f)
                    )
                    PartySummaryCard(
                        label = strings.totalPayablesLabel,
                        amount = CurrencyUtils.formatTaka(summary.totalPayablesPaisa, language),
                        icon = Icons.Rounded.ArrowUpward,
                        accentColor = ExpenseRose,
                        containerColor = ExpenseContainer,
                        selected = activeTab == PartyType.SUPPLIER,
                        onClick = { onTabSelected(PartyType.SUPPLIER) },
                        testTag = "summary_total_payables",
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Quick link into Phase 04 Due Management Dashboard & Reports
                val hasOverdue = overduePaisa > 0L
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("parties_open_due_manager_button")
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onOpenDueManager),
                    shape = RoundedCornerShape(14.dp),
                    color = if (hasOverdue) ExpenseContainer.copy(alpha = 0.75f) else EmeraldContainer.copy(alpha = 0.75f),
                    border = BorderStroke(
                        1.dp,
                        if (hasOverdue) ExpenseRose.copy(alpha = 0.35f) else EmeraldPrimary.copy(alpha = 0.25f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = if (hasOverdue) Icons.Rounded.WarningAmber else Icons.Rounded.CalendarMonth,
                                contentDescription = strings.openDueManagerAction,
                                tint = if (hasOverdue) ExpenseRose else EmeraldPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Column {
                                Text(
                                    text = strings.dueManagementTitle,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (hasOverdue) ExpenseRose else EmeraldPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                if (hasOverdue) {
                                    Text(
                                        text = "${strings.totalOverdueLabel}: ${CurrencyUtils.formatTaka(overduePaisa, language)} (${localizedCount(overdueCount)})",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ExpenseRose
                                    )
                                }
                            }
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = strings.openDueManagerAction,
                            tint = if (hasOverdue) ExpenseRose else EmeraldPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Segmented Tabs: Customers vs Suppliers
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    SegmentedPartyTab(
                        label = "${strings.customersTabLabel} (${localizedCount(summary.customerCount)})",
                        selected = activeTab == PartyType.CUSTOMER,
                        onClick = { onTabSelected(PartyType.CUSTOMER) },
                        testTag = "tab_customers",
                        modifier = Modifier.weight(1f)
                    )
                    SegmentedPartyTab(
                        label = "${strings.suppliersTabLabel} (${localizedCount(summary.supplierCount)})",
                        selected = activeTab == PartyType.SUPPLIER,
                        onClick = { onTabSelected(PartyType.SUPPLIER) },
                        testTag = "tab_suppliers",
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Search input
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = {
                        Text(
                            text = strings.searchPartyPlaceholder,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    trailingIcon = if (searchQuery.isNotEmpty()) {
                        {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(id = R.string.cd_close),
                                    modifier = Modifier.size(18.dp)
                                )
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
                        .testTag("party_search_input")
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Contextual Add Customer / Add Supplier button
                val isCustomerTab = activeTab == PartyType.CUSTOMER
                Button(
                    onClick = { onAddParty(activeTab) },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isCustomerTab) EmeraldPrimary else DuesAmber,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag(if (isCustomerTab) "add_customer_button" else "add_supplier_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isCustomerTab) strings.addCustomerAction else strings.addSupplierAction,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (displayedParties.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (activeTab == PartyType.CUSTOMER) EmeraldContainer else DuesContainer
                        ) {
                            Icon(
                                imageVector = if (activeTab == PartyType.CUSTOMER) Icons.Rounded.Person else Icons.Rounded.LocalShipping,
                                contentDescription = null,
                                tint = if (activeTab == PartyType.CUSTOMER) EmeraldPrimary else DuesAmber,
                                modifier = Modifier
                                    .padding(16.dp)
                                    .size(32.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = if (activeTab == PartyType.CUSTOMER) strings.emptyCustomersTitle else strings.emptySuppliersTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (activeTab == PartyType.CUSTOMER) strings.emptyCustomersSubtitle else strings.emptySuppliersSubtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("parties_list"),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(items = displayedParties, key = { it.id }) { party ->
                        PartyListRowCard(
                            party = party,
                            onClick = { onPartyClick(party) }
                        )
                    }
                    item { Spacer(modifier = Modifier.height(14.dp)) }
                }
            }
        }
    }
}

@Composable
private fun PartySummaryCard(
    label: String,
    amount: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accentColor: Color,
    containerColor: Color,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .testTag(testTag)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) accentColor else MaterialTheme.colorScheme.outlineVariant
        ),
        shadowElevation = 1.dp
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(containerColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = amount,
                style = MaterialTheme.typography.titleLarge,
                color = accentColor,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SegmentedPartyTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(48.dp)
            .testTag(testTag)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
        shadowElevation = if (selected) 1.dp else 0.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun PartyListRowCard(
    party: PartyRecord,
    onClick: () -> Unit
) {
    val strings = LocalAppStrings.current
    val language = LocalAppLanguage.current
    val isCustomer = party.type == PartyType.CUSTOMER
    val isSettled = party.outstandingBalancePaisa == 0L

    val accentColor = when {
        isSettled -> IncomeGreen
        isCustomer -> DuesAmber
        else -> ExpenseRose
    }
    val iconBg = if (isCustomer) EmeraldContainer else DuesContainer
    val iconTint = if (isCustomer) EmeraldPrimary else DuesAmber

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("party_card_${party.id}")
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 0.5.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isCustomer) Icons.Rounded.Person else Icons.Rounded.LocalShipping,
                    contentDescription = if (isCustomer) strings.customerBadge else strings.supplierBadge,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = party.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Phone,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = if (language == AppLanguage.BN) {
                            CurrencyUtils.toBengaliDigits(party.phone)
                        } else {
                            party.phone
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(horizontalAlignment = Alignment.End) {
                if (isSettled) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = IncomeContainer
                    ) {
                        Text(
                            text = strings.settledBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = IncomeGreen,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                } else {
                    Text(
                        text = CurrencyUtils.formatTaka(party.outstandingBalancePaisa, language),
                        style = MaterialTheme.typography.titleMedium,
                        color = accentColor,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isCustomer) strings.totalReceivablesLabel else strings.totalPayablesLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
