package com.example.domain

import com.example.model.AssetDisposalResult
import com.example.model.CapitalEquityResult
import com.example.model.DepreciationResult
import com.example.model.DepreciationScheduleYear
import com.example.model.EntrySide
import com.example.model.FinancialStatementsInput
import com.example.model.FinancialStatementsResult
import com.example.model.InventoryEventType
import com.example.model.InventoryValuationResult
import com.example.model.InventoryValuationStep
import com.example.model.JournalValidationResult
import com.example.model.LoanCalculationResult
import com.example.model.LoanRepaymentYear
import com.example.model.LocalizedText
import com.example.model.PracticeJournalEntry
import com.example.model.PracticeJournalLine
import com.example.model.PracticeLedgerAccount
import com.example.model.PracticeLedgerPosting
import com.example.model.PracticeTrialBalance
import com.example.model.PracticeTrialBalanceRow
import com.example.model.StudentDepreciationMethod
import com.example.model.StudentInventoryEvent
import com.example.model.StudentInventoryMethod
import com.example.model.WorkshopAccount
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToLong

/**
 * Pure Kotlin double-entry accounting & financial calculation engine for Student Mode.
 * Uses integer paisa (1 BDT = 100 paisa) for monetary exactness and zero floating-point drift.
 */
object StudentAccountingEngine {

    // --- 1. Double-Entry Journal Validation ---

    fun validateJournalEntry(
        lines: List<PracticeJournalLine>,
        accountsByCode: Map<String, WorkshopAccount>
    ): JournalValidationResult {
        val reasons = mutableListOf<LocalizedText>()

        val nonZeroLines = lines.filter { it.debitPaisa != 0L || it.creditPaisa != 0L }
        if (nonZeroLines.size < 2) {
            reasons += LocalizedText(
                "দু'তরফা দাখিলা পদ্ধতির জন্য কমপক্ষে ২টি হিসাবের সারি (ডেবিট ও ক্রেডিট) প্রয়োজন।",
                "Double-entry requires at least 2 non-zero lines (Debit and Credit)."
            )
        }

        nonZeroLines.forEachIndexed { idx, line ->
            val rowNum = idx + 1
            if (line.accountCode.isBlank() || line.accountCode !in accountsByCode) {
                reasons += LocalizedText(
                    "সারি $rowNum: একটি বৈধ হিসাব নির্বাচন করুন।",
                    "Row $rowNum: Please select a valid account."
                )
            }
            if (line.debitPaisa < 0L || line.creditPaisa < 0L) {
                reasons += LocalizedText(
                    "সারি $rowNum: টাকার পরিমাণ ঋণাত্মক হতে পারবে না।",
                    "Row $rowNum: Amounts cannot be negative."
                )
            }
            if (line.debitPaisa > 0L && line.creditPaisa > 0L) {
                reasons += LocalizedText(
                    "সারি $rowNum: একই সারিতে ডেবিট এবং ক্রেডিট উভয়ই দেওয়া যাবে না।",
                    "Row $rowNum: A single line cannot have both Debit and Credit amounts."
                )
            }
        }

        val totalDebit = nonZeroLines.sumOf { it.debitPaisa }
        val totalCredit = nonZeroLines.sumOf { it.creditPaisa }

        if (totalDebit == 0L && totalCredit == 0L) {
            reasons += LocalizedText(
                "মোট ডেবিট এবং ক্রেডিট পরিমাণ শূন্যের বেশি হতে হবে।",
                "Total Debit and Credit must be greater than zero."
            )
        } else if (totalDebit != totalCredit) {
            val diff = abs(totalDebit - totalCredit)
            val diffTextBn = CurrencyUtils.formatTaka(diff, com.example.model.AppLanguage.BN)
            val diffTextEn = CurrencyUtils.formatTaka(diff, com.example.model.AppLanguage.EN)
            val heavierBn = if (totalDebit > totalCredit) "ডেবিট দিক বেশি" else "ক্রেডিট দিক বেশি"
            val heavierEn = if (totalDebit > totalCredit) "Debit side is higher" else "Credit side is higher"
            reasons += LocalizedText(
                "জাবেদা সমান নয় ($heavierBn $diffTextBn)। মোট ডেবিট ও মোট ক্রেডিট সমান হতে হবে।",
                "Journal is out of balance ($heavierEn by $diffTextEn). Total Debit must equal Total Credit."
            )
        }

        return if (reasons.isEmpty()) {
            JournalValidationResult.Valid(totalAmountPaisa = totalDebit)
        } else {
            JournalValidationResult.Invalid(reasons)
        }
    }

    // --- 2. Ledger T-Account Posting ---

    fun buildLedgers(
        entries: List<PracticeJournalEntry>,
        accountsByCode: Map<String, WorkshopAccount>
    ): List<PracticeLedgerAccount> {
        val debitsByCode = linkedMapOf<String, MutableList<PracticeLedgerPosting>>()
        val creditsByCode = linkedMapOf<String, MutableList<PracticeLedgerPosting>>()

        entries.forEach { entry ->
            val debitNames = entry.lines.filter { it.debitPaisa > 0L }
                .mapNotNull { accountsByCode[it.accountCode]?.name?.en }
                .distinct()
            val creditNames = entry.lines.filter { it.creditPaisa > 0L }
                .mapNotNull { accountsByCode[it.accountCode]?.name?.en }
                .distinct()

            entry.lines.forEach { line ->
                if (line.accountCode !in accountsByCode) return@forEach
                if (line.debitPaisa > 0L) {
                    val counter = creditNames.joinToString(", ").ifBlank { "Sundries" }
                    debitsByCode.getOrPut(line.accountCode) { mutableListOf() }.add(
                        PracticeLedgerPosting(
                            entryId = entry.id,
                            dateLabel = entry.dateLabel,
                            counterParticular = "To $counter",
                            narration = entry.narration,
                            side = EntrySide.DEBIT,
                            amountPaisa = line.debitPaisa
                        )
                    )
                }
                if (line.creditPaisa > 0L) {
                    val counter = debitNames.joinToString(", ").ifBlank { "Sundries" }
                    creditsByCode.getOrPut(line.accountCode) { mutableListOf() }.add(
                        PracticeLedgerPosting(
                            entryId = entry.id,
                            dateLabel = entry.dateLabel,
                            counterParticular = "By $counter",
                            narration = entry.narration,
                            side = EntrySide.CREDIT,
                            amountPaisa = line.creditPaisa
                        )
                    )
                }
            }
        }

        val usedCodes = (debitsByCode.keys + creditsByCode.keys).toSet()
        return usedCodes.mapNotNull { code ->
            val account = accountsByCode[code] ?: return@mapNotNull null
            val drList = debitsByCode[code].orEmpty()
            val crList = creditsByCode[code].orEmpty()
            val totalDr = drList.sumOf { it.amountPaisa }
            val totalCr = crList.sumOf { it.amountPaisa }
            val net = totalDr - totalCr
            val closingSide = when {
                net > 0L -> EntrySide.DEBIT
                net < 0L -> EntrySide.CREDIT
                else -> null
            }
            PracticeLedgerAccount(
                account = account,
                debitPostings = drList,
                creditPostings = crList,
                totalDebitPaisa = totalDr,
                totalCreditPaisa = totalCr,
                closingBalancePaisa = abs(net),
                closingSide = closingSide
            )
        }.sortedBy { it.account.code }
    }

    // --- 3. Trial Balance Generation ---

    fun buildTrialBalance(ledgers: List<PracticeLedgerAccount>): PracticeTrialBalance {
        val rows = ledgers.filter { it.closingBalancePaisa > 0L && it.closingSide != null }
            .map { ledger ->
                PracticeTrialBalanceRow(
                    account = ledger.account,
                    debitBalancePaisa = if (ledger.closingSide == EntrySide.DEBIT) ledger.closingBalancePaisa else 0L,
                    creditBalancePaisa = if (ledger.closingSide == EntrySide.CREDIT) ledger.closingBalancePaisa else 0L
                )
            }
        val totalDr = rows.sumOf { it.debitBalancePaisa }
        val totalCr = rows.sumOf { it.creditBalancePaisa }
        return PracticeTrialBalance(
            rows = rows,
            totalDebitPaisa = totalDr,
            totalCreditPaisa = totalCr,
            isBalanced = totalDr == totalCr,
            differencePaisa = abs(totalDr - totalCr)
        )
    }

    // --- 4. Depreciation (SLM & WDV) ---

    fun calculateStraightLineDepreciation(
        costPaisa: Long,
        salvageValuePaisa: Long,
        usefulLifeYears: Int
    ): DepreciationResult {
        if (costPaisa <= 0L || usefulLifeYears <= 0) {
            return DepreciationResult(StudentDepreciationMethod.STRAIGHT_LINE, emptyList(), 0L)
        }
        val safeSalvage = salvageValuePaisa.coerceIn(0L, costPaisa)
        val depreciableBase = costPaisa - safeSalvage
        val baseAnnualDep = depreciableBase / usefulLifeYears

        val schedule = mutableListOf<DepreciationScheduleYear>()
        var accumulated = 0L
        var opening = costPaisa

        for (year in 1..usefulLifeYears) {
            val dep = if (year == usefulLifeYears) {
                (depreciableBase - accumulated).coerceAtLeast(0L)
            } else {
                baseAnnualDep
            }
            accumulated += dep
            val closing = (costPaisa - accumulated).coerceAtLeast(safeSalvage)
            schedule += DepreciationScheduleYear(
                year = year,
                openingBookValuePaisa = opening,
                depreciationPaisa = dep,
                accumulatedDepreciationPaisa = accumulated,
                closingBookValuePaisa = closing
            )
            opening = closing
        }
        return DepreciationResult(
            method = StudentDepreciationMethod.STRAIGHT_LINE,
            schedule = schedule,
            totalDepreciationPaisa = accumulated
        )
    }

    fun calculateWrittenDownValueDepreciation(
        costPaisa: Long,
        annualRatePercent: Double,
        years: Int,
        salvageFloorPaisa: Long = 0L
    ): DepreciationResult {
        if (costPaisa <= 0L || annualRatePercent <= 0.0 || years <= 0) {
            return DepreciationResult(StudentDepreciationMethod.WRITTEN_DOWN_VALUE, emptyList(), 0L)
        }
        val safeFloor = salvageFloorPaisa.coerceIn(0L, costPaisa)
        val rate = (annualRatePercent / 100.0).coerceIn(0.0, 1.0)
        val schedule = mutableListOf<DepreciationScheduleYear>()
        var opening = costPaisa
        var accumulated = 0L

        for (year in 1..years) {
            val maxAllowed = (opening - safeFloor).coerceAtLeast(0L)
            val rawDep = (opening * rate).roundToLong()
            val dep = rawDep.coerceAtMost(maxAllowed)
            accumulated += dep
            val closing = opening - dep
            schedule += DepreciationScheduleYear(
                year = year,
                openingBookValuePaisa = opening,
                depreciationPaisa = dep,
                accumulatedDepreciationPaisa = accumulated,
                closingBookValuePaisa = closing
            )
            opening = closing
        }
        return DepreciationResult(
            method = StudentDepreciationMethod.WRITTEN_DOWN_VALUE,
            schedule = schedule,
            totalDepreciationPaisa = accumulated
        )
    }

    // --- 5. Fixed Asset Disposal ---

    fun calculateAssetDisposal(
        costPaisa: Long,
        accumulatedDepreciationPaisa: Long,
        saleProceedsPaisa: Long,
        assetAccountCode: String = "1510",
        accumulatedDepCode: String = "1590",
        cashAccountCode: String = "1010",
        gainAccountCode: String = "4200",
        lossAccountCode: String = "5600"
    ): AssetDisposalResult {
        val safeCost = costPaisa.coerceAtLeast(0L)
        val safeAccDep = accumulatedDepreciationPaisa.coerceIn(0L, safeCost)
        val safeProceeds = saleProceedsPaisa.coerceAtLeast(0L)
        val nbv = safeCost - safeAccDep
        val gainOrLoss = safeProceeds - nbv

        val lines = mutableListOf<PracticeJournalLine>()
        if (safeProceeds > 0L) {
            lines += PracticeJournalLine(cashAccountCode, debitPaisa = safeProceeds)
        }
        if (safeAccDep > 0L) {
            lines += PracticeJournalLine(accumulatedDepCode, debitPaisa = safeAccDep)
        }
        if (gainOrLoss < 0L) {
            lines += PracticeJournalLine(lossAccountCode, debitPaisa = abs(gainOrLoss))
        }
        if (safeCost > 0L) {
            lines += PracticeJournalLine(assetAccountCode, creditPaisa = safeCost)
        }
        if (gainOrLoss > 0L) {
            lines += PracticeJournalLine(gainAccountCode, creditPaisa = gainOrLoss)
        }
        return AssetDisposalResult(
            netBookValuePaisa = nbv,
            gainOrLossPaisa = gainOrLoss,
            journalLines = lines
        )
    }

    // --- 6. Loans & Interest (Simple + Reducing-Balance Installment Schedule) ---

    fun calculateLoanSchedule(
        principalPaisa: Long,
        annualInterestRatePercent: Double,
        periodsYears: Int
    ): LoanCalculationResult {
        if (principalPaisa <= 0L || periodsYears <= 0 || annualInterestRatePercent < 0.0) {
            return LoanCalculationResult(0L, 0L, 0L, 0L, emptyList())
        }
        val r = annualInterestRatePercent / 100.0
        val simpleInterest = (principalPaisa * r * periodsYears).roundToLong()

        val annualPayment = if (r == 0.0) {
            (principalPaisa.toDouble() / periodsYears).roundToLong()
        } else {
            val factor = (1.0 + r).pow(periodsYears.toDouble())
            (principalPaisa * (r * factor) / (factor - 1.0)).roundToLong()
        }

        val schedule = mutableListOf<LoanRepaymentYear>()
        var remaining = principalPaisa
        var totalInterest = 0L
        var totalPaid = 0L

        for (year in 1..periodsYears) {
            val interest = (remaining * r).roundToLong()
            val principalPart = if (year == periodsYears) remaining else (annualPayment - interest).coerceIn(0L, remaining)
            val payment = principalPart + interest
            val closing = (remaining - principalPart).coerceAtLeast(0L)
            totalInterest += interest
            totalPaid += payment
            schedule += LoanRepaymentYear(
                period = year,
                openingPrincipalPaisa = remaining,
                paymentPaisa = payment,
                interestPaisa = interest,
                principalRepaidPaisa = principalPart,
                closingPrincipalPaisa = closing
            )
            remaining = closing
        }

        return LoanCalculationResult(
            simpleTotalInterestPaisa = simpleInterest,
            periodicPaymentPaisa = annualPayment,
            totalPayablePaisa = totalPaid,
            totalInterestPaisa = totalInterest,
            schedule = schedule
        )
    }

    // --- 7. Owner's Capital, Drawings & Equity ---

    fun calculateCapitalEquity(
        openingCapitalPaisa: Long,
        additionalCapitalPaisa: Long,
        revenuePaisa: Long,
        expensesPaisa: Long,
        drawingsPaisa: Long,
        endingAssetsPaisa: Long? = null,
        endingLiabilitiesPaisa: Long? = null
    ): CapitalEquityResult {
        val netProfitOrLoss = revenuePaisa - expensesPaisa
        val endingEquity = openingCapitalPaisa + additionalCapitalPaisa + netProfitOrLoss - drawingsPaisa
        val check = if (endingAssetsPaisa != null && endingLiabilitiesPaisa != null) {
            endingAssetsPaisa - endingLiabilitiesPaisa
        } else null
        return CapitalEquityResult(
            netProfitOrLossPaisa = netProfitOrLoss,
            endingEquityPaisa = endingEquity,
            accountingEquationAssetsCheckPaisa = check,
            isEquationBalanced = check == null || check == endingEquity
        )
    }

    // --- 8. Financial Statements & Ratios ---

    fun buildFinancialStatements(input: FinancialStatementsInput): FinancialStatementsResult {
        val netSales = (input.salesPaisa - input.salesReturnsPaisa).coerceAtLeast(0L)
        val netPurchases = (input.purchasesPaisa - input.purchaseReturnsPaisa).coerceAtLeast(0L)
        val goodsAvailable = input.openingInventoryPaisa + netPurchases + input.directExpensesPaisa
        val cogs = goodsAvailable - input.closingInventoryPaisa
        val grossProfit = netSales - cogs

        val totalIndirectExpenses = input.operatingExpensesPaisa + input.depreciationExpensePaisa + input.interestExpensePaisa
        val netProfit = grossProfit + input.otherIncomePaisa - totalIndirectExpenses

        val netNonCurrentAssets = (input.nonCurrentAssetsGrossPaisa - input.accumulatedDepreciationPaisa).coerceAtLeast(0L)
        val totalCurrentAssets = input.cashAndBankPaisa + input.receivablesPaisa + input.closingInventoryPaisa + input.prepaidExpensesPaisa
        val totalAssets = netNonCurrentAssets + totalCurrentAssets

        val totalCurrentLiabilities = input.payablesPaisa + input.shortTermLoansPaisa
        val totalLiabilities = totalCurrentLiabilities + input.longTermLoansPaisa

        val endingEquity = input.openingCapitalPaisa + input.additionalCapitalPaisa + netProfit - input.drawingsPaisa
        val totalLiabAndEquity = totalLiabilities + endingEquity
        val diff = totalAssets - totalLiabAndEquity

        val workingCapital = totalCurrentAssets - totalCurrentLiabilities
        val currentRatio = if (totalCurrentLiabilities > 0L) totalCurrentAssets.toDouble() / totalCurrentLiabilities else null
        val quickAssets = input.cashAndBankPaisa + input.receivablesPaisa
        val quickRatio = if (totalCurrentLiabilities > 0L) quickAssets.toDouble() / totalCurrentLiabilities else null
        val gpMargin = if (netSales > 0L) (grossProfit.toDouble() / netSales) * 100.0 else null
        val npMargin = if (netSales > 0L) (netProfit.toDouble() / netSales) * 100.0 else null
        val debtToEquity = if (endingEquity > 0L) totalLiabilities.toDouble() / endingEquity else null
        val roe = if (endingEquity > 0L) (netProfit.toDouble() / endingEquity) * 100.0 else null

        val depTextBn = CurrencyUtils.formatTaka(input.depreciationExpensePaisa, com.example.model.AppLanguage.BN)
        val depTextEn = CurrencyUtils.formatTaka(input.depreciationExpensePaisa, com.example.model.AppLanguage.EN)
        val cashFlowNote = LocalizedText(
            bn = "নগদ প্রবাহ বনাম মুনাফা: অবচয় ($depTextBn) একটি অনগদ খরচ — এটি নিট মুনাফা কমায় কিন্তু নগদ টাকা কমায় না। এছাড়া প্রাপ্য হিসাব, মজুদ ও পাওনাদারের পরিবর্তনও নগদ প্রবাহকে মুনাফা থেকে আলাদা করে।",
            en = "Cash Flow vs. Profit: Depreciation ($depTextEn) is a non-cash expense — it lowers net profit without reducing cash. Changes in receivables, inventory, and payables also separate cash flow from accounting profit."
        )

        return FinancialStatementsResult(
            netSalesPaisa = netSales,
            netPurchasesPaisa = netPurchases,
            costOfGoodsSoldPaisa = cogs,
            grossProfitPaisa = grossProfit,
            totalOperatingAndOtherExpensesPaisa = totalIndirectExpenses,
            netProfitPaisa = netProfit,
            netNonCurrentAssetsPaisa = netNonCurrentAssets,
            totalCurrentAssetsPaisa = totalCurrentAssets,
            totalAssetsPaisa = totalAssets,
            totalCurrentLiabilitiesPaisa = totalCurrentLiabilities,
            totalLiabilitiesPaisa = totalLiabilities,
            endingEquityPaisa = endingEquity,
            totalLiabilitiesAndEquityPaisa = totalLiabAndEquity,
            isBalanceSheetBalanced = diff == 0L,
            balanceDifferencePaisa = diff,
            workingCapitalPaisa = workingCapital,
            currentRatio = currentRatio,
            quickRatio = quickRatio,
            grossProfitMarginPct = gpMargin,
            netProfitMarginPct = npMargin,
            debtToEquityRatio = debtToEquity,
            returnOnEquityPct = roe,
            cashFlowProfitDifferenceNote = cashFlowNote
        )
    }

    // --- 9. Inventory Valuation (FIFO & Perpetual Weighted Average) ---

    fun calculateInventoryValuation(
        method: StudentInventoryMethod,
        events: List<StudentInventoryEvent>
    ): InventoryValuationResult {
        return when (method) {
            StudentInventoryMethod.FIFO -> calculateFifo(events)
            StudentInventoryMethod.WEIGHTED_AVERAGE -> calculateWeightedAverage(events)
        }
    }

    private fun calculateFifo(events: List<StudentInventoryEvent>): InventoryValuationResult {
        // Pair(remainingQty, unitCostPaisa)
        val layers = ArrayDeque<Pair<Long, Long>>()
        val steps = mutableListOf<InventoryValuationStep>()
        var totalPurchaseUnits = 0L
        var totalPurchaseCost = 0L
        var totalSoldUnits = 0L
        var totalCogs = 0L

        for (event in events) {
            if (event.quantity <= 0L) continue
            when (event.type) {
                InventoryEventType.PURCHASE -> {
                    val cost = event.quantity * event.unitCostPaisa
                    layers.addLast(event.quantity to event.unitCostPaisa)
                    totalPurchaseUnits += event.quantity
                    totalPurchaseCost += cost
                    val remUnits = layers.sumOf { it.first }
                    val remValue = layers.sumOf { it.first * it.second }
                    steps += InventoryValuationStep(event.label, event.type, event.quantity, cost, remUnits, remValue)
                }
                InventoryEventType.SALE -> {
                    val available = layers.sumOf { it.first }
                    if (event.quantity > available) {
                        return InventoryValuationResult(
                            method = StudentInventoryMethod.FIFO,
                            totalPurchasesUnits = totalPurchaseUnits,
                            totalPurchasesCostPaisa = totalPurchaseCost,
                            totalSoldUnits = totalSoldUnits,
                            costOfGoodsSoldPaisa = totalCogs,
                            endingUnits = available,
                            endingInventoryValuePaisa = layers.sumOf { it.first * it.second },
                            steps = steps,
                            error = LocalizedText(
                                "${event.label}: বিক্রয়ের পরিমাণ (${event.quantity}) বর্তমান মজুদের ($available) চেয়ে বেশি।",
                                "${event.label}: Sale quantity (${event.quantity}) exceeds available stock ($available)."
                            )
                        )
                    }
                    var toIssue = event.quantity
                    var saleCost = 0L
                    while (toIssue > 0L && layers.isNotEmpty()) {
                        val (layerQty, layerCost) = layers.removeFirst()
                        val taken = minOf(toIssue, layerQty)
                        saleCost += taken * layerCost
                        toIssue -= taken
                        if (layerQty > taken) {
                            layers.addFirst((layerQty - taken) to layerCost)
                        }
                    }
                    totalSoldUnits += event.quantity
                    totalCogs += saleCost
                    val remUnits = layers.sumOf { it.first }
                    val remValue = layers.sumOf { it.first * it.second }
                    steps += InventoryValuationStep(event.label, event.type, event.quantity, saleCost, remUnits, remValue)
                }
            }
        }

        return InventoryValuationResult(
            method = StudentInventoryMethod.FIFO,
            totalPurchasesUnits = totalPurchaseUnits,
            totalPurchasesCostPaisa = totalPurchaseCost,
            totalSoldUnits = totalSoldUnits,
            costOfGoodsSoldPaisa = totalCogs,
            endingUnits = layers.sumOf { it.first },
            endingInventoryValuePaisa = layers.sumOf { it.first * it.second },
            steps = steps
        )
    }

    private fun calculateWeightedAverage(events: List<StudentInventoryEvent>): InventoryValuationResult {
        var onHandUnits = 0L
        var onHandValue = 0L
        val steps = mutableListOf<InventoryValuationStep>()
        var totalPurchaseUnits = 0L
        var totalPurchaseCost = 0L
        var totalSoldUnits = 0L
        var totalCogs = 0L

        for (event in events) {
            if (event.quantity <= 0L) continue
            when (event.type) {
                InventoryEventType.PURCHASE -> {
                    val cost = event.quantity * event.unitCostPaisa
                    onHandUnits += event.quantity
                    onHandValue += cost
                    totalPurchaseUnits += event.quantity
                    totalPurchaseCost += cost
                    steps += InventoryValuationStep(event.label, event.type, event.quantity, cost, onHandUnits, onHandValue)
                }
                InventoryEventType.SALE -> {
                    if (event.quantity > onHandUnits) {
                        return InventoryValuationResult(
                            method = StudentInventoryMethod.WEIGHTED_AVERAGE,
                            totalPurchasesUnits = totalPurchaseUnits,
                            totalPurchasesCostPaisa = totalPurchaseCost,
                            totalSoldUnits = totalSoldUnits,
                            costOfGoodsSoldPaisa = totalCogs,
                            endingUnits = onHandUnits,
                            endingInventoryValuePaisa = onHandValue,
                            steps = steps,
                            error = LocalizedText(
                                "${event.label}: বিক্রয়ের পরিমাণ (${event.quantity}) বর্তমান মজুদের ($onHandUnits) চেয়ে বেশি।",
                                "${event.label}: Sale quantity (${event.quantity}) exceeds available stock ($onHandUnits)."
                            )
                        )
                    }
                    val saleCost = if (event.quantity == onHandUnits) {
                        onHandValue
                    } else {
                        ((onHandValue.toDouble() / onHandUnits.toDouble()) * event.quantity.toDouble()).roundToLong()
                    }
                    onHandUnits -= event.quantity
                    onHandValue = (onHandValue - saleCost).coerceAtLeast(0L)
                    totalSoldUnits += event.quantity
                    totalCogs += saleCost
                    steps += InventoryValuationStep(event.label, event.type, event.quantity, saleCost, onHandUnits, onHandValue)
                }
            }
        }

        return InventoryValuationResult(
            method = StudentInventoryMethod.WEIGHTED_AVERAGE,
            totalPurchasesUnits = totalPurchaseUnits,
            totalPurchasesCostPaisa = totalPurchaseCost,
            totalSoldUnits = totalSoldUnits,
            costOfGoodsSoldPaisa = totalCogs,
            endingUnits = onHandUnits,
            endingInventoryValuePaisa = onHandValue,
            steps = steps
        )
    }
}
