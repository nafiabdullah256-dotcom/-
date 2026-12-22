package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.example.domain.InventoryCalculator
import com.example.model.InventoryOperationResult
import com.example.model.PaymentMethod
import com.example.model.StockMovementType
import kotlinx.coroutines.flow.Flow

@Dao
interface InventoryDao {

    @Query("SELECT * FROM products ORDER BY name COLLATE NOCASE ASC, id ASC")
    fun observeAllProducts(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE id = :productId LIMIT 1")
    suspend fun getProductById(productId: Long): ProductEntity?

    @Query("SELECT * FROM inventory_purchases ORDER BY dateEpochMillis DESC, id DESC")
    fun observeAllPurchases(): Flow<List<InventoryPurchaseEntity>>

    @Query("SELECT * FROM inventory_sales ORDER BY dateEpochMillis DESC, id DESC")
    fun observeAllSales(): Flow<List<InventorySaleEntity>>

    @Query("SELECT * FROM stock_movements ORDER BY dateEpochMillis DESC, id DESC")
    fun observeAllStockMovements(): Flow<List<StockMovementEntity>>

    @Query("SELECT COUNT(*) FROM products")
    suspend fun countProducts(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduct(entity: ProductEntity): Long

    @Update
    suspend fun updateProduct(entity: ProductEntity)

    @Query("DELETE FROM products WHERE id = :productId")
    suspend fun deleteProductById(productId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPurchase(entity: InventoryPurchaseEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSale(entity: InventorySaleEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStockMovement(entity: StockMovementEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCashTransactionInternal(entity: TransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPartyTransactionInternal(entity: PartyTransactionEntity): Long

    @Transaction
    suspend fun insertProductWithInitialStock(
        product: ProductEntity,
        initialStockNote: String
    ): Long {
        val productId = insertProduct(product)
        if (product.stockQuantityMilli > 0L) {
            insertStockMovement(
                StockMovementEntity(
                    productId = productId,
                    movementType = StockMovementType.INITIAL_STOCK.name,
                    quantityDeltaMilli = product.stockQuantityMilli,
                    resultingStockMilli = product.stockQuantityMilli,
                    unitCostPaisa = product.purchasePricePaisa,
                    referenceId = productId,
                    note = initialStockNote,
                    dateEpochMillis = product.createdAt,
                    createdAt = product.createdAt
                )
            )
        }
        return productId
    }

    @Transaction
    suspend fun recordPurchaseAtomically(
        productId: Long,
        supplierId: Long?,
        supplierName: String,
        quantityMilli: Long,
        unitPricePaisa: Long,
        totalPaisa: Long,
        paymentMethod: PaymentMethod,
        dateEpochMillis: Long,
        dueDateEpochMillis: Long?,
        note: String,
        cashDescription: String,
        cashRefCode: String
    ): InventoryOperationResult {
        val product = getProductById(productId) ?: return InventoryOperationResult.ProductNotFound

        val newAvgCost = InventoryCalculator.computeWeightedAverageCostPaisa(
            existingQtyMilli = product.stockQuantityMilli,
            existingUnitCostPaisa = product.purchasePricePaisa,
            addedQtyMilli = quantityMilli,
            purchaseUnitPricePaisa = unitPricePaisa
        )
        val newStockMilli = product.stockQuantityMilli + quantityMilli

        var cashTxId: Long? = null
        var partyTxId: Long? = null

        if (paymentMethod == PaymentMethod.CREDIT) {
            if (supplierId != null && supplierId > 0L) {
                partyTxId = insertPartyTransactionInternal(
                    PartyTransactionEntity(
                        partyId = supplierId,
                        entryType = "CREDIT_PURCHASE",
                        amountPaisa = totalPaisa,
                        dateEpochMillis = dateEpochMillis,
                        note = note.ifBlank { cashDescription },
                        dueDateEpochMillis = dueDateEpochMillis
                    )
                )
            }
        } else {
            // Cash/Bank/bKash/Nagad stock purchase recorded in Business Ledger with
            // categoryKey = "inventory_purchase" so Cash Outflow increases WITHOUT
            // treating unsold inventory as an immediate Operating Expense.
            cashTxId = insertCashTransactionInternal(
                TransactionEntity(
                    type = "EXPENSE",
                    amountPaisa = totalPaisa,
                    categoryKey = "inventory_purchase",
                    dateEpochMillis = dateEpochMillis,
                    description = cashDescription,
                    partyName = supplierName,
                    paymentMethod = paymentMethod.name,
                    referenceCode = cashRefCode
                )
            )
        }

        val purchaseId = insertPurchase(
            InventoryPurchaseEntity(
                productId = productId,
                supplierId = supplierId?.takeIf { it > 0L },
                supplierName = supplierName,
                quantityMilli = quantityMilli,
                unitPricePaisa = unitPricePaisa,
                totalPaisa = totalPaisa,
                paymentMethod = paymentMethod.name,
                cashTransactionId = cashTxId,
                partyTransactionId = partyTxId,
                dateEpochMillis = dateEpochMillis,
                note = note
            )
        )

        updateProduct(
            product.copy(
                purchasePricePaisa = newAvgCost,
                stockQuantityMilli = newStockMilli,
                updatedAt = System.currentTimeMillis()
            )
        )

        insertStockMovement(
            StockMovementEntity(
                productId = productId,
                movementType = StockMovementType.PURCHASE.name,
                quantityDeltaMilli = quantityMilli,
                resultingStockMilli = newStockMilli,
                unitCostPaisa = unitPricePaisa,
                referenceId = purchaseId,
                note = note,
                dateEpochMillis = dateEpochMillis
            )
        )

        return InventoryOperationResult.Success(purchaseId)
    }

    @Transaction
    suspend fun recordSaleAtomically(
        productId: Long,
        customerId: Long?,
        customerName: String,
        quantityMilli: Long,
        unitSalePricePaisa: Long,
        totalAmountPaisa: Long,
        paymentMethod: PaymentMethod,
        dateEpochMillis: Long,
        dueDateEpochMillis: Long?,
        note: String,
        cashDescription: String,
        cashRefCode: String
    ): InventoryOperationResult {
        val product = getProductById(productId) ?: return InventoryOperationResult.ProductNotFound

        // Strict atomic guard: never allow selling more than live available stock.
        if (quantityMilli > product.stockQuantityMilli) {
            return InventoryOperationResult.InsufficientStock(product.stockQuantityMilli)
        }

        val unitCostPaisa = product.purchasePricePaisa
        val cogsPaisa = InventoryCalculator.computeLineTotalPaisa(quantityMilli, unitCostPaisa)
        val newStockMilli = product.stockQuantityMilli - quantityMilli

        var cashTxId: Long? = null
        var partyTxId: Long? = null

        if (paymentMethod == PaymentMethod.CREDIT) {
            if (customerId != null && customerId > 0L) {
                partyTxId = insertPartyTransactionInternal(
                    PartyTransactionEntity(
                        partyId = customerId,
                        entryType = "CREDIT_SALE",
                        amountPaisa = totalAmountPaisa,
                        dateEpochMillis = dateEpochMillis,
                        note = note.ifBlank { cashDescription },
                        dueDateEpochMillis = dueDateEpochMillis
                    )
                )
            }
        } else {
            cashTxId = insertCashTransactionInternal(
                TransactionEntity(
                    type = "INCOME",
                    amountPaisa = totalAmountPaisa,
                    categoryKey = "inventory_sale",
                    dateEpochMillis = dateEpochMillis,
                    description = cashDescription,
                    partyName = customerName,
                    paymentMethod = paymentMethod.name,
                    referenceCode = cashRefCode
                )
            )
        }

        val saleId = insertSale(
            InventorySaleEntity(
                productId = productId,
                customerId = customerId?.takeIf { it > 0L },
                customerName = customerName,
                quantityMilli = quantityMilli,
                unitSalePricePaisa = unitSalePricePaisa,
                unitCostPaisa = unitCostPaisa,
                totalAmountPaisa = totalAmountPaisa,
                cogsPaisa = cogsPaisa,
                paymentMethod = paymentMethod.name,
                cashTransactionId = cashTxId,
                partyTransactionId = partyTxId,
                dateEpochMillis = dateEpochMillis,
                note = note
            )
        )

        updateProduct(
            product.copy(
                stockQuantityMilli = newStockMilli,
                updatedAt = System.currentTimeMillis()
            )
        )

        insertStockMovement(
            StockMovementEntity(
                productId = productId,
                movementType = StockMovementType.SALE.name,
                quantityDeltaMilli = -quantityMilli,
                resultingStockMilli = newStockMilli,
                unitCostPaisa = unitCostPaisa,
                referenceId = saleId,
                note = note,
                dateEpochMillis = dateEpochMillis
            )
        )

        return InventoryOperationResult.Success(saleId)
    }

    @Transaction
    suspend fun adjustStockAtomically(
        productId: Long,
        isIncrease: Boolean,
        quantityMilli: Long,
        note: String,
        dateEpochMillis: Long
    ): InventoryOperationResult {
        val product = getProductById(productId) ?: return InventoryOperationResult.ProductNotFound
        if (!isIncrease && quantityMilli > product.stockQuantityMilli) {
            return InventoryOperationResult.InsufficientStock(product.stockQuantityMilli)
        }

        val delta = if (isIncrease) quantityMilli else -quantityMilli
        val newStockMilli = product.stockQuantityMilli + delta

        updateProduct(
            product.copy(
                stockQuantityMilli = newStockMilli,
                updatedAt = System.currentTimeMillis()
            )
        )

        val movementId = insertStockMovement(
            StockMovementEntity(
                productId = productId,
                movementType = if (isIncrease) StockMovementType.ADJUST_IN.name else StockMovementType.ADJUST_OUT.name,
                quantityDeltaMilli = delta,
                resultingStockMilli = newStockMilli,
                unitCostPaisa = product.purchasePricePaisa,
                note = note,
                dateEpochMillis = dateEpochMillis
            )
        )
        return InventoryOperationResult.Success(movementId)
    }
}
