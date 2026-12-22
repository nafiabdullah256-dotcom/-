import { describe, expect, it } from 'vitest';
import {
  buildFinancialStatements,
  buildLedgers,
  buildTrialBalance,
  calculateAssetDisposal,
  calculateCapitalEquity,
  calculateInventoryValuation,
  calculateLoanSchedule,
  calculateStraightLineDepreciation,
  calculateWrittenDownValueDepreciation,
  validateJournalEntry,
} from '../../../src/domain/studentAccountingEngine';
import {
  STUDENT_ACCOUNTS_BY_CODE,
  getSampleBusinessCycle,
  getSampleInventoryEvents,
} from '../../../src/data/student/studentAccountsCatalog';

describe('StudentAccountingEngine — all 9 calculators', () => {
  it('validates balanced journal entries and rejects malformed or unbalanced ones', () => {
    const valid = validateJournalEntry(
      [
        { accountCode: '1010', debitPaisa: 50_000, creditPaisa: 0 },
        { accountCode: '3010', debitPaisa: 0, creditPaisa: 50_000 },
      ],
      STUDENT_ACCOUNTS_BY_CODE
    );
    expect(valid).toEqual({ valid: true, totalAmountPaisa: 50_000 });

    // Unbalanced
    const unbalanced = validateJournalEntry(
      [
        { accountCode: '1010', debitPaisa: 50_000, creditPaisa: 0 },
        { accountCode: '3010', debitPaisa: 0, creditPaisa: 40_000 },
      ],
      STUDENT_ACCOUNTS_BY_CODE
    );
    expect(unbalanced.valid).toBe(false);

    // Same row Dr + Cr
    const bothSides = validateJournalEntry(
      [
        { accountCode: '1010', debitPaisa: 50_000, creditPaisa: 10_000 },
        { accountCode: '3010', debitPaisa: 0, creditPaisa: 40_000 },
      ],
      STUDENT_ACCOUNTS_BY_CODE
    );
    expect(bothSides.valid).toBe(false);

    // Non-integer paisa rejected (no silent truncation)
    const floatVal = validateJournalEntry(
      [
        { accountCode: '1010', debitPaisa: 500.5, creditPaisa: 0 },
        { accountCode: '3010', debitPaisa: 0, creditPaisa: 500.5 },
      ],
      STUDENT_ACCOUNTS_BY_CODE
    );
    expect(floatVal.valid).toBe(false);

    // Unknown account rejected
    const badAcct = validateJournalEntry(
      [
        { accountCode: '9999', debitPaisa: 10_000, creditPaisa: 0 },
        { accountCode: '3010', debitPaisa: 0, creditPaisa: 10_000 },
      ],
      STUDENT_ACCOUNTS_BY_CODE
    );
    expect(badAcct.valid).toBe(false);

    // Single non-zero line rejected
    const singleLine = validateJournalEntry(
      [{ accountCode: '1010', debitPaisa: 10_000, creditPaisa: 0 }],
      STUDENT_ACCOUNTS_BY_CODE
    );
    expect(singleLine.valid).toBe(false);
  });

  it('posts Rahman Traders sample cycle to ledgers and produces a balanced Trial Balance', () => {
    const cycle = getSampleBusinessCycle(1_700_000_000_000);
    for (const entry of cycle) {
      expect(validateJournalEntry(entry.lines, STUDENT_ACCOUNTS_BY_CODE).valid).toBe(true);
    }

    const ledgers = buildLedgers(cycle, STUDENT_ACCOUNTS_BY_CODE);
    expect(ledgers.length).toBeGreaterThan(0);

    const tb = buildTrialBalance(ledgers);
    expect(tb.isBalanced).toBe(true);
    expect(tb.differencePaisa).toBe(0);
    expect(tb.totalDebitPaisa).toBe(tb.totalCreditPaisa);
    expect(tb.totalDebitPaisa).toBeGreaterThan(0);
  });

  it('calculates Straight-Line Depreciation accurately with final-year remainder adjustment', () => {
    const slm = calculateStraightLineDepreciation(100_000, 10_000, 3);
    expect(slm.method).toBe('STRAIGHT_LINE');
    expect(slm.schedule).toHaveLength(3);
    expect(slm.totalDepreciationPaisa).toBe(90_000);
    expect(slm.schedule[2].closingBookValuePaisa).toBe(10_000);

    // Non-divisible depreciable base absorbs remainder in last year
    const uneven = calculateStraightLineDepreciation(10_000, 0, 3);
    expect(uneven.schedule[0].depreciationPaisa).toBe(3333);
    expect(uneven.schedule[1].depreciationPaisa).toBe(3333);
    expect(uneven.schedule[2].depreciationPaisa).toBe(3334);
    expect(uneven.totalDepreciationPaisa).toBe(10_000);
    expect(uneven.schedule[2].closingBookValuePaisa).toBe(0);

    // Invalid input
    expect(calculateStraightLineDepreciation(0, 0, 5).schedule).toHaveLength(0);
    expect(calculateStraightLineDepreciation(100_000, 0, 0).schedule).toHaveLength(0);
  });

  it('calculates Written-Down Value Depreciation respecting salvage floor', () => {
    const wdv = calculateWrittenDownValueDepreciation(1_000_000, 20, 3, 0);
    expect(wdv.method).toBe('WRITTEN_DOWN_VALUE');
    expect(wdv.schedule[0].depreciationPaisa).toBe(200_000);
    expect(wdv.schedule[0].closingBookValuePaisa).toBe(800_000);
    expect(wdv.schedule[1].depreciationPaisa).toBe(160_000);
    expect(wdv.schedule[1].closingBookValuePaisa).toBe(640_000);
    expect(wdv.schedule[2].depreciationPaisa).toBe(128_000);
    expect(wdv.schedule[2].closingBookValuePaisa).toBe(512_000);
    expect(wdv.totalDepreciationPaisa).toBe(488_000);

    // High salvage floor stops depreciation at floor
    const floored = calculateWrittenDownValueDepreciation(100_000, 50, 3, 60_000);
    expect(floored.schedule[2].closingBookValuePaisa).toBe(60_000);
    expect(floored.totalDepreciationPaisa).toBe(40_000);
  });

  it('calculates fixed asset disposal gain, loss, and break-even with balanced journal lines', () => {
    const gain = calculateAssetDisposal(500_000, 300_000, 250_000);
    expect(gain.netBookValuePaisa).toBe(200_000);
    expect(gain.gainOrLossPaisa).toBe(50_000);
    expect(validateJournalEntry(gain.journalLines, STUDENT_ACCOUNTS_BY_CODE).valid).toBe(true);

    const loss = calculateAssetDisposal(500_000, 300_000, 150_000);
    expect(loss.netBookValuePaisa).toBe(200_000);
    expect(loss.gainOrLossPaisa).toBe(-50_000);
    expect(validateJournalEntry(loss.journalLines, STUDENT_ACCOUNTS_BY_CODE).valid).toBe(true);

    const even = calculateAssetDisposal(500_000, 300_000, 200_000);
    expect(even.gainOrLossPaisa).toBe(0);
    expect(validateJournalEntry(even.journalLines, STUDENT_ACCOUNTS_BY_CODE).valid).toBe(true);
  });

  it('calculates loan simple interest and amortizing schedule closing to zero', () => {
    const loan = calculateLoanSchedule(10_000_000, 10, 4);
    expect(loan.simpleTotalInterestPaisa).toBe(4_000_000);
    expect(loan.schedule).toHaveLength(4);
    expect(loan.schedule[3].closingPrincipalPaisa).toBe(0);
    expect(loan.totalPayablePaisa).toBe(10_000_000 + loan.totalInterestPaisa);

    // 0% interest loan
    const zeroRate = calculateLoanSchedule(100_000, 0, 4);
    expect(zeroRate.totalInterestPaisa).toBe(0);
    expect(zeroRate.totalPayablePaisa).toBe(100_000);
    expect(zeroRate.schedule[3].closingPrincipalPaisa).toBe(0);
  });

  it('calculates owner capital, equity, and accounting equation check', () => {
    const balanced = calculateCapitalEquity(
      50_000_000,
      10_000_000,
      20_000_000,
      12_000_000,
      5_000_000,
      80_000_000,
      17_000_000
    );
    expect(balanced.netProfitOrLossPaisa).toBe(8_000_000);
    expect(balanced.endingEquityPaisa).toBe(63_000_000);
    expect(balanced.isEquationBalanced).toBe(true);

    const unbalanced = calculateCapitalEquity(50_000_000, 0, 0, 0, 0, 60_000_000, 5_000_000);
    expect(unbalanced.isEquationBalanced).toBe(false);
  });

  it('builds balanced financial statements and computes profitability/liquidity ratios', () => {
    const fs = buildFinancialStatements({
      salesPaisa: 100_000_00,
      salesReturnsPaisa: 10_000_00,
      openingInventoryPaisa: 15_000_00,
      purchasesPaisa: 50_000_00,
      purchaseReturnsPaisa: 5_000_00,
      directExpensesPaisa: 5_000_00,
      closingInventoryPaisa: 20_000_00,
      otherIncomePaisa: 2_000_00,
      operatingExpensesPaisa: 15_000_00,
      depreciationExpensePaisa: 5_000_00,
      interestExpensePaisa: 2_000_00,
      nonCurrentAssetsGrossPaisa: 100_000_00,
      accumulatedDepreciationPaisa: 20_000_00,
      cashAndBankPaisa: 50_000_00,
      receivablesPaisa: 20_000_00,
      prepaidExpensesPaisa: 5_000_00,
      payablesPaisa: 25_000_00,
      shortTermLoansPaisa: 10_000_00,
      longTermLoansPaisa: 30_000_00,
      openingCapitalPaisa: 90_000_00,
      additionalCapitalPaisa: 5_000_00,
      drawingsPaisa: 10_000_00,
    });

    // Net Sales = 90k, Net Purchases = 45k, Goods Avail = 65k, COGS = 45k, Gross Profit = 45k
    expect(fs.netSalesPaisa).toBe(90_000_00);
    expect(fs.netPurchasesPaisa).toBe(45_000_00);
    expect(fs.costOfGoodsSoldPaisa).toBe(45_000_00);
    expect(fs.grossProfitPaisa).toBe(45_000_00);
    // Net Profit = 45k + 2k - 22k = 25k
    expect(fs.netProfitPaisa).toBe(25_000_00);
    // Assets = 80k + (50k + 20k + 20k + 5k) = 175k
    expect(fs.totalAssetsPaisa).toBe(175_000_00);
    // Liab = 65k, Equity = 90k + 5k + 25k - 10k = 110k -> 65k + 110k = 175k
    expect(fs.endingEquityPaisa).toBe(110_000_00);
    expect(fs.isBalanceSheetBalanced).toBe(true);
    expect(fs.balanceDifferencePaisa).toBe(0);
    expect(fs.currentRatio).toBeCloseTo(95 / 35, 4);
    expect(fs.quickRatio).toBeCloseTo(70 / 35, 4);
    expect(fs.grossProfitMarginPct).toBeCloseTo(50, 4);
  });

  it('computes FIFO and Weighted Average inventory valuation and blocks oversales', () => {
    const events = getSampleInventoryEvents();
    const fifo = calculateInventoryValuation('FIFO', events);
    const wa = calculateInventoryValuation('WEIGHTED_AVERAGE', events);

    expect(fifo.error).toBeNull();
    expect(wa.error).toBeNull();
    expect(fifo.endingUnits).toBe(wa.endingUnits);
    expect(fifo.totalPurchasesCostPaisa).toBe(
      fifo.costOfGoodsSoldPaisa + fifo.endingInventoryValuePaisa
    );
    expect(wa.totalPurchasesCostPaisa).toBe(
      wa.costOfGoodsSoldPaisa + wa.endingInventoryValuePaisa
    );

    const oversell = calculateInventoryValuation('FIFO', [
      { type: 'PURCHASE', label: 'Buy', quantity: 5, unitCostPaisa: 1000 },
      { type: 'SALE', label: 'Sell', quantity: 8, unitCostPaisa: 0 },
    ]);
    expect(oversell.error).not.toBeNull();

    const oversellWa = calculateInventoryValuation('WEIGHTED_AVERAGE', [
      { type: 'PURCHASE', label: 'Buy', quantity: 5, unitCostPaisa: 1000 },
      { type: 'SALE', label: 'Sell', quantity: 8, unitCostPaisa: 0 },
    ]);
    expect(oversellWa.error).not.toBeNull();
  });
});
