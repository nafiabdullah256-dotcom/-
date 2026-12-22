package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddShoppingCart
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PointOfSale
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.CurrencyUtils
import com.example.domain.InventoryCalculator
import com.example.model.ProductRecord
import com.example.model.StockMovementRecord
import com.example.model.StockStatus
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.localization.inventory
import com.example.ui.localization.lowStock
import com.example.ui.localization.productUnitLabel
import com.example.ui.localization.stockMovementLabel
import com.example.ui.theme.DuesAmber
import com.example.ui.theme.DuesContainer
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ExpenseContainer
import com.example.ui.theme.ExpenseRose
import com.example.ui.theme.IncomeContainer
import com.example.ui.theme.IncomeGreen

@Composable
fun ProductDetailScreen(
    product: ProductRecord,
    movements: List<StockMovementRecord>,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onPurchase: () -> Unit,
    onSale: () -> Unit,
    onAdjustStock: () -> Unit,
    modifier: Modifier = Modifier
) {
    val inv = LocalAppStrings.current.inventory
    val language = LocalAppLanguage.current
    val unitLabel = productUnitLabel(product.unit, language)
    val stockValuePaisa = InventoryCalculator.computeLineTotalPaisa(
        product.stockQuantityMilli.coerceAtLeast(0L),
        product.purchasePricePaisa
    )
    val unitProfit = product.sellingPricePaisa - product.purchasePricePaisa

    val (badgeLabel, badgeColor, badgeBg) = when (product.stockStatus) {
        StockStatus.OUT_OF_STOCK -> Triple(inv.outOfStockLabel, ExpenseRose, ExpenseContainer)
        StockStatus.LOW_STOCK -> Triple(inv.lowStockAlertLabel, DuesAmber, DuesContainer)
        StockStatus.IN_STOCK -> Triple(inv.inStockLabel, IncomeGreen, IncomeContainer)
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(modifier = Modifier.fillMaxSize().widthIn(max = 680.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("product_detail_back")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(id = R.string.cd_back))
                    }
                    Text(
                        text = product.name,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onEdit, modifier = Modifier.testTag("product_detail_edit")) {
                        Icon(Icons.Rounded.Edit, contentDescription = LocalAppStrings.current.editAction, tint = EmeraldPrimary)
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.testTag("product_detail_delete")) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = LocalAppStrings.current.deleteAction, tint = ExpenseRose)
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                when (product.stockStatus) {
                                    StockStatus.OUT_OF_STOCK -> ExpenseRose.copy(alpha = 0.45f)
                                    StockStatus.LOW_STOCK -> DuesAmber.copy(alpha = 0.45f)
                                    StockStatus.IN_STOCK -> MaterialTheme.colorScheme.outlineVariant
                                }
                            )
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Column {
                                        Text(inv.currentStockLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(
                                            text = "${InventoryCalculator.formatQuantity(product.stockQuantityMilli, language)} $unitLabel",
                                            style = MaterialTheme.typography.headlineMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = badgeColor,
                                            modifier = Modifier.testTag("product_detail_stock")
                                        )
                                    }
                                    Surface(shape = RoundedCornerShape(50), color = badgeBg) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            if (product.stockStatus != StockStatus.IN_STOCK) {
                                                Icon(
                                                    imageVector = Icons.Rounded.WarningAmber,
                                                    contentDescription = null,
                                                    tint = badgeColor,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                            Text(
                                                text = badgeLabel,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = badgeColor,
                                                modifier = Modifier.testTag("product_detail_status_badge")
                                            )
                                        }
                                    }
                                }
                                StockWarningBanner(
                                    product = product,
                                    language = language,
                                    testTag = when (product.stockStatus) {
                                        StockStatus.LOW_STOCK -> "product_detail_low_stock_warning"
                                        StockStatus.OUT_OF_STOCK -> "product_detail_out_of_stock_warning"
                                        StockStatus.IN_STOCK -> ""
                                    }
                                )
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                val lowStrings = LocalAppStrings.current.lowStock
                                val thresholdDisplay = if (product.lowStockThresholdMilli > 0L) {
                                    "${InventoryCalculator.formatQuantity(product.lowStockThresholdMilli, language)} $unitLabel"
                                } else {
                                    lowStrings.thresholdDisabledLabel
                                }
                                DetailStatRow(
                                    label = lowStrings.minThresholdRowLabel,
                                    value = thresholdDisplay,
                                    valueColor = when {
                                        product.stockStatus == StockStatus.LOW_STOCK -> DuesAmber
                                        product.stockStatus == StockStatus.OUT_OF_STOCK -> ExpenseRose
                                        else -> MaterialTheme.colorScheme.onSurface
                                    },
                                    valueTestTag = "product_detail_threshold"
                                )
                                DetailStatRow(inv.stockValueLabel, CurrencyUtils.formatTaka(stockValuePaisa, language), EmeraldPrimary)
                                DetailStatRow(inv.purchasePriceLabel, CurrencyUtils.formatTaka(product.purchasePricePaisa, language), MaterialTheme.colorScheme.onSurface)
                                DetailStatRow(inv.sellingPriceLabel, CurrencyUtils.formatTaka(product.sellingPricePaisa, language), IncomeGreen)
                                DetailStatRow(inv.profitPerUnitLabel, CurrencyUtils.formatTaka(unitProfit, language), if (unitProfit < 0L) ExpenseRose else IncomeGreen)
                                if (product.sku.isNotBlank()) DetailStatRow(inv.skuLabel, product.sku, MaterialTheme.colorScheme.onSurfaceVariant)
                                if (product.category.isNotBlank()) DetailStatRow(inv.categoryLabel, product.category, MaterialTheme.colorScheme.onSurfaceVariant)
                                if (product.description.isNotBlank()) {
                                    Text(product.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }

                    item {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = onPurchase,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = Color.White),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("product_detail_purchase")
                            ) {
                                Icon(Icons.Rounded.AddShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(inv.recordPurchaseAction)
                            }
                            Button(
                                onClick = onSale,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = IncomeGreen, contentColor = Color.White),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("product_detail_sale")
                            ) {
                                Icon(Icons.Rounded.PointOfSale, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(inv.recordSaleAction)
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = onAdjustStock,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("product_detail_adjust")
                        ) {
                            Icon(Icons.Rounded.Tune, contentDescription = null, tint = EmeraldDeep, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(inv.adjustStockAction, color = EmeraldDeep, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    item {
                        Text(inv.movementHistoryTitle, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }

                    if (movements.isEmpty()) {
                        item {
                            Text(inv.emptyMovementsSubtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    } else {
                        items(movements, key = { it.id }) { m ->
                            val isPositive = m.quantityDeltaMilli >= 0L
                            val sign = if (isPositive) "+" else "−"
                            val absQty = InventoryCalculator.formatQuantity(kotlin.math.abs(m.quantityDeltaMilli), language)
                            val balQty = InventoryCalculator.formatQuantity(m.resultingStockMilli, language)
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(stockMovementLabel(m.movementType, language), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                        if (m.note.isNotBlank()) {
                                            Text(m.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Text(CurrencyUtils.formatDateLabel(m.dateEpochMillis, language), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(
                                            text = "$sign$absQty $unitLabel",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isPositive) IncomeGreen else ExpenseRose
                                        )
                                        Text(
                                            text = "${inv.currentStockLabel}: $balQty",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(20.dp)) }
                }
            }
        }
    }
}

@Composable
private fun DetailStatRow(
    label: String,
    value: String,
    valueColor: Color,
    valueTestTag: String? = null
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = valueColor,
            modifier = if (valueTestTag != null) Modifier.testTag(valueTestTag) else Modifier
        )
    }
}
