package com.example.model

enum class DueStatus {
    UNPAID,
    PARTIAL,
    PAID
}

enum class DueManagementTab {
    TRACKER,
    CUSTOMERS,
    SUPPLIERS,
    BY_DATE
}

enum class DuePartyScope {
    ALL,
    CUSTOMER,
    SUPPLIER
}

enum class DueStatusFilter {
    ALL,
    UNPAID,
    PARTIAL,
    PAID,
    OVERDUE
}

enum class DueDateFilter {
    ALL,
    OVERDUE,
    TODAY,
    NEXT_7_DAYS,
    THIS_MONTH
}

data class DueFilterState(
    val partyScope: DuePartyScope = DuePartyScope.ALL,
    val statusFilter: DueStatusFilter = DueStatusFilter.ALL,
    val dateFilter: DueDateFilter = DueDateFilter.ALL,
    val searchQuery: String = ""
)

/**
 * Single derived due item mapped directly from a Room party_transactions row
 * (OPENING_DUE, CREDIT_SALE, OPENING_PAYABLE, or CREDIT_PURCHASE) using FIFO
 * payment settlement per party so payments and dues are never double-counted.
 */
data class DueItem(
    val entryId: Long,
    val partyId: Long,
    val partyName: String,
    val partyPhone: String,
    val partyType: PartyType,
    val entryType: PartyEntryType,
    val originalAmountPaisa: Long,
    val paidAmountPaisa: Long,
    val remainingPaisa: Long,
    val status: DueStatus,
    val createdDateMillis: Long,
    val dueDateEpochMillis: Long?,
    val isOverdue: Boolean,
    val daysOverdue: Int,
    val note: String
)

data class DueDashboardSummary(
    val totalCustomerReceivablesPaisa: Long = 0L,
    val totalSupplierPayablesPaisa: Long = 0L,
    val totalOverduePaisa: Long = 0L,
    val overdueReceivablesPaisa: Long = 0L,
    val overduePayablesPaisa: Long = 0L,
    val overdueCount: Int = 0,
    val unpaidCount: Int = 0,
    val partialCount: Int = 0,
    val paidCount: Int = 0
)

data class PartyOutstandingReportRow(
    val partyId: Long,
    val partyName: String,
    val partyPhone: String,
    val partyType: PartyType,
    val totalBilledPaisa: Long,
    val totalPaidPaisa: Long,
    val outstandingPaisa: Long,
    val overduePaisa: Long,
    val openItemCount: Int,
    val overdueItemCount: Int,
    val earliestOpenDueDateMillis: Long?,
    val status: DueStatus
)

data class DateDueSummaryRow(
    val dateKey: String,
    val dateEpochMillis: Long?,
    val receivableRemainingPaisa: Long,
    val payableRemainingPaisa: Long,
    val totalOriginalPaisa: Long,
    val totalRemainingPaisa: Long,
    val itemCount: Int,
    val overdueCount: Int,
    val isOverdue: Boolean
)

data class DueOverview(
    val summary: DueDashboardSummary = DueDashboardSummary(),
    val items: List<DueItem> = emptyList(),
    val customerReport: List<PartyOutstandingReportRow> = emptyList(),
    val supplierReport: List<PartyOutstandingReportRow> = emptyList(),
    val dateSummary: List<DateDueSummaryRow> = emptyList()
)
