import { useEffect, useState } from 'react';
import { PRODUCT_UNITS, productUnitLabel } from '../../domain/categories';
import { formatPaisaForInput } from '../../domain/currency';
import {
  formatQuantityForInput,
  validateProductForm,
  type InventoryFormError,
} from '../../domain/inventoryCalculator';
import type { BusinessStrings } from '../../i18n/businessStrings';
import type { AppLanguage } from '../../i18n/strings';
import type { LocalProduct } from '../../types/sync';
import { ModalSheet } from '../ui/ModalSheet';

interface ProductFormSheetProps {
  open: boolean;
  editingProduct: LocalProduct | null;
  language: AppLanguage;
  bStrings: BusinessStrings;
  onClose: () => void;
  onSubmit: (data: {
    name: string;
    sku: string;
    category: string;
    description: string;
    unit: string;
    purchasePricePaisa: number;
    sellingPricePaisa: number;
    initialStockMilli: number;
    lowStockThresholdMilli: number;
  }) => Promise<void>;
}

function errMsg(err: InventoryFormError | undefined, bStrings: BusinessStrings): string | undefined {
  switch (err) {
    case 'PRODUCT_NAME_REQUIRED':
      return bStrings.errProductNameRequired;
    case 'PRICE_INVALID':
      return bStrings.errPriceInvalid;
    case 'QUANTITY_INVALID':
      return bStrings.errQtyInvalid;
    default:
      return undefined;
  }
}

export function ProductFormSheet({
  open,
  editingProduct,
  language,
  bStrings,
  onClose,
  onSubmit,
}: ProductFormSheetProps) {
  const isEditing = Boolean(editingProduct);
  const [name, setName] = useState('');
  const [sku, setSku] = useState('');
  const [category, setCategory] = useState('');
  const [description, setDescription] = useState('');
  const [unit, setUnit] = useState<string>('PIECE');
  const [purchasePriceInput, setPurchasePriceInput] = useState('');
  const [sellingPriceInput, setSellingPriceInput] = useState('');
  const [initialStockInput, setInitialStockInput] = useState('');
  const [thresholdInput, setThresholdInput] = useState('5');
  const [errors, setErrors] = useState<{
    name?: InventoryFormError;
    purchasePrice?: InventoryFormError;
    sellingPrice?: InventoryFormError;
    stock?: InventoryFormError;
    threshold?: InventoryFormError;
  }>({});
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    if (!open) return;
    setName(editingProduct?.name ?? '');
    setSku(editingProduct?.sku ?? '');
    setCategory(editingProduct?.category ?? '');
    setDescription(editingProduct?.description ?? '');
    setUnit(editingProduct?.unit ?? 'PIECE');
    setPurchasePriceInput(
      editingProduct ? formatPaisaForInput(editingProduct.purchasePricePaisa) : ''
    );
    setSellingPriceInput(
      editingProduct ? formatPaisaForInput(editingProduct.sellingPricePaisa) : ''
    );
    setInitialStockInput('');
    setThresholdInput(
      editingProduct ? formatQuantityForInput(editingProduct.lowStockThresholdMilli) : '5'
    );
    setErrors({});
    setSubmitting(false);
  }, [open, editingProduct]);

  const handleSave = async () => {
    const res = validateProductForm({
      isEditing,
      name,
      sku,
      category,
      description,
      unit,
      purchasePriceInput,
      sellingPriceInput,
      initialStockInput,
      lowStockThresholdInput: thresholdInput,
    });
    if (!res.valid) {
      setErrors(res.errors);
      return;
    }

    setErrors({});
    setSubmitting(true);
    try {
      await onSubmit(res.data);
      onClose();
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <ModalSheet
      open={open}
      title={isEditing ? bStrings.invEditProduct : bStrings.invAddProduct}
      onClose={onClose}
      closeLabel={bStrings.close}
      testId="product_form_sheet"
      footer={
        <div className="sheet-footer-actions">
          <button type="button" className="btn-secondary" onClick={onClose} disabled={submitting}>
            {bStrings.cancel}
          </button>
          <button
            type="button"
            className="btn-primary"
            onClick={() => void handleSave()}
            disabled={submitting}
            data-testid="product_save_btn"
          >
            {bStrings.save}
          </button>
        </div>
      }
    >
      <div className="form-stack">
        <label className="form-field">
          <span className="form-label">{bStrings.invProductNameLabel}</span>
          <input
            type="text"
            className={`form-input ${errors.name ? 'has-error' : ''}`}
            value={name}
            onChange={(e) => setName(e.target.value)}
            maxLength={120}
            autoFocus
            data-testid="product_name_input"
          />
          {errors.name && <span className="form-error">{errMsg(errors.name, bStrings)}</span>}
        </label>

        <div className="form-row-2">
          <label className="form-field">
            <span className="form-label">{bStrings.invSkuLabel}</span>
            <input
              type="text"
              className="form-input"
              value={sku}
              onChange={(e) => setSku(e.target.value)}
              maxLength={60}
              data-testid="product_sku_input"
            />
          </label>
          <label className="form-field">
            <span className="form-label">{bStrings.invUnitLabel}</span>
            <select
              className="form-input"
              value={unit}
              onChange={(e) => setUnit(e.target.value)}
              data-testid="product_unit_select"
            >
              {PRODUCT_UNITS.map((u) => (
                <option key={u} value={u}>
                  {productUnitLabel(u, language)}
                </option>
              ))}
            </select>
          </label>
        </div>

        <div className="form-row-2">
          <label className="form-field">
            <span className="form-label">{bStrings.invPurchasePriceLabel}</span>
            <input
              type="text"
              inputMode="decimal"
              className={`form-input ${errors.purchasePrice ? 'has-error' : ''}`}
              value={purchasePriceInput}
              onChange={(e) => setPurchasePriceInput(e.target.value)}
              placeholder="0"
              data-testid="product_purchase_price_input"
            />
            {errors.purchasePrice && (
              <span className="form-error">{errMsg(errors.purchasePrice, bStrings)}</span>
            )}
          </label>
          <label className="form-field">
            <span className="form-label">{bStrings.invSellingPriceLabel}</span>
            <input
              type="text"
              inputMode="decimal"
              className={`form-input ${errors.sellingPrice ? 'has-error' : ''}`}
              value={sellingPriceInput}
              onChange={(e) => setSellingPriceInput(e.target.value)}
              placeholder="0"
              data-testid="product_selling_price_input"
            />
            {errors.sellingPrice && (
              <span className="form-error">{errMsg(errors.sellingPrice, bStrings)}</span>
            )}
          </label>
        </div>

        <div className="form-row-2">
          {!isEditing && (
            <label className="form-field">
              <span className="form-label">{bStrings.invInitialStockLabel}</span>
              <input
                type="text"
                inputMode="decimal"
                className={`form-input ${errors.stock ? 'has-error' : ''}`}
                value={initialStockInput}
                onChange={(e) => setInitialStockInput(e.target.value)}
                placeholder="0"
                data-testid="product_initial_stock_input"
              />
              {errors.stock && <span className="form-error">{errMsg(errors.stock, bStrings)}</span>}
            </label>
          )}
          <label className="form-field">
            <span className="form-label">{bStrings.invLowThresholdLabel}</span>
            <input
              type="text"
              inputMode="decimal"
              className={`form-input ${errors.threshold ? 'has-error' : ''}`}
              value={thresholdInput}
              onChange={(e) => setThresholdInput(e.target.value)}
              placeholder="5"
              data-testid="product_threshold_input"
            />
            {errors.threshold && (
              <span className="form-error">{errMsg(errors.threshold, bStrings)}</span>
            )}
          </label>
        </div>

        <label className="form-field">
          <span className="form-label">{bStrings.invCategoryLabel}</span>
          <input
            type="text"
            className="form-input"
            value={category}
            onChange={(e) => setCategory(e.target.value)}
            maxLength={80}
          />
        </label>

        <label className="form-field">
          <span className="form-label">{bStrings.invDescLabel}</span>
          <textarea
            className="form-input"
            rows={2}
            value={description}
            onChange={(e) => setDescription(e.target.value)}
            maxLength={300}
          />
        </label>
      </div>
    </ModalSheet>
  );
}
