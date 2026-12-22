package com.example.model

enum class PartyType {
    CUSTOMER,
    SUPPLIER
}

enum class PartyEntryType {
    OPENING_DUE,
    CREDIT_SALE,
    PAYMENT_RECEIVED,
    OPENING_PAYABLE,
    CREDIT_PURCHASE,
    PAYMENT_MADE;

    fun isPayment(): Boolean = this == PAYMENT_RECEIVED || this == PAYMENT_MADE

    fun isAddition(): Boolean = !isPayment()

    fun isOpening(): Boolean = this == OPENING_DUE || this == OPENING_PAYABLE
}

data class PartyTransaction(
    val id: Long = 0L,
    val partyId: Long,
    val entryType: PartyEntryType,
    val amountPaisa: Long,
    val dateEpochMillis: Long,
    val note: String = "",
    val cashTransactionId: Long? = null,
    val dueDateEpochMillis: Long? = null
)

data class PartyRecord(
    val id: Long = 0L,
    val type: PartyType,
    val name: String,
    val phone: String,
    val openingBalancePaisa: Long = 0L,
    val createdAt: Long = System.currentTimeMillis(),
    val outstandingBalancePaisa: Long = 0L,
    val totalBilledPaisa: Long = 0L,
    val totalPaidPaisa: Long = 0L,
    val entryCount: Int = 0,
    val lastActivityMillis: Long = createdAt
)

data class PartySummary(
    val totalReceivablesPaisa: Long = 0L,
    val totalPayablesPaisa: Long = 0L,
    val customerCount: Int = 0,
    val supplierCount: Int = 0,
    val activeReceivableCount: Int = 0,
    val activePayableCount: Int = 0
)

enum class PartyFormError {
    NAME_REQUIRED,
    PHONE_REQUIRED,
    PHONE_INVALID,
    OPENING_BALANCE_INVALID,
    AMOUNT_REQUIRED,
    AMOUNT_INVALID,
    AMOUNT_EXCEEDS_DUE,
    DATE_INVALID
}

data class PartyFormState(
    val editingPartyId: Long? = null,
    val type: PartyType = PartyType.CUSTOMER,
    val name: String = "",
    val phone: String = "",
    val openingBalanceInput: String = "",
    val openingDueDateEpochMillis: Long? = null,
    val nameError: PartyFormError? = null,
    val phoneError: PartyFormError? = null,
    val openingBalanceError: PartyFormError? = null
)

data class PartyPaymentFormState(
    val partyId: Long,
    val partyName: String,
    val partyType: PartyType,
    val entryType: PartyEntryType,
    val currentOutstandingPaisa: Long,
    val amountInput: String = "",
    val dateEpochMillis: Long = System.currentTimeMillis(),
    val note: String = "",
    val dueDateEpochMillis: Long? = null,
    val alsoRecordInCashLedger: Boolean = false,
    val amountError: PartyFormError? = null,
    val dateError: PartyFormError? = null
)
