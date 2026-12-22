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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.CurrencyUtils
import com.example.domain.InventoryCalculator
import com.example.model.AppLanguage
import com.example.model.InventoryProductFilter
import com.example.model.InventoryPurchaseRecord
import com.example.model.InventorySaleRecord
import com.example.model.InventorySummary
import com.example.model.InventoryTab
import com.example.model.ProductRecord
import com.example.model.StockStatus
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.localization.inventory
import com.example.ui.localization.lowStock
import com.example.ui.localization.paymentMethodLabel
import com.example.ui.localization.productUnitLabel
import com.example.ui.theme.DuesAmber
import com.example.ui.theme.DuesContainer
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ExpenseContainer
import com.example.ui.theme.ExpenseRose
import com.example.ui.theme.IncomeContainer
import com.example.ui.theme.IncomeGreen
import java.text.Normalizer

@Composable
fun InventoryScreen(
    products: List<ProductRecord>,
    purchases: List<InventoryPurchaseRecord>,
    sales: List<InventorySaleRecord>,
    summary: InventorySummary,
    activeTab: InventoryTab,
    productFilter: InventoryProductFilter,
    searchQuery: String,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onTabSelected: (InventoryTab) -> Unit,
    onFilterSelected: (InventoryProductFilter) -> Unit,
    onSearchChange: (String) -> Unit,
    onAddProduct: () -> Unit,
    onOpenProduct: (ProductRecord) -> Unit,
    onQuickPurchase: (ProductRecord?) -> Unit,
    onQuickSale: (ProductRecord?) -> Unit,
    modifier: Modifier = Modifier
) {
    val inv = LocalAppStrings.current.inventory
    val language = LocalAppLanguage.current

    val filteredProducts = remember(products, productFilter, searchQuery) {
        val normQuery = Normalizer.normalize(searchQuery.trim().lowercase(), Normalizer.Form.NFC)
        products.filter { p ->
            val matchesFilter = when (productFilter) {
                InventoryProductFilter.ALL -> true
                InventoryProductFilter.LOW_STOCK -> p.stockStatus == StockStatus.LOW_STOCK
                InventoryProductFilter.OUT_OF_STOCK -> p.stockStatus == StockStatus.OUT_OF_STOCK
            }
            val matchesSearch = normQuery.isEmpty() ||
                Normalizer.normalize(p.name.lowercase(), Normalizer.Form.NFC).contains(normQuery) ||
                Normalizer.normalize(p.sku.lowercase(), Normalizer.Form.NFC).contains(normQuery) ||
                Normalizer.normalize(p.category.lowercase(), Normalizer.Form.NFC).contains(normQuery)
            matchesFilter && matchesSearch
        }
    }

    val localizedInt: (Int) -> String = { count ->
        if (language == AppLanguage.BN) CurrencyUtils.toBengaliDigits(count.toString()) else count.toString()
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            if (activeTab == InventoryTab.PRODUCTS) {
                FloatingActionButton(
                    onClick = onAddProduct,
                    containerColor = EmeraldPrimary,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("inventory_add_product_fab")
                ) {
                    Icon(imageVector = Icons.Rounded.Add, contentDescription = inv.addProductAction)
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp)
            ) {
                // Top Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("inventory_back_button")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(id = R.string.cd_back)
                        )
                    }
                    Text(
                        text = inv.screenTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = onAddProduct,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = Color.White),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.padding(end = 8.dp).height(48.dp).testTag("inventory_add_product_button")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(inv.addProductAction, style = MaterialTheme.typography.labelLarge)
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize().testTag("inventory_list"),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Emerald Valuation Hero Card
                    item {
                        InventorySummaryHeroCard(
                            summary = summary,
                            language = language,
                            localizedInt = localizedInt
                        )
                    }

                    // Quick Purchase / Sale Action Row
                    if (products.isNotEmpty()) {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = { onQuickPurchase(products.firstOrNull()) },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = EmeraldContainer,
                                        contentColor = EmeraldDeep
                                    ),
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("inventory_quick_purchase_button")
                                ) {
                                    Icon(Icons.Rounded.AddShoppingCart, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(inv.recordPurchaseAction, fontWeight = FontWeight.Bold)
                                }
                                Button(
                                    onClick = { onQuickSale(products.firstOrNull()) },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = IncomeContainer,
                                        contentColor = IncomeGreen
                                    ),
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("inventory_quick_sale_button")
                                ) {
                                    Icon(Icons.Rounded.PointOfSale, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(inv.recordSaleAction, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    // Tabs: Products / Purchases / Sales
                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                InventoryTab.PRODUCTS to inv.tabProducts,
                                InventoryTab.PURCHASES to inv.tabPurchases,
                                InventoryTab.SALES to inv.tabSales
                            ).forEach { (tab, label) ->
                                val selected = activeTab == tab
                                FilterChip(
                                    selected = selected,
                                    onClick = { onTabSelected(tab) },
                                    label = { Text(label, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = EmeraldPrimary,
                                        selectedLabelColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier.testTag("inventory_tab_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }

                    when (activeTab) {
                        InventoryTab.PRODUCTS -> {
                            item {
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = onSearchChange,
                                    placeholder = { Text(inv.searchPlaceholder) },
                                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                                    trailingIcon = if (searchQuery.isNotEmpty()) {
                                        {
                                            IconButton(onClick = { onSearchChange("") }) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Close,
                                                    contentDescription = stringResource(id = R.string.cd_close)
                                                )
                                            }
                                        }
                                    } else null,
                                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                        keyboardType = androidx.compose.ui.text.input.KeyboardType.Text,
                                        imeAction = androidx.compose.ui.text.input.ImeAction.Search
                                    ),
                                    singleLine = true,
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier.fillMaxWidth().testTag("inventory_search_input")
                                )
                            }
                            item {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    item {
                                        FilterChip(
                                            selected = productFilter == InventoryProductFilter.ALL,
                                            onClick = { onFilterSelected(InventoryProductFilter.ALL) },
                                            label = { Text("${inv.filterAll} (${localizedInt(products.size)})") },
                                            modifier = Modifier.testTag("inventory_filter_all")
                                        )
                                    }
                                    item {
                                        FilterChip(
                                            selected = productFilter == InventoryProductFilter.LOW_STOCK,
                                            onClick = { onFilterSelected(InventoryProductFilter.LOW_STOCK) },
                                            label = { Text("${inv.filterLowStock} (${localizedInt(summary.lowStockCount)})") },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = DuesContainer,
                                                selectedLabelColor = DuesAmber
                                            ),
                                            modifier = Modifier.testTag("inventory_filter_low")
                                        )
                                    }
                                    item {
                                        FilterChip(
                                            selected = productFilter == InventoryProductFilter.OUT_OF_STOCK,
                                            onClick = { onFilterSelected(InventoryProductFilter.OUT_OF_STOCK) },
                                            label = { Text("${inv.filterOutOfStock} (${localizedInt(summary.outOfStockCount)})") },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = ExpenseContainer,
                                                selectedLabelColor = ExpenseRose
                                            ),
                                            modifier = Modifier.testTag("inventory_filter_out")
                                        )
                                    }
                                }
                            }

                            if (filteredProducts.isEmpty()) {
                                item {
                                    EmptyInventoryCard(inv.emptyProductsTitle, inv.emptyProductsSubtitle)
                                }
                            } else {
                                items(filteredProducts, key = { it.id }) { product ->
                                    ProductListItemCard(
                                        product = product,
                                        language = language,
                                        onClick = { onOpenProduct(product) },
                                        onPurchase = { onQuickPurchase(product) },
                                        onSale = { onQuickSale(product) }
                                    )
                                }
                            }
                        }

                        InventoryTab.PURCHASES -> {
                            if (purchases.isEmpty()) {
                                item { EmptyInventoryCard(inv.emptyPurchasesTitle, inv.emptyPurchasesSubtitle) }
                            } else {
                                items(purchases, key = { it.id }) { purchase ->
                                    PurchaseHistoryCard(purchase = purchase, language = language)
                                }
                            }
                        }

                        InventoryTab.SALES -> {
                            if (sales.isEmpty()) {
                                item { EmptyInventoryCard(inv.emptySalesTitle, inv.emptySalesSubtitle) }
                            } else {
                                items(sales, key = { it.id }) { sale ->
                                    SaleHistoryCard(sale = sale, language = language)
                                }
                            }
                        }
                    }

                    item { Spacer(modifier = Modifier.height(72.dp)) }
                }
            }
        }
    }
}

@Composable
private fun InventorySummaryHeroCard(
    summary: InventorySummary,
    language: AppLanguage,
    localizedInt: (Int) -> String
) {
    val inv = LocalAppStrings.current.inventory
    Surface(
        modifier = Modifier.fillMaxWidth().testTag("inventory_summary_card"),
        shape = RoundedCornerShape(22.dp),
        color = Color.Transparent
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(EmeraldPrimary, EmeraldDeep)))
                .padding(18.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = inv.inventoryValueLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                        Text(
                            text = CurrencyUtils.formatTaka(summary.totalStockValuePaisa, language),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.testTag("inventory_total_value")
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = "${localizedInt(summary.productCount)}${inv.itemsSuffix}",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
                HorizontalDivider(color = Color.White.copy(alpha = 0.2f))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(inv.potentialSalesLabel, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
                        Text(
                            CurrencyUtils.formatTaka(summary.totalPotentialSalesValuePaisa, language),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(inv.lowStockAlertLabel, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
                        Text(
                            localizedInt(summary.lowStockCount),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (summary.lowStockCount > 0) Color(0xFFFFE082) else Color.White,
                            modifier = Modifier.testTag("inventory_low_stock_count")
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(inv.outOfStockLabel, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
                        Text(
                            localizedInt(summary.outOfStockCount),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (summary.outOfStockCount > 0) Color(0xFFFFCDD2) else Color.White,
                            modifier = Modifier.testTag("inventory_out_stock_count")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProductListItemCard(
    product: ProductRecord,
    language: AppLanguage,
    onClick: () -> Unit,
    onPurchase: () -> Unit,
    onSale: () -> Unit
) {
    val inv = LocalAppStrings.current.inventory
    val unitText = productUnitLabel(product.unit, language)
    val stockQtyText = "${InventoryCalculator.formatQuantity(product.stockQuantityMilli, language)} $unitText"
    val stockValuePaisa = InventoryCalculator.computeLineTotalPaisa(
        product.stockQuantityMilli.coerceAtLeast(0L),
        product.purchasePricePaisa
    )

    val (badgeText, badgeColor, badgeBg) = when (product.stockStatus) {
        StockStatus.OUT_OF_STOCK -> Triple(inv.outOfStockLabel, ExpenseRose, ExpenseContainer)
        StockStatus.LOW_STOCK -> Triple(inv.lowStockAlertLabel, DuesAmber, DuesContainer)
        StockStatus.IN_STOCK -> Triple(inv.inStockLabel, IncomeGreen, IncomeContainer)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("product_card_${product.id}")
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            when (product.stockStatus) {
                StockStatus.OUT_OF_STOCK -> ExpenseRose.copy(alpha = 0.4f)
                StockStatus.LOW_STOCK -> DuesAmber.copy(alpha = 0.4f)
                StockStatus.IN_STOCK -> MaterialTheme.colorScheme.outlineVariant
            }
        )
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = product.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val meta = listOfNotNull(
                        product.category.takeIf { it.isNotBlank() },
                        product.sku.takeIf { it.isNotBlank() }?.let { "SKU: $it" }
                    ).joinToString(" • ")
                    if (meta.isNotEmpty()) {
                        Text(meta, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                Surface(shape = RoundedCornerShape(50), color = badgeBg) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (product.stockStatus != StockStatus.IN_STOCK) {
                            Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = badgeColor, modifier = Modifier.size(13.dp))
                        }
                        Text(badgeText, style = MaterialTheme.typography.labelSmall, color = badgeColor, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text(inv.currentStockLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(stockQtyText, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = badgeColor)
                    if (product.lowStockThresholdMilli > 0L) {
                        val minQtyText = "${InventoryCalculator.formatQuantity(product.lowStockThresholdMilli, language)} $unitText"
                        Text(
                            text = "${LocalAppStrings.current.lowStock.minThresholdShortPrefix} $minQtyText",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.testTag("product_min_threshold_${product.id}")
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${inv.purchasePriceLabel.replace(" (৳)", "")} / ${inv.sellingPriceLabel.replace(" (৳)", "")}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        "${CurrencyUtils.formatTaka(product.purchasePricePaisa, language)} / ${CurrencyUtils.formatTaka(product.sellingPricePaisa, language)}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(inv.stockValueLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(CurrencyUtils.formatTaka(stockValuePaisa, language), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = EmeraldPrimary)
                }
            }

            StockWarningBanner(
                product = product,
                language = language,
                testTag = when (product.stockStatus) {
                    StockStatus.LOW_STOCK -> "product_low_stock_warning_${product.id}"
                    StockStatus.OUT_OF_STOCK -> "product_out_of_stock_warning_${product.id}"
                    StockStatus.IN_STOCK -> ""
                }
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onPurchase),
                    shape = RoundedCornerShape(12.dp),
                    color = EmeraldContainer.copy(alpha = 0.55f)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                        Icon(Icons.Rounded.AddShoppingCart, contentDescription = null, tint = EmeraldDeep, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(inv.recordPurchaseAction, style = MaterialTheme.typography.labelLarge, color = EmeraldDeep, fontWeight = FontWeight.SemiBold)
                    }
                }
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onSale),
                    shape = RoundedCornerShape(12.dp),
                    color = IncomeContainer.copy(alpha = 0.6f)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                        Icon(Icons.Rounded.PointOfSale, contentDescription = null, tint = IncomeGreen, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(inv.recordSaleAction, style = MaterialTheme.typography.labelLarge, color = IncomeGreen, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
internal fun StockWarningBanner(
    product: ProductRecord,
    language: AppLanguage,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val lowStrings = LocalAppStrings.current.lowStock
    val unitText = productUnitLabel(product.unit, language)
    val stockText = "${InventoryCalculator.formatQuantity(product.stockQuantityMilli, language)} $unitText"
    val minText = "${InventoryCalculator.formatQuantity(product.lowStockThresholdMilli, language)} $unitText"

    val (message, accentColor, containerColor) = when (product.stockStatus) {
        StockStatus.LOW_STOCK -> {
            val text = if (product.stockQuantityMilli == product.lowStockThresholdMilli) {
                String.format(lowStrings.lowStockWarningAtThreshold, stockText, minText)
            } else {
                String.format(lowStrings.lowStockWarningBelowThreshold, stockText, minText)
            }
            Triple(text, DuesAmber, DuesContainer.copy(alpha = 0.72f))
        }
        StockStatus.OUT_OF_STOCK -> {
            val suffix = if (product.lowStockThresholdMilli > 0L) {
                String.format(lowStrings.outOfStockWithMinSuffix, minText)
            } else ""
            Triple(lowStrings.outOfStockWarning + suffix, ExpenseRose, ExpenseContainer.copy(alpha = 0.72f))
        }
        StockStatus.IN_STOCK -> return
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {}
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier),
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun PurchaseHistoryCard(purchase: InventoryPurchaseRecord, language: AppLanguage) {
    val qtyText = "${InventoryCalculator.formatQuantity(purchase.quantityMilli, language)} ${productUnitLabel(purchase.productUnit, language)}"
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(purchase.productName.ifBlank { "#${purchase.productId}" }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                    listOfNotNull(
                        qtyText,
                        purchase.supplierName.takeIf { it.isNotBlank() },
                        paymentMethodLabel(purchase.paymentMethod, language)
                    ).joinToString(" • "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    CurrencyUtils.formatDateLabel(purchase.dateEpochMillis, language),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = CurrencyUtils.formatTaka(purchase.totalPaisa, language),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = EmeraldPrimary
            )
        }
    }
}

@Composable
private fun SaleHistoryCard(sale: InventorySaleRecord, language: AppLanguage) {
    val inv = LocalAppStrings.current.inventory
    val qtyText = "${InventoryCalculator.formatQuantity(sale.quantityMilli, language)} ${productUnitLabel(sale.productUnit, language)}"
    val profitColor = if (sale.grossProfitPaisa < 0L) ExpenseRose else IncomeGreen
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(sale.productName.ifBlank { "#${sale.productId}" }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(
                    listOfNotNull(
                        qtyText,
                        sale.customerName.takeIf { it.isNotBlank() },
                        paymentMethodLabel(sale.paymentMethod, language)
                    ).joinToString(" • "),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "${inv.cogsLabel}: ${CurrencyUtils.formatTaka(sale.cogsPaisa, language)} • ${CurrencyUtils.formatDateLabel(sale.dateEpochMillis, language)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = CurrencyUtils.formatTaka(sale.totalAmountPaisa, language),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = IncomeGreen
                )
                Text(
                    text = "${inv.grossProfitLabel}: ${CurrencyUtils.formatTaka(sale.grossProfitPaisa, language)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = profitColor,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun EmptyInventoryCard(title: String, subtitle: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp, horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Inventory2,
                contentDescription = null,
                tint = EmeraldPrimary.copy(alpha = 0.6f),
                modifier = Modifier.size(40.dp)
            )
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
