import { formatTaka, toSafeInteger } from './currency';
import type {
  AssetDisposalResult,
  CapitalEquityResult,
  DepreciationResult,
  DepreciationScheduleYear,
  EntrySide,
  FinancialStatementsInput,
  FinancialStatementsResult,
  InventoryValuationResult,
  InventoryValuationStep,
  JournalValidationResult,
  LoanCalculationResult,
  LoanRepaymentYear,
  LocalizedText,
  PracticeJournalEntry,
  PracticeJournalLine,
  PracticeLedgerAccount,
  PracticeLedgerPosting,
  PracticeTrialBalance,
  PracticeTrialBalanceRow,
  StudentInventoryEvent,
  StudentInventoryMethod,
  WorkshopAccount,
} from '../types/student';

/**
 * Pure TypeScript double-entry accounting & financial calculation engine for Student Mode.
 * Mirrors Android `com.example.domain.StudentAccountingEngine`.
 * Uses integer paisa (1 BDT = 100 paisa) and BigInt intermediates for zero drift.
 */

function bigAbs(v: bigint): bigint {
  return v < 0n ? -v : v;
}

function clampBig(value: bigint, min: bigint, max: bigint): bigint {
  if (value < min) return min;
  if (value > max) return max;
  return value;
}

// --- 1. Double-Entry Journal Validation ---

export function validateJournalEntry(
  lines: PracticeJournalLine[],
  accountsByCode: Record<string, WorkshopAccount>
): JournalValidationResult {
  const reasons: LocalizedText[] = [];
  const nonZeroLines = lines.filter((l) => l.debitPaisa !== 0 || l.creditPaisa !== 0);

  if (nonZeroLines.length < 2) {
    reasons.push({
      bn: "দু'তরফা দাখিলা পদ্ধতির জন্য কমপক্ষে ২টি হিসাবের সারি (ডেবিট ও ক্রেডিট) প্রয়োজন।",
      en: 'Double-entry requires at least 2 non-zero lines (Debit and Credit).',
    });
  }

  let totalDebit = 0n;
  let totalCredit = 0n;

  nonZeroLines.forEach((line, idx) => {
    const rowNum = idx + 1;
    if (!line.accountCode.trim() || !(line.accountCode in accountsByCode)) {
      reasons.push({
        bn: `সারি ${rowNum}: একটি বৈধ হিসাব নির্বাচন করুন।`,
        en: `Row ${rowNum}: Please select a valid account.`,
      });
    }
    if (!Number.isSafeInteger(line.debitPaisa) || !Number.isSafeInteger(line.creditPaisa)) {
      reasons.push({
        bn: `সারি ${rowNum}: টাকার পরিমাণ অবশ্যই পূর্ণসংখ্যার পয়সা হতে হবে।`,
        en: `Row ${rowNum}: Amounts must be exact safe integers.`,
      });
      return;
    }
    if (line.debitPaisa < 0 || line.creditPaisa < 0) {
      reasons.push({
        bn: `সারি ${rowNum}: টাকার পরিমাণ ঋণাত্মক হতে পারবে না।`,
        en: `Row ${rowNum}: Amounts cannot be negative.`,
      });
    }
    if (line.debitPaisa > 0 && line.creditPaisa > 0) {
      reasons.push({
        bn: `সারি ${rowNum}: একই সারিতে ডেবিট এবং ক্রেডিট উভয়ই দেওয়া যাবে না।`,
        en: `Row ${rowNum}: A single line cannot have both Debit and Credit amounts.`,
      });
    }
    totalDebit += BigInt(line.debitPaisa);
    totalCredit += BigInt(line.creditPaisa);
  });

  if (totalDebit === 0n && totalCredit === 0n) {
    reasons.push({
      bn: 'মোট ডেবিট এবং ক্রেডিট পরিমাণ শূন্যের বেশি হতে হবে।',
      en: 'Total Debit and Credit must be greater than zero.',
    });
  } else if (totalDebit !== totalCredit) {
    const diff = toSafeInteger(bigAbs(totalDebit - totalCredit), 'journal difference');
    const diffBn = formatTaka(diff, 'bn');
    const diffEn = formatTaka(diff, 'en');
    const heavierBn = totalDebit > totalCredit ? 'ডেবিট দিক বেশি' : 'ক্রেডিট দিক বেশি';
    const heavierEn = totalDebit > totalCredit ? 'Debit side is higher' : 'Credit side is higher';
    reasons.push({
      bn: `জাবেদা সমান নয় (${heavierBn} ${diffBn})। মোট ডেবিট ও মোট ক্রেডিট সমান হতে হবে।`,
      en: `Journal is out of balance (${heavierEn} by ${diffEn}). Total Debit must equal Total Credit.`,
    });
  }

  return reasons.length === 0
    ? { valid: true, totalAmountPaisa: toSafeInteger(totalDebit, 'journal total') }
    : { valid: false, reasons };
}

// --- 2. Ledger T-Account Posting ---

export function buildLedgers(
  entries: PracticeJournalEntry[],
  accountsByCode: Record<string, WorkshopAccount>
): PracticeLedgerAccount[] {
  const debitsByCode = new Map<string, PracticeLedgerPosting[]>();
  const creditsByCode = new Map<string, PracticeLedgerPosting[]>();

  for (const entry of entries) {
    const debitNames: string[] = [];
    const creditNames: string[] = [];

    for (const line of entry.lines) {
      const acct = accountsByCode[line.accountCode];
      if (!acct) continue;
      if (line.debitPaisa > 0 && !debitNames.includes(acct.name.en)) {
        debitNames.push(acct.name.en);
      }
      if (line.creditPaisa > 0 && !creditNames.includes(acct.name.en)) {
        creditNames.push(acct.name.en);
      }
    }

    for (const line of entry.lines) {
      if (!(line.accountCode in accountsByCode)) continue;
      if (line.debitPaisa > 0) {
        const counter = creditNames.length > 0 ? creditNames.join(', ') : 'Sundries';
        const list = debitsByCode.get(line.accountCode) ?? [];
        list.push({
          entryId: entry.id ?? 0,
          dateLabel: entry.dateLabel,
          counterParticular: `To ${counter}`,
          narration: entry.narration,
          side: 'DEBIT',
          amountPaisa: line.debitPaisa,
        });
        debitsByCode.set(line.accountCode, list);
      }
      if (line.creditPaisa > 0) {
        const counter = debitNames.length > 0 ? debitNames.join(', ') : 'Sundries';
        const list = creditsByCode.get(line.accountCode) ?? [];
        list.push({
          entryId: entry.id ?? 0,
          dateLabel: entry.dateLabel,
          counterParticular: `By ${counter}`,
          narration: entry.narration,
          side: 'CREDIT',
          amountPaisa: line.creditPaisa,
        });
        creditsByCode.set(line.accountCode, list);
      }
    }
  }

  const usedCodes = new Set<string>([...debitsByCode.keys(), ...creditsByCode.keys()]);
  const ledgers: PracticeLedgerAccount[] = [];

  for (const code of usedCodes) {
    const account = accountsByCode[code];
    if (!account) continue;
    const drList = debitsByCode.get(code) ?? [];
    const crList = creditsByCode.get(code) ?? [];
    const totalDrBig = drList.reduce((acc, p) => acc + BigInt(p.amountPaisa), 0n);
    const totalCrBig = crList.reduce((acc, p) => acc + BigInt(p.amountPaisa), 0n);
    const netBig = totalDrBig - totalCrBig;
    const closingSide: EntrySide | null =
      netBig > 0n ? 'DEBIT' : netBig < 0n ? 'CREDIT' : null;
    ledgers.push({
      account,
      debitPostings: drList,
      creditPostings: crList,
      totalDebitPaisa: toSafeInteger(totalDrBig, `ledger(${code}).dr`),
      totalCreditPaisa: toSafeInteger(totalCrBig, `ledger(${code}).cr`),
      closingBalancePaisa: toSafeInteger(bigAbs(netBig), `ledger(${code}).closing`),
      closingSide,
    });
  }

  return ledgers.sort((a, b) => a.account.code.localeCompare(b.account.code));
}

// --- 3. Trial Balance Generation ---

export function buildTrialBalance(ledgers: PracticeLedgerAccount[]): PracticeTrialBalance {
  const rows: PracticeTrialBalanceRow[] = [];
  let totalDrBig = 0n;
  let totalCrBig = 0n;

  for (const ledger of ledgers) {
    if (ledger.closingBalancePaisa <= 0 || ledger.closingSide === null) continue;
    const dr = ledger.closingSide === 'DEBIT' ? ledger.closingBalancePaisa : 0;
    const cr = ledger.closingSide === 'CREDIT' ? ledger.closingBalancePaisa : 0;
    totalDrBig += BigInt(dr);
    totalCrBig += BigInt(cr);
    rows.push({
      account: ledger.account,
      debitBalancePaisa: dr,
      creditBalancePaisa: cr,
    });
  }

  return {
    rows,
    totalDebitPaisa: toSafeInteger(totalDrBig, 'trialBalance.dr'),
    totalCreditPaisa: toSafeInteger(totalCrBig, 'trialBalance.cr'),
    isBalanced: totalDrBig === totalCrBig,
    differencePaisa: toSafeInteger(bigAbs(totalDrBig - totalCrBig), 'trialBalance.diff'),
  };
}

// --- 4. Depreciation (SLM & WDV) ---

export function calculateStraightLineDepreciation(
  costPaisa: number,
  salvageValuePaisa: number,
  usefulLifeYears: number
): DepreciationResult {
  if (costPaisa <= 0 || usefulLifeYears <= 0 || !Number.isInteger(usefulLifeYears)) {
    return { method: 'STRAIGHT_LINE', schedule: [], totalDepreciationPaisa: 0 };
  }
  const costBig = BigInt(costPaisa);
  const safeSalvage = clampBig(BigInt(salvageValuePaisa), 0n, costBig);
  const depreciableBase = costBig - safeSalvage;
  const yearsBig = BigInt(usefulLifeYears);
  const baseAnnualDep = depreciableBase / yearsBig;

  const schedule: DepreciationScheduleYear[] = [];
  let accumulated = 0n;
  let opening = costBig;

  for (let year = 1; year <= usefulLifeYears; year++) {
    const dep =
      year === usefulLifeYears
        ? depreciableBase - accumulated > 0n
          ? depreciableBase - accumulated
          : 0n
        : baseAnnualDep;
    accumulated += dep;
    const rawClosing = costBig - accumulated;
    const closing = rawClosing < safeSalvage ? safeSalvage : rawClosing;
    schedule.push({
      year,
      openingBookValuePaisa: toSafeInteger(opening, 'slm.opening'),
      depreciationPaisa: toSafeInteger(dep, 'slm.dep'),
      accumulatedDepreciationPaisa: toSafeInteger(accumulated, 'slm.acc'),
      closingBookValuePaisa: toSafeInteger(closing, 'slm.closing'),
    });
    opening = closing;
  }

  return {
    method: 'STRAIGHT_LINE',
    schedule,
    totalDepreciationPaisa: toSafeInteger(accumulated, 'slm.total'),
  };
}

export function calculateWrittenDownValueDepreciation(
  costPaisa: number,
  annualRatePercent: number,
  years: number,
  salvageFloorPaisa = 0
): DepreciationResult {
  if (
    costPaisa <= 0 ||
    annualRatePercent <= 0 ||
    years <= 0 ||
    !Number.isInteger(years) ||
    !Number.isFinite(annualRatePercent)
  ) {
    return { method: 'WRITTEN_DOWN_VALUE', schedule: [], totalDepreciationPaisa: 0 };
  }
  const costBig = BigInt(costPaisa);
  const safeFloor = clampBig(BigInt(salvageFloorPaisa), 0n, costBig);
  const rate = Math.min(1, Math.max(0, annualRatePercent / 100));

  const schedule: DepreciationScheduleYear[] = [];
  let opening = costBig;
  let accumulated = 0n;

  for (let year = 1; year <= years; year++) {
    const maxAllowed = opening - safeFloor > 0n ? opening - safeFloor : 0n;
    const rawDep = BigInt(Math.round(Number(opening) * rate));
    const dep = rawDep > maxAllowed ? maxAllowed : rawDep;
    accumulated += dep;
    const closing = opening - dep;
    schedule.push({
      year,
      openingBookValuePaisa: toSafeInteger(opening, 'wdv.opening'),
      depreciationPaisa: toSafeInteger(dep, 'wdv.dep'),
      accumulatedDepreciationPaisa: toSafeInteger(accumulated, 'wdv.acc'),
      closingBookValuePaisa: toSafeInteger(closing, 'wdv.closing'),
    });
    opening = closing;
  }

  return {
    method: 'WRITTEN_DOWN_VALUE',
    schedule,
    totalDepreciationPaisa: toSafeInteger(accumulated, 'wdv.total'),
  };
}

// --- 5. Fixed Asset Disposal ---

export function calculateAssetDisposal(
  costPaisa: number,
  accumulatedDepreciationPaisa: number,
  saleProceedsPaisa: number,
  codes?: {
    assetAccountCode?: string;
    accumulatedDepCode?: string;
    cashAccountCode?: string;
    gainAccountCode?: string;
    lossAccountCode?: string;
  }
): AssetDisposalResult {
  const assetAccountCode = codes?.assetAccountCode ?? '1510';
  const accumulatedDepCode = codes?.accumulatedDepCode ?? '1590';
  const cashAccountCode = codes?.cashAccountCode ?? '1010';
  const gainAccountCode = codes?.gainAccountCode ?? '4200';
  const lossAccountCode = codes?.lossAccountCode ?? '5600';

  const safeCost = BigInt(costPaisa) > 0n ? BigInt(costPaisa) : 0n;
  const safeAccDep = clampBig(BigInt(accumulatedDepreciationPaisa), 0n, safeCost);
  const safeProceeds = BigInt(saleProceedsPaisa) > 0n ? BigInt(saleProceedsPaisa) : 0n;
  const nbv = safeCost - safeAccDep;
  const gainOrLoss = safeProceeds - nbv;

  const lines: PracticeJournalLine[] = [];
  if (safeProceeds > 0n) {
    lines.push({
      accountCode: cashAccountCode,
      debitPaisa: toSafeInteger(safeProceeds, 'disposal.cash'),
      creditPaisa: 0,
    });
  }
  if (safeAccDep > 0n) {
    lines.push({
      accountCode: accumulatedDepCode,
      debitPaisa: toSafeInteger(safeAccDep, 'disposal.accDep'),
      creditPaisa: 0,
    });
  }
  if (gainOrLoss < 0n) {
    lines.push({
      accountCode: lossAccountCode,
      debitPaisa: toSafeInteger(bigAbs(gainOrLoss), 'disposal.loss'),
      creditPaisa: 0,
    });
  }
  if (safeCost > 0n) {
    lines.push({
      accountCode: assetAccountCode,
      debitPaisa: 0,
      creditPaisa: toSafeInteger(safeCost, 'disposal.cost'),
    });
  }
  if (gainOrLoss > 0n) {
    lines.push({
      accountCode: gainAccountCode,
      debitPaisa: 0,
      creditPaisa: toSafeInteger(gainOrLoss, 'disposal.gain'),
    });
  }

  return {
    netBookValuePaisa: toSafeInteger(nbv, 'disposal.nbv'),
    gainOrLossPaisa: toSafeInteger(gainOrLoss, 'disposal.gainOrLoss'),
    journalLines: lines,
  };
}

// --- 6. Loans & Interest (Simple + Reducing-Balance Installment Schedule) ---

export function calculateLoanSchedule(
  principalPaisa: number,
  annualInterestRatePercent: number,
  periodsYears: number
): LoanCalculationResult {
  if (
    principalPaisa <= 0 ||
    periodsYears <= 0 ||
    !Number.isInteger(periodsYears) ||
    annualInterestRatePercent < 0 ||
    !Number.isFinite(annualInterestRatePercent)
  ) {
    return {
      simpleTotalInterestPaisa: 0,
      periodicPaymentPaisa: 0,
      totalPayablePaisa: 0,
      totalInterestPaisa: 0,
      schedule: [],
    };
  }

  const r = annualInterestRatePercent / 100;
  const simpleInterest = Math.round(principalPaisa * r * periodsYears);
  const annualPayment =
    r === 0
      ? Math.round(principalPaisa / periodsYears)
      : (() => {
          const factor = Math.pow(1 + r, periodsYears);
          return Math.round((principalPaisa * (r * factor)) / (factor - 1));
        })();

  const schedule: LoanRepaymentYear[] = [];
  let remaining = BigInt(principalPaisa);
  let totalInterest = 0n;
  let totalPaid = 0n;
  const annualPaymentBig = BigInt(annualPayment);

  for (let year = 1; year <= periodsYears; year++) {
    const interest = BigInt(Math.round(Number(remaining) * r));
    const principalPart =
      year === periodsYears
        ? remaining
        : clampBig(annualPaymentBig - interest, 0n, remaining);
    const payment = principalPart + interest;
    const closing = remaining - principalPart > 0n ? remaining - principalPart : 0n;
    totalInterest += interest;
    totalPaid += payment;
    schedule.push({
      period: year,
      openingPrincipalPaisa: toSafeInteger(remaining, 'loan.opening'),
      paymentPaisa: toSafeInteger(payment, 'loan.payment'),
      interestPaisa: toSafeInteger(interest, 'loan.interest'),
      principalRepaidPaisa: toSafeInteger(principalPart, 'loan.principal'),
      closingPrincipalPaisa: toSafeInteger(closing, 'loan.closing'),
    });
    remaining = closing;
  }

  return {
    simpleTotalInterestPaisa: simpleInterest,
    periodicPaymentPaisa: annualPayment,
    totalPayablePaisa: toSafeInteger(totalPaid, 'loan.totalPaid'),
    totalInterestPaisa: toSafeInteger(totalInterest, 'loan.totalInterest'),
    schedule,
  };
}

// --- 7. Owner's Capital, Drawings & Equity ---

export function calculateCapitalEquity(
  openingCapitalPaisa: number,
  additionalCapitalPaisa: number,
  revenuePaisa: number,
  expensesPaisa: number,
  drawingsPaisa: number,
  endingAssetsPaisa?: number | null,
  endingLiabilitiesPaisa?: number | null
): CapitalEquityResult {
  const netProfitOrLoss = BigInt(revenuePaisa) - BigInt(expensesPaisa);
  const endingEquity =
    BigInt(openingCapitalPaisa) +
    BigInt(additionalCapitalPaisa) +
    netProfitOrLoss -
    BigInt(drawingsPaisa);

  const hasCheck =
    endingAssetsPaisa !== undefined &&
    endingAssetsPaisa !== null &&
    endingLiabilitiesPaisa !== undefined &&
    endingLiabilitiesPaisa !== null;

  const checkBig = hasCheck
    ? BigInt(endingAssetsPaisa) - BigInt(endingLiabilitiesPaisa)
    : null;

  return {
    netProfitOrLossPaisa: toSafeInteger(netProfitOrLoss, 'equity.netProfit'),
    endingEquityPaisa: toSafeInteger(endingEquity, 'equity.ending'),
    accountingEquationAssetsCheckPaisa:
      checkBig !== null ? toSafeInteger(checkBig, 'equity.check') : null,
    isEquationBalanced: checkBig === null || checkBig === endingEquity,
  };
}

// --- 8. Financial Statements & Ratios ---

export function buildFinancialStatements(
  input: FinancialStatementsInput
): FinancialStatementsResult {
  const salesDiff = BigInt(input.salesPaisa) - BigInt(input.salesReturnsPaisa);
  const netSales = salesDiff > 0n ? salesDiff : 0n;
  const purchasesDiff = BigInt(input.purchasesPaisa) - BigInt(input.purchaseReturnsPaisa);
  const netPurchases = purchasesDiff > 0n ? purchasesDiff : 0n;
  const goodsAvailable =
    BigInt(input.openingInventoryPaisa) + netPurchases + BigInt(input.directExpensesPaisa);
  const cogs = goodsAvailable - BigInt(input.closingInventoryPaisa);
  const grossProfit = netSales - cogs;

  const totalIndirectExpenses =
    BigInt(input.operatingExpensesPaisa) +
    BigInt(input.depreciationExpensePaisa) +
    BigInt(input.interestExpensePaisa);
  const netProfit = grossProfit + BigInt(input.otherIncomePaisa) - totalIndirectExpenses;

  const nonCurrentDiff =
    BigInt(input.nonCurrentAssetsGrossPaisa) - BigInt(input.accumulatedDepreciationPaisa);
  const netNonCurrentAssets = nonCurrentDiff > 0n ? nonCurrentDiff : 0n;
  const totalCurrentAssets =
    BigInt(input.cashAndBankPaisa) +
    BigInt(input.receivablesPaisa) +
    BigInt(input.closingInventoryPaisa) +
    BigInt(input.prepaidExpensesPaisa);
  const totalAssets = netNonCurrentAssets + totalCurrentAssets;

  const totalCurrentLiabilities =
    BigInt(input.payablesPaisa) + BigInt(input.shortTermLoansPaisa);
  const totalLiabilities = totalCurrentLiabilities + BigInt(input.longTermLoansPaisa);

  const endingEquity =
    BigInt(input.openingCapitalPaisa) +
    BigInt(input.additionalCapitalPaisa) +
    netProfit -
    BigInt(input.drawingsPaisa);
  const totalLiabAndEquity = totalLiabilities + endingEquity;
  const diff = totalAssets - totalLiabAndEquity;

  const workingCapital = totalCurrentAssets - totalCurrentLiabilities;
  const currentRatio =
    totalCurrentLiabilities > 0n
      ? Number(totalCurrentAssets) / Number(totalCurrentLiabilities)
      : null;
  const quickAssets = BigInt(input.cashAndBankPaisa) + BigInt(input.receivablesPaisa);
  const quickRatio =
    totalCurrentLiabilities > 0n
      ? Number(quickAssets) / Number(totalCurrentLiabilities)
      : null;
  const grossProfitMarginPct =
    netSales > 0n ? (Number(grossProfit) / Number(netSales)) * 100 : null;
  const netProfitMarginPct =
    netSales > 0n ? (Number(netProfit) / Number(netSales)) * 100 : null;
  const debtToEquityRatio =
    endingEquity > 0n ? Number(totalLiabilities) / Number(endingEquity) : null;
  const returnOnEquityPct =
    endingEquity > 0n ? (Number(netProfit) / Number(endingEquity)) * 100 : null;

  const depBn = formatTaka(input.depreciationExpensePaisa, 'bn');
  const depEn = formatTaka(input.depreciationExpensePaisa, 'en');

  return {
    netSalesPaisa: toSafeInteger(netSales, 'fs.netSales'),
    netPurchasesPaisa: toSafeInteger(netPurchases, 'fs.netPurchases'),
    costOfGoodsSoldPaisa: toSafeInteger(cogs, 'fs.cogs'),
    grossProfitPaisa: toSafeInteger(grossProfit, 'fs.grossProfit'),
    totalOperatingAndOtherExpensesPaisa: toSafeInteger(totalIndirectExpenses, 'fs.indirectExp'),
    netProfitPaisa: toSafeInteger(netProfit, 'fs.netProfit'),
    netNonCurrentAssetsPaisa: toSafeInteger(netNonCurrentAssets, 'fs.netNonCurrentAssets'),
    totalCurrentAssetsPaisa: toSafeInteger(totalCurrentAssets, 'fs.currentAssets'),
    totalAssetsPaisa: toSafeInteger(totalAssets, 'fs.totalAssets'),
    totalCurrentLiabilitiesPaisa: toSafeInteger(totalCurrentLiabilities, 'fs.currentLiabilities'),
    totalLiabilitiesPaisa: toSafeInteger(totalLiabilities, 'fs.totalLiabilities'),
    endingEquityPaisa: toSafeInteger(endingEquity, 'fs.endingEquity'),
    totalLiabilitiesAndEquityPaisa: toSafeInteger(totalLiabAndEquity, 'fs.liabAndEquity'),
    isBalanceSheetBalanced: diff === 0n,
    balanceDifferencePaisa: toSafeInteger(diff, 'fs.diff'),
    workingCapitalPaisa: toSafeInteger(workingCapital, 'fs.workingCapital'),
    currentRatio,
    quickRatio,
    grossProfitMarginPct,
    netProfitMarginPct,
    debtToEquityRatio,
    returnOnEquityPct,
    cashFlowProfitDifferenceNote: {
      bn: `নগদ প্রবাহ বনাম মুনাফা: অবচয় (${depBn}) একটি অনগদ খরচ — এটি নিট মুনাফা কমায় কিন্তু নগদ টাকা কমায় না। এছাড়া প্রাপ্য হিসাব, মজুদ ও পাওনাদারের পরিবর্তনও নগদ প্রবাহকে মুনাফা থেকে আলাদা করে।`,
      en: `Cash Flow vs. Profit: Depreciation (${depEn}) is a non-cash expense — it lowers net profit without reducing cash. Changes in receivables, inventory, and payables also separate cash flow from accounting profit.`,
    },
  };
}

// --- 9. Inventory Valuation (FIFO & Perpetual Weighted Average) ---

export function calculateInventoryValuation(
  method: StudentInventoryMethod,
  events: StudentInventoryEvent[]
): InventoryValuationResult {
  return method === 'FIFO' ? calculateFifo(events) : calculateWeightedAverage(events);
}

function calculateFifo(events: StudentInventoryEvent[]): InventoryValuationResult {
  const layers: Array<{ qty: bigint; unitCost: bigint }> = [];
  const steps: InventoryValuationStep[] = [];
  let totalPurchaseUnits = 0n;
  let totalPurchaseCost = 0n;
  let totalSoldUnits = 0n;
  let totalCogs = 0n;

  const layerTotals = () => {
    let units = 0n;
    let value = 0n;
    for (const l of layers) {
      units += l.qty;
      value += l.qty * l.unitCost;
    }
    return { units, value };
  };

  for (const event of events) {
    if (event.quantity <= 0) continue;
    const qtyBig = BigInt(event.quantity);
    if (event.type === 'PURCHASE') {
      const unitCostBig = BigInt(event.unitCostPaisa);
      const cost = qtyBig * unitCostBig;
      layers.push({ qty: qtyBig, unitCost: unitCostBig });
      totalPurchaseUnits += qtyBig;
      totalPurchaseCost += cost;
      const rem = layerTotals();
      steps.push({
        label: event.label,
        type: event.type,
        quantity: event.quantity,
        transactionCostPaisa: toSafeInteger(cost, 'fifo.purchaseCost'),
        remainingUnits: toSafeInteger(rem.units, 'fifo.remUnits'),
        remainingValuePaisa: toSafeInteger(rem.value, 'fifo.remValue'),
      });
    } else {
      const available = layerTotals();
      if (qtyBig > available.units) {
        return {
          method: 'FIFO',
          totalPurchasesUnits: toSafeInteger(totalPurchaseUnits, 'fifo.totPurU'),
          totalPurchasesCostPaisa: toSafeInteger(totalPurchaseCost, 'fifo.totPurC'),
          totalSoldUnits: toSafeInteger(totalSoldUnits, 'fifo.totSoldU'),
          costOfGoodsSoldPaisa: toSafeInteger(totalCogs, 'fifo.cogs'),
          endingUnits: toSafeInteger(available.units, 'fifo.endU'),
          endingInventoryValuePaisa: toSafeInteger(available.value, 'fifo.endV'),
          steps,
          error: {
            bn: `${event.label}: বিক্রয়ের পরিমাণ (${event.quantity}) বর্তমান মজুদের (${available.units.toString()}) চেয়ে বেশি।`,
            en: `${event.label}: Sale quantity (${event.quantity}) exceeds available stock (${available.units.toString()}).`,
          },
        };
      }
      let toIssue = qtyBig;
      let saleCost = 0n;
      while (toIssue > 0n && layers.length > 0) {
        const layer = layers.shift()!;
        const taken = toIssue < layer.qty ? toIssue : layer.qty;
        saleCost += taken * layer.unitCost;
        toIssue -= taken;
        if (layer.qty > taken) {
          layers.unshift({ qty: layer.qty - taken, unitCost: layer.unitCost });
        }
      }
      totalSoldUnits += qtyBig;
      totalCogs += saleCost;
      const rem = layerTotals();
      steps.push({
        label: event.label,
        type: event.type,
        quantity: event.quantity,
        transactionCostPaisa: toSafeInteger(saleCost, 'fifo.saleCost'),
        remainingUnits: toSafeInteger(rem.units, 'fifo.remUnits'),
        remainingValuePaisa: toSafeInteger(rem.value, 'fifo.remValue'),
      });
    }
  }

  const end = layerTotals();
  return {
    method: 'FIFO',
    totalPurchasesUnits: toSafeInteger(totalPurchaseUnits, 'fifo.totPurU'),
    totalPurchasesCostPaisa: toSafeInteger(totalPurchaseCost, 'fifo.totPurC'),
    totalSoldUnits: toSafeInteger(totalSoldUnits, 'fifo.totSoldU'),
    costOfGoodsSoldPaisa: toSafeInteger(totalCogs, 'fifo.cogs'),
    endingUnits: toSafeInteger(end.units, 'fifo.endU'),
    endingInventoryValuePaisa: toSafeInteger(end.value, 'fifo.endV'),
    steps,
    error: null,
  };
}

function calculateWeightedAverage(events: StudentInventoryEvent[]): InventoryValuationResult {
  let onHandUnits = 0n;
  let onHandValue = 0n;
  const steps: InventoryValuationStep[] = [];
  let totalPurchaseUnits = 0n;
  let totalPurchaseCost = 0n;
  let totalSoldUnits = 0n;
  let totalCogs = 0n;

  for (const event of events) {
    if (event.quantity <= 0) continue;
    const qtyBig = BigInt(event.quantity);
    if (event.type === 'PURCHASE') {
      const cost = qtyBig * BigInt(event.unitCostPaisa);
      onHandUnits += qtyBig;
      onHandValue += cost;
      totalPurchaseUnits += qtyBig;
      totalPurchaseCost += cost;
      steps.push({
        label: event.label,
        type: event.type,
        quantity: event.quantity,
        transactionCostPaisa: toSafeInteger(cost, 'wa.purchaseCost'),
        remainingUnits: toSafeInteger(onHandUnits, 'wa.remUnits'),
        remainingValuePaisa: toSafeInteger(onHandValue, 'wa.remValue'),
      });
    } else {
      if (qtyBig > onHandUnits) {
        return {
          method: 'WEIGHTED_AVERAGE',
          totalPurchasesUnits: toSafeInteger(totalPurchaseUnits, 'wa.totPurU'),
          totalPurchasesCostPaisa: toSafeInteger(totalPurchaseCost, 'wa.totPurC'),
          totalSoldUnits: toSafeInteger(totalSoldUnits, 'wa.totSoldU'),
          costOfGoodsSoldPaisa: toSafeInteger(totalCogs, 'wa.cogs'),
          endingUnits: toSafeInteger(onHandUnits, 'wa.endU'),
          endingInventoryValuePaisa: toSafeInteger(onHandValue, 'wa.endV'),
          steps,
          error: {
            bn: `${event.label}: বিক্রয়ের পরিমাণ (${event.quantity}) বর্তমান মজুদের (${onHandUnits.toString()}) চেয়ে বেশি।`,
            en: `${event.label}: Sale quantity (${event.quantity}) exceeds available stock (${onHandUnits.toString()}).`,
          },
        };
      }
      const saleCost =
        qtyBig === onHandUnits
          ? onHandValue
          : BigInt(Math.round((Number(onHandValue) / Number(onHandUnits)) * event.quantity));
      onHandUnits -= qtyBig;
      const nextVal = onHandValue - saleCost;
      onHandValue = nextVal > 0n ? nextVal : 0n;
      totalSoldUnits += qtyBig;
      totalCogs += saleCost;
      steps.push({
        label: event.label,
        type: event.type,
        quantity: event.quantity,
        transactionCostPaisa: toSafeInteger(saleCost, 'wa.saleCost'),
        remainingUnits: toSafeInteger(onHandUnits, 'wa.remUnits'),
        remainingValuePaisa: toSafeInteger(onHandValue, 'wa.remValue'),
      });
    }
  }

  return {
    method: 'WEIGHTED_AVERAGE',
    totalPurchasesUnits: toSafeInteger(totalPurchaseUnits, 'wa.totPurU'),
    totalPurchasesCostPaisa: toSafeInteger(totalPurchaseCost, 'wa.totPurC'),
    totalSoldUnits: toSafeInteger(totalSoldUnits, 'wa.totSoldU'),
    costOfGoodsSoldPaisa: toSafeInteger(totalCogs, 'wa.cogs'),
    endingUnits: toSafeInteger(onHandUnits, 'wa.endU'),
    endingInventoryValuePaisa: toSafeInteger(onHandValue, 'wa.endV'),
    steps,
    error: null,
  };
}
