package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "products",
    indices = [Index(value = ["syncId"], unique = true)]
)
data class ProductEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val name: String,
    val sku: String = "",
    val category: String = "",
    val description: String = "",
    val unit: String = "PIECE",
    val purchasePricePaisa: Long = 0L,
    val sellingPricePaisa: Long = 0L,
    val stockQuantityMilli: Long = 0L,
    val lowStockThresholdMilli: Long = 5_000L,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val syncId: String = SyncIds.newId("prd")
)

@Entity(
    tableName = "inventory_purchases",
    foreignKeys = [
        ForeignKey(
            entity = ProductEntity::class,
            parentColumns = ["id"],
            childColumns = ["productId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = PartyEntity::class,
            parentColumns = ["id"],
            childColumns = ["supplierId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = TransactionEntity::class,
            parentColumns = ["id"],
            childColumns = ["cashTransactionId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = PartyTransactionEntity::class,
            parentColumns = ["id"],
            childColumns = ["partyTransactionId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["productId"]),
        Index(value = ["supplierId"]),
        Index(value = ["cashTransactionId"], unique = true),
        Index(value = ["partyTransactionId"], unique = true),
        Index(value = ["syncId"], unique = true)
    ]
)
data class InventoryPurchaseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val productId: Long,
    val supplierId: Long? = null,
    val supplierName: String = "",
    val quantityMilli: Long,
    val unitPricePaisa: Long,
    val totalPaisa: Long,
    val paymentMethod: String = "CASH",
    val cashTransactionId: Long? = null,
    val partyTransactionId: Long? = null,
    val dateEpochMillis: Long,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val syncId: String = SyncIds.newId("pur"),
    val updatedAtMillis: Long = createdAt
)

@Entity(
    tableName = "inventory_sales",
    foreignKeys = [
        ForeignKey(
            entity = ProductEntity::class,
            parentColumns = ["id"],
            childColumns = ["productId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = PartyEntity::class,
            parentColumns = ["id"],
            childColumns = ["customerId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = TransactionEntity::class,
            parentColumns = ["id"],
            childColumns = ["cashTransactionId"],
            onDelete = ForeignKey.SET_NULL
        ),
        ForeignKey(
            entity = PartyTransactionEntity::class,
            parentColumns = ["id"],
            childColumns = ["partyTransactionId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["productId"]),
        Index(value = ["customerId"]),
        Index(value = ["cashTransactionId"], unique = true),
        Index(value = ["partyTransactionId"], unique = true),
        Index(value = ["syncId"], unique = true)
    ]
)
data class InventorySaleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val productId: Long,
    val customerId: Long? = null,
    val customerName: String = "",
    val quantityMilli: Long,
    val unitSalePricePaisa: Long,
    val unitCostPaisa: Long,
    val totalAmountPaisa: Long,
    val cogsPaisa: Long,
    val paymentMethod: String = "CASH",
    val cashTransactionId: Long? = null,
    val partyTransactionId: Long? = null,
    val dateEpochMillis: Long,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val syncId: String = SyncIds.newId("sal"),
    val updatedAtMillis: Long = createdAt
)

@Entity(
    tableName = "stock_movements",
    foreignKeys = [
        ForeignKey(
            entity = ProductEntity::class,
            parentColumns = ["id"],
            childColumns = ["productId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["productId"]),
        Index(value = ["syncId"], unique = true)
    ]
)
data class StockMovementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val productId: Long,
    val movementType: String,
    val quantityDeltaMilli: Long,
    val resultingStockMilli: Long,
    val unitCostPaisa: Long,
    val referenceId: Long? = null,
    val note: String = "",
    val dateEpochMillis: Long,
    val createdAt: Long = System.currentTimeMillis(),
    val syncId: String = SyncIds.newId("mov"),
    val updatedAtMillis: Long = createdAt
)
