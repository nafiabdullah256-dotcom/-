import type { AppLanguage } from '../i18n/strings';
import {
  hasAnySelectedContext,
  type AiBusinessContextSelection,
  type AiFinancialContext,
} from '../types/ai';
import type { AppMode } from '../types/student';
import type {
  LocalProduct,
  LocalTransaction,
  LocalUserProfile,
} from '../types/sync';
import { categoryLabel } from './categories';
import { formatTaka } from './currency';
import type { DueOverview } from './dueManagementCalculator';
import type { FinancialReportsBundle } from './financialReportsCalculator';
import { formatQuantity, getStockStatus, type InventorySummary } from './inventoryCalculator';
import type { PartySummary, PartyViewRecord } from './partyBalanceCalculator';
import type { FinancialSummary } from './transactionValidator';

export interface BuildAiFinancialContextInput {
  mode: AppMode;
  language: AppLanguage;
  selection: AiBusinessContextSelection;
  isAccountMismatch: boolean;
  isAuthenticated: boolean;
  profile: LocalUserProfile;
  summary: FinancialSummary;
  reportsBundle: FinancialReportsBundle;
  partySummary: PartySummary;
  dueOverview: DueOverview;
  inventorySummary: InventorySummary;
  transactions: readonly LocalTransaction[];
  partyViews: readonly PartyViewRecord[];
  products: readonly LocalProduct[];
}

function formatIsoDate(epochMillis: number): string {
  const d = new Date(epochMillis);
  const y = d.getFullYear();
  const m = String(d.getMonth() + 1).padStart(2, '0');
  const day = String(d.getDate()).padStart(2, '0');
  return `${y}-${m}-${day}`;
}

/**
 * Builds a concise, read-only, explicitly authorized financial context snapshot.
 *
 * Security invariants:
 * - Returns NO business financial data in Student Mode.
 * - Returns NO business financial data when `isAccountMismatch` is true.
 * - Returns NO business financial data unless the user explicitly opted into at least one section.
 * - NEVER includes phone numbers, emails, UIDs, local avatar paths, or auth tokens.
 */
export function buildAiFinancialContext(
  input: BuildAiFinancialContextInput
): AiFinancialContext {
  if (input.mode === 'student') {
    return {
      promptBlock: '',
      isAllowed: false,
      isBlockedByMismatch: false,
      includedSections: [],
    };
  }

  if (input.isAccountMismatch) {
    return {
      promptBlock: [
        '[DATA ISOLATION NOTICE]',
        'Local financial records on this device belong to a different Google account and are strictly withheld.',
        'Do NOT cite or assume any balance, transaction, customer, supplier, or inventory figure.',
        'Advise the user to resolve the account mismatch in Profile & Settings before requesting report analysis.',
      ].join('\n'),
      isAllowed: false,
      isBlockedByMismatch: true,
      includedSections: [],
    };
  }

  if (!hasAnySelectedContext(input.selection)) {
    return {
      promptBlock: '',
      isAllowed: false,
      isBlockedByMismatch: false,
      includedSections: [],
    };
  }

  const fmtMoney = (paisa: number) => formatTaka(paisa, 'en');
  const includedSections: Array<keyof AiBusinessContextSelection> = [];
  const lines: string[] = [
    '[VERIFIED USER BUSINESS SNAPSHOT — READ ONLY, USER-AUTHORIZED]',
    `Active app language: ${input.language === 'bn' ? 'Bengali' : 'English'}`,
    `Account mode: ${input.isAuthenticated ? 'Signed-in user' : 'Guest Mode (device-local)'}`,
  ];
  if (input.profile.businessType.trim()) {
    lines.push(`Business type: ${input.profile.businessType.trim().slice(0, 40)}`);
  }
  lines.push('Currency: BDT (Taka)');

  if (input.selection.overview) {
    includedSections.push('overview');
    const overview = input.reportsBundle.overview;
    const trackedAssetsPaisa =
      input.summary.balancePaisa +
      input.partySummary.totalReceivablesPaisa +
      input.inventorySummary.totalStockValuePaisa;
    const trackedLiabilitiesPaisa = input.partySummary.totalPayablesPaisa;

    lines.push('');
    lines.push('Financial Overview (Exact Local Accounting Totals):');
    lines.push(
      `- Accounting Operating Income: ${fmtMoney(overview.totalIncomePaisa)} (${overview.incomeCount} entries)`
    );
    lines.push(
      `- Accounting Operating Expenses: ${fmtMoney(overview.totalExpensePaisa)} (${overview.expenseCount} entries)`
    );
    lines.push(`- Cost of Goods Sold (COGS): ${fmtMoney(overview.costOfGoodsSoldPaisa)}`);
    lines.push(`- Gross Profit: ${fmtMoney(overview.grossProfitPaisa)}`);
    lines.push(`- Accounting Net Profit/Loss: ${fmtMoney(overview.netProfitLossPaisa)}`);
    lines.push(`- Total Cash Inflow: ${fmtMoney(overview.cashInflowPaisa)}`);
    lines.push(`- Total Cash Outflow: ${fmtMoney(overview.cashOutflowPaisa)}`);
    lines.push(`- Net Cash Flow: ${fmtMoney(overview.netCashFlowPaisa)}`);
    lines.push(`- Raw Cash Balance (Income - Expense): ${fmtMoney(input.summary.balancePaisa)}`);
    lines.push(
      `- Debt Settlements Collected (excluded from profit): ${fmtMoney(overview.syncedDueCollectionsPaisa)}`
    );
    lines.push(
      `- Supplier Payments Made (excluded from profit): ${fmtMoney(overview.syncedSupplierPaymentsPaisa)}`
    );
    lines.push('');
    lines.push('Tracked Assets & Liabilities (App-Tracked Components Only):');
    lines.push(
      `- Tracked Liquid & Current Assets (Cash + Receivables + Stock Cost): ${fmtMoney(trackedAssetsPaisa)}`
    );
    lines.push(`- Tracked Liabilities (Supplier Payables): ${fmtMoney(trackedLiabilitiesPaisa)}`);
    lines.push(
      "- Note: Fixed assets, bank loans, and owner's capital/drawings are not separately tracked in this app."
    );
  }

  if (input.selection.monthlyTrend) {
    includedSections.push('monthlyTrend');
    const monthly = input.reportsBundle.monthlyReport;
    const monthStr = `${monthly.year}-${String(monthly.month + 1).padStart(2, '0')}`;
    lines.push('');
    lines.push(`Selected Month Trend (${monthStr}):`);
    lines.push(
      `- Monthly Operating Income: ${fmtMoney(monthly.totalIncomePaisa)}, Operating Expenses: ${fmtMoney(monthly.totalExpensePaisa)}, Net P/L: ${fmtMoney(monthly.netProfitLossPaisa)}`
    );
    const recentDays = [...monthly.dailyBreakdown]
      .sort((a, b) => b.dateEpochMillis - a.dateEpochMillis)
      .slice(0, 7);
    for (const day of recentDays) {
      lines.push(
        `  • ${day.dateKey}: In=${fmtMoney(day.incomePaisa)}, Out=${fmtMoney(day.expensePaisa)}, Net=${fmtMoney(day.netPaisa)} (${day.entryCount} entries)`
      );
    }
  }

  if (input.selection.partiesAndDues) {
    includedSections.push('partiesAndDues');
    const topCustomers = input.partyViews
      .filter((p) => p.type === 'CUSTOMER' && p.outstandingBalancePaisa > 0)
      .sort((a, b) => b.outstandingBalancePaisa - a.outstandingBalancePaisa)
      .slice(0, 5);
    const topSuppliers = input.partyViews
      .filter((p) => p.type === 'SUPPLIER' && p.outstandingBalancePaisa > 0)
      .sort((a, b) => b.outstandingBalancePaisa - a.outstandingBalancePaisa)
      .slice(0, 5);

    lines.push('');
    lines.push('Receivables & Payables (names & amounts only, no contact info):');
    lines.push(
      `- Total Customer Receivables: ${fmtMoney(input.partySummary.totalReceivablesPaisa)} (${input.partySummary.activeReceivableCount} active / ${input.partySummary.customerCount} total customers)`
    );
    lines.push(
      `- Total Supplier Payables: ${fmtMoney(input.partySummary.totalPayablesPaisa)} (${input.partySummary.activePayableCount} active / ${input.partySummary.supplierCount} total suppliers)`
    );
    lines.push(
      `- Total Overdue Amount: ${fmtMoney(input.dueOverview.summary.totalOverduePaisa)} (${input.dueOverview.summary.overdueCount} overdue item(s); Receivable overdue: ${fmtMoney(input.dueOverview.summary.overdueReceivablesPaisa)}, Payable overdue: ${fmtMoney(input.dueOverview.summary.overduePayablesPaisa)})`
    );

    if (topCustomers.length > 0) {
      lines.push('Top Customers Owing Money:');
      for (const c of topCustomers) {
        lines.push(`  • ${c.name.slice(0, 40)}: ${fmtMoney(c.outstandingBalancePaisa)}`);
      }
    }
    if (topSuppliers.length > 0) {
      lines.push('Top Suppliers Payable:');
      for (const s of topSuppliers) {
        lines.push(`  • ${s.name.slice(0, 40)}: ${fmtMoney(s.outstandingBalancePaisa)}`);
      }
    }
  }

  if (input.selection.inventory) {
    includedSections.push('inventory');
    const lowOrOut = input.products
      .map((p) => ({ product: p, status: getStockStatus(p) }))
      .filter((item) => item.status === 'LOW_STOCK' || item.status === 'OUT_OF_STOCK')
      .slice(0, 8);

    lines.push('');
    lines.push('Inventory Snapshot:');
    lines.push(`- Total Products: ${input.inventorySummary.productCount}`);
    lines.push(
      `- Stock Valuation (at purchase cost): ${fmtMoney(input.inventorySummary.totalStockValuePaisa)}`
    );
    lines.push(
      `- Low Stock Items: ${input.inventorySummary.lowStockCount}, Out of Stock Items: ${input.inventorySummary.outOfStockCount}`
    );
    if (lowOrOut.length > 0) {
      lines.push('Stock Alerts:');
      for (const { product, status } of lowOrOut) {
        const qty = formatQuantity(product.stockQuantityMilli, 'en');
        lines.push(
          `  • ${product.name.slice(0, 40)} (${status}, qty=${qty} ${product.unit})`
        );
      }
    }
  }

  if (input.selection.categoriesAndRecent) {
    includedSections.push('categoriesAndRecent');
    const incomeMap = new Map<string, bigint>();
    const expenseMap = new Map<string, bigint>();

    for (const tx of input.transactions) {
      const target = tx.type === 'INCOME' ? incomeMap : tx.type === 'EXPENSE' ? expenseMap : null;
      if (!target) continue;
      target.set(tx.categoryKey, (target.get(tx.categoryKey) ?? 0n) + BigInt(tx.amountPaisa));
    }

    const topIncome = [...incomeMap.entries()]
      .sort((a, b) => (b[1] > a[1] ? 1 : b[1] < a[1] ? -1 : 0))
      .slice(0, 5);
    const topExpense = [...expenseMap.entries()]
      .sort((a, b) => (b[1] > a[1] ? 1 : b[1] < a[1] ? -1 : 0))
      .slice(0, 5);

    if (topIncome.length > 0) {
      lines.push('');
      lines.push('Income by Category:');
      for (const [key, paisaBig] of topIncome) {
        lines.push(`  • ${categoryLabel(key, 'INCOME', 'en')}: ${fmtMoney(Number(paisaBig))}`);
      }
    }
    if (topExpense.length > 0) {
      lines.push('');
      lines.push('Expenses by Category:');
      for (const [key, paisaBig] of topExpense) {
        lines.push(`  • ${categoryLabel(key, 'EXPENSE', 'en')}: ${fmtMoney(Number(paisaBig))}`);
      }
    }

    const recent = [...input.transactions]
      .sort((a, b) => b.dateEpochMillis - a.dateEpochMillis)
      .slice(0, 10);
    if (recent.length > 0) {
      lines.push('');
      lines.push(`Most Recent Transactions (${recent.length} of ${input.transactions.length}):`);
      for (const r of recent) {
        const desc = (r.description.trim() || r.categoryKey).slice(0, 40);
        lines.push(
          `  • [${formatIsoDate(r.dateEpochMillis)}] ${r.type} ${fmtMoney(r.amountPaisa)} — ${desc} (${r.paymentMethod})`
        );
      }
    } else {
      lines.push('');
      lines.push('No transactions have been recorded yet.');
    }
  }

  return {
    promptBlock: lines.join('\n').trim(),
    isAllowed: true,
    isBlockedByMismatch: false,
    includedSections,
  };
}
