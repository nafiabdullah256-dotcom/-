package com.example.data.local

import com.example.model.InventoryOperationResult
import com.example.model.InventoryPurchaseRecord
import com.example.model.InventorySaleRecord
import com.example.model.PaymentMethod
import com.example.model.ProductRecord
import com.example.model.ProductUnit
import com.example.model.StockMovementRecord
import com.example.model.StockMovementType
import com.example.model.TransactionType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

class InventoryRepository(
    private val dao: InventoryDao,
    private val syncDao: SyncDao? = null
) {
    val allProducts: Flow<List<ProductRecord>> = dao.observeAllProducts().map { list ->
        list.map { it.toDomain() }
    }

    val allPurchases: Flow<List<InventoryPurchaseRecord>> = combine(
        dao.observeAllPurchases(),
        dao.observeAllProducts()
    ) { purchases, products ->
        val productMap = products.associateBy { it.id }
        purchases.map { entity ->
            val p = productMap[entity.productId]
            entity.toDomain(
                productName = p?.name.orEmpty(),
                productUnit = ProductUnit.fromStored(p?.unit)
            )
        }
    }

    val allSales: Flow<List<InventorySaleRecord>> = combine(
        dao.observeAllSales(),
        dao.observeAllProducts()
    ) { sales, products ->
        val productMap = products.associateBy { it.id }
        sales.map { entity ->
            val p = productMap[entity.productId]
            entity.toDomain(
                productName = p?.name.orEmpty(),
                productUnit = ProductUnit.fromStored(p?.unit)
            )
        }
    }

    val allStockMovements: Flow<List<StockMovementRecord>> = dao.observeAllStockMovements().map { list ->
        list.map { it.toDomain() }
    }

    suspend fun getProductById(productId: Long): ProductRecord? = dao.getProductById(productId)?.toDomain()

    suspend fun createProduct(
        name: String,
        sku: String,
        category: String,
        description: String,
        unit: ProductUnit,
        purchasePricePaisa: Long,
        sellingPricePaisa: Long,
        initialStockMilli: Long,
        lowStockThresholdMilli: Long,
        initialStockNote: String
    ): Long {
        val now = System.currentTimeMillis()
        return dao.insertProductWithInitialStock(
            product = ProductEntity(
                name = name.trim(),
                sku = sku.trim(),
                category = category.trim(),
                description = description.trim(),
                unit = unit.code,
                purchasePricePaisa = purchasePricePaisa,
                sellingPricePaisa = sellingPricePaisa,
                stockQuantityMilli = initialStockMilli,
                lowStockThresholdMilli = lowStockThresholdMilli,
                createdAt = now,
                updatedAt = now
            ),
            initialStockNote = initialStockNote
        )
    }

    suspend fun updateProduct(
        existing: ProductRecord,
        name: String,
        sku: String,
        category: String,
        description: String,
        unit: ProductUnit,
        purchasePricePaisa: Long,
        sellingPricePaisa: Long,
        lowStockThresholdMilli: Long
    ) {
        val live = dao.getProductById(existing.id) ?: return
        dao.updateProduct(
            live.copy(
                name = name.trim(),
                sku = sku.trim(),
                category = category.trim(),
                description = description.trim(),
                unit = unit.code,
                purchasePricePaisa = purchasePricePaisa,
                sellingPricePaisa = sellingPricePaisa,
                lowStockThresholdMilli = lowStockThresholdMilli,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteProductById(productId: Long) {
        val now = System.currentTimeMillis()
        syncDao?.let { sDao ->
            val tombstones = mutableListOf<SyncTombstoneEntity>()
            sDao.getProductById(productId)?.let {
                tombstones.add(SyncTombstoneEntity(it.syncId, SyncEntityType.PRODUCT.name, now, false))
            }
            sDao.getPurchasesByProductId(productId).forEach {
                tombstones.add(SyncTombstoneEntity(it.syncId, SyncEntityType.PURCHASE.name, now, false))
            }
            sDao.getSalesByProductId(productId).forEach {
                tombstones.add(SyncTombstoneEntity(it.syncId, SyncEntityType.SALE.name, now, false))
            }
            sDao.getStockMovementsByProductId(productId).forEach {
                tombstones.add(SyncTombstoneEntity(it.syncId, SyncEntityType.STOCK_MOVEMENT.name, now, false))
            }
            if (tombstones.isNotEmpty()) sDao.upsertTombstones(tombstones)
        }
        dao.deleteProductById(productId)
    }

    suspend fun recordPurchase(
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
        cashDescription: String
    ): InventoryOperationResult {
        return dao.recordPurchaseAtomically(
            productId = productId,
            supplierId = supplierId,
            supplierName = supplierName.trim(),
            quantityMilli = quantityMilli,
            unitPricePaisa = unitPricePaisa,
            totalPaisa = totalPaisa,
            paymentMethod = paymentMethod,
            dateEpochMillis = dateEpochMillis,
            dueDateEpochMillis = dueDateEpochMillis,
            note = note.trim(),
            cashDescription = cashDescription,
            cashRefCode = TransactionRepository.generateReferenceCode(TransactionType.EXPENSE)
        )
    }

    suspend fun recordSale(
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
        cashDescription: String
    ): InventoryOperationResult {
        return dao.recordSaleAtomically(
            productId = productId,
            customerId = customerId,
            customerName = customerName.trim(),
            quantityMilli = quantityMilli,
            unitSalePricePaisa = unitSalePricePaisa,
            totalAmountPaisa = totalAmountPaisa,
            paymentMethod = paymentMethod,
            dateEpochMillis = dateEpochMillis,
            dueDateEpochMillis = dueDateEpochMillis,
            note = note.trim(),
            cashDescription = cashDescription,
            cashRefCode = TransactionRepository.generateReferenceCode(TransactionType.INCOME)
        )
    }

    suspend fun adjustStock(
        productId: Long,
        isIncrease: Boolean,
        quantityMilli: Long,
        note: String,
        dateEpochMillis: Long
    ): InventoryOperationResult {
        return dao.adjustStockAtomically(
            productId = productId,
            isIncrease = isIncrease,
            quantityMilli = quantityMilli,
            note = note.trim(),
            dateEpochMillis = dateEpochMillis
        )
    }

    private fun ProductEntity.toDomain(): ProductRecord = ProductRecord(
        id = id,
        name = name,
        sku = sku,
        category = category,
        description = description,
        unit = ProductUnit.fromStored(unit),
        purchasePricePaisa = purchasePricePaisa,
        sellingPricePaisa = sellingPricePaisa,
        stockQuantityMilli = stockQuantityMilli,
        lowStockThresholdMilli = lowStockThresholdMilli,
        createdAt = createdAt,
        updatedAt = updatedAt
    )

    private fun InventoryPurchaseEntity.toDomain(
        productName: String,
        productUnit: ProductUnit
    ): InventoryPurchaseRecord = InventoryPurchaseRecord(
        id = id,
        productId = productId,
        productName = productName,
        productUnit = productUnit,
        supplierId = supplierId,
        supplierName = supplierName,
        quantityMilli = quantityMilli,
        unitPricePaisa = unitPricePaisa,
        totalPaisa = totalPaisa,
        paymentMethod = runCatching { PaymentMethod.valueOf(paymentMethod) }.getOrDefault(PaymentMethod.CASH),
        cashTransactionId = cashTransactionId,
        partyTransactionId = partyTransactionId,
        dateEpochMillis = dateEpochMillis,
        note = note,
        createdAt = createdAt
    )

    private fun InventorySaleEntity.toDomain(
        productName: String,
        productUnit: ProductUnit
    ): InventorySaleRecord = InventorySaleRecord(
        id = id,
        productId = productId,
        productName = productName,
        productUnit = productUnit,
        customerId = customerId,
        customerName = customerName,
        quantityMilli = quantityMilli,
        unitSalePricePaisa = unitSalePricePaisa,
        unitCostPaisa = unitCostPaisa,
        totalAmountPaisa = totalAmountPaisa,
        cogsPaisa = cogsPaisa,
        paymentMethod = runCatching { PaymentMethod.valueOf(paymentMethod) }.getOrDefault(PaymentMethod.CASH),
        cashTransactionId = cashTransactionId,
        partyTransactionId = partyTransactionId,
        dateEpochMillis = dateEpochMillis,
        note = note,
        createdAt = createdAt
    )

    private fun StockMovementEntity.toDomain(): StockMovementRecord = StockMovementRecord(
        id = id,
        productId = productId,
        movementType = StockMovementType.fromStored(movementType),
        quantityDeltaMilli = quantityDeltaMilli,
        resultingStockMilli = resultingStockMilli,
        unitCostPaisa = unitCostPaisa,
        referenceId = referenceId,
        note = note,
        dateEpochMillis = dateEpochMillis,
        createdAt = createdAt
    )
}
