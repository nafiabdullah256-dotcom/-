package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "business_transactions",
    indices = [Index(value = ["syncId"], unique = true)]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val type: String,
    val amountPaisa: Long,
    val categoryKey: String,
    val dateEpochMillis: Long,
    val description: String,
    val partyName: String,
    val paymentMethod: String,
    val referenceCode: String,
    val createdAt: Long = System.currentTimeMillis(),
    val syncId: String = SyncIds.newId("tx"),
    val updatedAtMillis: Long = createdAt
)
