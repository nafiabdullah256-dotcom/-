package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "parties",
    indices = [Index(value = ["syncId"], unique = true)]
)
data class PartyEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val type: String, // CUSTOMER or SUPPLIER
    val name: String,
    val phone: String,
    val openingBalancePaisa: Long = 0L,
    val createdAt: Long = System.currentTimeMillis(),
    val syncId: String = SyncIds.newId("pty"),
    val updatedAtMillis: Long = createdAt
)

@Entity(
    tableName = "party_transactions",
    foreignKeys = [
        ForeignKey(
            entity = PartyEntity::class,
            parentColumns = ["id"],
            childColumns = ["partyId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = TransactionEntity::class,
            parentColumns = ["id"],
            childColumns = ["cashTransactionId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["partyId"]),
        Index(value = ["cashTransactionId"], unique = true),
        Index(value = ["syncId"], unique = true)
    ]
)
data class PartyTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val partyId: Long,
    val entryType: String, // OPENING_DUE, CREDIT_SALE, PAYMENT_RECEIVED, OPENING_PAYABLE, CREDIT_PURCHASE, PAYMENT_MADE
    val amountPaisa: Long,
    val dateEpochMillis: Long,
    val note: String = "",
    val cashTransactionId: Long? = null,
    val dueDateEpochMillis: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val syncId: String = SyncIds.newId("ptx"),
    val updatedAtMillis: Long = createdAt
)
