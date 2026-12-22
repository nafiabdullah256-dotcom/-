package com.example

import com.example.data.student.StudentAccountsCatalog
import com.example.data.student.StudentCurriculumCatalog
import com.example.data.student.StudentQuizBank
import com.example.domain.StudentAccountingEngine
import com.example.model.CurriculumLevel
import com.example.model.DifficultyTier
import com.example.model.EntrySide
import com.example.model.FinancialStatementsInput
import com.example.model.InventoryEventType
import com.example.model.JournalValidationResult
import com.example.model.PracticeJournalEntry
import com.example.model.PracticeJournalLine
import com.example.model.QuizQuestionType
import com.example.model.StudentDepreciationMethod
import com.example.model.StudentInventoryEvent
import com.example.model.StudentInventoryMethod
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure JVM unit tests verifying all Student Mode accounting calculations,
 * 6-level curriculum integrity, and quiz bank completeness.
 */
class StudentAccountingSystemTest {

    private val accountsByCode = StudentAccountsCatalog.byCode

    // --- Curriculum & Quiz Catalog Completeness ---

    @Test
    fun curriculum_contains74LessonsAcrossAllSixLevelsWithUniqueIds() {
        val lessons = StudentCurriculumCatalog.allLessons
        assertEquals(74, lessons.size)
        assertEquals(74, lessons.map { it.id }.toSet().size)

        assertEquals(11, StudentCurriculumCatalog.lessonsForLevel(CurriculumLevel.LEVEL_1_FUNDAMENTALS).size)
        assertEquals(15, StudentCurriculumCatalog.lessonsForLevel(CurriculumLevel.LEVEL_2_FINANCIAL_ACCOUNTING).size)
        assertEquals(15, StudentCurriculumCatalog.lessonsForLevel(CurriculumLevel.LEVEL_3_ASSETS_LIABILITIES_DEPRECIATION).size)
        assertEquals(10, StudentCurriculumCatalog.lessonsForLevel(CurriculumLevel.LEVEL_4_FINANCIAL_STATEMENTS).size)
        assertEquals(12, StudentCurriculumCatalog.lessonsForLevel(CurriculumLevel.LEVEL_5_ADVANCED_ACCOUNTING).size)
        assertEquals(11, StudentCurriculumCatalog.lessonsForLevel(CurriculumLevel.LEVEL_6_SPECIALIZED_ACCOUNTING).size)

        // Ensure Bangladesh Tax & VAT lessons carry educational disclaimer notes
        val taxLessons = lessons.filter {
            it.id.contains("tax", ignoreCase = true) || it.id.contains("vat", ignoreCase = true)
        }
        assertTrue("Expected tax/VAT lessons", taxLessons.size >= 2)
        taxLessons.forEach { assertNotNull("Lesson ${it.id} should carry BD disclaimer", it.bangladeshNote) }
    }

    @Test
    fun curriculum_searchAndFilterWorkInBengaliAndEnglish() {
        val depEn = StudentCurriculumCatalog.filterLessons("depreciation", null, null)
        assertTrue(depEn.isNotEmpty())

        val depBn = StudentCurriculumCatalog.filterLessons("অবচয়", null, null)
        assertTrue(depBn.isNotEmpty())

        val l6Filtered = StudentCurriculumCatalog.filterLessons("", CurriculumLevel.LEVEL_6_SPECIALIZED_ACCOUNTING, null)
        assertEquals(11, l6Filtered.size)

        val beginnerOnly = StudentCurriculumCatalog.filterLessons("", null, DifficultyTier.BEGINNER)
        assertTrue(beginnerOnly.isNotEmpty())
        assertTrue(beginnerOnly.all { it.difficulty == DifficultyTier.BEGINNER })
    }

    @Test
    fun quizBank_contains36QuestionsCoveringAllLevelsAndQuestionTypes() {
        val questions = StudentQuizBank.allQuestions
        assertEquals(36, questions.size)
        assertEquals(36, questions.map { it.id }.toSet().size)

        CurriculumLevel.entries.forEach { level ->
            val count = questions.count { it.level == level }
            assertEquals("Level ${level.name} should have 6 questions", 6, count)
        }
        QuizQuestionType.entries.forEach { type ->
            assertTrue("Question type ${type.name} must be represented", questions.any { it.type == type })
        }
    }

    // --- Journal Validation, Ledgers & Trial Balance ---

    @Test
    fun validateJournalEntry_acceptsBalancedAndRejectsInvalidEntries() {
        // Balanced
        val valid = StudentAccountingEngine.validateJournalEntry(
            lines = listOf(
                PracticeJournalLine("1010", debitPaisa = 500_000L),
                PracticeJournalLine("4010", creditPaisa = 500_000L)
            ),
            accountsByCode = accountsByCode
        )
        assertTrue(valid is JournalValidationResult.Valid)
        assertEquals(500_000L, (valid as JournalValidationResult.Valid).totalAmountPaisa)

        // Unbalanced
        val unbalanced = StudentAccountingEngine.validateJournalEntry(
            lines = listOf(
                PracticeJournalLine("1010", debitPaisa = 500_000L),
                PracticeJournalLine("4010", creditPaisa = 400_000L)
            ),
            accountsByCode = accountsByCode
        )
        assertTrue(unbalanced is JournalValidationResult.Invalid)

        // Negative
        val negative = StudentAccountingEngine.validateJournalEntry(
            lines = listOf(
                PracticeJournalLine("1010", debitPaisa = -100L),
                PracticeJournalLine("4010", creditPaisa = -100L)
            ),
            accountsByCode = accountsByCode
        )
        assertTrue(negative is JournalValidationResult.Invalid)

        // Dual Dr & Cr on same line
        val dualLine = StudentAccountingEngine.validateJournalEntry(
            lines = listOf(
                PracticeJournalLine("1010", debitPaisa = 200_000L, creditPaisa = 100_000L),
                PracticeJournalLine("4010", creditPaisa = 100_000L)
            ),
            accountsByCode = accountsByCode
        )
        assertTrue(dualLine is JournalValidationResult.Invalid)

        // Fewer than 2 non-zero lines
        val singleLine = StudentAccountingEngine.validateJournalEntry(
            lines = listOf(PracticeJournalLine("1010", debitPaisa = 200_000L)),
            accountsByCode = accountsByCode
        )
        assertTrue(singleLine is JournalValidationResult.Invalid)
    }

    @Test
    fun sampleBusinessCycle_postsLedgersAndProducesBalancedTrialBalance() {
        val entries = StudentAccountsCatalog.sampleBusinessCycle()
        entries.forEach { entry ->
            val validation = StudentAccountingEngine.validateJournalEntry(entry.lines, accountsByCode)
            assertTrue("Sample entry '${entry.narration}' must be valid", validation is JournalValidationResult.Valid)
        }

        val ledgers = StudentAccountingEngine.buildLedgers(entries, accountsByCode)
        val cashLedger = ledgers.first { it.account.code == "1010" }
        // Cash: +200k (cap) -50k (furn) +75k (sale) -15k (rent) -30k (pay) -10k (drawings) = 170,000 BDT
        assertEquals(17_000_000L, cashLedger.closingBalancePaisa)
        assertEquals(EntrySide.DEBIT, cashLedger.closingSide)

        val tb = StudentAccountingEngine.buildTrialBalance(ledgers)
        assertTrue("Trial Balance must agree (Dr == Cr)", tb.isBalanced)
        assertEquals(tb.totalDebitPaisa, tb.totalCreditPaisa)
        assertEquals(0L, tb.differencePaisa)
        // Expected TB total: Capital 200k + AP 30k + Sales 100k + AccDep 0.5k = 330,500 BDT
        assertEquals(33_050_000L, tb.totalDebitPaisa)
    }

    // --- Depreciation & Disposal ---

    @Test
    fun straightLineDepreciation_reachesExactSalvageValue() {
        val res = StudentAccountingEngine.calculateStraightLineDepreciation(
            costPaisa = 10_000_000L, // ৳100,000
            salvageValuePaisa = 1_000_000L, // ৳10,000
            usefulLifeYears = 5
        )
        assertEquals(StudentDepreciationMethod.STRAIGHT_LINE, res.method)
        assertEquals(5, res.schedule.size)
        assertEquals(1_800_000L, res.schedule[0].depreciationPaisa) // ৳18,000/yr
        assertEquals(9_000_000L, res.totalDepreciationPaisa)
        assertEquals(1_000_000L, res.schedule.last().closingBookValuePaisa)
    }

    @Test
    fun writtenDownValueDepreciation_declinesYearOverYear() {
        val res = StudentAccountingEngine.calculateWrittenDownValueDepreciation(
            costPaisa = 10_000_000L, // ৳100,000
            annualRatePercent = 20.0,
            years = 3
        )
        assertEquals(3, res.schedule.size)
        assertEquals(2_000_000L, res.schedule[0].depreciationPaisa) // Yr 1: 20k
        assertEquals(1_600_000L, res.schedule[1].depreciationPaisa) // Yr 2: 16k
        assertEquals(1_280_000L, res.schedule[2].depreciationPaisa) // Yr 3: 12.8k
        assertEquals(5_120_000L, res.schedule[2].closingBookValuePaisa)
    }

    @Test
    fun assetDisposal_gainLossAndBreakEvenProduceBalancedJournals() {
        // Gain: Cost 100k, AccDep 60k (NBV 40k), Proceeds 50k => Gain 10k
        val gain = StudentAccountingEngine.calculateAssetDisposal(10_000_000L, 6_000_000L, 5_000_000L)
        assertEquals(4_000_000L, gain.netBookValuePaisa)
        assertEquals(1_000_000L, gain.gainOrLossPaisa)
        assertTrue(StudentAccountingEngine.validateJournalEntry(gain.journalLines, accountsByCode) is JournalValidationResult.Valid)

        // Loss: Proceeds 30k => Loss -10k
        val loss = StudentAccountingEngine.calculateAssetDisposal(10_000_000L, 6_000_000L, 3_000_000L)
        assertEquals(-1_000_000L, loss.gainOrLossPaisa)
        assertTrue(StudentAccountingEngine.validateJournalEntry(loss.journalLines, accountsByCode) is JournalValidationResult.Valid)

        // Break-even: Proceeds 40k => 0
        val even = StudentAccountingEngine.calculateAssetDisposal(10_000_000L, 6_000_000L, 4_000_000L)
        assertEquals(0L, even.gainOrLossPaisa)
        assertTrue(StudentAccountingEngine.validateJournalEntry(even.journalLines, accountsByCode) is JournalValidationResult.Valid)
    }

    // --- Loans, Capital & Equity ---

    @Test
    fun loanSchedule_computesSimpleInterestAndAmortizesToZero() {
        val res = StudentAccountingEngine.calculateLoanSchedule(
            principalPaisa = 10_000_000L, // ৳100,000
            annualInterestRatePercent = 10.0,
            periodsYears = 4
        )
        assertEquals(4_000_000L, res.simpleTotalInterestPaisa) // 100k * 10% * 4 = 40k
        assertEquals(4, res.schedule.size)
        assertEquals(0L, res.schedule.last().closingPrincipalPaisa)
        assertEquals(10_000_000L, res.schedule.sumOf { it.principalRepaidPaisa })
        assertTrue(res.totalInterestPaisa > 0L && res.totalInterestPaisa < res.simpleTotalInterestPaisa)
    }

    @Test
    fun capitalEquity_verifiesAccountingEquation() {
        val res = StudentAccountingEngine.calculateCapitalEquity(
            openingCapitalPaisa = 20_000_000L,
            additionalCapitalPaisa = 5_000_000L,
            revenuePaisa = 10_000_000L,
            expensesPaisa = 6_000_000L,
            drawingsPaisa = 2_000_000L,
            endingAssetsPaisa = 37_000_000L,
            endingLiabilitiesPaisa = 10_000_000L
        )
        assertEquals(4_000_000L, res.netProfitOrLossPaisa)
        assertEquals(27_000_000L, res.endingEquityPaisa)
        assertTrue(res.isEquationBalanced)
    }

    // --- Financial Statements & Ratios ---

    @Test
    fun financialStatements_computesCogsProfitBalanceSheetAndRatios() {
        // Opening Cap 100k, Rev 200k, COGS = 20k + 120k - 30k = 110k -> GP 90k
        // Indirect exp: OpEx 30k + Dep 10k + Int 5k = 45k -> NP 45k
        // Ending Equity = 100k + 45k - 15k (Drawings) = 130k
        // Liabilities = Payables 20k + LongTerm 30k = 50k -> L+E = 180k
        // Assets: Net NCA (100k - 10k) = 90k; CA = Cash 40k + AR 20k + Inv 30k = 90k -> Total = 180k
        val input = FinancialStatementsInput(
            salesPaisa = 20_000_000L,
            openingInventoryPaisa = 2_000_000L,
            purchasesPaisa = 12_000_000L,
            closingInventoryPaisa = 3_000_000L,
            operatingExpensesPaisa = 3_000_000L,
            depreciationExpensePaisa = 1_000_000L,
            interestExpensePaisa = 500_000L,
            nonCurrentAssetsGrossPaisa = 10_000_000L,
            accumulatedDepreciationPaisa = 1_000_000L,
            cashAndBankPaisa = 4_000_000L,
            receivablesPaisa = 2_000_000L,
            payablesPaisa = 2_000_000L,
            longTermLoansPaisa = 3_000_000L,
            openingCapitalPaisa = 10_000_000L,
            drawingsPaisa = 1_500_000L
        )
        val res = StudentAccountingEngine.buildFinancialStatements(input)
        assertEquals(11_000_000L, res.costOfGoodsSoldPaisa)
        assertEquals(9_000_000L, res.grossProfitPaisa)
        assertEquals(4_500_000L, res.netProfitPaisa)
        assertEquals(18_000_000L, res.totalAssetsPaisa)
        assertEquals(18_000_000L, res.totalLiabilitiesAndEquityPaisa)
        assertTrue(res.isBalanceSheetBalanced)
        assertEquals(7_000_000L, res.workingCapitalPaisa)
        assertEquals(4.5, res.currentRatio!!, 0.001)
        assertEquals(3.0, res.quickRatio!!, 0.001)
        assertEquals(45.0, res.grossProfitMarginPct!!, 0.001)
        assertEquals(22.5, res.netProfitMarginPct!!, 0.001)
        assertTrue(res.cashFlowProfitDifferenceNote.en.contains("non-cash"))
    }

    // --- Inventory Valuation: FIFO & Weighted Average ---

    @Test
    fun inventoryValuation_fifoAndWeightedAverageMatchManualCalculations() {
        // Buy 10 @ ৳100, Buy 10 @ ৳120, Sell 15 => 5 units left
        val events = listOf(
            StudentInventoryEvent("Buy 1", InventoryEventType.PURCHASE, 10, 10_000L),
            StudentInventoryEvent("Buy 2", InventoryEventType.PURCHASE, 10, 12_000L),
            StudentInventoryEvent("Sell 1", InventoryEventType.SALE, 15)
        )
        val fifo = StudentAccountingEngine.calculateInventoryValuation(StudentInventoryMethod.FIFO, events)
        assertNull(fifo.error)
        assertEquals(5L, fifo.endingUnits)
        // FIFO COGS: 10*100 + 5*120 = 1600 BDT; Ending: 5*120 = 600 BDT
        assertEquals(160_000L, fifo.costOfGoodsSoldPaisa)
        assertEquals(60_000L, fifo.endingInventoryValuePaisa)

        val wa = StudentAccountingEngine.calculateInventoryValuation(StudentInventoryMethod.WEIGHTED_AVERAGE, events)
        assertNull(wa.error)
        assertEquals(5L, wa.endingUnits)
        // WA avg cost = (1000+1200)/20 = 110 BDT; COGS: 15*110 = 1650 BDT; Ending: 5*110 = 550 BDT
        assertEquals(165_000L, wa.costOfGoodsSoldPaisa)
        assertEquals(55_000L, wa.endingInventoryValuePaisa)
    }

    @Test
    fun inventoryValuation_reportsErrorWhenSaleExceedsAvailableStock() {
        val events = listOf(
            StudentInventoryEvent("Buy 1", InventoryEventType.PURCHASE, 5, 10_000L),
            StudentInventoryEvent("Oversell", InventoryEventType.SALE, 10)
        )
        val fifo = StudentAccountingEngine.calculateInventoryValuation(StudentInventoryMethod.FIFO, events)
        assertNotNull(fifo.error)
        val wa = StudentAccountingEngine.calculateInventoryValuation(StudentInventoryMethod.WEIGHTED_AVERAGE, events)
        assertNotNull(wa.error)
    }
}
