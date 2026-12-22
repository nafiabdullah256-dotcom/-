import { describe, expect, it } from 'vitest';
import {
  buildAiFinancialContext,
  type BuildAiFinancialContextInput,
} from '../../../src/domain/aiFinancialContextBuilder';
import { computeFinancialReportsBundle } from '../../../src/domain/financialReportsCalculator';
import { EMPTY_BUSINESS_CONTEXT_SELECTION } from '../../../src/types/ai';
import type { LocalProduct, LocalTransaction } from '../../../src/types/sync';

const NOW = 1_750_000_000_000;

function makeBaseInput(): BuildAiFinancialContextInput {
  const tx: LocalTransaction = {
    syncId: 'tx_1',
    type: 'INCOME',
    amountPaisa: 500_000,
    categoryKey: 'sales',
    dateEpochMillis: NOW,
    description: 'Cash sale rice',
    partyName: 'Karim Traders',
    paymentMethod: 'CASH',
    updatedAtMillis: NOW,
  };
  const product: LocalProduct = {
    syncId: 'prod_1',
    name: 'Miniket Rice',
    unit: 'kg',
    purchasePricePaisa: 6_500,
    salePricePaisa: 7_500,
    stockQuantityMilli: 2_000,
    lowStockThresholdMilli: 5_000,
    updatedAtMillis: NOW,
  };
  const reportsBundle = computeFinancialReportsBundle(
    [tx],
    [],
    [],
    {
      dateRange: { startDateEpochMillis: null, endDateEpochMillis: null },
      selectedDailyDateMillis: NOW,
      selectedYear: new Date(NOW).getFullYear(),
      selectedMonth: new Date(NOW).getMonth(),
    },
    [],
    [product]
  );

  return {
    mode: 'business',
    language: 'bn',
    selection: EMPTY_BUSINESS_CONTEXT_SELECTION,
    isAccountMismatch: false,
    isAuthenticated: true,
    profile: {
      key: 'local',
      displayName: 'Rahim Mia',
      businessName: 'Rahim Store',
      businessType: 'Grocery',
      phone: '01711-000000',
      address: 'Mirpur, Dhaka',
      defaultAvatar: 'NONE',
      localAvatarDataUrl: '',
      updatedAtMillis: NOW,
    },
    summary: {
      totalIncomePaisa: 500_000,
      totalExpensePaisa: 0,
      balancePaisa: 500_000,
    },
    reportsBundle,
    partySummary: {
      totalReceivablesPaisa: 250_000,
      totalPayablesPaisa: 100_000,
      customerCount: 1,
      supplierCount: 1,
      activeReceivableCount: 1,
      activePayableCount: 1,
    },
    dueOverview: {
      items: [],
      summary: {
        totalDueReceivablesPaisa: 250_000,
        totalDuePayablesPaisa: 100_000,
        totalOverduePaisa: 50_000,
        overdueReceivablesPaisa: 50_000,
        overduePayablesPaisa: 0,
        dueTodayCount: 0,
        upcomingCount: 0,
        overdueCount: 1,
      },
    },
    inventorySummary: {
      productCount: 1,
      totalStockValuePaisa: 13_000,
      lowStockCount: 1,
      outOfStockCount: 0,
    },
    transactions: [tx],
    partyViews: [
      {
        syncId: 'p_1',
        name: 'Karim Traders',
        phone: '01811-999999',
        type: 'CUSTOMER',
        updatedAtMillis: NOW,
        outstandingBalancePaisa: 250_000,
        entryCount: 1,
        lastActivityMillis: NOW,
      },
    ],
    products: [product],
  };
}

describe('buildAiFinancialContext — explicit consent, zero PII, strict isolation', () => {
  it('returns NO business data in Student Mode even if all checkboxes are true', () => {
    const base = makeBaseInput();
    const res = buildAiFinancialContext({
      ...base,
      mode: 'student',
      selection: {
        overview: true,
        monthlyTrend: true,
        partiesAndDues: true,
        inventory: true,
        categoriesAndRecent: true,
      },
    });

    expect(res.isAllowed).toBe(false);
    expect(res.promptBlock).toBe('');
    expect(res.includedSections).toEqual([]);
  });

  it('returns NO business data when no opt-in checkboxes are selected', () => {
    const res = buildAiFinancialContext(makeBaseInput());
    expect(res.isAllowed).toBe(false);
    expect(res.promptBlock).toBe('');
    expect(res.includedSections).toEqual([]);
  });

  it('withholds all business data when account mismatch is active', () => {
    const base = makeBaseInput();
    const res = buildAiFinancialContext({
      ...base,
      isAccountMismatch: true,
      selection: { ...EMPTY_BUSINESS_CONTEXT_SELECTION, overview: true },
    });

    expect(res.isAllowed).toBe(false);
    expect(res.isBlockedByMismatch).toBe(true);
    expect(res.promptBlock).toContain('DATA ISOLATION NOTICE');
    expect(res.promptBlock).not.toContain('5,000');
    expect(res.promptBlock).not.toContain('Karim Traders');
  });

  it('includes ONLY explicitly selected sections and strips PII (phone, address, email)', () => {
    const base = makeBaseInput();
    const res = buildAiFinancialContext({
      ...base,
      selection: {
        overview: false,
        monthlyTrend: false,
        partiesAndDues: true,
        inventory: true,
        categoriesAndRecent: false,
      },
    });

    expect(res.isAllowed).toBe(true);
    expect(res.includedSections).toEqual(['partiesAndDues', 'inventory']);
    expect(res.promptBlock).toContain('Karim Traders');
    expect(res.promptBlock).toContain('Miniket Rice');
    expect(res.promptBlock).toContain('LOW_STOCK');
    // Unselected sections omitted
    expect(res.promptBlock).not.toContain('Financial Overview');
    expect(res.promptBlock).not.toContain('Most Recent Transactions');
    // Zero PII
    expect(res.promptBlock).not.toContain('01711-000000');
    expect(res.promptBlock).not.toContain('01811-999999');
    expect(res.promptBlock).not.toContain('Mirpur, Dhaka');
  });
});
