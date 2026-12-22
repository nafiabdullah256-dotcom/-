package com.example.data.ai

import com.example.domain.CurrencyUtils
import com.example.domain.InventoryCalculator
import com.example.model.AppLanguage
import com.example.model.AppMode
import com.example.model.BusinessCategories
import com.example.model.BusinessRecord
import com.example.model.DueOverview
import com.example.model.FinancialReportsBundle
import com.example.model.FinancialSummary
import com.example.model.InventorySummary
import com.example.model.PartyRecord
import com.example.model.PartySummary
import com.example.model.PartyType
import com.example.model.ProductRecord
import com.example.model.StockStatus
import com.example.model.TransactionType
import com.example.model.UserProfile
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Builds a concise, accurate, read-only financial context snapshot from the active user's Room data.
 *
 * Security invariants:
 * - Returns NO business financial data in Student Mode.
 * - Returns NO business financial data when [isAccountMismatch] is true (prevents exposing a
 *   previous account's records to a newly signed-in user).
 * - Never includes phone numbers, emails, UIDs, local image paths, or auth tokens.
 */
object AiFinancialContextBuilder {

    fun build(
        mode: AppMode,
        language: AppLanguage,
        isAccountMismatch: Boolean,
        isAuthenticated: Boolean,
        userProfile: UserProfile,
        summary: FinancialSummary,
        reportsBundle: FinancialReportsBundle,
        partySummary: PartySummary,
        dueOverview: DueOverview,
        inventorySummary: InventorySummary,
        records: List<BusinessRecord>,
        parties: List<PartyRecord>,
        products: List<ProductRecord>
    ): AiFinancialContext {
        if (mode == AppMode.STUDENT) {
            return AiFinancialContext(
                promptBlock = "",
                isAllowed = false,
                isBlockedByMismatch = false
            )
        }

        if (isAccountMismatch) {
            val blockNote = """
                [DATA ISOLATION NOTICE]
                Local financial records on this device belong to a different Google account and are strictly withheld.
                Do NOT cite or assume any balance, transaction, customer, supplier, or inventory figure.
                Advise the user to resolve the account mismatch in Profile & Settings before requesting report analysis.
            """.trimIndent()
            return AiFinancialContext(
                promptBlock = blockNote,
                isAllowed = false,
                isBlockedByMismatch = true
            )
        }

        val overview = reportsBundle.overview
        val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val fmtMoney: (Long) -> String = { paisa -> CurrencyUtils.formatTaka(paisa, AppLanguage.EN) }

        val topCustomers = parties
            .filter { it.type == PartyType.CUSTOMER && it.outstandingBalancePaisa > 0L }
            .sortedByDescending { it.outstandingBalancePaisa }
            .take(5)

        val topSuppliers = parties
            .filter { it.type == PartyType.SUPPLIER && it.outstandingBalancePaisa > 0L }
            .sortedByDescending { it.outstandingBalancePaisa }
            .take(5)

        val expenseByCategory = records
            .filter { it.type == TransactionType.EXPENSE }
            .groupBy { it.categoryKey }
            .mapValues { (_, items) -> items.sumOf { it.amountPaisa } }
            .entries
            .sortedByDescending { it.value }
            .take(5)

        val incomeByCategory = records
            .filter { it.type == TransactionType.INCOME }
            .groupBy { it.categoryKey }
            .mapValues { (_, items) -> items.sumOf { it.amountPaisa } }
            .entries
            .sortedByDescending { it.value }
            .take(5)

        val lowOrOutProducts = products
            .filter { it.stockStatus == StockStatus.LOW_STOCK || it.stockStatus == StockStatus.OUT_OF_STOCK }
            .take(8)

        val recentRecords = records
            .sortedByDescending { it.dateEpochMillis }
            .take(10)

        val sb = StringBuilder()
        sb.appendLine("[VERIFIED USER BUSINESS SNAPSHOT — READ ONLY]")
        sb.appendLine("Active app language: ${if (language == AppLanguage.BN) "Bengali" else "English"}")
        sb.appendLine("Account mode: ${if (isAuthenticated) "Signed-in user" else "Guest Mode (device-local)"}")
        if (userProfile.businessType.isNotBlank()) {
            sb.appendLine("Business type: ${userProfile.businessType.take(40)}")
        }
        sb.appendLine("Currency: BDT (Taka)")

        sb.appendLine()
        sb.appendLine("Financial Overview (Exact Room Accounting Totals):")
        sb.appendLine("- Accounting Operating Income: ${fmtMoney(overview.totalIncomePaisa)} (${overview.incomeCount} entries)")
        sb.appendLine("- Accounting Operating Expenses: ${fmtMoney(overview.totalExpensePaisa)} (${overview.expenseCount} entries)")
        sb.appendLine("- Cost of Goods Sold (COGS): ${fmtMoney(overview.costOfGoodsSoldPaisa)}")
        sb.appendLine("- Gross Profit: ${fmtMoney(overview.grossProfitPaisa)}")
        sb.appendLine("- Accounting Net Profit/Loss: ${fmtMoney(overview.netProfitLossPaisa)}")
        sb.appendLine("- Total Cash Inflow: ${fmtMoney(overview.cashInflowPaisa)}")
        sb.appendLine("- Total Cash Outflow: ${fmtMoney(overview.cashOutflowPaisa)}")
        sb.appendLine("- Net Cash Flow: ${fmtMoney(overview.netCashFlowPaisa)}")
        sb.appendLine("- Raw Cash Balance (Income - Expense): ${fmtMoney(summary.balancePaisa)}")
        sb.appendLine("- Debt Settlements Collected (excluded from profit to prevent double-counting): ${fmtMoney(overview.syncedDueCollectionsPaisa)}")
        sb.appendLine("- Supplier Payments Made (excluded from profit to prevent double-counting): ${fmtMoney(overview.syncedSupplierPaymentsPaisa)}")

        val trackedAssetsPaisa = summary.balancePaisa + partySummary.totalReceivablesPaisa + inventorySummary.totalStockValuePaisa
        val trackedLiabilitiesPaisa = partySummary.totalPayablesPaisa
        sb.appendLine()
        sb.appendLine("Tracked Assets & Liabilities (App-Tracked Components Only):")
        sb.appendLine("- Tracked Liquid & Current Assets (Cash Balance + Receivables + Stock Cost): ${fmtMoney(trackedAssetsPaisa)}")
        sb.appendLine("- Tracked Liabilities (Supplier Payables): ${fmtMoney(trackedLiabilitiesPaisa)}")
        sb.appendLine("- Note: Fixed assets, bank loans, and owner's capital/drawings are not separately tracked in this app.")

        val monthly = reportsBundle.monthlyReport
        if (monthly.dailyBreakdown.isNotEmpty()) {
            sb.appendLine()
            sb.appendLine("Selected Month Trend (${monthly.year}-${String.format(Locale.US, "%02d", monthly.month + 1)}):")
            sb.appendLine("- Monthly Operating Income: ${fmtMoney(monthly.totalIncomePaisa)}, Operating Expenses: ${fmtMoney(monthly.totalExpensePaisa)}, Net P/L: ${fmtMoney(monthly.netProfitLossPaisa)}")
            monthly.dailyBreakdown.sortedByDescending { it.dateEpochMillis }.take(7).forEach { day ->
                sb.appendLine("  • ${day.dateKey}: In=${fmtMoney(day.incomePaisa)}, Out=${fmtMoney(day.expensePaisa)}, Net=${fmtMoney(day.netPaisa)} (${day.entryCount} entries)")
            }
        }

        sb.appendLine()
        sb.appendLine("Receivables & Payables:")
        sb.appendLine("- Total Customer Receivables: ${fmtMoney(partySummary.totalReceivablesPaisa)} (${partySummary.activeReceivableCount} active / ${partySummary.customerCount} total customers)")
        sb.appendLine("- Total Supplier Payables: ${fmtMoney(partySummary.totalPayablesPaisa)} (${partySummary.activePayableCount} active / ${partySummary.supplierCount} total suppliers)")
        sb.appendLine("- Total Overdue Amount: ${fmtMoney(dueOverview.summary.totalOverduePaisa)} (${dueOverview.summary.overdueCount} overdue item(s); Receivable overdue: ${fmtMoney(dueOverview.summary.overdueReceivablesPaisa)}, Payable overdue: ${fmtMoney(dueOverview.summary.overduePayablesPaisa)})")

        if (topCustomers.isNotEmpty()) {
            sb.appendLine("Top Customers Owing Money:")
            topCustomers.forEach { c ->
                sb.appendLine("  • ${c.name.take(40)}: ${fmtMoney(c.outstandingBalancePaisa)}")
            }
        }
        if (topSuppliers.isNotEmpty()) {
            sb.appendLine("Top Suppliers Payable:")
            topSuppliers.forEach { s ->
                sb.appendLine("  • ${s.name.take(40)}: ${fmtMoney(s.outstandingBalancePaisa)}")
            }
        }

        sb.appendLine()
        sb.appendLine("Inventory Snapshot:")
        sb.appendLine("- Total Products: ${inventorySummary.productCount}")
        sb.appendLine("- Stock Valuation (at purchase cost): ${fmtMoney(inventorySummary.totalStockValuePaisa)}")
        sb.appendLine("- Low Stock Items: ${inventorySummary.lowStockCount}, Out of Stock Items: ${inventorySummary.outOfStockCount}")
        if (lowOrOutProducts.isNotEmpty()) {
            sb.appendLine("Stock Alerts:")
            lowOrOutProducts.forEach { p ->
                val qty = InventoryCalculator.formatQuantity(p.stockQuantityMilli, AppLanguage.EN)
                val statusLabel = if (p.stockStatus == StockStatus.OUT_OF_STOCK) "OUT_OF_STOCK" else "LOW_STOCK"
                sb.appendLine("  • ${p.name.take(40)} ($statusLabel, qty=$qty ${p.unit.code})")
            }
        }

        if (incomeByCategory.isNotEmpty()) {
            sb.appendLine()
            sb.appendLine("Income by Category:")
            incomeByCategory.forEach { (key, paisa) ->
                val label = BusinessCategories.labelFor(key, TransactionType.INCOME, AppLanguage.EN)
                sb.appendLine("  • $label: ${fmtMoney(paisa)}")
            }
        }

        if (expenseByCategory.isNotEmpty()) {
            sb.appendLine()
            sb.appendLine("Expenses by Category:")
            expenseByCategory.forEach { (key, paisa) ->
                val label = BusinessCategories.labelFor(key, TransactionType.EXPENSE, AppLanguage.EN)
                sb.appendLine("  • $label: ${fmtMoney(paisa)}")
            }
        }

        if (recentRecords.isNotEmpty()) {
            sb.appendLine()
            sb.appendLine("Most Recent Transactions (${recentRecords.size} of ${records.size}):")
            recentRecords.forEach { r ->
                val dateStr = dateFormat.format(Date(r.dateEpochMillis))
                val desc = r.description.take(40).ifBlank { r.categoryKey }
                sb.appendLine("  • [$dateStr] ${r.type.name} ${fmtMoney(r.amountPaisa)} — $desc (${r.paymentMethod.name})")
            }
        } else {
            sb.appendLine()
            sb.appendLine("No transactions have been recorded yet.")
        }

        return AiFinancialContext(
            promptBlock = sb.toString().trim(),
            isAllowed = true,
            isBlockedByMismatch = false
        )
    }
}
