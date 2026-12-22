package com.example.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import java.util.UUID

object SyncIds {
    fun newId(prefix: String): String {
        val compact = UUID.randomUUID().toString().replace("-", "").take(16)
        return "${prefix}_$compact"
    }
}

enum class SyncEntityType(val collectionName: String) {
    TRANSACTION("transactions"),
    PARTY("parties"),
    PARTY_TRANSACTION("party_transactions"),
    PRODUCT("products"),
    PURCHASE("inventory_purchases"),
    SALE("inventory_sales"),
    STOCK_MOVEMENT("stock_movements")
}

@Entity(tableName = "sync_tombstones")
data class SyncTombstoneEntity(
    @PrimaryKey val syncId: String,
    val entityType: String,
    val deletedAtMillis: Long,
    val synced: Boolean = false
)

@Dao
interface SyncDao {

    @Query("SELECT * FROM sync_tombstones")
    suspend fun getAllTombstones(): List<SyncTombstoneEntity>

    @Query("SELECT * FROM sync_tombstones WHERE synced = 0")
    suspend fun getPendingTombstones(): List<SyncTombstoneEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTombstone(tombstone: SyncTombstoneEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTombstones(tombstones: List<SyncTombstoneEntity>)

    @Query("UPDATE sync_tombstones SET synced = 1 WHERE syncId = :syncId")
    suspend fun markTombstoneSynced(syncId: String)

    @Query("DELETE FROM sync_tombstones WHERE syncId = :syncId")
    suspend fun deleteTombstone(syncId: String)

    @Query("SELECT COUNT(*) FROM sync_tombstones WHERE synced = 0")
    suspend fun countPendingTombstones(): Int

    // Bulk getters for sync engine
    @Query("SELECT * FROM business_transactions")
    suspend fun getAllTransactions(): List<TransactionEntity>

    @Query("SELECT * FROM business_transactions WHERE syncId = :syncId LIMIT 1")
    suspend fun getTransactionBySyncId(syncId: String): TransactionEntity?

    @Query("SELECT * FROM business_transactions WHERE id = :id LIMIT 1")
    suspend fun getTransactionById(id: Long): TransactionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTransaction(entity: TransactionEntity): Long

    @Query("DELETE FROM business_transactions WHERE syncId = :syncId")
    suspend fun deleteTransactionBySyncId(syncId: String)

    @Query("SELECT * FROM parties")
    suspend fun getAllParties(): List<PartyEntity>

    @Query("SELECT * FROM parties WHERE syncId = :syncId LIMIT 1")
    suspend fun getPartyBySyncId(syncId: String): PartyEntity?

    @Query("SELECT * FROM parties WHERE id = :id LIMIT 1")
    suspend fun getPartyById(id: Long): PartyEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertParty(entity: PartyEntity): Long

    @Query("DELETE FROM parties WHERE syncId = :syncId")
    suspend fun deletePartyBySyncId(syncId: String)

    @Query("SELECT * FROM party_transactions")
    suspend fun getAllPartyTransactions(): List<PartyTransactionEntity>

    @Query("SELECT * FROM party_transactions WHERE partyId = :partyId")
    suspend fun getPartyTransactionsByPartyId(partyId: Long): List<PartyTransactionEntity>

    @Query("SELECT * FROM party_transactions WHERE syncId = :syncId LIMIT 1")
    suspend fun getPartyTransactionBySyncId(syncId: String): PartyTransactionEntity?

    @Query("SELECT * FROM party_transactions WHERE id = :id LIMIT 1")
    suspend fun getPartyTransactionById(id: Long): PartyTransactionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPartyTransaction(entity: PartyTransactionEntity): Long

    @Query("DELETE FROM party_transactions WHERE syncId = :syncId")
    suspend fun deletePartyTransactionBySyncId(syncId: String)

    @Query("SELECT * FROM products")
    suspend fun getAllProducts(): List<ProductEntity>

    @Query("SELECT * FROM products WHERE syncId = :syncId LIMIT 1")
    suspend fun getProductBySyncId(syncId: String): ProductEntity?

    @Query("SELECT * FROM products WHERE id = :id LIMIT 1")
    suspend fun getProductById(id: Long): ProductEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProduct(entity: ProductEntity): Long

    @Query("DELETE FROM products WHERE syncId = :syncId")
    suspend fun deleteProductBySyncId(syncId: String)

    @Query("SELECT * FROM inventory_purchases")
    suspend fun getAllPurchases(): List<InventoryPurchaseEntity>

    @Query("SELECT * FROM inventory_purchases WHERE productId = :productId")
    suspend fun getPurchasesByProductId(productId: Long): List<InventoryPurchaseEntity>

    @Query("SELECT * FROM inventory_purchases WHERE syncId = :syncId LIMIT 1")
    suspend fun getPurchaseBySyncId(syncId: String): InventoryPurchaseEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPurchase(entity: InventoryPurchaseEntity): Long

    @Query("DELETE FROM inventory_purchases WHERE syncId = :syncId")
    suspend fun deletePurchaseBySyncId(syncId: String)

    @Query("SELECT * FROM inventory_sales")
    suspend fun getAllSales(): List<InventorySaleEntity>

    @Query("SELECT * FROM inventory_sales WHERE productId = :productId")
    suspend fun getSalesByProductId(productId: Long): List<InventorySaleEntity>

    @Query("SELECT * FROM inventory_sales WHERE syncId = :syncId LIMIT 1")
    suspend fun getSaleBySyncId(syncId: String): InventorySaleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSale(entity: InventorySaleEntity): Long

    @Query("DELETE FROM inventory_sales WHERE syncId = :syncId")
    suspend fun deleteSaleBySyncId(syncId: String)

    @Query("SELECT * FROM stock_movements")
    suspend fun getAllStockMovements(): List<StockMovementEntity>

    @Query("SELECT * FROM stock_movements WHERE productId = :productId")
    suspend fun getStockMovementsByProductId(productId: Long): List<StockMovementEntity>

    @Query("SELECT * FROM stock_movements WHERE syncId = :syncId LIMIT 1")
    suspend fun getStockMovementBySyncId(syncId: String): StockMovementEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStockMovement(entity: StockMovementEntity): Long

    @Query("DELETE FROM stock_movements WHERE syncId = :syncId")
    suspend fun deleteStockMovementBySyncId(syncId: String)
}
