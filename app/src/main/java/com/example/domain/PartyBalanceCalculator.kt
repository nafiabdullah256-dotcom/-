package com.example.domain

import com.example.model.PartyEntryType
import com.example.model.PartyRecord
import com.example.model.PartySummary
import com.example.model.PartyTransaction
import com.example.model.PartyType
import java.math.BigDecimal

/**
 * Exact BigDecimal/paisa balance calculations for Customers (receivables)
 * and Suppliers (payables). Zero floating-point arithmetic is used.
 */
object PartyBalanceCalculator {

    data class PartyTotals(
        val totalBilledPaisa: Long,
        val totalPaidPaisa: Long,
        val outstandingPaisa: Long,
        val entryCount: Int,
        val lastActivityMillis: Long
    )

    /**
     * Computes exact totals for a single Customer or Supplier from its chronological
     * ledger entries (which include any OPENING_DUE / OPENING_PAYABLE entry).
     */
    fun computePartyTotals(
        partyType: PartyType,
        entries: List<PartyTransaction>,
        fallbackCreatedAt: Long = 0L
    ): PartyTotals {
        var billed = BigDecimal.ZERO
        var paid = BigDecimal.ZERO
        var lastActivity = fallbackCreatedAt

        for (entry in entries) {
            if (entry.dateEpochMillis > lastActivity) {
                lastActivity = entry.dateEpochMillis
            }
            val amt = BigDecimal.valueOf(entry.amountPaisa)
            when (partyType) {
                PartyType.CUSTOMER -> {
                    when (entry.entryType) {
                        PartyEntryType.OPENING_DUE,
                        PartyEntryType.CREDIT_SALE -> billed = billed.add(amt)
                        PartyEntryType.PAYMENT_RECEIVED -> paid = paid.add(amt)
                        else -> Unit
                    }
                }
                PartyType.SUPPLIER -> {
                    when (entry.entryType) {
                        PartyEntryType.OPENING_PAYABLE,
                        PartyEntryType.CREDIT_PURCHASE -> billed = billed.add(amt)
                        PartyEntryType.PAYMENT_MADE -> paid = paid.add(amt)
                        else -> Unit
                    }
                }
            }
        }

        val outstanding = billed.subtract(paid)
        return PartyTotals(
            totalBilledPaisa = billed.longValueExact(),
            totalPaidPaisa = paid.longValueExact(),
            outstandingPaisa = outstanding.longValueExact(),
            entryCount = entries.size,
            lastActivityMillis = lastActivity
        )
    }

    /**
     * Aggregates total receivables (Customers) and total payables (Suppliers).
     */
    fun computeSummary(parties: List<PartyRecord>): PartySummary {
        var receivables = BigDecimal.ZERO
        var payables = BigDecimal.ZERO
        var customerCount = 0
        var supplierCount = 0
        var activeReceivableCount = 0
        var activePayableCount = 0

        for (party in parties) {
            val balance = BigDecimal.valueOf(party.outstandingBalancePaisa)
            when (party.type) {
                PartyType.CUSTOMER -> {
                    customerCount++
                    if (party.outstandingBalancePaisa > 0L) {
                        receivables = receivables.add(balance)
                        activeReceivableCount++
                    }
                }
                PartyType.SUPPLIER -> {
                    supplierCount++
                    if (party.outstandingBalancePaisa > 0L) {
                        payables = payables.add(balance)
                        activePayableCount++
                    }
                }
            }
        }

        return PartySummary(
            totalReceivablesPaisa = receivables.longValueExact(),
            totalPayablesPaisa = payables.longValueExact(),
            customerCount = customerCount,
            supplierCount = supplierCount,
            activeReceivableCount = activeReceivableCount,
            activePayableCount = activePayableCount
        )
    }
}
