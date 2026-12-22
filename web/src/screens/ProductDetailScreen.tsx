import { useMemo } from 'react';
import {
  ArrowDownLeft,
  ArrowUpRight,
  Package,
  Pencil,
  SlidersHorizontal,
  Trash2,
} from 'lucide-react';
import { productUnitLabel, stockMovementLabel } from '../domain/categories';
import { formatDateLabel, formatTaka } from '../domain/currency';
import {
  computeLineTotalPaisa,
  formatQuantity,
  getStockStatus,
} from '../domain/inventoryCalculator';
import type { BusinessStrings } from '../i18n/businessStrings';
import type { AppLanguage } from '../i18n/strings';
import type { LocalProduct, LocalStockMovement } from '../types/sync';
import { EmptyState, SubScreenHeader } from '../components/ui/CommonControls';

interface ProductDetailScreenProps {
  product: LocalProduct | null;
  movements: readonly LocalStockMovement[];
  language: AppLanguage;
  bStrings: BusinessStrings;
  guestWriteLocked: boolean;
  onBack: () => void;
  onEdit: (product: LocalProduct) => void;
  onDelete: (product: LocalProduct) => void;
  onPurchase: (product: LocalProduct) => void;
  onSale: (product: LocalProduct) => void;
  onAdjustStock: (product: LocalProduct) => void;
}

export function ProductDetailScreen({
  product,
  movements,
  language,
  bStrings,
  guestWriteLocked,
  onBack,
  onEdit,
  onDelete,
  onPurchase,
  onSale,
  onAdjustStock,
}: ProductDetailScreenProps) {
  const productMovements = useMemo(
    () =>
      product
        ? movements
            .filter((m) => m.productSyncId === product.syncId)
            .sort((a, b) =>
              a.dateEpochMillis !== b.dateEpochMillis
                ? b.dateEpochMillis - a.dateEpochMillis
                : b.syncId.localeCompare(a.syncId)
            )
        : [],
    [movements, product]
  );

  if (!product) {
    return (
      <div className="screen-stack">
        <SubScreenHeader title={bStrings.invScreenTitle} backLabel={bStrings.back} onBack={onBack} />
        <div className="card">
          <EmptyState icon={<Package size={28} />} title={bStrings.noResultsFound} />
        </div>
      </div>
    );
  }

  const status = getStockStatus(product);
  const unitLabel = productUnitLabel(product.unit, language);
  const unitProfit = product.sellingPricePaisa - product.purchasePricePaisa;
  const stockValue = computeLineTotalPaisa(Math.max(0, product.stockQuantityMilli), product.purchasePricePaisa);

  return (
    <div className="screen-stack">
      <SubScreenHeader
        title={product.name}
        backLabel={bStrings.back}
        onBack={onBack}
        rightAction={
          <div className="header-icon-actions">
            <button
              type="button"
              className="icon-btn"
              disabled={guestWriteLocked}
              onClick={() => onEdit(product)}
              aria-label={bStrings.invEditProduct}
              data-testid="product_detail_edit_btn"
            >
              <Pencil size={18} />
            </button>
            <button
              type="button"
              className="icon-btn danger"
              disabled={guestWriteLocked}
              onClick={() => onDelete(product)}
              aria-label={bStrings.delete}
              data-testid="product_detail_delete_btn"
            >
              <Trash2 size={18} />
            </button>
          </div>
        }
      />

      <section className="balance-hero teal-hero">
        <div className="balance-hero-top">
          <span className="pill-badge">
            {status === 'OUT_OF_STOCK'
              ? bStrings.invOutStockBadge
              : status === 'LOW_STOCK'
                ? bStrings.invLowStockBadge
                : bStrings.invInStockBadge}
          </span>
          {product.sku && <span className="pill-badge">{product.sku}</span>}
        </div>
        <p className="balance-hero-label">{bStrings.invStockLabel}</p>
        <p className="balance-hero-amount">
          {formatQuantity(product.stockQuantityMilli, language)} {unitLabel}
        </p>
        <div className="balance-hero-stats">
          <div>
            <span className="hero-stat-label">{bStrings.stockValueLabel}</span>
            <strong className="hero-stat-value">{formatTaka(stockValue, language)}</strong>
          </div>
          <div>
            <span className="hero-stat-label">{bStrings.invUnitProfitLabel}</span>
            <strong className="hero-stat-value">{formatTaka(unitProfit, language, true)}</strong>
          </div>
        </div>
      </section>

      <div className="metric-pair-grid">
        <div className="metric-card">
          <span className="metric-card-label">{bStrings.invPurchasePriceLabel}</span>
          <strong className="metric-card-value">
            {formatTaka(product.purchasePricePaisa, language)}
          </strong>
        </div>
        <div className="metric-card">
          <span className="metric-card-label">{bStrings.invSellingPriceLabel}</span>
          <strong className="metric-card-value">
            {formatTaka(product.sellingPricePaisa, language)}
          </strong>
        </div>
      </div>

      <div className="action-grid-3">
        <button
          type="button"
          className="btn-secondary"
          disabled={guestWriteLocked}
          onClick={() => onPurchase(product)}
          data-testid="product_detail_purchase_btn"
        >
          <ArrowDownLeft size={16} aria-hidden="true" />
          {bStrings.invQuickPurchase}
        </button>
        <button
          type="button"
          className="btn-primary"
          disabled={guestWriteLocked || product.stockQuantityMilli <= 0}
          onClick={() => onSale(product)}
          data-testid="product_detail_sale_btn"
        >
          <ArrowUpRight size={16} aria-hidden="true" />
          {bStrings.invQuickSale}
        </button>
        <button
          type="button"
          className="btn-secondary"
          disabled={guestWriteLocked}
          onClick={() => onAdjustStock(product)}
          data-testid="product_detail_adjust_btn"
        >
          <SlidersHorizontal size={16} aria-hidden="true" />
          {bStrings.invAdjustStock}
        </button>
      </div>

      <section className="screen-section">
        <h2 className="section-heading">{bStrings.invMovementsTitle}</h2>

        {productMovements.length === 0 ? (
          <div className="card">
            <EmptyState icon={<Package size={26} />} title={bStrings.invNoMovements} />
          </div>
        ) : (
          <div className="list-card">
            {productMovements.map((mv) => {
              const isIn = mv.quantityDeltaMilli >= 0;
              return (
                <div key={mv.syncId} className="tx-row">
                  <div className={`tx-row-icon ${isIn ? 'income' : 'expense'}`}>
                    {isIn ? <ArrowDownLeft size={18} /> : <ArrowUpRight size={18} />}
                  </div>
                  <div className="tx-row-main">
                    <p className="tx-row-title">
                      {stockMovementLabel(mv.movementType, language)}
                    </p>
                    <p className="tx-row-meta">
                      {formatDateLabel(mv.dateEpochMillis, language)}
                      {mv.note ? ` · ${mv.note}` : ''}
                    </p>
                  </div>
                  <div className="party-row-right">
                    <strong className={`tx-row-amount ${isIn ? 'income' : 'expense'}`}>
                      {isIn ? '+' : ''}
                      {formatQuantity(mv.quantityDeltaMilli, language)} {unitLabel}
                    </strong>
                    <span className="tx-row-meta">
                      → {formatQuantity(mv.resultingStockMilli, language)}
                    </span>
                  </div>
                </div>
              );
            })}
          </div>
        )}
      </section>
    </div>
  );
}
