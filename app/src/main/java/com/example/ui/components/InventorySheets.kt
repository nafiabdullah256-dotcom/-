package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.PartyRepository
import com.example.data.local.QuickCreatePartyResult
import com.example.domain.CurrencyUtils
import com.example.domain.InventoryCalculator
import com.example.domain.PartyValidator
import com.example.model.PartyRecord
import com.example.model.PartyType
import com.example.model.PaymentMethod
import com.example.model.ProductFormState
import com.example.model.ProductRecord
import com.example.model.ProductUnit
import com.example.model.PurchaseFormState
import com.example.model.SaleFormState
import com.example.model.StockAdjustmentFormState
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.localization.inventory
import com.example.ui.localization.inventoryErrorMessage
import com.example.ui.localization.paymentMethodLabel
import com.example.ui.localization.productUnitLabel
import com.example.ui.localization.profile
import com.example.ui.localization.quickParty
import com.example.ui.theme.DuesAmber
import com.example.ui.theme.DuesContainer
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ExpenseContainer
import com.example.ui.theme.ExpenseRose
import com.example.ui.theme.IncomeContainer
import com.example.ui.theme.IncomeGreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun StickyFooterBottomSheet(
    title: String,
    accentColor: Color,
    isSaving: Boolean,
    saveTestTag: String,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
    val strings = LocalAppStrings.current
    val focusManager = LocalFocusManager.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss, enabled = !isSaving) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(id = R.string.cd_close)
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                content()
                Spacer(modifier = Modifier.height(10.dp))
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    enabled = !isSaving,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(0.4f)
                        .height(52.dp)
                ) {
                    Text(strings.cancelAction)
                }
                Button(
                    onClick = {
                        if (!isSaving) {
                            focusManager.clearFocus(force = true)
                            onSave()
                        }
                    },
                    enabled = !isSaving,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentColor,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .weight(0.6f)
                        .height(52.dp)
                        .testTag(saveTestTag)
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(strings.profile.savingAction, fontWeight = FontWeight.Bold)
                    } else {
                        Text(strings.saveAction, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun ProductFormSheet(
    formState: ProductFormState,
    isSaving: Boolean = false,
    onUpdate: (ProductFormState) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    val inv = LocalAppStrings.current.inventory
    val language = LocalAppLanguage.current
    val isEditing = formState.editingProductId != null

    StickyFooterBottomSheet(
        title = if (isEditing) inv.editProductTitle else inv.addProductTitle,
        accentColor = EmeraldPrimary,
        isSaving = isSaving,
        saveTestTag = "product_form_save_button",
        onSave = onSave,
        onDismiss = onDismiss
    ) {
        OutlinedTextField(
            value = formState.name,
            onValueChange = { onUpdate(formState.copy(name = it, nameError = null)) },
            label = { Text(inv.productNameLabel) },
            placeholder = { Text(inv.productNamePlaceholder) },
            isError = formState.nameError != null,
            supportingText = formState.nameError?.let { { Text(inventoryErrorMessage(it, inv)) } },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("product_name_input")
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = formState.sku,
                onValueChange = { onUpdate(formState.copy(sku = it)) },
                label = { Text(inv.skuLabel) },
                placeholder = { Text(inv.skuPlaceholder) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).testTag("product_sku_input")
            )
            OutlinedTextField(
                value = formState.category,
                onValueChange = { onUpdate(formState.copy(category = it)) },
                label = { Text(inv.categoryLabel) },
                placeholder = { Text(inv.categoryPlaceholder) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).testTag("product_category_input")
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = inv.unitLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ProductUnit.entries) { unit ->
                    val selected = unit == formState.unit
                    FilterChip(
                        selected = selected,
                        onClick = { onUpdate(formState.copy(unit = unit)) },
                        label = { Text(productUnitLabel(unit, language)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldContainer,
                            selectedLabelColor = EmeraldPrimary
                        ),
                        modifier = Modifier.testTag("product_unit_${unit.code.lowercase()}")
                    )
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = formState.purchasePriceInput,
                onValueChange = { onUpdate(formState.copy(purchasePriceInput = it, purchasePriceError = null)) },
                label = { Text(inv.purchasePriceLabel) },
                isError = formState.purchasePriceError != null,
                supportingText = formState.purchasePriceError?.let { { Text(inventoryErrorMessage(it, inv)) } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).testTag("product_purchase_price_input")
            )
            OutlinedTextField(
                value = formState.sellingPriceInput,
                onValueChange = { onUpdate(formState.copy(sellingPriceInput = it, sellingPriceError = null)) },
                label = { Text(inv.sellingPriceLabel) },
                isError = formState.sellingPriceError != null,
                supportingText = formState.sellingPriceError?.let { { Text(inventoryErrorMessage(it, inv)) } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).testTag("product_selling_price_input")
            )
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (!isEditing) {
                OutlinedTextField(
                    value = formState.initialStockInput,
                    onValueChange = { onUpdate(formState.copy(initialStockInput = it, stockError = null)) },
                    label = { Text(inv.initialStockLabel) },
                    isError = formState.stockError != null,
                    supportingText = formState.stockError?.let { { Text(inventoryErrorMessage(it, inv)) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).testTag("product_initial_stock_input")
                )
            }
            OutlinedTextField(
                value = formState.lowStockThresholdInput,
                onValueChange = { onUpdate(formState.copy(lowStockThresholdInput = it, thresholdError = null)) },
                label = { Text(inv.lowStockThresholdLabel) },
                isError = formState.thresholdError != null,
                supportingText = formState.thresholdError?.let { { Text(inventoryErrorMessage(it, inv)) } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).testTag("product_threshold_input")
            )
        }

        OutlinedTextField(
            value = formState.description,
            onValueChange = { onUpdate(formState.copy(description = it)) },
            label = { Text(inv.descriptionLabel) },
            placeholder = { Text(inv.descriptionPlaceholder) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
            maxLines = 2,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("product_description_input")
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PurchaseFormSheet(
    formState: PurchaseFormState,
    products: List<ProductRecord>,
    suppliers: List<PartyRecord>,
    isSaving: Boolean = false,
    onUpdate: (PurchaseFormState) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
    onQuickCreateSupplier: (name: String, phone: String, onResult: (QuickCreatePartyResult) -> Unit) -> Unit = { _, _, _ -> }
) {
    val strings = LocalAppStrings.current
    val inv = strings.inventory
    val language = LocalAppLanguage.current
    var showDatePicker by remember { mutableStateOf(false) }

    val selectedProduct = products.firstOrNull { it.id == formState.productId }
    val qtyMilli = InventoryCalculator.parseQuantityToMilli(formState.quantityInput) ?: 0L
    val unitPricePaisa = CurrencyUtils.parseAmountToPaisa(formState.unitPriceInput) ?: 0L
    val totalPaisa = InventoryCalculator.computeLineTotalPaisa(qtyMilli, unitPricePaisa)

    StickyFooterBottomSheet(
        title = inv.purchaseTitle,
        accentColor = EmeraldPrimary,
        isSaving = isSaving,
        saveTestTag = "purchase_form_save_button",
        onSave = onSave,
        onDismiss = onDismiss
    ) {
        Text(inv.selectProductLabel, style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(products, key = { it.id }) { p ->
                val selected = p.id == formState.productId
                FilterChip(
                    selected = selected,
                    onClick = {
                        onUpdate(
                            formState.copy(
                                productId = p.id,
                                unitPriceInput = if (p.purchasePricePaisa > 0L) {
                                    CurrencyUtils.formatPaisaForInput(p.purchasePricePaisa)
                                } else formState.unitPriceInput,
                                productError = null
                            )
                        )
                    },
                    label = { Text(p.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier.testTag("purchase_product_chip_${p.id}")
                )
            }
        }
        formState.productError?.let {
            Text(inventoryErrorMessage(it, inv), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
        if (selectedProduct != null) {
            Text(
                text = "${inv.currentStockLabel}: ${InventoryCalculator.formatQuantity(selectedProduct.stockQuantityMilli, language)} ${productUnitLabel(selectedProduct.unit, language)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = formState.quantityInput,
                onValueChange = { onUpdate(formState.copy(quantityInput = it, quantityError = null)) },
                label = { Text(inv.quantityLabel) },
                isError = formState.quantityError != null,
                supportingText = formState.quantityError?.let { { Text(inventoryErrorMessage(it, inv)) } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).testTag("purchase_quantity_input")
            )
            OutlinedTextField(
                value = formState.unitPriceInput,
                onValueChange = { onUpdate(formState.copy(unitPriceInput = it, priceError = null)) },
                label = { Text(inv.unitCostLabel) },
                isError = formState.priceError != null,
                supportingText = formState.priceError?.let { { Text(inventoryErrorMessage(it, inv)) } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).testTag("purchase_price_input")
            )
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = EmeraldContainer.copy(alpha = 0.65f)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(inv.totalAmountLabel, style = MaterialTheme.typography.labelLarge, color = EmeraldPrimary)
                Text(
                    text = CurrencyUtils.formatTaka(totalPaisa, language),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = EmeraldPrimary
                )
            }
        }

        PartyDropdownWithQuickCreate(
            label = inv.selectSupplierLabel,
            parties = suppliers,
            selectedPartyId = formState.supplierId,
            partyType = PartyType.SUPPLIER,
            noPartyOption = inv.noPartyOption,
            createOptionLabel = strings.quickParty.createNewSupplierOption,
            isError = formState.supplierError != null,
            errorText = formState.supplierError?.let { inventoryErrorMessage(it, inv) },
            dropdownTestTag = "purchase_supplier_dropdown",
            itemTestTagPrefix = "purchase_supplier_option",
            createOptionTestTag = "purchase_create_new_supplier_option",
            onSelectParty = { party ->
                onUpdate(
                    formState.copy(
                        supplierId = party?.id,
                        supplierNameInput = party?.name.orEmpty(),
                        supplierError = null
                    )
                )
            },
            onQuickCreate = onQuickCreateSupplier
        )

        Text(inv.paymentMethodLabel, style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(PaymentMethod.entries) { method ->
                FilterChip(
                    selected = method == formState.paymentMethod,
                    onClick = { onUpdate(formState.copy(paymentMethod = method, supplierError = null)) },
                    label = { Text(paymentMethodLabel(method, language)) },
                    modifier = Modifier.testTag("purchase_payment_${method.name.lowercase()}")
                )
            }
        }

        DateFieldRow(
            label = strings.dateFieldLabel,
            dateText = CurrencyUtils.formatDateLabel(formState.dateEpochMillis, language),
            onClick = { showDatePicker = true }
        )

        AccountingInfoBanner(
            text = if (formState.paymentMethod == PaymentMethod.CREDIT) {
                inv.accountingNotePurchaseCredit
            } else {
                inv.accountingNotePurchaseCash
            }
        )

        OutlinedTextField(
            value = formState.note,
            onValueChange = { onUpdate(formState.copy(note = it)) },
            label = { Text(inv.noteLabel) },
            placeholder = { Text(inv.notePlaceholder) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
            maxLines = 2,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("purchase_note_input")
        )
    }

    if (showDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = formState.dateEpochMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { onUpdate(formState.copy(dateEpochMillis = it)) }
                    showDatePicker = false
                }) { Text(strings.saveAction) }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text(strings.cancelAction) } }
        ) { DatePicker(state = state) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SaleFormSheet(
    formState: SaleFormState,
    products: List<ProductRecord>,
    customers: List<PartyRecord>,
    isSaving: Boolean = false,
    onUpdate: (SaleFormState) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit,
    onQuickCreateCustomer: (name: String, phone: String, onResult: (QuickCreatePartyResult) -> Unit) -> Unit = { _, _, _ -> }
) {
    val strings = LocalAppStrings.current
    val inv = strings.inventory
    val language = LocalAppLanguage.current
    var showDatePicker by remember { mutableStateOf(false) }

    val selectedProduct = products.firstOrNull { it.id == formState.productId }
    val qtyMilli = InventoryCalculator.parseQuantityToMilli(formState.quantityInput) ?: 0L
    val unitPricePaisa = CurrencyUtils.parseAmountToPaisa(formState.unitSalePriceInput) ?: 0L
    val totalPaisa = InventoryCalculator.computeLineTotalPaisa(qtyMilli, unitPricePaisa)
    val estCogsPaisa = InventoryCalculator.computeLineTotalPaisa(qtyMilli, selectedProduct?.purchasePricePaisa ?: 0L)
    val estProfitPaisa = totalPaisa - estCogsPaisa

    StickyFooterBottomSheet(
        title = inv.saleTitle,
        accentColor = IncomeGreen,
        isSaving = isSaving,
        saveTestTag = "sale_form_save_button",
        onSave = onSave,
        onDismiss = onDismiss
    ) {
        Text(inv.selectProductLabel, style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(products, key = { it.id }) { p ->
                val selected = p.id == formState.productId
                FilterChip(
                    selected = selected,
                    onClick = {
                        onUpdate(
                            formState.copy(
                                productId = p.id,
                                unitSalePriceInput = if (p.sellingPricePaisa > 0L) {
                                    CurrencyUtils.formatPaisaForInput(p.sellingPricePaisa)
                                } else formState.unitSalePriceInput,
                                productError = null,
                                quantityError = null
                            )
                        )
                    },
                    label = { Text(p.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    modifier = Modifier.testTag("sale_product_chip_${p.id}")
                )
            }
        }
        formState.productError?.let {
            Text(inventoryErrorMessage(it, inv), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
        }
        if (selectedProduct != null) {
            val stockColor = if (selectedProduct.stockQuantityMilli <= 0L) ExpenseRose else IncomeGreen
            Text(
                text = "${inv.availableStockLabel}: ${InventoryCalculator.formatQuantity(selectedProduct.stockQuantityMilli, language)} ${productUnitLabel(selectedProduct.unit, language)}",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = stockColor,
                modifier = Modifier.testTag("sale_available_stock_label")
            )
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = formState.quantityInput,
                onValueChange = { onUpdate(formState.copy(quantityInput = it, quantityError = null)) },
                label = { Text(inv.quantityLabel) },
                isError = formState.quantityError != null,
                supportingText = formState.quantityError?.let { { Text(inventoryErrorMessage(it, inv)) } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).testTag("sale_quantity_input")
            )
            OutlinedTextField(
                value = formState.unitSalePriceInput,
                onValueChange = { onUpdate(formState.copy(unitSalePriceInput = it, priceError = null)) },
                label = { Text(inv.unitSalePriceLabel) },
                isError = formState.priceError != null,
                supportingText = formState.priceError?.let { { Text(inventoryErrorMessage(it, inv)) } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).testTag("sale_price_input")
            )
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = IncomeContainer.copy(alpha = 0.65f)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(inv.totalAmountLabel, style = MaterialTheme.typography.labelLarge, color = IncomeGreen)
                    Text(
                        text = CurrencyUtils.formatTaka(totalPaisa, language),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = IncomeGreen
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(inv.estimatedCogsLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(CurrencyUtils.formatTaka(estCogsPaisa, language), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(inv.estimatedProfitLabel, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = if (estProfitPaisa < 0L) ExpenseRose else IncomeGreen)
                    Text(
                        text = CurrencyUtils.formatTaka(estProfitPaisa, language),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = if (estProfitPaisa < 0L) ExpenseRose else IncomeGreen
                    )
                }
            }
        }

        PartyDropdownWithQuickCreate(
            label = inv.selectCustomerLabel,
            parties = customers,
            selectedPartyId = formState.customerId,
            partyType = PartyType.CUSTOMER,
            noPartyOption = inv.noPartyOption,
            createOptionLabel = strings.quickParty.createNewCustomerOption,
            isError = formState.customerError != null,
            errorText = formState.customerError?.let { inventoryErrorMessage(it, inv) },
            dropdownTestTag = "sale_customer_dropdown",
            itemTestTagPrefix = "sale_customer_option",
            createOptionTestTag = "sale_create_new_customer_option",
            onSelectParty = { party ->
                onUpdate(
                    formState.copy(
                        customerId = party?.id,
                        customerNameInput = party?.name.orEmpty(),
                        customerError = null
                    )
                )
            },
            onQuickCreate = onQuickCreateCustomer
        )

        Text(inv.paymentMethodLabel, style = MaterialTheme.typography.labelLarge)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(PaymentMethod.entries) { method ->
                FilterChip(
                    selected = method == formState.paymentMethod,
                    onClick = { onUpdate(formState.copy(paymentMethod = method, customerError = null)) },
                    label = { Text(paymentMethodLabel(method, language)) },
                    modifier = Modifier.testTag("sale_payment_${method.name.lowercase()}")
                )
            }
        }

        DateFieldRow(
            label = strings.dateFieldLabel,
            dateText = CurrencyUtils.formatDateLabel(formState.dateEpochMillis, language),
            onClick = { showDatePicker = true }
        )

        AccountingInfoBanner(
            text = if (formState.paymentMethod == PaymentMethod.CREDIT) {
                inv.accountingNoteSaleCredit
            } else {
                inv.accountingNoteSaleCash
            }
        )

        OutlinedTextField(
            value = formState.note,
            onValueChange = { onUpdate(formState.copy(note = it)) },
            label = { Text(inv.noteLabel) },
            placeholder = { Text(inv.notePlaceholder) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
            maxLines = 2,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("sale_note_input")
        )
    }

    if (showDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = formState.dateEpochMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { onUpdate(formState.copy(dateEpochMillis = it)) }
                    showDatePicker = false
                }) { Text(strings.saveAction) }
            },
            dismissButton = { TextButton(onClick = { showDatePicker = false }) { Text(strings.cancelAction) } }
        ) { DatePicker(state = state) }
    }
}

@Composable
fun StockAdjustmentSheet(
    formState: StockAdjustmentFormState,
    isSaving: Boolean = false,
    onUpdate: (StockAdjustmentFormState) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    val inv = LocalAppStrings.current.inventory
    val language = LocalAppLanguage.current
    val unitLabel = productUnitLabel(formState.productUnit, language)

    StickyFooterBottomSheet(
        title = inv.stockAdjustTitle,
        accentColor = if (formState.isIncrease) EmeraldPrimary else ExpenseRose,
        isSaving = isSaving,
        saveTestTag = "stock_adjust_save_button",
        onSave = onSave,
        onDismiss = onDismiss
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(formState.productName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    text = "${inv.currentStockLabel}: ${InventoryCalculator.formatQuantity(formState.currentStockMilli, language)} $unitLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            FilterChip(
                selected = formState.isIncrease,
                onClick = { onUpdate(formState.copy(isIncrease = true, quantityError = null)) },
                label = { Text(inv.adjustIncreaseLabel) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = IncomeContainer,
                    selectedLabelColor = IncomeGreen
                ),
                modifier = Modifier.weight(1f).testTag("stock_adjust_increase_chip")
            )
            FilterChip(
                selected = !formState.isIncrease,
                onClick = { onUpdate(formState.copy(isIncrease = false, quantityError = null)) },
                label = { Text(inv.adjustDecreaseLabel) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = ExpenseContainer,
                    selectedLabelColor = ExpenseRose
                ),
                modifier = Modifier.weight(1f).testTag("stock_adjust_decrease_chip")
            )
        }

        OutlinedTextField(
            value = formState.quantityInput,
            onValueChange = { onUpdate(formState.copy(quantityInput = it, quantityError = null)) },
            label = { Text("${inv.quantityLabel} ($unitLabel)") },
            isError = formState.quantityError != null,
            supportingText = formState.quantityError?.let { { Text(inventoryErrorMessage(it, inv)) } },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("stock_adjust_quantity_input")
        )

        OutlinedTextField(
            value = formState.note,
            onValueChange = { onUpdate(formState.copy(note = it)) },
            label = { Text(inv.noteLabel) },
            placeholder = { Text(inv.notePlaceholder) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
            maxLines = 2,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("stock_adjust_note_input")
        )
    }
}

@Composable
private fun DateFieldRow(label: String, dateText: String, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.CalendarMonth,
                contentDescription = label,
                tint = EmeraldPrimary,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(dateText, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
private fun AccountingInfoBanner(text: String) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = DuesContainer.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, DuesAmber.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = null,
                tint = DuesAmber,
                modifier = Modifier.size(16.dp).padding(top = 2.dp)
            )
            Text(text = text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

private val QUICK_PARTY_PHONE_REGEX = Regex("""^\d{6,15}$""")

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PartyDropdownWithQuickCreate(
    label: String,
    parties: List<PartyRecord>,
    selectedPartyId: Long?,
    partyType: PartyType,
    noPartyOption: String,
    createOptionLabel: String,
    isError: Boolean,
    errorText: String?,
    dropdownTestTag: String,
    itemTestTagPrefix: String,
    createOptionTestTag: String,
    onSelectParty: (PartyRecord?) -> Unit,
    onQuickCreate: (name: String, phone: String, onResult: (QuickCreatePartyResult) -> Unit) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    var showCreateDialog by remember { mutableStateOf(false) }
    val selectedParty = remember(parties, selectedPartyId) {
        parties.firstOrNull { it.id == selectedPartyId }
    }
    val displayText = when {
        selectedParty == null -> noPartyOption
        selectedParty.phone.isNotBlank() -> "${selectedParty.name} (${selectedParty.phone})"
        else -> selectedParty.name
    }
    val leadingIcon = if (partyType == PartyType.SUPPLIER) {
        Icons.Rounded.Storefront
    } else {
        Icons.Rounded.Person
    }

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = it },
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = displayText,
                onValueChange = {},
                readOnly = true,
                label = { Text(label) },
                leadingIcon = {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = if (selectedParty != null) EmeraldPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                isError = isError,
                supportingText = errorText?.let { { Text(it) } },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                    .testTag(dropdownTestTag)
            )

            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                DropdownMenuItem(
                    text = {
                        Text(
                            text = noPartyOption,
                            fontWeight = if (selectedPartyId == null) FontWeight.SemiBold else FontWeight.Normal
                        )
                    },
                    trailingIcon = if (selectedPartyId == null) {
                        {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = EmeraldPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    } else null,
                    onClick = {
                        expanded = false
                        onSelectParty(null)
                    },
                    modifier = Modifier.testTag("${itemTestTagPrefix}_none")
                )

                parties.forEach { party ->
                    val isSelected = party.id == selectedPartyId
                    DropdownMenuItem(
                        text = {
                            Column {
                                Text(
                                    text = party.name,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (party.phone.isNotBlank()) {
                                    Text(
                                        text = party.phone,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        },
                        trailingIcon = if (isSelected) {
                            {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = EmeraldPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        } else null,
                        onClick = {
                            expanded = false
                            onSelectParty(party)
                        },
                        modifier = Modifier.testTag("${itemTestTagPrefix}_${party.id}")
                    )
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                DropdownMenuItem(
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.AddCircleOutline,
                            contentDescription = null,
                            tint = EmeraldPrimary
                        )
                    },
                    text = {
                        Text(
                            text = createOptionLabel,
                            color = EmeraldPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    onClick = {
                        expanded = false
                        showCreateDialog = true
                    },
                    modifier = Modifier.testTag(createOptionTestTag)
                )
            }
        }
    }

    if (showCreateDialog) {
        QuickCreatePartyDialog(
            partyType = partyType,
            existingParties = parties,
            onCreateParty = onQuickCreate,
            onSelectExisting = { existing ->
                onSelectParty(existing)
                showCreateDialog = false
            },
            onDismiss = { showCreateDialog = false }
        )
    }
}

@Composable
private fun QuickCreatePartyDialog(
    partyType: PartyType,
    existingParties: List<PartyRecord>,
    onCreateParty: (name: String, phone: String, onResult: (QuickCreatePartyResult) -> Unit) -> Unit,
    onSelectExisting: (PartyRecord) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val qp = strings.quickParty
    val focusManager = LocalFocusManager.current

    var nameInput by remember { mutableStateOf("") }
    var phoneInput by remember { mutableStateOf("") }
    var nameError by remember { mutableStateOf<String?>(null) }
    var phoneError by remember { mutableStateOf<String?>(null) }
    var duplicateFromSave by remember { mutableStateOf<PartyRecord?>(null) }
    var isSaving by remember { mutableStateOf(false) }

    val liveDuplicate = remember(existingParties, partyType, nameInput, phoneInput) {
        if (nameInput.isBlank() && phoneInput.isBlank()) {
            null
        } else {
            PartyRepository.findDuplicateParty(existingParties, partyType, nameInput, phoneInput)
        }
    }
    val activeDuplicate = duplicateFromSave ?: liveDuplicate

    val title = if (partyType == PartyType.SUPPLIER) {
        qp.quickCreateSupplierTitle
    } else {
        qp.quickCreateCustomerTitle
    }
    val nameLabel = if (partyType == PartyType.SUPPLIER) {
        qp.supplierNameLabel
    } else {
        qp.customerNameLabel
    }

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(20.dp),
        title = {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = {
                        nameInput = it
                        nameError = null
                        duplicateFromSave = null
                    },
                    label = { Text(nameLabel) },
                    isError = nameError != null,
                    supportingText = nameError?.let { { Text(it) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_party_name_input")
                )

                OutlinedTextField(
                    value = phoneInput,
                    onValueChange = {
                        phoneInput = it
                        phoneError = null
                        duplicateFromSave = null
                    },
                    label = { Text(qp.phoneLabel) },
                    placeholder = { Text(qp.phonePlaceholder) },
                    isError = phoneError != null,
                    supportingText = phoneError?.let { { Text(it) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_party_phone_input")
                )

                if (activeDuplicate != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = DuesContainer.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, DuesAmber.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    tint = DuesAmber,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = buildString {
                                        append(qp.duplicateFoundPrefix)
                                        append(activeDuplicate.name)
                                        if (activeDuplicate.phone.isNotBlank()) {
                                            append(" (${activeDuplicate.phone})")
                                        }
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    focusManager.clearFocus(force = true)
                                    onSelectExisting(activeDuplicate)
                                },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("quick_party_use_existing_button")
                            ) {
                                Text(qp.useExistingAction)
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isSaving,
                onClick = {
                    if (isSaving) return@Button
                    focusManager.clearFocus(force = true)
                    val trimmedName = nameInput.trim()
                    val normalizedDigits = PartyValidator.normalizePhoneDigits(phoneInput).removePrefix("+")

                    var hasError = false
                    if (trimmedName.isEmpty()) {
                        nameError = qp.nameRequiredError
                        hasError = true
                    }
                    if (phoneInput.isNotBlank() && !QUICK_PARTY_PHONE_REGEX.matches(normalizedDigits)) {
                        phoneError = qp.phoneInvalidError
                        hasError = true
                    }
                    if (hasError) return@Button

                    if (liveDuplicate != null) {
                        duplicateFromSave = liveDuplicate
                        return@Button
                    }

                    isSaving = true
                    onCreateParty(trimmedName, phoneInput.trim()) { result ->
                        when (result) {
                            is QuickCreatePartyResult.Created -> {
                                isSaving = false
                                onDismiss()
                            }
                            is QuickCreatePartyResult.Duplicate -> {
                                isSaving = false
                                duplicateFromSave = result.existingParty
                            }
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = Color.White),
                modifier = Modifier.testTag("quick_party_save_button")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(strings.saveAction)
            }
        },
        dismissButton = {
            TextButton(
                enabled = !isSaving,
                onClick = {
                    focusManager.clearFocus(force = true)
                    onDismiss()
                },
                modifier = Modifier.testTag("quick_party_cancel_button")
            ) {
                Text(strings.cancelAction)
            }
        }
    )
}
