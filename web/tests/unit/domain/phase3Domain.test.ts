import { describe, expect, it } from 'vitest';
import {
  CATEGORY_INVENTORY_PURCHASE,
  CATEGORY_INVENTORY_SALE,
} from '../../../src/domain/categories';
import {
  formatBangladeshiGrouping,
  formatTaka,
  fromDateInputValue,
  normalizeForSearch,
  parseAmountToPaisa,
  parseNonNegativeAmountToPaisa,
} from '../../../src/domain/currency';
import { computeDueOverview } from '../../../src/domain/dueManagementCalculator';
import { computeFinancialReportsBundle } from '../../../src/domain/financialReportsCalculator';
import {
  computeLineTotalPaisa,
  computeWeightedAverageCostPaisa,
  formatQuantity,
  getStockStatus,
  parseQuantityToMilli,
  validateSaleForm,
} from '../../../src/domain/inventoryCalculator';
import {
  buildPartyViewRecords,
  findDuplicateParty,
} from '../../../src/domain/partyBalanceCalculator';
import {
  validatePartyForm,
  validatePartyPaymentForm,
} from '../../../src/domain/partyValidator';
import {
  calculateFinancialSummary,
  validateTransactionForm,
} from '../../../src/domain/transactionValidator';
import type {
  LocalInventorySale,
  LocalParty,
  LocalPartyTransaction,
  LocalProduct,
  LocalTransaction,
} from '../../../src/types/sync';

const NOW = new Date(2026, 5, 15, 12, 0, 0, 0).getTime();

describe('Currency & date utilities', () => {
  it('parses Bengali and English digits into exact integer paisa', () => {
    expect(parseAmountToPaisa('৳ ১,২৩৪.৫০')).toBe(123450);
    expect(parseAmountToPaisa('1250.7')).toBe(125070);
    expect(parseAmountToPaisa('0')).toBeNull();
    expect(parseAmountToPaisa('-10')).toBeNull();
    expect(parseAmountToPaisa('10.123')).toBeNull();
    expect(parseNonNegativeAmountToPaisa('', true)).toBe(0);
    expect(parseAmountToPaisa('999999999.99')).toBe(99_999_999_999);
    expect(parseAmountToPaisa('1000000000.00')).toBeNull();
  });

  it('formats South Asian grouping and Bengali digits correctly', () => {
    expect(formatBangladeshiGrouping(12345678)).toBe('1,23,45,678');
    expect(formatTaka(123450, 'en')).toBe('৳ 1,234.50');
    expect(formatTaka(123450, 'bn')).toBe('৳ ১,২৩৪.৫০');
    expect(formatTaka(-50000, 'en')).toBe('− ৳ 500');
  });

  it('normalizes search queries with NFC and Bengali digits', () => {
    expect(normalizeForSearch('  ০১৭১১-২২৩৩৪৪  ')).toBe('01711-223344');
  });

  it('parses YYYY-MM-DD in local time at noon (avoids UTC offset day shift)', () => {
    const ms = fromDateInputValue('2026-06-15');
    expect(ms).not.toBeNull();
    const d = new Date(ms!);
    expect(d.getFullYear()).toBe(2026);
    expect(d.getMonth()).toBe(5);
    expect(d.getDate()).toBe(15);
    expect(d.getHours()).toBe(12);
  });
});

describe('Transaction validator & summary', () => {
  it('excludes DUE memos from cash balance', () => {
    const txs: LocalTransaction[] = [
      {
        syncId: 'tx_1',
        type: 'INCOME',
        amountPaisa: 100000,
        categoryKey: 'sales',
        dateEpochMillis: NOW,
        description: 'Cash sale',
        partyName: '',
        paymentMethod: 'CASH',
        referenceCode: 'INC-1',
        createdAtMillis: NOW,
        updatedAtMillis: NOW,
      },
      {
        syncId: 'tx_2',
        type: 'EXPENSE',
        amountPaisa: 30000,
        categoryKey: 'rent',
        dateEpochMillis: NOW,
        description: 'Rent',
        partyName: '',
        paymentMethod: 'CASH',
        referenceCode: 'EXP-1',
        createdAtMillis: NOW,
        updatedAtMillis: NOW,
      },
      {
        syncId: 'tx_3',
        type: 'DUE',
        amountPaisa: 90000,
        categoryKey: 'receivable',
        dateEpochMillis: NOW,
        description: 'Memo due',
        partyName: 'Karim',
        paymentMethod: 'CREDIT',
        referenceCode: 'DUE-1',
        createdAtMillis: NOW,
        updatedAtMillis: NOW,
      },
    ];
    const summary = calculateFinancialSummary(txs);
    expect(summary.totalIncomePaisa).toBe(100000);
    expect(summary.totalExpensePaisa).toBe(30000);
    expect(summary.balancePaisa).toBe(70000);
  });

  it('rejects invalid category or blank description', () => {
    const res = validateTransactionForm({
      type: 'INCOME',
      amountInput: '500',
      categoryKey: 'rent', // expense category
      dateEpochMillis: NOW,
      description: ' ',
      partyName: '',
      paymentMethod: 'CASH',
    });
    expect(res.valid).toBe(false);
    if (!res.valid) {
      expect(res.errors.category).toBe('CATEGORY_REQUIRED');
      expect(res.errors.description).toBe('DESCRIPTION_REQUIRED');
    }
  });
});

describe('Party validators & FIFO due allocation', () => {
  it('blocks overpayment and validates phone length', () => {
    expect(
      validatePartyForm({
        isEditing: false,
        name: 'রহিম',
        phone: '123',
        openingBalanceInput: '0',
      }).valid
    ).toBe(false);

    const over = validatePartyPaymentForm({
      entryType: 'PAYMENT_RECEIVED',
      currentOutstandingPaisa: 50000,
      amountInput: '600',
      dateEpochMillis: NOW,
      note: '',
    });
    expect(over.valid).toBe(false);
    if (!over.valid) {
      expect(over.errors.amount).toBe('AMOUNT_EXCEEDS_DUE');
    }
  });

  it('guarantees SUM(remaining) == outstanding under FIFO allocation', () => {
    const party: LocalParty = {
      syncId: 'pty_1',
      type: 'CUSTOMER',
      name: 'রহিম স্টোর',
      phone: '01711000000',
      openingBalancePaisa: 100000,
      createdAtMillis: NOW - 10 * 86_400_000,
      updatedAtMillis: NOW,
    };
    const entries: LocalPartyTransaction[] = [
      {
        syncId: 'ptx_1',
        partySyncId: 'pty_1',
        entryType: 'OPENING_DUE',
        amountPaisa: 100000,
        dateEpochMillis: NOW - 10 * 86_400_000,
        dueDateEpochMillis: NOW - 3 * 86_400_000, // overdue
        note: 'Opening',
        createdAtMillis: NOW - 10 * 86_400_000,
        updatedAtMillis: NOW,
      },
      {
        syncId: 'ptx_2',
        partySyncId: 'pty_1',
        entryType: 'CREDIT_SALE',
        amountPaisa: 80000,
        dateEpochMillis: NOW - 5 * 86_400_000,
        dueDateEpochMillis: NOW + 2 * 86_400_000,
        note: 'Second due',
        createdAtMillis: NOW - 5 * 86_400_000,
        updatedAtMillis: NOW,
      },
      {
        syncId: 'ptx_3',
        partySyncId: 'pty_1',
        entryType: 'PAYMENT_RECEIVED',
        amountPaisa: 120000, // settles ptx_1 (1000) + partial ptx_2 (200)
        dateEpochMillis: NOW - 1 * 86_400_000,
        note: 'Payment',
        createdAtMillis: NOW - 1 * 86_400_000,
        updatedAtMillis: NOW,
      },
    ];
    const views = buildPartyViewRecords([party], entries);
    const overview = computeDueOverview(views, entries, NOW);

    const sumRemaining = overview.items.reduce((acc, item) => acc + item.remainingPaisa, 0);
    expect(sumRemaining).toBe(views[0].outstandingBalancePaisa);
    expect(sumRemaining).toBe(60000);
    const first = overview.items.find((i) => i.entrySyncId === 'ptx_1')!;
    const second = overview.items.find((i) => i.entrySyncId === 'ptx_2')!;
    expect(first.status).toBe('PAID');
    expect(first.isOverdue).toBe(false);
    expect(second.status).toBe('PARTIAL');
    expect(second.paidAmountPaisa).toBe(20000);
    expect(second.remainingPaisa).toBe(60000);
  });

  it('detects duplicate parties by normalized phone or NFC name', () => {
    const existing: LocalParty[] = [
      {
        syncId: 'pty_a',
        type: 'SUPPLIER',
        name: 'আল-আমিন ট্রেডার্স',
        phone: '01812-345678',
        openingBalancePaisa: 0,
        createdAtMillis: NOW,
        updatedAtMillis: NOW,
      },
    ];
    expect(findDuplicateParty(existing, 'SUPPLIER', 'Different', '০১৮১২৩৪৫৬৭৮')?.syncId).toBe('pty_a');
    expect(findDuplicateParty(existing, 'SUPPLIER', 'আল-আমিন ট্রেডার্স', '01900000000')?.syncId).toBe(
      'pty_a'
    );
    expect(findDuplicateParty(existing, 'CUSTOMER', 'আল-আমিন ট্রেডার্স', '01812345678')).toBeNull();
  });
});

describe('Inventory calculator', () => {
  it('computes HALF_UP line totals and weighted-average cost with BigInt precision', () => {
    expect(parseQuantityToMilli('২.৫০৫')).toBe(2505);
    expect(formatQuantity(2505, 'bn')).toBe('২.৫০৫');
    // 1.5 * 33.33 = 49.995 -> HALF_UP to 50.00 (5000 paisa)
    expect(computeLineTotalPaisa(1500, 3333)).toBe(5000);
    // Existing 10 @ 100.00 + Added 10 @ 150.00 => 125.00 (12500)
    expect(computeWeightedAverageCostPaisa(10000, 10000, 10000, 15000)).toBe(12500);
  });

  it('validates stock status and prevents overselling', () => {
    const p: LocalProduct = {
      syncId: 'prd_1',
      name: 'Rice',
      sku: 'R1',
      category: 'Food',
      description: '',
      unit: 'KG',
      purchasePricePaisa: 6000,
      sellingPricePaisa: 7500,
      stockQuantityMilli: 3000,
      lowStockThresholdMilli: 5000,
      createdAtMillis: NOW,
      updatedAtMillis: NOW,
    };
    expect(getStockStatus(p)).toBe('LOW_STOCK');
    expect(getStockStatus({ ...p, stockQuantityMilli: 0 })).toBe('OUT_OF_STOCK');

    const badSale = validateSaleForm(
      {
        productSyncId: 'prd_1',
        customerSyncId: null,
        quantityInput: '4',
        unitSalePriceInput: '75',
        paymentMethod: 'CASH',
        dateEpochMillis: NOW,
      },
      p.stockQuantityMilli
    );
    expect(badSale.valid).toBe(false);
    if (!badSale.valid) {
      expect(badSale.errors.quantity).toBe('INSUFFICIENT_STOCK');
    }
  });
});

describe('Financial reports perpetual-inventory accounting', () => {
  it('separates Cash Flow from P&L, excludes DUE & settlements, treats stock purchase as asset, includes credit sale revenue & COGS', () => {
    const transactions: LocalTransaction[] = [
      // Cash inventory sale: 1000 BDT (revenue + cash inflow)
      {
        syncId: 'tx_sale',
        type: 'INCOME',
        amountPaisa: 100000,
        categoryKey: CATEGORY_INVENTORY_SALE,
        dateEpochMillis: NOW,
        description: 'Cash Sale',
        partyName: '',
        paymentMethod: 'CASH',
        referenceCode: 'INC-1',
        createdAtMillis: NOW,
        updatedAtMillis: NOW,
      },
      // Debt settlement synced from party payment: 500 BDT (cash inflow ONLY, excluded from P&L)
      {
        syncId: 'tx_settle',
        type: 'INCOME',
        amountPaisa: 50000,
        categoryKey: 'due_collection',
        dateEpochMillis: NOW,
        description: 'Due collected',
        partyName: 'Karim',
        paymentMethod: 'CASH',
        referenceCode: 'INC-2',
        createdAtMillis: NOW,
        updatedAtMillis: NOW,
      },
      // Stock purchase: 2000 BDT (cash outflow ONLY, asset not operating expense)
      {
        syncId: 'tx_stock_buy',
        type: 'EXPENSE',
        amountPaisa: 200000,
        categoryKey: CATEGORY_INVENTORY_PURCHASE,
        dateEpochMillis: NOW,
        description: 'Stock Buy',
        partyName: 'Supplier',
        paymentMethod: 'CASH',
        referenceCode: 'EXP-1',
        createdAtMillis: NOW,
        updatedAtMillis: NOW,
      },
      // Operating expense: 200 BDT
      {
        syncId: 'tx_rent',
        type: 'EXPENSE',
        amountPaisa: 20000,
        categoryKey: 'rent',
        dateEpochMillis: NOW,
        description: 'Rent',
        partyName: '',
        paymentMethod: 'CASH',
        referenceCode: 'EXP-2',
        createdAtMillis: NOW,
        updatedAtMillis: NOW,
      },
      // DUE memo: excluded from everything
      {
        syncId: 'tx_due_memo',
        type: 'DUE',
        amountPaisa: 99900,
        categoryKey: 'receivable',
        dateEpochMillis: NOW,
        description: 'Memo',
        partyName: '',
        paymentMethod: 'CREDIT',
        referenceCode: 'DUE-1',
        createdAtMillis: NOW,
        updatedAtMillis: NOW,
      },
    ];
    const partyTxs: LocalPartyTransaction[] = [
      {
        syncId: 'ptx_settle',
        partySyncId: 'pty_1',
        entryType: 'PAYMENT_RECEIVED',
        amountPaisa: 50000,
        dateEpochMillis: NOW,
        note: 'Collected',
        cashTransactionSyncId: 'tx_settle',
        createdAtMillis: NOW,
        updatedAtMillis: NOW,
      },
    ];
    const sales: LocalInventorySale[] = [
      {
        syncId: 'sal_cash',
        productSyncId: 'prd_1',
        customerName: '',
        quantityMilli: 1000,
        unitSalePricePaisa: 100000,
        unitCostPaisa: 60000,
        totalAmountPaisa: 100000,
        cogsPaisa: 60000,
        paymentMethod: 'CASH',
        cashTransactionSyncId: 'tx_sale',
        dateEpochMillis: NOW,
        note: '',
        createdAtMillis: NOW,
        updatedAtMillis: NOW,
      },
      {
        syncId: 'sal_credit',
        productSyncId: 'prd_1',
        customerSyncId: 'pty_1',
        customerName: 'Karim',
        quantityMilli: 1000,
        unitSalePricePaisa: 80000,
        unitCostPaisa: 50000,
        totalAmountPaisa: 80000,
        cogsPaisa: 50000,
        paymentMethod: 'CREDIT',
        dateEpochMillis: NOW,
        note: '',
        createdAtMillis: NOW,
        updatedAtMillis: NOW,
      },
    ];

    const bundle = computeFinancialReportsBundle(
      transactions,
      [],
      partyTxs,
      {
        dateRange: { startDateEpochMillis: null, endDateEpochMillis: null },
        selectedDailyDateMillis: NOW,
        selectedYear: 2026,
        selectedMonth: 5,
      },
      sales,
      []
    );

    const ov = bundle.overview;
    // Operating Revenue = Cash sale (1000) + Credit inventory sale (800) = 1800
    expect(ov.totalIncomePaisa).toBe(180000);
    // COGS = 600 + 500 = 1100
    expect(ov.costOfGoodsSoldPaisa).toBe(110000);
    // Gross Profit = 1800 - 1100 = 700
    expect(ov.grossProfitPaisa).toBe(70000);
    // Operating Expense = 200 (stock purchase excluded!)
    expect(ov.totalExpensePaisa).toBe(20000);
    // Net Profit = 700 - 200 = 500
    expect(ov.netProfitLossPaisa).toBe(50000);
    // Cash Flow = (1000 + 500) - (2000 + 200) = -700
    expect(ov.cashInflowPaisa).toBe(150000);
    expect(ov.cashOutflowPaisa).toBe(220000);
    expect(ov.netCashFlowPaisa).toBe(-70000);
    expect(ov.syncedDueCollectionsPaisa).toBe(50000);
    expect(ov.inventoryPurchasesCashOutflowPaisa).toBe(200000);
    expect(ov.creditInventorySalesRevenuePaisa).toBe(80000);
  });
});
