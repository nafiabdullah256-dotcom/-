package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.student.StudentAccountsCatalog
import com.example.domain.CurrencyUtils
import com.example.domain.StudentAccountingEngine
import com.example.model.AppLanguage
import com.example.model.FinancialStatementsInput
import com.example.model.InventoryEventType
import com.example.model.StudentDepreciationMethod
import com.example.model.StudentInventoryMethod
import com.example.ui.theme.DuesAmber
import com.example.ui.theme.DuesContainer
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.ExpenseContainer
import com.example.ui.theme.ExpenseRose
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.TealContainer
import com.example.ui.theme.TealSecondary
import java.util.Locale

private fun parseInputTakaToPaisa(raw: String): Long {
    val norm = CurrencyUtils.normalizeDigits(raw).replace(",", "").trim()
    val value = norm.toDoubleOrNull() ?: 0.0
    return (value.coerceAtLeast(0.0) * 100.0).toLong()
}

private fun parseInputDouble(raw: String, fallback: Double = 0.0): Double {
    val norm = CurrencyUtils.normalizeDigits(raw).replace(",", "").trim()
    return norm.toDoubleOrNull() ?: fallback
}

private fun parseInputInt(raw: String, fallback: Int = 1): Int {
    val norm = CurrencyUtils.normalizeDigits(raw).replace(",", "").trim()
    return (norm.toIntOrNull() ?: fallback).coerceIn(1, 30)
}

@Composable
fun AssetsAndDepreciationWorkshopTool(language: AppLanguage) {
    var method by remember { mutableStateOf(StudentDepreciationMethod.STRAIGHT_LINE) }
    var costInput by remember { mutableStateOf("110000") }
    var salvageInput by remember { mutableStateOf("10000") }
    var rateInput by remember { mutableStateOf("20") }
    var yearsInput by remember { mutableStateOf("5") }
    var disposalProceedsInput by remember { mutableStateOf("45000") }
    var disposalAccDepInput by remember { mutableStateOf("60000") }

    val costPaisa = parseInputTakaToPaisa(costInput)
    val salvagePaisa = parseInputTakaToPaisa(salvageInput)
    val years = parseInputInt(yearsInput, 5)
    val rate = parseInputDouble(rateInput, 20.0)

    val result = remember(method, costPaisa, salvagePaisa, years, rate) {
        if (method == StudentDepreciationMethod.STRAIGHT_LINE) {
            StudentAccountingEngine.calculateStraightLineDepreciation(costPaisa, salvagePaisa, years)
        } else {
            StudentAccountingEngine.calculateWrittenDownValueDepreciation(costPaisa, rate, years, salvagePaisa)
        }
    }

    val disposal = remember(costPaisa, disposalAccDepInput, disposalProceedsInput) {
        StudentAccountingEngine.calculateAssetDisposal(
            costPaisa = costPaisa,
            accumulatedDepreciationPaisa = parseInputTakaToPaisa(disposalAccDepInput),
            saleProceedsPaisa = parseInputTakaToPaisa(disposalProceedsInput)
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StudentDepreciationMethod.entries.forEach { m ->
                    FilterChip(
                        selected = method == m,
                        onClick = { method = m },
                        label = { Text(m.label.get(language)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = EmeraldContainer,
                            selectedLabelColor = EmeraldDeep
                        )
                    )
                }
            }
        }

        item {
            WorkshopCard(
                title = if (language == AppLanguage.BN) "অবচয় সময়সূচি (SLM / WDV)" else "Depreciation Schedule"
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumField(if (language == AppLanguage.BN) "ক্রয়মূল্য (৳)" else "Cost (৳)", costInput, { costInput = it }, Modifier.weight(1f))
                    NumField(if (language == AppLanguage.BN) "ভগ্নাবশেষ (৳)" else "Salvage (৳)", salvageInput, { salvageInput = it }, Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumField(if (language == AppLanguage.BN) "আয়ুষ্কাল (বছর)" else "Years", yearsInput, { yearsInput = it }, Modifier.weight(1f))
                    if (method == StudentDepreciationMethod.WRITTEN_DOWN_VALUE) {
                        NumField(if (language == AppLanguage.BN) "হার (%)" else "Rate (%)", rateInput, { rateInput = it }, Modifier.weight(1f))
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth()) {
                    Text(if (language == AppLanguage.BN) "বছর" else "Yr", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.5f))
                    Text(if (language == AppLanguage.BN) "প্রারম্ভিক" else "Opening", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                    Text(if (language == AppLanguage.BN) "অবচয়" else "Dep.", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                    Text(if (language == AppLanguage.BN) "সমাপনী" else "Closing", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                result.schedule.forEach { row ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                        Text("${row.year}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(0.5f))
                        Text(CurrencyUtils.formatTaka(row.openingBookValuePaisa, language), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                        Text(CurrencyUtils.formatTaka(row.depreciationPaisa, language), style = MaterialTheme.typography.bodySmall, color = ExpenseRose, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                        Text(CurrencyUtils.formatTaka(row.closingBookValuePaisa, language), style = MaterialTheme.typography.bodySmall, color = EmeraldDeep, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Text(
                    text = "${if (language == AppLanguage.BN) "মোট অবচয়" else "Total Depreciation"}: ${CurrencyUtils.formatTaka(result.totalDepreciationPaisa, language)}",
                    style = MaterialTheme.typography.titleSmall,
                    color = EmeraldPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        item {
            WorkshopCard(
                title = if (language == AppLanguage.BN) "স্থায়ী সম্পদ বিক্রয় (Disposal)" else "Fixed Asset Disposal Calculator"
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumField(if (language == AppLanguage.BN) "পুঞ্জীভূত অবচয়" else "Acc. Dep. (৳)", disposalAccDepInput, { disposalAccDepInput = it }, Modifier.weight(1f))
                    NumField(if (language == AppLanguage.BN) "বিক্রয়মূল্য (৳)" else "Proceeds (৳)", disposalProceedsInput, { disposalProceedsInput = it }, Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    "${if (language == AppLanguage.BN) "নিট বইমূল্য (NBV)" else "Net Book Value (NBV)"}: ${CurrencyUtils.formatTaka(disposal.netBookValuePaisa, language)}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                val glText = when {
                    disposal.gainOrLossPaisa > 0 -> "${if (language == AppLanguage.BN) "বিক্রয় লাভ" else "Gain on Disposal"}: ${CurrencyUtils.formatTaka(disposal.gainOrLossPaisa, language)}"
                    disposal.gainOrLossPaisa < 0 -> "${if (language == AppLanguage.BN) "বিক্রয় ক্ষতি" else "Loss on Disposal"}: ${CurrencyUtils.formatTaka(-disposal.gainOrLossPaisa, language)}"
                    else -> if (language == AppLanguage.BN) "কোনো লাভ বা ক্ষতি নেই" else "Break-even (৳ 0)"
                }
                Text(
                    glText,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (disposal.gainOrLossPaisa >= 0) IncomeGreen else ExpenseRose
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    if (language == AppLanguage.BN) "স্বয়ংক্রিয় জাবেদা দাখিলা:" else "Balanced Disposal Journal Entry:",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                disposal.journalLines.forEach { line ->
                    val acct = StudentAccountsCatalog.byCode[line.accountCode]?.name?.get(language) ?: line.accountCode
                    val side = if (line.debitPaisa > 0) "Dr." else "Cr."
                    val amt = CurrencyUtils.formatTaka(if (line.debitPaisa > 0) line.debitPaisa else line.creditPaisa, language)
                    Text("• $acct ($side): $amt", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}

@Composable
fun LoansAndCapitalWorkshopTool(language: AppLanguage) {
    var principalInput by remember { mutableStateOf("200000") }
    var rateInput by remember { mutableStateOf("10") }
    var yearsInput by remember { mutableStateOf("3") }

    var openCapInput by remember { mutableStateOf("200000") }
    var addCapInput by remember { mutableStateOf("50000") }
    var revInput by remember { mutableStateOf("180000") }
    var expInput by remember { mutableStateOf("110000") }
    var drawInput by remember { mutableStateOf("25000") }

    val loan = remember(principalInput, rateInput, yearsInput) {
        StudentAccountingEngine.calculateLoanSchedule(
            principalPaisa = parseInputTakaToPaisa(principalInput),
            annualInterestRatePercent = parseInputDouble(rateInput, 10.0),
            periodsYears = parseInputInt(yearsInput, 3)
        )
    }

    val equity = remember(openCapInput, addCapInput, revInput, expInput, drawInput) {
        StudentAccountingEngine.calculateCapitalEquity(
            openingCapitalPaisa = parseInputTakaToPaisa(openCapInput),
            additionalCapitalPaisa = parseInputTakaToPaisa(addCapInput),
            revenuePaisa = parseInputTakaToPaisa(revInput),
            expensesPaisa = parseInputTakaToPaisa(expInput),
            drawingsPaisa = parseInputTakaToPaisa(drawInput)
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            WorkshopCard(
                title = if (language == AppLanguage.BN) "ঋণ, সুদ ও কিস্তি সূচি" else "Loan, Interest & Repayment"
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumField(if (language == AppLanguage.BN) "ঋণ (৳)" else "Principal", principalInput, { principalInput = it }, Modifier.weight(1.2f))
                    NumField(if (language == AppLanguage.BN) "সুদ (%)" else "Rate %", rateInput, { rateInput = it }, Modifier.weight(0.8f))
                    NumField(if (language == AppLanguage.BN) "বছর" else "Years", yearsInput, { yearsInput = it }, Modifier.weight(0.7f))
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text("${if (language == AppLanguage.BN) "সরল সুদ" else "Simple Interest"}: ${CurrencyUtils.formatTaka(loan.simpleTotalInterestPaisa, language)}", style = MaterialTheme.typography.bodySmall)
                Text("${if (language == AppLanguage.BN) "বার্ষিক সমান কিস্তি" else "Annual Installment"}: ${CurrencyUtils.formatTaka(loan.periodicPaymentPaisa, language)}", style = MaterialTheme.typography.titleSmall, color = EmeraldPrimary, fontWeight = FontWeight.Bold)
                Text("${if (language == AppLanguage.BN) "ক্রমহ্রাসমান মোট সুদ" else "Amortized Total Interest"}: ${CurrencyUtils.formatTaka(loan.totalInterestPaisa, language)}", style = MaterialTheme.typography.bodySmall)
                Spacer(modifier = Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth()) {
                    Text(if (language == AppLanguage.BN) "বছর" else "Yr", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.45f))
                    Text(if (language == AppLanguage.BN) "সুদ" else "Interest", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                    Text(if (language == AppLanguage.BN) "আসল" else "Principal", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                    Text(if (language == AppLanguage.BN) "বাকি" else "Closing", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                loan.schedule.forEach { row ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                        Text("${row.period}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(0.45f))
                        Text(CurrencyUtils.formatTaka(row.interestPaisa, language), style = MaterialTheme.typography.bodySmall, color = ExpenseRose, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                        Text(CurrencyUtils.formatTaka(row.principalRepaidPaisa, language), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                        Text(CurrencyUtils.formatTaka(row.closingPrincipalPaisa, language), style = MaterialTheme.typography.bodySmall, color = EmeraldDeep, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        item {
            WorkshopCard(
                title = if (language == AppLanguage.BN) "মূলধন, উত্তোলন ও মালিকানা স্বত্ব" else "Capital, Drawings & Equity"
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumField(if (language == AppLanguage.BN) "প্রারম্ভিক মূলধন" else "Opening Cap.", openCapInput, { openCapInput = it }, Modifier.weight(1f))
                    NumField(if (language == AppLanguage.BN) "অতিরিক্ত মূলধন" else "Add. Cap.", addCapInput, { addCapInput = it }, Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumField(if (language == AppLanguage.BN) "মোট আয়" else "Revenue", revInput, { revInput = it }, Modifier.weight(1f))
                    NumField(if (language == AppLanguage.BN) "মোট ব্যয়" else "Expenses", expInput, { expInput = it }, Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(8.dp))
                NumField(if (language == AppLanguage.BN) "উত্তোলন (Drawings)" else "Drawings", drawInput, { drawInput = it }, Modifier.fillMaxWidth())
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    "${if (language == AppLanguage.BN) "নিট মুনাফা / ক্ষতি" else "Net Profit / Loss"}: ${CurrencyUtils.formatTaka(equity.netProfitOrLossPaisa, language)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (equity.netProfitOrLossPaisa >= 0) IncomeGreen else ExpenseRose,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    "${if (language == AppLanguage.BN) "সমাপনী মালিকানা স্বত্ব" else "Ending Owner's Equity"}: ${CurrencyUtils.formatTaka(equity.endingEquityPaisa, language)}",
                    style = MaterialTheme.typography.titleMedium,
                    color = EmeraldPrimary,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun FinancialStatementsWorkshopTool(language: AppLanguage) {
    // Balanced default example so students immediately see a reconciling Balance Sheet
    val defaultInput = remember {
        FinancialStatementsInput(
            salesPaisa = 50_000_000L, // 500,000
            openingInventoryPaisa = 5_000_000L, // 50,000
            purchasesPaisa = 28_000_000L, // 280,000
            directExpensesPaisa = 2_000_000L, // 20,000
            closingInventoryPaisa = 7_000_000L, // 70,000 → COGS = 280k, GP = 220k
            operatingExpensesPaisa = 10_000_000L, // 100,000
            depreciationExpensePaisa = 2_000_000L, // 20,000
            interestExpensePaisa = 1_000_000L, // 10,000 → Net Profit = 90,000
            nonCurrentAssetsGrossPaisa = 30_000_000L, // 300,000
            accumulatedDepreciationPaisa = 6_000_000L, // 60,000 → Net NCA = 240,000
            cashAndBankPaisa = 11_000_000L, // 110,000
            receivablesPaisa = 8_000_000L, // 80,000
            payablesPaisa = 6_000_000L, // 60,000
            shortTermLoansPaisa = 4_000_000L, // 40,000
            longTermLoansPaisa = 10_000_000L, // 100,000
            openingCapitalPaisa = 25_000_000L, // 250,000
            drawingsPaisa = 4_000_000L // 40,000 → Equity = 300,000; L+E = 500,000; Assets = 240+110+80+70 = 500,000
        )
    }

    var salesIn by remember { mutableStateOf("500000") }
    var purchasesIn by remember { mutableStateOf("280000") }
    var closingInvIn by remember { mutableStateOf("70000") }
    var opExIn by remember { mutableStateOf("100000") }
    var depIn by remember { mutableStateOf("20000") }

    val fs = remember(salesIn, purchasesIn, closingInvIn, opExIn, depIn) {
        StudentAccountingEngine.buildFinancialStatements(
            defaultInput.copy(
                salesPaisa = parseInputTakaToPaisa(salesIn),
                purchasesPaisa = parseInputTakaToPaisa(purchasesIn),
                closingInventoryPaisa = parseInputTakaToPaisa(closingInvIn),
                operatingExpensesPaisa = parseInputTakaToPaisa(opExIn),
                depreciationExpensePaisa = parseInputTakaToPaisa(depIn)
            )
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            WorkshopCard(
                title = if (language == AppLanguage.BN) "দ্রুত ইনপুট (টাকা)" else "Quick Inputs (৳)"
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumField(if (language == AppLanguage.BN) "বিক্রয়" else "Sales", salesIn, { salesIn = it }, Modifier.weight(1f))
                    NumField(if (language == AppLanguage.BN) "ক্রয়" else "Purchases", purchasesIn, { purchasesIn = it }, Modifier.weight(1f))
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumField(if (language == AppLanguage.BN) "সমাপনী মজুদ" else "Closing Inv.", closingInvIn, { closingInvIn = it }, Modifier.weight(1f))
                    NumField(if (language == AppLanguage.BN) "পরিচালন ব্যয়" else "Op. Expense", opExIn, { opExIn = it }, Modifier.weight(1f))
                    NumField(if (language == AppLanguage.BN) "অবচয়" else "Dep.", depIn, { depIn = it }, Modifier.weight(0.8f))
                }
            }
        }

        item {
            WorkshopCard(
                title = if (language == AppLanguage.BN) "ক্রয়-বিক্রয় ও লাভ-ক্ষতি বিবরণী" else "Trading & Profit/Loss Account"
            ) {
                StatementRow(if (language == AppLanguage.BN) "নিট বিক্রয়" else "Net Sales", fs.netSalesPaisa, language)
                StatementRow(if (language == AppLanguage.BN) "বিক্রীত পণ্যের ব্যয় (COGS)" else "Cost of Goods Sold", fs.costOfGoodsSoldPaisa, language)
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                StatementRow(if (language == AppLanguage.BN) "মোট মুনাফা (Gross Profit)" else "Gross Profit", fs.grossProfitPaisa, language, highlight = true)
                StatementRow(if (language == AppLanguage.BN) "পরিচালন, অবচয় ও সুদ ব্যয়" else "Operating, Dep. & Interest", fs.totalOperatingAndOtherExpensesPaisa, language)
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                StatementRow(if (language == AppLanguage.BN) "নিট মুনাফা (Net Profit)" else "Net Profit", fs.netProfitPaisa, language, highlight = true)
            }
        }

        item {
            WorkshopCard(
                title = if (language == AppLanguage.BN) "উদ্বৃত্তপত্র (Balance Sheet)" else "Balance Sheet Snapshot"
            ) {
                StatementRow(if (language == AppLanguage.BN) "নিট স্থায়ী সম্পদ" else "Net Non-Current Assets", fs.netNonCurrentAssetsPaisa, language)
                StatementRow(if (language == AppLanguage.BN) "মোট চলতি সম্পদ" else "Total Current Assets", fs.totalCurrentAssetsPaisa, language)
                StatementRow(if (language == AppLanguage.BN) "মোট সম্পদ" else "Total Assets", fs.totalAssetsPaisa, language, highlight = true)
                Spacer(modifier = Modifier.height(6.dp))
                StatementRow(if (language == AppLanguage.BN) "মোট দায় (চলতি + দীর্ঘ)" else "Total Liabilities", fs.totalLiabilitiesPaisa, language)
                StatementRow(if (language == AppLanguage.BN) "সমাপনী মালিকানা স্বত্ব" else "Ending Owner's Equity", fs.endingEquityPaisa, language)
                StatementRow(if (language == AppLanguage.BN) "মোট দায় ও স্বত্ব" else "Total Liab. & Equity", fs.totalLiabilitiesAndEquityPaisa, language, highlight = true)
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (fs.isBalanceSheetBalanced) EmeraldContainer else ExpenseContainer
                ) {
                    Text(
                        text = if (fs.isBalanceSheetBalanced) {
                            if (language == AppLanguage.BN) "উদ্বৃত্তপত্র সমান ✓ (Assets = Liab. + Equity)" else "Balanced ✓ (Assets = Liab. + Equity)"
                        } else {
                            if (language == AppLanguage.BN) "ইনপুট পরিবর্তনের কারণে পার্থক্য: ${CurrencyUtils.formatTaka(kotlin.math.abs(fs.balanceDifferencePaisa), language)} (সংশ্লিষ্ট নগদ/দায় সমন্বয় করুন)"
                            else "Difference from edited input: ${CurrencyUtils.formatTaka(kotlin.math.abs(fs.balanceDifferencePaisa), language)} (adjust matching cash/payable side)"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = if (fs.isBalanceSheetBalanced) EmeraldDeep else ExpenseRose,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }

        item {
            WorkshopCard(
                title = if (language == AppLanguage.BN) "হিসাব অনুপাত ও কার্যকরী মূলধন" else "Key Ratios & Working Capital"
            ) {
                StatementRow(if (language == AppLanguage.BN) "কার্যকরী মূলধন" else "Working Capital", fs.workingCapitalPaisa, language, highlight = true)
                Text("${if (language == AppLanguage.BN) "চলতি অনুপাত" else "Current Ratio"}: ${fs.currentRatio?.let { String.format(Locale.US, "%.2f", it) } ?: "—"}x", style = MaterialTheme.typography.bodyMedium)
                Text("${if (language == AppLanguage.BN) "ত্বরিত অনুপাত (Quick)" else "Quick Ratio"}: ${fs.quickRatio?.let { String.format(Locale.US, "%.2f", it) } ?: "—"}x", style = MaterialTheme.typography.bodyMedium)
                Text("${if (language == AppLanguage.BN) "মোট মুনাফা হার" else "Gross Margin"}: ${fs.grossProfitMarginPct?.let { String.format(Locale.US, "%.1f%%", it) } ?: "—"}", style = MaterialTheme.typography.bodyMedium)
                Text("${if (language == AppLanguage.BN) "নিট মুনাফা হার" else "Net Margin"}: ${fs.netProfitMarginPct?.let { String.format(Locale.US, "%.1f%%", it) } ?: "—"}", style = MaterialTheme.typography.bodyMedium)
                Text("${if (language == AppLanguage.BN) "ঋণ-ইক্যুইটি অনুপাত" else "Debt / Equity"}: ${fs.debtToEquityRatio?.let { String.format(Locale.US, "%.2f", it) } ?: "—"}x", style = MaterialTheme.typography.bodyMedium)
                Text("${if (language == AppLanguage.BN) "ROE" else "Return on Equity"}: ${fs.returnOnEquityPct?.let { String.format(Locale.US, "%.1f%%", it) } ?: "—"}", style = MaterialTheme.typography.bodyMedium)
                Spacer(modifier = Modifier.height(8.dp))
                Surface(shape = RoundedCornerShape(10.dp), color = TealContainer.copy(alpha = 0.6f)) {
                    Text(
                        text = fs.cashFlowProfitDifferenceNote.get(language),
                        style = MaterialTheme.typography.bodySmall,
                        color = TealSecondary,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun InventoryValuationWorkshopTool(language: AppLanguage) {
    var method by remember { mutableStateOf(StudentInventoryMethod.FIFO) }
    val events = remember { StudentAccountsCatalog.sampleInventoryEvents() }
    val fifo = remember { StudentAccountingEngine.calculateInventoryValuation(StudentInventoryMethod.FIFO, events) }
    val wa = remember { StudentAccountingEngine.calculateInventoryValuation(StudentInventoryMethod.WEIGHTED_AVERAGE, events) }
    val active = if (method == StudentInventoryMethod.FIFO) fifo else wa

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StudentInventoryMethod.entries.forEach { m ->
                    FilterChip(
                        selected = method == m,
                        onClick = { method = m },
                        label = { Text(if (m == StudentInventoryMethod.FIFO) "FIFO" else if (language == AppLanguage.BN) "ভারযুক্ত গড়" else "Weighted Avg.") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = EmeraldContainer, selectedLabelColor = EmeraldDeep)
                    )
                }
            }
        }

        item {
            Surface(shape = RoundedCornerShape(14.dp), color = DuesContainer.copy(alpha = 0.6f)) {
                Text(
                    text = if (language == AppLanguage.BN) {
                        "IAS 2 নোট: আন্তর্জাতিক মানদণ্ডে FIFO ও ভারযুক্ত গড় অনুমোদিত; LIFO অনুমোদিত নয়।"
                    } else {
                        "IAS 2 Note: FIFO and Weighted Average are permitted under IFRS; LIFO is prohibited."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = DuesAmber,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        item {
            WorkshopCard(title = active.method.label.get(language)) {
                StatementRow(if (language == AppLanguage.BN) "মোট ক্রয় ব্যয়" else "Total Purchases Cost", active.totalPurchasesCostPaisa, language)
                StatementRow(if (language == AppLanguage.BN) "বিক্রীত পণ্যের ব্যয় (COGS)" else "COGS", active.costOfGoodsSoldPaisa, language, highlight = true)
                StatementRow(if (language == AppLanguage.BN) "সমাপনী মজুদ (${active.endingUnits} একক)" else "Ending Stock (${active.endingUnits} units)", active.endingInventoryValuePaisa, language, highlight = true)
            }
        }

        item {
            WorkshopCard(title = if (language == AppLanguage.BN) "ধাপে ধাপে মজুদ লেজার" else "Step-by-Step Valuation Schedule") {
                active.steps.forEachIndexed { idx, step ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(step.label, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                "${if (step.type == InventoryEventType.PURCHASE) "IN" else "OUT"}: ${step.quantity} | ${if (language == AppLanguage.BN) "অবশিষ্ট" else "On Hand"}: ${step.remainingUnits}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                CurrencyUtils.formatTaka(step.transactionCostPaisa, language),
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (step.type == InventoryEventType.PURCHASE) TealSecondary else ExpenseRose,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                CurrencyUtils.formatTaka(step.remainingValuePaisa, language),
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldDeep
                            )
                        }
                    }
                    if (idx < active.steps.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }

        item {
            WorkshopCard(title = if (language == AppLanguage.BN) "FIFO বনাম ভারযুক্ত গড় তুলনা" else "FIFO vs. Weighted Average Comparison") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(if (language == AppLanguage.BN) "সূচক" else "Metric", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text("FIFO", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                    Text(if (language == AppLanguage.BN) "গড়" else "W. Avg", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Text("COGS", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    Text(CurrencyUtils.formatTaka(fifo.costOfGoodsSoldPaisa, language), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                    Text(CurrencyUtils.formatTaka(wa.costOfGoodsSoldPaisa, language), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                }
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Text(if (language == AppLanguage.BN) "সমাপনী" else "Ending", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    Text(CurrencyUtils.formatTaka(fifo.endingInventoryValuePaisa, language), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                    Text(CurrencyUtils.formatTaka(wa.endingInventoryValuePaisa, language), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
fun WorkshopCard(
    title: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun NumField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label, maxLines = 1) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    )
}

@Composable
private fun StatementRow(label: String, paisa: Long, language: AppLanguage, highlight: Boolean = false) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = if (highlight) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
            fontWeight = if (highlight) FontWeight.Bold else FontWeight.Normal,
            color = if (highlight) EmeraldDeep else MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = CurrencyUtils.formatTaka(paisa, language),
            style = if (highlight) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
            fontWeight = if (highlight) FontWeight.Bold else FontWeight.SemiBold,
            color = if (highlight) EmeraldPrimary else MaterialTheme.colorScheme.onSurface
        )
    }
}
