import { useEffect, useMemo, useState } from 'react';
import { Plus } from 'lucide-react';
import type { QuickCreatePartyResult } from '../../data/partyRepository';
import { paymentMethodLabel, productUnitLabel } from '../../domain/categories';
import { formatPaisaForInput, formatTaka, parseAmountToPaisa } from '../../domain/currency';
import {
  computeLineTotalPaisa,
  formatQuantity,
  parseQuantityToMilli,
  validatePurchaseForm,
  validateSaleForm,
  validateStockAdjustment,
  type InventoryFormError,
} from '../../domain/inventoryCalculator';
import { validatePartyForm } from '../../domain/partyValidator';
import type { BusinessStrings } from '../../i18n/businessStrings';
import type { AppLanguage } from '../../i18n/strings';
import type { LocalParty, LocalProduct, PartyType, PaymentMethod } from '../../types/sync';
import { DateField } from '../ui/CommonControls';
import { ModalSheet } from '../ui/ModalSheet';

const INVENTORY_PAYMENT_METHODS: readonly PaymentMethod[] = [
  'CASH',
  'BKASH',
  'NAGAD',
  'BANK',
  'CREDIT',
];

function invErr(err: InventoryFormError | undefined, bStrings: BusinessStrings): string | undefined {
  switch (err) {
    case 'PRODUCT_REQUIRED':
      return bStrings.errProductRequired;
    case 'PRICE_INVALID':
      return bStrings.errPriceInvalid;
    case 'QUANTITY_REQUIRED':
      return bStrings.errQtyRequired;
    case 'QUANTITY_INVALID':
      return bStrings.errQtyInvalid;
    case 'INSUFFICIENT_STOCK':
      return bStrings.errInsufficientStock;
    case 'SUPPLIER_REQUIRED_FOR_CREDIT':
      return bStrings.errSupplierRequiredForCredit;
    case 'CUSTOMER_REQUIRED_FOR_CREDIT':
      return bStrings.errCustomerRequiredForCredit;
    case 'DATE_INVALID':
      return bStrings.errDateInvalid;
    default:
      return undefined;
  }
}

interface InlineQuickPartyProps {
  partyType: PartyType;
  bStrings: BusinessStrings;
  onQuickCreate: (params: {
    type: PartyType;
    name: string;
    phone: string;
  }) => Promise<QuickCreatePartyResult>;
  onCreatedOrFound: (party: LocalParty, duplicateMessage?: string) => void;
  onCancel: () => void;
}

function InlineQuickPartyCreator({
  partyType,
  bStrings,
  onQuickCreate,
  onCreatedOrFound,
  onCancel,
}: InlineQuickPartyProps) {
  const [name, setName] = useState('');
  const [phone, setPhone] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [saving, setSaving] = useState(false);

  const handleCreate = async () => {
    const res = validatePartyForm({
      isEditing: true,
      name,
      phone,
      openingBalanceInput: '0',
    });
    if (!res.valid) {
      setError(res.errors.name ? bStrings.errNameRequired : bStrings.errPhoneInvalid);
      return;
    }
    setError(null);
    setSaving(true);
    try {
      const outcome = await onQuickCreate({
        type: partyType,
        name: res.data.name,
        phone: res.data.phone,
      });
      if (outcome.status === 'DUPLICATE') {
        onCreatedOrFound(outcome.existingParty, bStrings.msgDuplicateParty);
      } else {
        onCreatedOrFound(outcome.party);
      }
    } finally {
      setSaving(false);
    }
  };

  return (
    <div className="inline-quick-party">
      <div className="form-row-2">
        <input
          type="text"
          className="form-input"
          value={name}
          onChange={(e) => setName(e.target.value)}
          placeholder={bStrings.partyNameLabel}
        />
        <input
          type="tel"
          className="form-input"
          value={phone}
          onChange={(e) => setPhone(e.target.value)}
          placeholder={bStrings.partyPhoneLabel}
        />
      </div>
      {error && <span className="form-error">{error}</span>}
      <div className="inline-quick-party-actions">
        <button type="button" className="btn-ghost btn-sm" onClick={onCancel} disabled={saving}>
          {bStrings.cancel}
        </button>
        <button
          type="button"
          className="btn-primary btn-sm"
          onClick={() => void handleCreate()}
          disabled={saving}
        >
          {bStrings.save}
        </button>
      </div>
    </div>
  );
}

/* ========================= Purchase Form Sheet ========================= */

interface PurchaseFormSheetProps {
  open: boolean;
  products: readonly LocalProduct[];
  suppliers: readonly LocalParty[];
  initialProductSyncId?: string | null;
  language: AppLanguage;
  bStrings: BusinessStrings;
  onClose: () => void;
  onQuickCreateSupplier: (params: {
    type: PartyType;
    name: string;
    phone: string;
  }) => Promise<QuickCreatePartyResult>;
  onSubmit: (data: {
    productSyncId: string;
    supplierSyncId?: string;
    supplierName: string;
    quantityMilli: number;
    unitPricePaisa: number;
    totalPaisa: number;
    paymentMethod: PaymentMethod;
    dateEpochMillis: number;
    dueDateEpochMillis?: number;
    note: string;
  }) => Promise<void>;
}

export function PurchaseFormSheet({
  open,
  products,
  suppliers,
  initialProductSyncId,
  language,
  bStrings,
  onClose,
  onQuickCreateSupplier,
  onSubmit,
}: PurchaseFormSheetProps) {
  const [productId, setProductId] = useState<string>('');
  const [supplierId, setSupplierId] = useState<string>('');
  const [showQuickAdd, setShowQuickAdd] = useState(false);
  const [dupNotice, setDupNotice] = useState<string | null>(null);
  const [qtyInput, setQtyInput] = useState('');
  const [unitPriceInput, setUnitPriceInput] = useState('');
  const [paymentMethod, setPaymentMethod] = useState<PaymentMethod>('CASH');
  const [dateMillis, setDateMillis] = useState<number>(() => Date.now());
  const [dueDateMillis, setDueDateMillis] = useState<number | null>(null);
  const [note, setNote] = useState('');
  const [errors, setErrors] = useState<{
    product?: InventoryFormError;
    quantity?: InventoryFormError;
    price?: InventoryFormError;
    supplier?: InventoryFormError;
    date?: InventoryFormError;
  }>({});
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    if (!open) return;
    const initial =
      (initialProductSyncId && products.find((p) => p.syncId === initialProductSyncId)) ||
      products[0] ||
      null;
    setProductId(initial?.syncId ?? '');
    setUnitPriceInput(
      initial && initial.purchasePricePaisa > 0
        ? formatPaisaForInput(initial.purchasePricePaisa)
        : ''
    );
    setSupplierId('');
    setShowQuickAdd(false);
    setDupNotice(null);
    setQtyInput('');
    setPaymentMethod('CASH');
    setDateMillis(Date.now());
    setDueDateMillis(null);
    setNote('');
    setErrors({});
    setSubmitting(false);
  }, [open, initialProductSyncId, products]);

  const previewTotal = useMemo(() => {
    const q = parseQuantityToMilli(qtyInput);
    const p = parseAmountToPaisa(unitPriceInput);
    if (!q || !p) return 0;
    return computeLineTotalPaisa(q, p);
  }, [qtyInput, unitPriceInput]);

  const handleProductChange = (nextId: string) => {
    setProductId(nextId);
    const prod = products.find((p) => p.syncId === nextId);
    if (prod && prod.purchasePricePaisa > 0) {
      setUnitPriceInput(formatPaisaForInput(prod.purchasePricePaisa));
    }
  };

  const handleSave = async () => {
    const res = validatePurchaseForm({
      productSyncId: productId || null,
      supplierSyncId: supplierId || null,
      quantityInput: qtyInput,
      unitPriceInput,
      paymentMethod,
      dateEpochMillis: dateMillis,
    });
    if (!res.valid) {
      setErrors(res.errors);
      return;
    }

    const supplier = suppliers.find((s) => s.syncId === supplierId);
    setErrors({});
    setSubmitting(true);
    try {
      await onSubmit({
        productSyncId: res.data.productSyncId,
        ...(supplier ? { supplierSyncId: supplier.syncId } : {}),
        supplierName: supplier?.name ?? '',
        quantityMilli: res.data.quantityMilli,
        unitPricePaisa: res.data.unitPricePaisa,
        totalPaisa: res.data.totalPaisa,
        paymentMethod,
        dateEpochMillis: res.data.dateEpochMillis,
        ...(paymentMethod === 'CREDIT' && dueDateMillis !== null
          ? { dueDateEpochMillis: dueDateMillis }
          : {}),
        note: note.trim(),
      });
      onClose();
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <ModalSheet
      open={open}
      title={bStrings.invQuickPurchase}
      onClose={onClose}
      closeLabel={bStrings.close}
      testId="purchase_form_sheet"
      footer={
        <div className="sheet-footer-actions">
          <button type="button" className="btn-secondary" onClick={onClose} disabled={submitting}>
            {bStrings.cancel}
          </button>
          <button
            type="button"
            className="btn-primary"
            onClick={() => void handleSave()}
            disabled={submitting || products.length === 0}
            data-testid="purchase_save_btn"
          >
            {bStrings.save}
          </button>
        </div>
      }
    >
      <div className="form-stack">
        <label className="form-field">
          <span className="form-label">{bStrings.invSelectProduct}</span>
          <select
            className={`form-input ${errors.product ? 'has-error' : ''}`}
            value={productId}
            onChange={(e) => handleProductChange(e.target.value)}
            data-testid="purchase_product_select"
          >
            {products.map((p) => (
              <option key={p.syncId} value={p.syncId}>
                {p.name} ({formatQuantity(p.stockQuantityMilli, language)}{' '}
                {productUnitLabel(p.unit, language)})
              </option>
            ))}
          </select>
          {errors.product && <span className="form-error">{invErr(errors.product, bStrings)}</span>}
        </label>

        <div className="form-row-2">
          <label className="form-field">
            <span className="form-label">{bStrings.invQuantityLabel}</span>
            <input
              type="text"
              inputMode="decimal"
              className={`form-input ${errors.quantity ? 'has-error' : ''}`}
              value={qtyInput}
              onChange={(e) => setQtyInput(e.target.value)}
              placeholder="0"
              autoFocus
              data-testid="purchase_qty_input"
            />
            {errors.quantity && (
              <span className="form-error">{invErr(errors.quantity, bStrings)}</span>
            )}
          </label>
          <label className="form-field">
            <span className="form-label">{bStrings.invUnitPriceLabel}</span>
            <input
              type="text"
              inputMode="decimal"
              className={`form-input ${errors.price ? 'has-error' : ''}`}
              value={unitPriceInput}
              onChange={(e) => setUnitPriceInput(e.target.value)}
              placeholder="0"
              data-testid="purchase_price_input"
            />
            {errors.price && <span className="form-error">{invErr(errors.price, bStrings)}</span>}
          </label>
        </div>

        <div className="mini-summary-banner">
          <span className="mini-banner-sub">{bStrings.invTotalLabel}</span>
          <strong className="mini-banner-amount">{formatTaka(previewTotal, language)}</strong>
        </div>

        <div className="form-field">
          <span className="form-label">{bStrings.txPaymentMethodLabel}</span>
          <div className="method-chips">
            {INVENTORY_PAYMENT_METHODS.map((m) => (
              <button
                key={m}
                type="button"
                className={`chip-btn ${paymentMethod === m ? 'active' : ''}`}
                onClick={() => setPaymentMethod(m)}
              >
                {paymentMethodLabel(m, language)}
              </button>
            ))}
          </div>
        </div>

        <div className="form-field">
          <div className="field-label-with-action">
            <span className="form-label">
              {bStrings.invSelectSupplier}
              {paymentMethod !== 'CREDIT' ? ` (${bStrings.optionalLabel})` : ''}
            </span>
            <button
              type="button"
              className="text-action-btn"
              onClick={() => setShowQuickAdd((v) => !v)}
            >
              <Plus size={14} aria-hidden="true" />
              {bStrings.invQuickAddParty}
            </button>
          </div>
          {showQuickAdd ? (
            <InlineQuickPartyCreator
              partyType="SUPPLIER"
              bStrings={bStrings}
              onQuickCreate={onQuickCreateSupplier}
              onCreatedOrFound={(party, dupMsg) => {
                setSupplierId(party.syncId);
                setDupNotice(dupMsg ?? null);
                setShowQuickAdd(false);
              }}
              onCancel={() => setShowQuickAdd(false)}
            />
          ) : (
            <select
              className={`form-input ${errors.supplier ? 'has-error' : ''}`}
              value={supplierId}
              onChange={(e) => {
                setSupplierId(e.target.value);
                setDupNotice(null);
              }}
              data-testid="purchase_supplier_select"
            >
              <option value="">—</option>
              {suppliers.map((s) => (
                <option key={s.syncId} value={s.syncId}>
                  {s.name} ({s.phone})
                </option>
              ))}
            </select>
          )}
          {dupNotice && <span className="form-hint warning">{dupNotice}</span>}
          {errors.supplier && (
            <span className="form-error">{invErr(errors.supplier, bStrings)}</span>
          )}
        </div>

        <DateField
          label={bStrings.dateLabel}
          valueMillis={dateMillis}
          onChangeMillis={(v) => {
            if (v !== null) setDateMillis(v);
          }}
          error={invErr(errors.date, bStrings)}
        />

        {paymentMethod === 'CREDIT' && (
          <DateField
            label={`${bStrings.dueDateFieldLabel} (${bStrings.optionalLabel})`}
            valueMillis={dueDateMillis}
            onChangeMillis={setDueDateMillis}
            allowEmpty
          />
        )}

        <label className="form-field">
          <span className="form-label">
            {bStrings.noteLabel} ({bStrings.optionalLabel})
          </span>
          <input
            type="text"
            className="form-input"
            value={note}
            onChange={(e) => setNote(e.target.value)}
            maxLength={240}
          />
        </label>
      </div>
    </ModalSheet>
  );
}

/* ========================= Sale Form Sheet ========================= */

interface SaleFormSheetProps {
  open: boolean;
  products: readonly LocalProduct[];
  customers: readonly LocalParty[];
  initialProductSyncId?: string | null;
  language: AppLanguage;
  bStrings: BusinessStrings;
  onClose: () => void;
  onQuickCreateCustomer: (params: {
    type: PartyType;
    name: string;
    phone: string;
  }) => Promise<QuickCreatePartyResult>;
  onSubmit: (data: {
    productSyncId: string;
    customerSyncId?: string;
    customerName: string;
    quantityMilli: number;
    unitSalePricePaisa: number;
    totalAmountPaisa: number;
    paymentMethod: PaymentMethod;
    dateEpochMillis: number;
    dueDateEpochMillis?: number;
    note: string;
  }) => Promise<{ ok: boolean; errorMessage?: string }>;
}

export function SaleFormSheet({
  open,
  products,
  customers,
  initialProductSyncId,
  language,
  bStrings,
  onClose,
  onQuickCreateCustomer,
  onSubmit,
}: SaleFormSheetProps) {
  const [productId, setProductId] = useState('');
  const [customerId, setCustomerId] = useState('');
  const [showQuickAdd, setShowQuickAdd] = useState(false);
  const [dupNotice, setDupNotice] = useState<string | null>(null);
  const [qtyInput, setQtyInput] = useState('');
  const [unitPriceInput, setUnitPriceInput] = useState('');
  const [paymentMethod, setPaymentMethod] = useState<PaymentMethod>('CASH');
  const [dateMillis, setDateMillis] = useState<number>(() => Date.now());
  const [dueDateMillis, setDueDateMillis] = useState<number | null>(null);
  const [note, setNote] = useState('');
  const [submitError, setSubmitError] = useState<string | null>(null);
  const [errors, setErrors] = useState<{
    product?: InventoryFormError;
    quantity?: InventoryFormError;
    price?: InventoryFormError;
    customer?: InventoryFormError;
    date?: InventoryFormError;
  }>({});
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    if (!open) return;
    const initial =
      (initialProductSyncId && products.find((p) => p.syncId === initialProductSyncId)) ||
      products[0] ||
      null;
    setProductId(initial?.syncId ?? '');
    setUnitPriceInput(
      initial && initial.sellingPricePaisa > 0 ? formatPaisaForInput(initial.sellingPricePaisa) : ''
    );
    setCustomerId('');
    setShowQuickAdd(false);
    setDupNotice(null);
    setQtyInput('');
    setPaymentMethod('CASH');
    setDateMillis(Date.now());
    setDueDateMillis(null);
    setNote('');
    setSubmitError(null);
    setErrors({});
    setSubmitting(false);
  }, [open, initialProductSyncId, products]);

  const selectedProduct = products.find((p) => p.syncId === productId) ?? null;

  const { previewTotal, previewProfit } = useMemo(() => {
    const q = parseQuantityToMilli(qtyInput);
    const p = parseAmountToPaisa(unitPriceInput);
    if (!q || !p || !selectedProduct) return { previewTotal: 0, previewProfit: 0 };
    const total = computeLineTotalPaisa(q, p);
    const cogs = computeLineTotalPaisa(q, selectedProduct.purchasePricePaisa);
    return { previewTotal: total, previewProfit: total - cogs };
  }, [qtyInput, unitPriceInput, selectedProduct]);

  const handleProductChange = (nextId: string) => {
    setProductId(nextId);
    const prod = products.find((p) => p.syncId === nextId);
    if (prod && prod.sellingPricePaisa > 0) {
      setUnitPriceInput(formatPaisaForInput(prod.sellingPricePaisa));
    }
  };

  const handleSave = async () => {
    setSubmitError(null);
    const res = validateSaleForm(
      {
        productSyncId: productId || null,
        customerSyncId: customerId || null,
        quantityInput: qtyInput,
        unitSalePriceInput: unitPriceInput,
        paymentMethod,
        dateEpochMillis: dateMillis,
      },
      selectedProduct?.stockQuantityMilli ?? null
    );
    if (!res.valid) {
      setErrors(res.errors);
      return;
    }

    const customer = customers.find((c) => c.syncId === customerId);
    setErrors({});
    setSubmitting(true);
    try {
      const outcome = await onSubmit({
        productSyncId: res.data.productSyncId,
        ...(customer ? { customerSyncId: customer.syncId } : {}),
        customerName: customer?.name ?? '',
        quantityMilli: res.data.quantityMilli,
        unitSalePricePaisa: res.data.unitSalePricePaisa,
        totalAmountPaisa: res.data.totalAmountPaisa,
        paymentMethod,
        dateEpochMillis: res.data.dateEpochMillis,
        ...(paymentMethod === 'CREDIT' && dueDateMillis !== null
          ? { dueDateEpochMillis: dueDateMillis }
          : {}),
        note: note.trim(),
      });
      if (!outcome.ok) {
        setSubmitError(outcome.errorMessage ?? bStrings.errInsufficientStock);
        return;
      }
      onClose();
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <ModalSheet
      open={open}
      title={bStrings.invQuickSale}
      onClose={onClose}
      closeLabel={bStrings.close}
      testId="sale_form_sheet"
      footer={
        <div className="sheet-footer-actions">
          <button type="button" className="btn-secondary" onClick={onClose} disabled={submitting}>
            {bStrings.cancel}
          </button>
          <button
            type="button"
            className="btn-primary"
            onClick={() => void handleSave()}
            disabled={submitting || products.length === 0}
            data-testid="sale_save_btn"
          >
            {bStrings.save}
          </button>
        </div>
      }
    >
      <div className="form-stack">
        {submitError && (
          <div className="alert-box danger" role="alert">
            <p className="alert-body">{submitError}</p>
          </div>
        )}

        <label className="form-field">
          <span className="form-label">{bStrings.invSelectProduct}</span>
          <select
            className={`form-input ${errors.product ? 'has-error' : ''}`}
            value={productId}
            onChange={(e) => handleProductChange(e.target.value)}
            data-testid="sale_product_select"
          >
            {products.map((p) => (
              <option key={p.syncId} value={p.syncId}>
                {p.name} ({bStrings.invAvailableLabel}:{' '}
                {formatQuantity(p.stockQuantityMilli, language)}{' '}
                {productUnitLabel(p.unit, language)})
              </option>
            ))}
          </select>
          {errors.product && <span className="form-error">{invErr(errors.product, bStrings)}</span>}
        </label>

        <div className="form-row-2">
          <label className="form-field">
            <span className="form-label">{bStrings.invQuantityLabel}</span>
            <input
              type="text"
              inputMode="decimal"
              className={`form-input ${errors.quantity ? 'has-error' : ''}`}
              value={qtyInput}
              onChange={(e) => setQtyInput(e.target.value)}
              placeholder="0"
              autoFocus
              data-testid="sale_qty_input"
            />
            {errors.quantity && (
              <span className="form-error">{invErr(errors.quantity, bStrings)}</span>
            )}
          </label>
          <label className="form-field">
            <span className="form-label">{bStrings.invUnitPriceLabel}</span>
            <input
              type="text"
              inputMode="decimal"
              className={`form-input ${errors.price ? 'has-error' : ''}`}
              value={unitPriceInput}
              onChange={(e) => setUnitPriceInput(e.target.value)}
              placeholder="0"
              data-testid="sale_price_input"
            />
            {errors.price && <span className="form-error">{invErr(errors.price, bStrings)}</span>}
          </label>
        </div>

        <div className="mini-summary-banner two-col">
          <div>
            <span className="mini-banner-sub">{bStrings.invTotalLabel}</span>
            <p className="mini-banner-amount">{formatTaka(previewTotal, language)}</p>
          </div>
          <div style={{ textAlign: 'right' }}>
            <span className="mini-banner-sub">{bStrings.invEstProfitLabel}</span>
            <p className={`mini-banner-amount ${previewProfit >= 0 ? 'income' : 'expense'}`}>
              {formatTaka(previewProfit, language, true)}
            </p>
          </div>
        </div>

        <div className="form-field">
          <span className="form-label">{bStrings.txPaymentMethodLabel}</span>
          <div className="method-chips">
            {INVENTORY_PAYMENT_METHODS.map((m) => (
              <button
                key={m}
                type="button"
                className={`chip-btn ${paymentMethod === m ? 'active' : ''}`}
                onClick={() => setPaymentMethod(m)}
              >
                {paymentMethodLabel(m, language)}
              </button>
            ))}
          </div>
        </div>

        <div className="form-field">
          <div className="field-label-with-action">
            <span className="form-label">
              {bStrings.invSelectCustomer}
              {paymentMethod !== 'CREDIT' ? ` (${bStrings.optionalLabel})` : ''}
            </span>
            <button
              type="button"
              className="text-action-btn"
              onClick={() => setShowQuickAdd((v) => !v)}
            >
              <Plus size={14} aria-hidden="true" />
              {bStrings.invQuickAddParty}
            </button>
          </div>
          {showQuickAdd ? (
            <InlineQuickPartyCreator
              partyType="CUSTOMER"
              bStrings={bStrings}
              onQuickCreate={onQuickCreateCustomer}
              onCreatedOrFound={(party, dupMsg) => {
                setCustomerId(party.syncId);
                setDupNotice(dupMsg ?? null);
                setShowQuickAdd(false);
              }}
              onCancel={() => setShowQuickAdd(false)}
            />
          ) : (
            <select
              className={`form-input ${errors.customer ? 'has-error' : ''}`}
              value={customerId}
              onChange={(e) => {
                setCustomerId(e.target.value);
                setDupNotice(null);
              }}
              data-testid="sale_customer_select"
            >
              <option value="">—</option>
              {customers.map((c) => (
                <option key={c.syncId} value={c.syncId}>
                  {c.name} ({c.phone})
                </option>
              ))}
            </select>
          )}
          {dupNotice && <span className="form-hint warning">{dupNotice}</span>}
          {errors.customer && (
            <span className="form-error">{invErr(errors.customer, bStrings)}</span>
          )}
        </div>

        <DateField
          label={bStrings.dateLabel}
          valueMillis={dateMillis}
          onChangeMillis={(v) => {
            if (v !== null) setDateMillis(v);
          }}
          error={invErr(errors.date, bStrings)}
        />

        {paymentMethod === 'CREDIT' && (
          <DateField
            label={`${bStrings.dueDateFieldLabel} (${bStrings.optionalLabel})`}
            valueMillis={dueDateMillis}
            onChangeMillis={setDueDateMillis}
            allowEmpty
          />
        )}

        <label className="form-field">
          <span className="form-label">
            {bStrings.noteLabel} ({bStrings.optionalLabel})
          </span>
          <input
            type="text"
            className="form-input"
            value={note}
            onChange={(e) => setNote(e.target.value)}
            maxLength={240}
          />
        </label>
      </div>
    </ModalSheet>
  );
}

/* ========================= Stock Adjustment Sheet ========================= */

interface StockAdjustmentSheetProps {
  open: boolean;
  product: LocalProduct | null;
  language: AppLanguage;
  bStrings: BusinessStrings;
  onClose: () => void;
  onSubmit: (data: {
    productSyncId: string;
    isIncrease: boolean;
    quantityMilli: number;
    note: string;
    dateEpochMillis: number;
  }) => Promise<void>;
}

export function StockAdjustmentSheet({
  open,
  product,
  language,
  bStrings,
  onClose,
  onSubmit,
}: StockAdjustmentSheetProps) {
  const [isIncrease, setIsIncrease] = useState(true);
  const [qtyInput, setQtyInput] = useState('');
  const [note, setNote] = useState('');
  const [dateMillis, setDateMillis] = useState<number>(() => Date.now());
  const [error, setError] = useState<InventoryFormError | null>(null);
  const [submitting, setSubmitting] = useState(false);

  useEffect(() => {
    if (!open) return;
    setIsIncrease(true);
    setQtyInput('');
    setNote('');
    setDateMillis(Date.now());
    setError(null);
    setSubmitting(false);
  }, [open, product]);

  if (!product) return null;

  const handleSave = async () => {
    const res = validateStockAdjustment(qtyInput, isIncrease, product.stockQuantityMilli);
    if (!res.valid) {
      setError(res.error);
      return;
    }
    setError(null);
    setSubmitting(true);
    try {
      await onSubmit({
        productSyncId: product.syncId,
        isIncrease,
        quantityMilli: res.quantityMilli,
        note: note.trim(),
        dateEpochMillis: dateMillis,
      });
      onClose();
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <ModalSheet
      open={open}
      title={bStrings.invAdjustStock}
      onClose={onClose}
      closeLabel={bStrings.close}
      testId="stock_adjust_sheet"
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
            data-testid="stock_adjust_save_btn"
          >
            {bStrings.save}
          </button>
        </div>
      }
    >
      <div className="form-stack">
        <div className="mini-summary-banner">
          <span className="mini-banner-title">{product.name}</span>
          <span className="mini-banner-sub">
            {bStrings.invAvailableLabel}: {formatQuantity(product.stockQuantityMilli, language)}{' '}
            {productUnitLabel(product.unit, language)}
          </span>
        </div>

        <div className="segmented-tabs">
          <button
            type="button"
            className={`segmented-tab ${isIncrease ? 'active' : ''}`}
            onClick={() => setIsIncrease(true)}
          >
            {bStrings.invIncreaseLabel}
          </button>
          <button
            type="button"
            className={`segmented-tab ${!isIncrease ? 'active' : ''}`}
            onClick={() => setIsIncrease(false)}
          >
            {bStrings.invDecreaseLabel}
          </button>
        </div>

        <label className="form-field">
          <span className="form-label">{bStrings.invQuantityLabel}</span>
          <input
            type="text"
            inputMode="decimal"
            className={`form-input ${error ? 'has-error' : ''}`}
            value={qtyInput}
            onChange={(e) => setQtyInput(e.target.value)}
            placeholder="0"
            autoFocus
            data-testid="stock_adjust_qty_input"
          />
          {error && <span className="form-error">{invErr(error, bStrings)}</span>}
        </label>

        <DateField
          label={bStrings.dateLabel}
          valueMillis={dateMillis}
          onChangeMillis={(v) => {
            if (v !== null) setDateMillis(v);
          }}
        />

        <label className="form-field">
          <span className="form-label">
            {bStrings.noteLabel} ({bStrings.optionalLabel})
          </span>
          <input
            type="text"
            className="form-input"
            value={note}
            onChange={(e) => setNote(e.target.value)}
            maxLength={240}
          />
        </label>
      </div>
    </ModalSheet>
  );
}
