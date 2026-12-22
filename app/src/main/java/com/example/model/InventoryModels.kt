package com.example.model

enum class ProductUnit(val code: String) {
    PIECE("PIECE"),
    KG("KG"),
    GRAM("GRAM"),
    LITER("LITER"),
    BOX("BOX"),
    PACKET("PACKET"),
    DOZEN("DOZEN"),
    METER("METER");

    companion object {
        fun fromStored(value: String?): ProductUnit {
            return entries.firstOrNull { it.code.equals(value, ignoreCase = true) } ?: PIECE
        }
    }
}

enum class StockStatus {
    IN_STOCK,
    LOW_STOCK,
    OUT_OF_STOCK
}

enum class StockMovementType {
    INITIAL_STOCK,
    PURCHASE,
    SALE,
    ADJUST_IN,
    ADJUST_OUT;

    companion object {
        fun fromStored(value: String?): StockMovementType {
            return entries.firstOrNull { it.name.equals(value, ignoreCase = true) } ?: ADJUST_IN
        }
    }
}

enum class InventoryTab {
    PRODUCTS,
    PURCHASES,
    SALES
}

enum class InventoryProductFilter {
    ALL,
    LOW_STOCK,
    OUT_OF_STOCK
}

data class ProductRecord(
    val id: Long = 0L,
    val name: String,
    val sku: String = "",
    val category: String = "",
    val description: String = "",
    val unit: ProductUnit = ProductUnit.PIECE,
    val purchasePricePaisa: Long = 0L,
    val sellingPricePaisa: Long = 0L,
    val stockQuantityMilli: Long = 0L,
    val lowStockThresholdMilli: Long = 5_000L,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) {
    val stockStatus: StockStatus
        get() = when {
            stockQuantityMilli <= 0L -> StockStatus.OUT_OF_STOCK
            lowStockThresholdMilli > 0L && stockQuantityMilli <= lowStockThresholdMilli -> StockStatus.LOW_STOCK
            else -> StockStatus.IN_STOCK
        }
}

data class InventoryPurchaseRecord(
    val id: Long = 0L,
    val productId: Long,
    val productName: String = "",
    val productUnit: ProductUnit = ProductUnit.PIECE,
    val supplierId: Long? = null,
    val supplierName: String = "",
    val quantityMilli: Long,
    val unitPricePaisa: Long,
    val totalPaisa: Long,
    val paymentMethod: PaymentMethod = PaymentMethod.CASH,
    val cashTransactionId: Long? = null,
    val partyTransactionId: Long? = null,
    val dateEpochMillis: Long,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

data class InventorySaleRecord(
    val id: Long = 0L,
    val productId: Long,
    val productName: String = "",
    val productUnit: ProductUnit = ProductUnit.PIECE,
    val customerId: Long? = null,
    val customerName: String = "",
    val quantityMilli: Long,
    val unitSalePricePaisa: Long,
    val unitCostPaisa: Long,
    val totalAmountPaisa: Long,
    val cogsPaisa: Long,
    val paymentMethod: PaymentMethod = PaymentMethod.CASH,
    val cashTransactionId: Long? = null,
    val partyTransactionId: Long? = null,
    val dateEpochMillis: Long,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
) {
    val grossProfitPaisa: Long
        get() = totalAmountPaisa - cogsPaisa
}

data class StockMovementRecord(
    val id: Long = 0L,
    val productId: Long,
    val movementType: StockMovementType,
    val quantityDeltaMilli: Long,
    val resultingStockMilli: Long,
    val unitCostPaisa: Long,
    val referenceId: Long? = null,
    val note: String = "",
    val dateEpochMillis: Long,
    val createdAt: Long = System.currentTimeMillis()
)

data class InventorySummary(
    val productCount: Int = 0,
    val totalStockValuePaisa: Long = 0L,
    val totalPotentialSalesValuePaisa: Long = 0L,
    val lowStockCount: Int = 0,
    val outOfStockCount: Int = 0,
    val totalSalesRevenuePaisa: Long = 0L,
    val totalCogsPaisa: Long = 0L,
    val totalGrossProfitPaisa: Long = 0L,
    val totalPurchasesPaisa: Long = 0L
)

enum class InventoryFormError {
    PRODUCT_NAME_REQUIRED,
    PRODUCT_REQUIRED,
    PRICE_INVALID,
    QUANTITY_REQUIRED,
    QUANTITY_INVALID,
    INSUFFICIENT_STOCK,
    SUPPLIER_REQUIRED_FOR_CREDIT,
    CUSTOMER_REQUIRED_FOR_CREDIT,
    DATE_INVALID
}

data class ProductFormState(
    val editingProductId: Long? = null,
    val name: String = "",
    val sku: String = "",
    val category: String = "",
    val description: String = "",
    val unit: ProductUnit = ProductUnit.PIECE,
    val purchasePriceInput: String = "",
    val sellingPriceInput: String = "",
    val initialStockInput: String = "0",
    val lowStockThresholdInput: String = "5",
    val nameError: InventoryFormError? = null,
    val purchasePriceError: InventoryFormError? = null,
    val sellingPriceError: InventoryFormError? = null,
    val stockError: InventoryFormError? = null,
    val thresholdError: InventoryFormError? = null
)

data class PurchaseFormState(
    val productId: Long? = null,
    val supplierId: Long? = null,
    val supplierNameInput: String = "",
    val quantityInput: String = "",
    val unitPriceInput: String = "",
    val paymentMethod: PaymentMethod = PaymentMethod.CASH,
    val dateEpochMillis: Long = System.currentTimeMillis(),
    val dueDateEpochMillis: Long? = null,
    val note: String = "",
    val productError: InventoryFormError? = null,
    val quantityError: InventoryFormError? = null,
    val priceError: InventoryFormError? = null,
    val supplierError: InventoryFormError? = null,
    val dateError: InventoryFormError? = null
)

data class SaleFormState(
    val productId: Long? = null,
    val customerId: Long? = null,
    val customerNameInput: String = "",
    val quantityInput: String = "",
    val unitSalePriceInput: String = "",
    val paymentMethod: PaymentMethod = PaymentMethod.CASH,
    val dateEpochMillis: Long = System.currentTimeMillis(),
    val dueDateEpochMillis: Long? = null,
    val note: String = "",
    val productError: InventoryFormError? = null,
    val quantityError: InventoryFormError? = null,
    val priceError: InventoryFormError? = null,
    val customerError: InventoryFormError? = null,
    val dateError: InventoryFormError? = null
)

data class StockAdjustmentFormState(
    val productId: Long,
    val productName: String,
    val currentStockMilli: Long,
    val productUnit: ProductUnit,
    val isIncrease: Boolean = true,
    val quantityInput: String = "",
    val note: String = "",
    val dateEpochMillis: Long = System.currentTimeMillis(),
    val quantityError: InventoryFormError? = null
)

sealed interface InventoryOperationResult {
    data class Success(val recordId: Long = 0L) : InventoryOperationResult
    data class InsufficientStock(val availableMilli: Long) : InventoryOperationResult
    data object ProductNotFound : InventoryOperationResult
}
