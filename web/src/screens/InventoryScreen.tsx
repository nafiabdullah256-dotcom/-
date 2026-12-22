import { useMemo, useState } from 'react';
import {
  ArrowDownLeft,
  ArrowUpRight,
  Package,
  Plus,
  ShoppingCart,
} from 'lucide-react';
import { paymentMethodLabel, productUnitLabel } from '../domain/categories';
import {
  formatDateLabel,
  formatTaka,
  localizeNumber,
  normalizeForSearch,
} from '../domain/currency';
import {
  formatQuantity,
  getStockStatus,
  type InventorySummary,
} from '../domain/inventoryCalculator';
import type { BusinessStrings } from '../i18n/businessStrings';
import type { AppLanguage } from '../i18n/strings';
import type {
  LocalInventoryPurchase,
  LocalInventorySale,
  LocalProduct,
} from '../types/sync';
import { EmptyState, SearchBar, SubScreenHeader } from '../components/ui/CommonControls';

type InvTab = 'PRODUCTS' | 'PURCHASES' | 'SALES';
type StockFilter = 'ALL' | 'LOW_STOCK' | 'OUT_OF_STOCK';

interface InventoryScreenProps {
  products: readonly LocalProduct[];
  purchases: readonly LocalInventoryPurchase[];
  sales: readonly LocalInventorySale[];
  summary: InventorySummary;
  language: AppLanguage;
  bStrings: BusinessStrings;
  guestWriteLocked: boolean;
  onBack: () => void;
  onAddProduct: () => void;
  onQuickPurchase: () => void;
  onQuickSale: () => void;
  onSelectProduct: (productSyncId: string) => void;
}

export function InventoryScreen({
  products,
  purchases,
  sales,
  summary,
  language,
  bStrings,
  guestWriteLocked,
  onBack,
  onAddProduct,
  onQuickPurchase,
  onQuickSale,
  onSelectProduct,
}: InventoryScreenProps) {
  const [activeTab, setActiveTab] = useState<InvTab>('PRODUCTS');
  const [stockFilter, setStockFilter] = useState<StockFilter>('ALL');
  const [searchQuery, setSearchQuery] = useState('');

  const productMap = useMemo(() => {
    const map = new Map<string, LocalProduct>();
    for (const p of products) map.set(p.syncId, p);
    return map;
  }, [products]);

  const filteredProducts = useMemo(() => {
    const q = normalizeForSearch(searchQuery);
    return products.filter((p) => {
      const status = getStockStatus(p);
      if (stockFilter !== 'ALL' && status !== stockFilter) return false;
      if (!q) return true;
      return (
        normalizeForSearch(p.name).includes(q) ||
        normalizeForSearch(p.sku).includes(q) ||
        normalizeForSearch(p.category).includes(q)
      );
    });
  }, [products, stockFilter, searchQuery]);

  return (
    <div className="screen-stack">
      <SubScreenHeader
        title={bStrings.invScreenTitle}
        backLabel={bStrings.back}
        onBack={onBack}
        rightAction={
          <button
            type="button"
            className="btn-primary btn-sm"
            disabled={guestWriteLocked}
            onClick={onAddProduct}
            data-testid="inv_add_product_btn"
          >
            <Plus size={16} aria-hidden="true" />
            {bStrings.invAddProduct}
          </button>
        }
      />

      <section className="balance-hero teal-hero">
        <p className="balance-hero-label">{bStrings.stockValueLabel}</p>
        <p className="balance-hero-amount">
          {formatTaka(summary.totalStockValuePaisa, language)}
        </p>
        <div className="balance-hero-stats">
          <div>
            <span className="hero-stat-label">{bStrings.invPotentialSalesLabel}</span>
            <strong className="hero-stat-value">
              {formatTaka(summary.totalPotentialSalesValuePaisa, language)}
            </strong>
          </div>
          <div>
            <span className="hero-stat-label">{bStrings.invGrossProfitLabel}</span>
            <strong className="hero-stat-value">
              {formatTaka(summary.totalGrossProfitPaisa, language)}
            </strong>
          </div>
        </div>
      </section>

      <div className="quick-action-row">
        <button
          type="button"
          className="btn-secondary"
          disabled={guestWriteLocked || products.length === 0}
          onClick={onQuickPurchase}
          data-testid="inv_quick_purchase_btn"
        >
          <ArrowDownLeft size={16} aria-hidden="true" />
          {bStrings.invQuickPurchase}
        </button>
        <button
          type="button"
          className="btn-primary"
          disabled={guestWriteLocked || products.length === 0}
          onClick={onQuickSale}
          data-testid="inv_quick_sale_btn"
        >
          <ShoppingCart size={16} aria-hidden="true" />
          {bStrings.invQuickSale}
        </button>
      </div>

      <div className="segmented-tabs" role="tablist">
        {(
          [
            ['PRODUCTS', `${bStrings.invTabProducts} (${localizeNumber(products.length, language)})`],
            ['PURCHASES', `${bStrings.invTabPurchases} (${localizeNumber(purchases.length, language)})`],
            ['SALES', `${bStrings.invTabSales} (${localizeNumber(sales.length, language)})`],
          ] as const
        ).map(([id, label]) => (
          <button
            key={id}
            type="button"
            role="tab"
            aria-selected={activeTab === id}
            className={`segmented-tab ${activeTab === id ? 'active' : ''}`}
            onClick={() => setActiveTab(id)}
            data-testid={`inv_tab_${id.toLowerCase()}`}
          >
            {label}
          </button>
        ))}
      </div>

      {activeTab === 'PRODUCTS' && (
        <>
          <SearchBar
            value={searchQuery}
            placeholder={bStrings.searchPlaceholder}
            clearLabel={bStrings.clearSearch}
            onChange={setSearchQuery}
            testId="inv_search_input"
          />

          <div className="filter-chip-row">
            <button
              type="button"
              className={`chip-btn ${stockFilter === 'ALL' ? 'active' : ''}`}
              onClick={() => setStockFilter('ALL')}
            >
              {bStrings.invFilterAll}
            </button>
            <button
              type="button"
              className={`chip-btn ${stockFilter === 'LOW_STOCK' ? 'active' : ''}`}
              onClick={() => setStockFilter('LOW_STOCK')}
            >
              {bStrings.invFilterLow} ({localizeNumber(summary.lowStockCount, language)})
            </button>
            <button
              type="button"
              className={`chip-btn ${stockFilter === 'OUT_OF_STOCK' ? 'active' : ''}`}
              onClick={() => setStockFilter('OUT_OF_STOCK')}
            >
              {bStrings.invFilterOut} ({localizeNumber(summary.outOfStockCount, language)})
            </button>
          </div>

          {filteredProducts.length === 0 ? (
            <div className="card">
              <EmptyState
                icon={<Package size={28} />}
                title={searchQuery.trim() ? bStrings.noResultsFound : bStrings.invNoProducts}
                action={
                  !searchQuery.trim() ? (
                    <button
                      type="button"
                      className="btn-primary"
                      disabled={guestWriteLocked}
                      onClick={onAddProduct}
                    >
                      <Plus size={16} aria-hidden="true" />
                      {bStrings.invAddProduct}
                    </button>
                  ) : undefined
                }
              />
            </div>
          ) : (
            <div className="list-card">
              {filteredProducts.map((product) => {
                const status = getStockStatus(product);
                return (
                  <button
                    key={product.syncId}
                    type="button"
                    className="party-row"
                    onClick={() => onSelectProduct(product.syncId)}
                    data-testid={`product_row_${product.syncId}`}
                  >
                    <div className="party-avatar supplier">
                      <Package size={18} />
                    </div>
                    <div className="party-row-main">
                      <p className="party-row-name">{product.name}</p>
                      <p className="party-row-sub">
                        {formatQuantity(product.stockQuantityMilli, language)}{' '}
                        {productUnitLabel(product.unit, language)}
                        {product.sku ? ` · ${product.sku}` : ''}
                      </p>
                    </div>
                    <div className="party-row-right">
                      <strong className="party-row-amount">
                        {formatTaka(product.sellingPricePaisa, language)}
                      </strong>
                      <span
                        className={`status-pill ${
                          status === 'OUT_OF_STOCK'
                            ? 'overdue'
                            : status === 'LOW_STOCK'
                              ? 'partial'
                              : 'paid'
                        }`}
                      >
                        {status === 'OUT_OF_STOCK'
                          ? bStrings.invOutStockBadge
                          : status === 'LOW_STOCK'
                            ? bStrings.invLowStockBadge
                            : bStrings.invInStockBadge}
                      </span>
                    </div>
                  </button>
                );
              })}
            </div>
          )}
        </>
      )}

      {activeTab === 'PURCHASES' &&
        (purchases.length === 0 ? (
          <div className="card">
            <EmptyState icon={<ArrowDownLeft size={26} />} title={bStrings.invNoPurchases} />
          </div>
        ) : (
          <div className="list-card">
            {purchases.map((pr) => {
              const prod = productMap.get(pr.productSyncId);
              return (
                <button
                  key={pr.syncId}
                  type="button"
                  className="tx-row"
                  onClick={() => onSelectProduct(pr.productSyncId)}
                >
                  <div className="tx-row-icon expense">
                    <ArrowDownLeft size={18} />
                  </div>
                  <div className="tx-row-main">
                    <p className="tx-row-title">{prod?.name ?? pr.productSyncId}</p>
                    <p className="tx-row-meta">
                      {formatQuantity(pr.quantityMilli, language)}{' '}
                      {prod ? productUnitLabel(prod.unit, language) : ''} ·{' '}
                      {paymentMethodLabel(pr.paymentMethod, language)} ·{' '}
                      {formatDateLabel(pr.dateEpochMillis, language)}
                      {pr.supplierName ? ` · ${pr.supplierName}` : ''}
                    </p>
                  </div>
                  <strong className="tx-row-amount expense">
                    {formatTaka(pr.totalPaisa, language)}
                  </strong>
                </button>
              );
            })}
          </div>
        ))}

      {activeTab === 'SALES' &&
        (sales.length === 0 ? (
          <div className="card">
            <EmptyState icon={<ArrowUpRight size={26} />} title={bStrings.invNoSales} />
          </div>
        ) : (
          <div className="list-card">
            {sales.map((sl) => {
              const prod = productMap.get(sl.productSyncId);
              const profit = sl.totalAmountPaisa - sl.cogsPaisa;
              return (
                <button
                  key={sl.syncId}
                  type="button"
                  className="tx-row"
                  onClick={() => onSelectProduct(sl.productSyncId)}
                >
                  <div className="tx-row-icon income">
                    <ArrowUpRight size={18} />
                  </div>
                  <div className="tx-row-main">
                    <p className="tx-row-title">{prod?.name ?? sl.productSyncId}</p>
                    <p className="tx-row-meta">
                      {formatQuantity(sl.quantityMilli, language)}{' '}
                      {prod ? productUnitLabel(prod.unit, language) : ''} ·{' '}
                      {paymentMethodLabel(sl.paymentMethod, language)} ·{' '}
                      {formatDateLabel(sl.dateEpochMillis, language)}
                      {sl.customerName ? ` · ${sl.customerName}` : ''}
                    </p>
                  </div>
                  <div className="party-row-right">
                    <strong className="tx-row-amount income">
                      {formatTaka(sl.totalAmountPaisa, language)}
                    </strong>
                    <span className="tx-row-meta">
                      {bStrings.invEstProfitLabel}: {formatTaka(profit, language)}
                    </span>
                  </div>
                </button>
              );
            })}
          </div>
        ))}
    </div>
  );
}
