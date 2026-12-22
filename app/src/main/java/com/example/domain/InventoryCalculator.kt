package com.example.domain

import com.example.model.AppLanguage
import com.example.model.InventoryFormError
import com.example.model.InventoryPurchaseRecord
import com.example.model.InventorySaleRecord
import com.example.model.InventorySummary
import com.example.model.PaymentMethod
import com.example.model.ProductFormState
import com.example.model.ProductRecord
import com.example.model.PurchaseFormState
import com.example.model.SaleFormState
import com.example.model.StockAdjustmentFormState
import com.example.model.StockStatus
import java.math.BigDecimal
import java.math.RoundingMode

/**
 * Exact fixed-point inventory arithmetic (quantities in milli-units, money in paisa).
 * Zero floating-point drift on stock balances, weighted-average costs, valuation, or COGS.
 */
object InventoryCalculator {

    private val MILLI_FACTOR = BigDecimal.valueOf(1000L)

    /**
     * Parses a user-entered quantity (supports Bengali digits ০-৯ and up to 3 decimals)
     * into exact milli-units (e.g., "2.5" -> 2500L, "10" -> 10000L).
     */
    fun parseQuantityToMilli(raw: String): Long? {
        val cleaned = CurrencyUtils.normalizeDigits(raw)
            .replace(",", "")
            .replace(" ", "")
            .trim()
        if (cleaned.isEmpty()) return null
        if (!Regex("""^\d+(\.\d{1,3})?$""").matches(cleaned)) return null
        return runCatching {
            val bd = BigDecimal(cleaned).multiply(MILLI_FACTOR).setScale(0, RoundingMode.UNNECESSARY)
            bd.longValueExact()
        }.getOrNull()
    }

    /**
     * Parses a non-negative monetary amount (>= 0) into paisa, supporting Bengali digits (০-৯).
     * Used for product catalog prices where 0 is allowed (unlike transaction/payment amounts).
     */
    fun parseNonNegativeAmountToPaisa(raw: String): Long? {
        val cleaned = CurrencyUtils.normalizeDigits(raw)
            .replace("৳", "")
            .replace(",", "")
            .replace(" ", "")
            .trim()
        if (cleaned.isEmpty()) return null
        if (!Regex("""^\d+(\.\d{1,2})?$""").matches(cleaned)) return null
        return runCatching {
            val paisa = BigDecimal(cleaned)
                .setScale(2, RoundingMode.UNNECESSARY)
                .movePointRight(2)
                .longValueExact()
            if (paisa < 0L || paisa > 999_999_999_99L) null else paisa
        }.getOrNull()
    }

    /**
     * Formats milli-units cleanly for display (strips trailing zeros, supports Bengali digits).
     */
    fun formatQuantity(quantityMilli: Long, language: AppLanguage): String {
        val raw = BigDecimal.valueOf(quantityMilli)
            .divide(MILLI_FACTOR, 3, RoundingMode.HALF_UP)
            .stripTrailingZeros()
            .toPlainString()
        return if (language == AppLanguage.BN) CurrencyUtils.toBengaliDigits(raw) else raw
    }

    fun formatQuantityForInput(quantityMilli: Long): String {
        if (quantityMilli <= 0L) return "0"
        return BigDecimal.valueOf(quantityMilli)
            .divide(MILLI_FACTOR, 3, RoundingMode.HALF_UP)
            .stripTrailingZeros()
            .toPlainString()
    }

    /**
     * Exact line total: (quantityMilli * unitPricePaisa) / 1000, rounded HALF_UP to nearest paisa.
     */
    fun computeLineTotalPaisa(quantityMilli: Long, unitPricePaisa: Long): Long {
        if (quantityMilli <= 0L || unitPricePaisa <= 0L) return 0L
        return BigDecimal.valueOf(quantityMilli)
            .multiply(BigDecimal.valueOf(unitPricePaisa))
            .divide(MILLI_FACTOR, 0, RoundingMode.HALF_UP)
            .longValueExact()
    }

    /**
     * Weighted-average purchase cost per unit when adding purchased stock.
     */
    fun computeWeightedAverageCostPaisa(
        existingQtyMilli: Long,
        existingUnitCostPaisa: Long,
        addedQtyMilli: Long,
        purchaseUnitPricePaisa: Long
    ): Long {
        if (addedQtyMilli <= 0L) return existingUnitCostPaisa.coerceAtLeast(0L)
        if (existingQtyMilli <= 0L) return purchaseUnitPricePaisa.coerceAtLeast(0L)
        val oldVal = BigDecimal.valueOf(existingQtyMilli).multiply(BigDecimal.valueOf(existingUnitCostPaisa.coerceAtLeast(0L)))
        val newVal = BigDecimal.valueOf(addedQtyMilli).multiply(BigDecimal.valueOf(purchaseUnitPricePaisa.coerceAtLeast(0L)))
        val totalQty = BigDecimal.valueOf(existingQtyMilli).add(BigDecimal.valueOf(addedQtyMilli))
        return oldVal.add(newVal)
            .divide(totalQty, 0, RoundingMode.HALF_UP)
            .longValueExact()
    }

    fun computeInventorySummary(
        products: List<ProductRecord>,
        purchases: List<InventoryPurchaseRecord>,
        sales: List<InventorySaleRecord>
    ): InventorySummary {
        var totalCostValue = BigDecimal.ZERO
        var totalSalesValue = BigDecimal.ZERO
        var lowCount = 0
        var outCount = 0

        for (p in products) {
            val qty = p.stockQuantityMilli.coerceAtLeast(0L)
            totalCostValue = totalCostValue.add(BigDecimal.valueOf(computeLineTotalPaisa(qty, p.purchasePricePaisa)))
            totalSalesValue = totalSalesValue.add(BigDecimal.valueOf(computeLineTotalPaisa(qty, p.sellingPricePaisa)))
            when (p.stockStatus) {
                StockStatus.OUT_OF_STOCK -> outCount++
                StockStatus.LOW_STOCK -> lowCount++
                StockStatus.IN_STOCK -> Unit
            }
        }

        val totalRevenue = sales.fold(BigDecimal.ZERO) { acc, s -> acc.add(BigDecimal.valueOf(s.totalAmountPaisa)) }
        val totalCogs = sales.fold(BigDecimal.ZERO) { acc, s -> acc.add(BigDecimal.valueOf(s.cogsPaisa)) }
        val totalPurchases = purchases.fold(BigDecimal.ZERO) { acc, pr -> acc.add(BigDecimal.valueOf(pr.totalPaisa)) }

        return InventorySummary(
            productCount = products.size,
            totalStockValuePaisa = totalCostValue.longValueExact(),
            totalPotentialSalesValuePaisa = totalSalesValue.longValueExact(),
            lowStockCount = lowCount,
            outOfStockCount = outCount,
            totalSalesRevenuePaisa = totalRevenue.longValueExact(),
            totalCogsPaisa = totalCogs.longValueExact(),
            totalGrossProfitPaisa = totalRevenue.subtract(totalCogs).longValueExact(),
            totalPurchasesPaisa = totalPurchases.longValueExact()
        )
    }

    fun validateProductForm(form: ProductFormState): ProductValidationResult {
        val name = form.name.trim()
        val nameErr = if (name.isEmpty()) InventoryFormError.PRODUCT_NAME_REQUIRED else null

        val purchaseRaw = form.purchasePriceInput.trim()
        val purchasePaisa = if (purchaseRaw.isEmpty()) 0L else parseNonNegativeAmountToPaisa(purchaseRaw)
        val purchaseErr = if (purchasePaisa == null || purchasePaisa < 0L) InventoryFormError.PRICE_INVALID else null

        val sellingRaw = form.sellingPriceInput.trim()
        val sellingPaisa = if (sellingRaw.isEmpty()) 0L else parseNonNegativeAmountToPaisa(sellingRaw)
        val sellingErr = if (sellingPaisa == null || sellingPaisa < 0L) InventoryFormError.PRICE_INVALID else null

        val isEditing = form.editingProductId != null
        val stockMilli = if (isEditing) {
            0L
        } else {
            val sRaw = form.initialStockInput.trim()
            if (sRaw.isEmpty()) 0L else parseQuantityToMilli(sRaw)
        }
        val stockErr = if (!isEditing && (stockMilli == null || stockMilli < 0L)) {
            InventoryFormError.QUANTITY_INVALID
        } else {
            null
        }

        val thresholdRaw = form.lowStockThresholdInput.trim()
        val thresholdMilli = if (thresholdRaw.isEmpty()) 0L else parseQuantityToMilli(thresholdRaw)
        val thresholdErr = if (thresholdMilli == null || thresholdMilli < 0L) {
            InventoryFormError.QUANTITY_INVALID
        } else {
            null
        }

        return if (nameErr != null || purchaseErr != null || sellingErr != null || stockErr != null || thresholdErr != null) {
            ProductValidationResult.Invalid(
                nameError = nameErr,
                purchasePriceError = purchaseErr,
                sellingPriceError = sellingErr,
                stockError = stockErr,
                thresholdError = thresholdErr
            )
        } else {
            ProductValidationResult.Valid(
                name = name,
                sku = form.sku.trim(),
                category = form.category.trim(),
                description = form.description.trim(),
                unit = form.unit,
                purchasePricePaisa = purchasePaisa!!,
                sellingPricePaisa = sellingPaisa!!,
                initialStockMilli = stockMilli!!,
                lowStockThresholdMilli = thresholdMilli!!
            )
        }
    }

    fun validatePurchaseForm(form: PurchaseFormState): PurchaseValidationResult {
        val productErr = if (form.productId == null || form.productId <= 0L) {
            InventoryFormError.PRODUCT_REQUIRED
        } else null

        val qtyMilli = parseQuantityToMilli(form.quantityInput)
        val qtyErr = when {
            form.quantityInput.isBlank() -> InventoryFormError.QUANTITY_REQUIRED
            qtyMilli == null || qtyMilli <= 0L -> InventoryFormError.QUANTITY_INVALID
            else -> null
        }

        val pricePaisa = CurrencyUtils.parseAmountToPaisa(form.unitPriceInput)
        val priceErr = if (pricePaisa == null || pricePaisa <= 0L) {
            InventoryFormError.PRICE_INVALID
        } else null

        val supplierErr = if (form.paymentMethod == PaymentMethod.CREDIT && (form.supplierId == null || form.supplierId <= 0L)) {
            InventoryFormError.SUPPLIER_REQUIRED_FOR_CREDIT
        } else null

        val dateErr = if (form.dateEpochMillis <= 0L) InventoryFormError.DATE_INVALID else null

        return if (productErr != null || qtyErr != null || priceErr != null || supplierErr != null || dateErr != null) {
            PurchaseValidationResult.Invalid(
                productError = productErr,
                quantityError = qtyErr,
                priceError = priceErr,
                supplierError = supplierErr,
                dateError = dateErr
            )
        } else {
            PurchaseValidationResult.Valid(
                productId = form.productId!!,
                quantityMilli = qtyMilli!!,
                unitPricePaisa = pricePaisa!!,
                totalPaisa = computeLineTotalPaisa(qtyMilli, pricePaisa),
                dateEpochMillis = form.dateEpochMillis
            )
        }
    }

    fun validateSaleForm(form: SaleFormState, availableStockMilli: Long?): SaleValidationResult {
        val productErr = if (form.productId == null || form.productId <= 0L) {
            InventoryFormError.PRODUCT_REQUIRED
        } else null

        val qtyMilli = parseQuantityToMilli(form.quantityInput)
        val qtyErr = when {
            form.quantityInput.isBlank() -> InventoryFormError.QUANTITY_REQUIRED
            qtyMilli == null || qtyMilli <= 0L -> InventoryFormError.QUANTITY_INVALID
            availableStockMilli != null && qtyMilli > availableStockMilli -> InventoryFormError.INSUFFICIENT_STOCK
            else -> null
        }

        val pricePaisa = CurrencyUtils.parseAmountToPaisa(form.unitSalePriceInput)
        val priceErr = if (pricePaisa == null || pricePaisa <= 0L) {
            InventoryFormError.PRICE_INVALID
        } else null

        val customerErr = if (form.paymentMethod == PaymentMethod.CREDIT && (form.customerId == null || form.customerId <= 0L)) {
            InventoryFormError.CUSTOMER_REQUIRED_FOR_CREDIT
        } else null

        val dateErr = if (form.dateEpochMillis <= 0L) InventoryFormError.DATE_INVALID else null

        return if (productErr != null || qtyErr != null || priceErr != null || customerErr != null || dateErr != null) {
            SaleValidationResult.Invalid(
                productError = productErr,
                quantityError = qtyErr,
                priceError = priceErr,
                customerError = customerErr,
                dateError = dateErr
            )
        } else {
            SaleValidationResult.Valid(
                productId = form.productId!!,
                quantityMilli = qtyMilli!!,
                unitSalePricePaisa = pricePaisa!!,
                totalAmountPaisa = computeLineTotalPaisa(qtyMilli, pricePaisa),
                dateEpochMillis = form.dateEpochMillis
            )
        }
    }

    fun validateAdjustmentForm(form: StockAdjustmentFormState): AdjustmentValidationResult {
        val qtyMilli = parseQuantityToMilli(form.quantityInput)
        val err = when {
            form.quantityInput.isBlank() -> InventoryFormError.QUANTITY_REQUIRED
            qtyMilli == null || qtyMilli <= 0L -> InventoryFormError.QUANTITY_INVALID
            !form.isIncrease && qtyMilli > form.currentStockMilli -> InventoryFormError.INSUFFICIENT_STOCK
            else -> null
        }
        return if (err != null) {
            AdjustmentValidationResult.Invalid(err)
        } else {
            AdjustmentValidationResult.Valid(qtyMilli!!)
        }
    }
}

sealed interface ProductValidationResult {
    data class Valid(
        val name: String,
        val sku: String,
        val category: String,
        val description: String,
        val unit: com.example.model.ProductUnit,
        val purchasePricePaisa: Long,
        val sellingPricePaisa: Long,
        val initialStockMilli: Long,
        val lowStockThresholdMilli: Long
    ) : ProductValidationResult

    data class Invalid(
        val nameError: InventoryFormError? = null,
        val purchasePriceError: InventoryFormError? = null,
        val sellingPriceError: InventoryFormError? = null,
        val stockError: InventoryFormError? = null,
        val thresholdError: InventoryFormError? = null
    ) : ProductValidationResult
}

sealed interface PurchaseValidationResult {
    data class Valid(
        val productId: Long,
        val quantityMilli: Long,
        val unitPricePaisa: Long,
        val totalPaisa: Long,
        val dateEpochMillis: Long
    ) : PurchaseValidationResult

    data class Invalid(
        val productError: InventoryFormError? = null,
        val quantityError: InventoryFormError? = null,
        val priceError: InventoryFormError? = null,
        val supplierError: InventoryFormError? = null,
        val dateError: InventoryFormError? = null
    ) : PurchaseValidationResult
}

sealed interface SaleValidationResult {
    data class Valid(
        val productId: Long,
        val quantityMilli: Long,
        val unitSalePricePaisa: Long,
        val totalAmountPaisa: Long,
        val dateEpochMillis: Long
    ) : SaleValidationResult

    data class Invalid(
        val productError: InventoryFormError? = null,
        val quantityError: InventoryFormError? = null,
        val priceError: InventoryFormError? = null,
        val customerError: InventoryFormError? = null,
        val dateError: InventoryFormError? = null
    ) : SaleValidationResult
}

sealed interface AdjustmentValidationResult {
    data class Valid(val quantityMilli: Long) : AdjustmentValidationResult
    data class Invalid(val quantityError: InventoryFormError) : AdjustmentValidationResult
}
