package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface PartyDao {

    @Query("SELECT * FROM parties ORDER BY name COLLATE NOCASE ASC, id ASC")
    fun observeAllParties(): Flow<List<PartyEntity>>

    @Query("SELECT * FROM party_transactions ORDER BY dateEpochMillis DESC, id DESC")
    fun observeAllPartyTransactions(): Flow<List<PartyTransactionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertParty(entity: PartyEntity): Long

    @Update
    suspend fun updateParty(entity: PartyEntity)

    @Query("SELECT * FROM parties WHERE id = :partyId LIMIT 1")
    suspend fun getPartyById(partyId: Long): PartyEntity?

    @Query("DELETE FROM parties WHERE id = :partyId")
    suspend fun deletePartyById(partyId: Long)

    @Query("SELECT COUNT(*) FROM parties")
    suspend fun countParties(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPartyTransaction(entity: PartyTransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPartyTransactions(entities: List<PartyTransactionEntity>)

    @Query("SELECT * FROM party_transactions WHERE id = :entryId LIMIT 1")
    suspend fun getPartyTransactionById(entryId: Long): PartyTransactionEntity?

    @Query("DELETE FROM party_transactions WHERE id = :entryId")
    suspend fun deletePartyTransactionById(entryId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCashTransactionInternal(entity: TransactionEntity): Long

    @Query("DELETE FROM business_transactions WHERE id = :cashTransactionId")
    suspend fun deleteCashTransactionByIdInternal(cashTransactionId: Long)

    @Transaction
    suspend fun insertPaymentWithCashSync(
        partyTx: PartyTransactionEntity,
        cashTx: TransactionEntity
    ): Long {
        val cashId = insertCashTransactionInternal(cashTx)
        return insertPartyTransaction(partyTx.copy(cashTransactionId = cashId))
    }

    @Transaction
    suspend fun deletePartyTransactionWithLinkedCash(entryId: Long): Long? {
        val existing = getPartyTransactionById(entryId) ?: return null
        val linkedCashId = existing.cashTransactionId
        deletePartyTransactionById(entryId)
        if (linkedCashId != null && linkedCashId > 0L) {
            deleteCashTransactionByIdInternal(linkedCashId)
        }
        return linkedCashId
    }

    @Transaction
    suspend fun insertPartyWithOpening(
        party: PartyEntity,
        openingEntryType: String,
        openingNote: String,
        openingDueDateEpochMillis: Long? = null
    ): Long {
        val id = insertParty(party)
        if (party.openingBalancePaisa > 0L) {
            insertPartyTransaction(
                PartyTransactionEntity(
                    partyId = id,
                    entryType = openingEntryType,
                    amountPaisa = party.openingBalancePaisa,
                    dateEpochMillis = party.createdAt,
                    note = openingNote,
                    dueDateEpochMillis = openingDueDateEpochMillis
                )
            )
        }
        return id
    }
}
