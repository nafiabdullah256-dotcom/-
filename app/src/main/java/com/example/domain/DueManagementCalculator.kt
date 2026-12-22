package com.example.domain

import com.example.model.DateDueSummaryRow
import com.example.model.DueDashboardSummary
import com.example.model.DueDateFilter
import com.example.model.DueFilterState
import com.example.model.DueItem
import com.example.model.DueOverview
import com.example.model.DuePartyScope
import com.example.model.DueStatus
import com.example.model.DueStatusFilter
import com.example.model.PartyEntryType
import com.example.model.PartyOutstandingReportRow
import com.example.model.PartyRecord
import com.example.model.PartyTransaction
import com.example.model.PartyType
import java.math.BigDecimal
import java.util.Calendar
import java.util.concurrent.TimeUnit

/**
 * Computes Phase 04 Due Management tracking items, FIFO payment allocation,
 * overdue status, dashboard totals, and reports strictly from Room-backed
 * parties and party_transactions. Zero floating-point arithmetic is used.
 */
object DueManagementCalculator {

    private const val UNDATED_KEY = "9999-99-99"

    fun computeOverview(
        parties: List<PartyRecord>,
        transactions: List<PartyTransaction>,
        nowEpochMillis: Long = System.currentTimeMillis()
    ): DueOverview {
        val todayStart = startOfDayMillis(nowEpochMillis)
        val txByParty = transactions.groupBy { it.partyId }
        val allDueItems = mutableListOf<DueItem>()
        val customerReport = mutableListOf<PartyOutstandingReportRow>()
        val supplierReport = mutableListOf<PartyOutstandingReportRow>()

        for (party in parties) {
            val entries = txByParty[party.id].orEmpty()
            val partyDueItems = allocatePartyDueItems(party, entries, todayStart)
            allDueItems.addAll(partyDueItems)

            val reportRow = buildPartyReportRow(party, partyDueItems)
            if (party.type == PartyType.CUSTOMER) {
                customerReport.add(reportRow)
            } else {
                supplierReport.add(reportRow)
            }
        }

        val sortedItems = allDueItems.sortedWith(
            compareBy<DueItem> { it.status == DueStatus.PAID }
                .thenByDescending { it.isOverdue }
                .thenBy { it.dueDateEpochMillis ?: Long.MAX_VALUE }
                .thenByDescending { it.createdDateMillis }
                .thenByDescending { it.entryId }
        )

        val summary = buildDashboardSummary(sortedItems)
        val sortedCustomerReport = customerReport.sortedWith(
            compareByDescending<PartyOutstandingReportRow> { it.overduePaisa > 0L }
                .thenByDescending { it.outstandingPaisa }
                .thenBy { it.partyName.lowercase() }
        )
        val sortedSupplierReport = supplierReport.sortedWith(
            compareByDescending<PartyOutstandingReportRow> { it.overduePaisa > 0L }
                .thenByDescending { it.outstandingPaisa }
                .thenBy { it.partyName.lowercase() }
        )
        val dateSummary = buildDateSummary(sortedItems)

        return DueOverview(
            summary = summary,
            items = sortedItems,
            customerReport = sortedCustomerReport,
            supplierReport = sortedSupplierReport,
            dateSummary = dateSummary
        )
    }

    /**
     * FIFO allocation guarantees that for every party:
     * SUM(item.remainingPaisa) == party.outstandingBalancePaisa
     * with zero double-counting of payments or dues.
     */
    private fun allocatePartyDueItems(
        party: PartyRecord,
        entries: List<PartyTransaction>,
        todayStartMillis: Long
    ): List<DueItem> {
        val dueEntries = entries
            .filter { isMatchingDueEntry(party.type, it.entryType) }
            .sortedWith(compareBy<PartyTransaction> { it.dateEpochMillis }.thenBy { it.id })

        var paymentPool = entries
            .filter { isMatchingPaymentEntry(party.type, it.entryType) }
            .fold(BigDecimal.ZERO) { acc, tx -> acc.add(BigDecimal.valueOf(tx.amountPaisa)) }

        return dueEntries.map { entry ->
            val original = BigDecimal.valueOf(entry.amountPaisa)
            val allocatedPaid = if (paymentPool >= original) original else paymentPool.max(BigDecimal.ZERO)
            paymentPool = paymentPool.subtract(allocatedPaid)
            val remaining = original.subtract(allocatedPaid).max(BigDecimal.ZERO)

            val paidLong = allocatedPaid.longValueExact()
            val remainingLong = remaining.longValueExact()

            val status = when {
                remainingLong == 0L -> DueStatus.PAID
                paidLong > 0L -> DueStatus.PARTIAL
                else -> DueStatus.UNPAID
            }

            val dueMillis = entry.dueDateEpochMillis
            val dueStart = dueMillis?.let { startOfDayMillis(it) }
            val isOverdue = remainingLong > 0L && dueStart != null && dueStart < todayStartMillis
            val daysOverdue = if (isOverdue) {
                TimeUnit.MILLISECONDS.toDays(todayStartMillis - dueStart).toInt().coerceAtLeast(1)
            } else {
                0
            }

            DueItem(
                entryId = entry.id,
                partyId = party.id,
                partyName = party.name,
                partyPhone = party.phone,
                partyType = party.type,
                entryType = entry.entryType,
                originalAmountPaisa = entry.amountPaisa,
                paidAmountPaisa = paidLong,
                remainingPaisa = remainingLong,
                status = status,
                createdDateMillis = entry.dateEpochMillis,
                dueDateEpochMillis = dueMillis,
                isOverdue = isOverdue,
                daysOverdue = daysOverdue,
                note = entry.note
            )
        }
    }

    private fun buildPartyReportRow(
        party: PartyRecord,
        items: List<DueItem>
    ): PartyOutstandingReportRow {
        var billed = BigDecimal.ZERO
        var paid = BigDecimal.ZERO
        var remaining = BigDecimal.ZERO
        var overdue = BigDecimal.ZERO
        var openCount = 0
        var overdueCount = 0
        var earliestDue: Long? = null

        for (item in items) {
            billed = billed.add(BigDecimal.valueOf(item.originalAmountPaisa))
            paid = paid.add(BigDecimal.valueOf(item.paidAmountPaisa))
            if (item.remainingPaisa > 0L) {
                remaining = remaining.add(BigDecimal.valueOf(item.remainingPaisa))
                openCount++
                val due = item.dueDateEpochMillis
                if (due != null && (earliestDue == null || due < earliestDue)) {
                    earliestDue = due
                }
            }
            if (item.isOverdue) {
                overdue = overdue.add(BigDecimal.valueOf(item.remainingPaisa))
                overdueCount++
            }
        }

        val remainingLong = remaining.longValueExact()
        val paidLong = paid.longValueExact()
        val status = when {
            remainingLong == 0L -> DueStatus.PAID
            paidLong > 0L -> DueStatus.PARTIAL
            else -> DueStatus.UNPAID
        }

        return PartyOutstandingReportRow(
            partyId = party.id,
            partyName = party.name,
            partyPhone = party.phone,
            partyType = party.type,
            totalBilledPaisa = billed.longValueExact(),
            totalPaidPaisa = paidLong,
            outstandingPaisa = remainingLong,
            overduePaisa = overdue.longValueExact(),
            openItemCount = openCount,
            overdueItemCount = overdueCount,
            earliestOpenDueDateMillis = earliestDue,
            status = status
        )
    }

    private fun buildDashboardSummary(items: List<DueItem>): DueDashboardSummary {
        var receivables = BigDecimal.ZERO
        var payables = BigDecimal.ZERO
        var overdueReceivables = BigDecimal.ZERO
        var overduePayables = BigDecimal.ZERO
        var overdueCount = 0
        var unpaidCount = 0
        var partialCount = 0
        var paidCount = 0

        for (item in items) {
            val rem = BigDecimal.valueOf(item.remainingPaisa)
            if (item.remainingPaisa > 0L) {
                if (item.partyType == PartyType.CUSTOMER) {
                    receivables = receivables.add(rem)
                } else {
                    payables = payables.add(rem)
                }
            }
            if (item.isOverdue) {
                overdueCount++
                if (item.partyType == PartyType.CUSTOMER) {
                    overdueReceivables = overdueReceivables.add(rem)
                } else {
                    overduePayables = overduePayables.add(rem)
                }
            }
            when (item.status) {
                DueStatus.UNPAID -> unpaidCount++
                DueStatus.PARTIAL -> partialCount++
                DueStatus.PAID -> paidCount++
            }
        }

        val totalOverdue = overdueReceivables.add(overduePayables)
        return DueDashboardSummary(
            totalCustomerReceivablesPaisa = receivables.longValueExact(),
            totalSupplierPayablesPaisa = payables.longValueExact(),
            totalOverduePaisa = totalOverdue.longValueExact(),
            overdueReceivablesPaisa = overdueReceivables.longValueExact(),
            overduePayablesPaisa = overduePayables.longValueExact(),
            overdueCount = overdueCount,
            unpaidCount = unpaidCount,
            partialCount = partialCount,
            paidCount = paidCount
        )
    }

    private fun buildDateSummary(items: List<DueItem>): List<DateDueSummaryRow> {
        val grouped = items.groupBy { item ->
            val millis = item.dueDateEpochMillis
            if (millis == null) UNDATED_KEY else dateKey(millis)
        }

        return grouped.entries.map { (key, groupItems) ->
            var receivableRem = BigDecimal.ZERO
            var payableRem = BigDecimal.ZERO
            var totalOrig = BigDecimal.ZERO
            var totalRem = BigDecimal.ZERO
            var overdueCount = 0
            var representativeMillis: Long? = null

            for (item in groupItems) {
                totalOrig = totalOrig.add(BigDecimal.valueOf(item.originalAmountPaisa))
                val rem = BigDecimal.valueOf(item.remainingPaisa)
                totalRem = totalRem.add(rem)
                if (item.partyType == PartyType.CUSTOMER) {
                    receivableRem = receivableRem.add(rem)
                } else {
                    payableRem = payableRem.add(rem)
                }
                if (item.isOverdue) overdueCount++
                if (representativeMillis == null && item.dueDateEpochMillis != null) {
                    representativeMillis = startOfDayMillis(item.dueDateEpochMillis)
                }
            }

            DateDueSummaryRow(
                dateKey = key,
                dateEpochMillis = representativeMillis,
                receivableRemainingPaisa = receivableRem.longValueExact(),
                payableRemainingPaisa = payableRem.longValueExact(),
                totalOriginalPaisa = totalOrig.longValueExact(),
                totalRemainingPaisa = totalRem.longValueExact(),
                itemCount = groupItems.size,
                overdueCount = overdueCount,
                isOverdue = overdueCount > 0
            )
        }.sortedBy { it.dateKey }
    }

    fun filterItems(
        items: List<DueItem>,
        filter: DueFilterState,
        nowEpochMillis: Long = System.currentTimeMillis()
    ): List<DueItem> {
        val todayStart = startOfDayMillis(nowEpochMillis)
        val tomorrowStart = addDays(todayStart, 1)
        val next7End = addDays(todayStart, 8)
        val cal = Calendar.getInstance().apply { timeInMillis = todayStart }
        val currentYear = cal.get(Calendar.YEAR)
        val currentMonth = cal.get(Calendar.MONTH)
        val query = CurrencyUtils.normalizeForSearch(filter.searchQuery)

        return items.filter { item ->
            val matchesScope = when (filter.partyScope) {
                DuePartyScope.ALL -> true
                DuePartyScope.CUSTOMER -> item.partyType == PartyType.CUSTOMER
                DuePartyScope.SUPPLIER -> item.partyType == PartyType.SUPPLIER
            }

            val matchesStatus = when (filter.statusFilter) {
                DueStatusFilter.ALL -> true
                DueStatusFilter.UNPAID -> item.status == DueStatus.UNPAID
                DueStatusFilter.PARTIAL -> item.status == DueStatus.PARTIAL
                DueStatusFilter.PAID -> item.status == DueStatus.PAID
                DueStatusFilter.OVERDUE -> item.isOverdue
            }

            val matchesDate = when (filter.dateFilter) {
                DueDateFilter.ALL -> true
                DueDateFilter.OVERDUE -> item.isOverdue
                DueDateFilter.TODAY -> {
                    val dueStart = item.dueDateEpochMillis?.let { startOfDayMillis(it) }
                    dueStart != null && dueStart >= todayStart && dueStart < tomorrowStart
                }
                DueDateFilter.NEXT_7_DAYS -> {
                    val dueStart = item.dueDateEpochMillis?.let { startOfDayMillis(it) }
                    dueStart != null && dueStart >= todayStart && dueStart < next7End
                }
                DueDateFilter.THIS_MONTH -> {
                    val millis = item.dueDateEpochMillis
                    if (millis == null) {
                        false
                    } else {
                        val dueCal = Calendar.getInstance().apply { timeInMillis = millis }
                        dueCal.get(Calendar.YEAR) == currentYear &&
                            dueCal.get(Calendar.MONTH) == currentMonth
                    }
                }
            }

            val matchesQuery = query.isEmpty() ||
                CurrencyUtils.normalizeForSearch(item.partyName).contains(query) ||
                CurrencyUtils.normalizeDigits(item.partyPhone).contains(query) ||
                CurrencyUtils.normalizeForSearch(item.note).contains(query)

            matchesScope && matchesStatus && matchesDate && matchesQuery
        }
    }

    private fun isMatchingDueEntry(partyType: PartyType, entryType: PartyEntryType): Boolean {
        return when (partyType) {
            PartyType.CUSTOMER -> entryType == PartyEntryType.OPENING_DUE || entryType == PartyEntryType.CREDIT_SALE
            PartyType.SUPPLIER -> entryType == PartyEntryType.OPENING_PAYABLE || entryType == PartyEntryType.CREDIT_PURCHASE
        }
    }

    private fun isMatchingPaymentEntry(partyType: PartyType, entryType: PartyEntryType): Boolean {
        return when (partyType) {
            PartyType.CUSTOMER -> entryType == PartyEntryType.PAYMENT_RECEIVED
            PartyType.SUPPLIER -> entryType == PartyEntryType.PAYMENT_MADE
        }
    }

    fun startOfDayMillis(epochMillis: Long): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = epochMillis
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    private fun addDays(epochMillis: Long, days: Int): Long {
        val cal = Calendar.getInstance()
        cal.timeInMillis = epochMillis
        cal.add(Calendar.DAY_OF_YEAR, days)
        return cal.timeInMillis
    }

    private fun dateKey(epochMillis: Long): String {
        val cal = Calendar.getInstance()
        cal.timeInMillis = epochMillis
        val year = cal.get(Calendar.YEAR)
        val month = (cal.get(Calendar.MONTH) + 1).toString().padStart(2, '0')
        val day = cal.get(Calendar.DAY_OF_MONTH).toString().padStart(2, '0')
        return "$year-$month-$day"
    }
}
