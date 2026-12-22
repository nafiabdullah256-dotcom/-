import type { AppLanguage } from '../i18n/strings';
import type {
  LocalInventoryPurchase,
  LocalInventorySale,
  LocalProduct,
  PaymentMethod,
} from '../types/sync';
import {
  normalizeDigits,
  parseAmountToPaisa,
  parseNonNegativeAmountToPaisa,
  toBengaliDigits,
  toSafeInteger,
} from './currency';

const MILLI_FACTOR = 1000n;

export type StockStatus = 'IN_STOCK' | 'LOW_STOCK' | 'OUT_OF_STOCK';

export type InventoryFormError =
  | 'PRODUCT_NAME_REQUIRED'
  | 'PRODUCT_REQUIRED'
  | 'PRICE_INVALID'
  | 'QUANTITY_REQUIRED'
  | 'QUANTITY_INVALID'
  | 'INSUFFICIENT_STOCK'
  | 'SUPPLIER_REQUIRED_FOR_CREDIT'
  | 'CUSTOMER_REQUIRED_FOR_CREDIT'
  | 'DATE_INVALID';

export function getStockStatus(product: LocalProduct): StockStatus {
  if (product.stockQuantityMilli <= 0) return 'OUT_OF_STOCK';
  if (
    product.lowStockThresholdMilli > 0 &&
    product.stockQuantityMilli <= product.lowStockThresholdMilli
  ) {
    return 'LOW_STOCK';
  }
  return 'IN_STOCK';
}

export function parseQuantityToMilli(raw: string): number | null {
  const cleaned = normalizeDigits(raw).replace(/,/g, '').replace(/\s+/g, '').trim();
  if (!cleaned) return null;
  if (!/^\d+(\.\d{1,3})?$/.test(cleaned)) return null;

  const [whole, fracRaw = ''] = cleaned.split('.');
  const frac = fracRaw.padEnd(3, '0');
  const milliBig = BigInt(whole) * MILLI_FACTOR + BigInt(frac);
  if (milliBig < 0n || milliBig > 1_000_000_000_000n) return null;
  const result = Number(milliBig);
  return Number.isSafeInteger(result) ? result : null;
}

export function formatQuantity(quantityMilli: number, language: AppLanguage): string {
  const qBig = BigInt(quantityMilli);
  const neg = qBig < 0n;
  const abs = neg ? -qBig : qBig;
  const whole = abs / MILLI_FACTOR;
  const frac = Number(abs % MILLI_FACTOR);
  const fracStr = frac === 0 ? '' : `.${String(frac).padStart(3, '0').replace(/0+$/, '')}`;
  const raw = `${neg ? '−' : ''}${whole.toString()}${fracStr}`;
  return language === 'bn' ? toBengaliDigits(raw) : raw;
}

export function formatQuantityForInput(quantityMilli: number): string {
  if (quantityMilli <= 0) return '0';
  const qBig = BigInt(quantityMilli);
  const whole = qBig / MILLI_FACTOR;
  const frac = Number(qBig % MILLI_FACTOR);
  const fracStr = frac === 0 ? '' : `.${String(frac).padStart(3, '0').replace(/0+$/, '')}`;
  return `${whole.toString()}${fracStr}`;
}

/**
 * Exact BigInt HALF_UP division: (a / b) rounded half-up to nearest integer.
 */
function divRoundHalfUp(numerator: bigint, denominator: bigint): bigint {
  if (denominator <= 0n) return 0n;
  const q = numerator / denominator;
  const r = numerator % denominator;
  return r * 2n >= denominator ? q + 1n : q;
}

export function computeLineTotalPaisa(quantityMilli: number, unitPricePaisa: number): number {
  if (quantityMilli <= 0 || unitPricePaisa <= 0) return 0;
  const product = BigInt(quantityMilli) * BigInt(unitPricePaisa);
  return toSafeInteger(divRoundHalfUp(product, MILLI_FACTOR), 'lineTotalPaisa');
}

export function computeWeightedAverageCostPaisa(
  existingQtyMilli: number,
  existingUnitCostPaisa: number,
  addedQtyMilli: number,
  purchaseUnitPricePaisa: number
): number {
  const safeExistingCost = Math.max(0, existingUnitCostPaisa);
  const safePurchaseCost = Math.max(0, purchaseUnitPricePaisa);
  if (addedQtyMilli <= 0) return safeExistingCost;
  if (existingQtyMilli <= 0) return safePurchaseCost;

  const oldVal = BigInt(existingQtyMilli) * BigInt(safeExistingCost);
  const newVal = BigInt(addedQtyMilli) * BigInt(safePurchaseCost);
  const totalQty = BigInt(existingQtyMilli) + BigInt(addedQtyMilli);
  return toSafeInteger(divRoundHalfUp(oldVal + newVal, totalQty), 'weightedAverageCostPaisa');
}

export interface InventorySummary {
  productCount: number;
  totalStockValuePaisa: number;
  totalPotentialSalesValuePaisa: number;
  lowStockCount: number;
  outOfStockCount: number;
  totalSalesRevenuePaisa: number;
  totalCogsPaisa: number;
  totalGrossProfitPaisa: number;
  totalPurchasesPaisa: number;
}

export function computeInventorySummary(
  products: readonly LocalProduct[],
  purchases: readonly LocalInventoryPurchase[],
  sales: readonly LocalInventorySale[]
): InventorySummary {
  let totalCostValue = 0n;
  let totalSalesValue = 0n;
  let lowStockCount = 0;
  let outOfStockCount = 0;

  for (const p of products) {
    const qty = Math.max(0, p.stockQuantityMilli);
    totalCostValue += BigInt(computeLineTotalPaisa(qty, p.purchasePricePaisa));
    totalSalesValue += BigInt(computeLineTotalPaisa(qty, p.sellingPricePaisa));
    const status = getStockStatus(p);
    if (status === 'OUT_OF_STOCK') outOfStockCount++;
    else if (status === 'LOW_STOCK') lowStockCount++;
  }

  let totalRevenue = 0n;
  let totalCogs = 0n;
  for (const s of sales) {
    totalRevenue += BigInt(s.totalAmountPaisa);
    totalCogs += BigInt(s.cogsPaisa);
  }

  let totalPurchases = 0n;
  for (const pr of purchases) {
    totalPurchases += BigInt(pr.totalPaisa);
  }

  return {
    productCount: products.length,
    totalStockValuePaisa: toSafeInteger(totalCostValue, 'totalStockValuePaisa'),
    totalPotentialSalesValuePaisa: toSafeInteger(totalSalesValue, 'totalPotentialSalesValuePaisa'),
    lowStockCount,
    outOfStockCount,
    totalSalesRevenuePaisa: toSafeInteger(totalRevenue, 'totalSalesRevenuePaisa'),
    totalCogsPaisa: toSafeInteger(totalCogs, 'totalCogsPaisa'),
    totalGrossProfitPaisa: toSafeInteger(totalRevenue - totalCogs, 'totalGrossProfitPaisa'),
    totalPurchasesPaisa: toSafeInteger(totalPurchases, 'totalPurchasesPaisa'),
  };
}

export interface ProductFormInput {
  isEditing: boolean;
  name: string;
  sku: string;
  category: string;
  description: string;
  unit: string;
  purchasePriceInput: string;
  sellingPriceInput: string;
  initialStockInput: string;
  lowStockThresholdInput: string;
}

export function validateProductForm(input: ProductFormInput):
  | {
      valid: true;
      data: {
        name: string;
        sku: string;
        category: string;
        description: string;
        unit: string;
        purchasePricePaisa: number;
        sellingPricePaisa: number;
        initialStockMilli: number;
        lowStockThresholdMilli: number;
      };
    }
  | {
      valid: false;
      errors: {
        name?: InventoryFormError;
        purchasePrice?: InventoryFormError;
        sellingPrice?: InventoryFormError;
        stock?: InventoryFormError;
        threshold?: InventoryFormError;
      };
    } {
  const errors: {
    name?: InventoryFormError;
    purchasePrice?: InventoryFormError;
    sellingPrice?: InventoryFormError;
    stock?: InventoryFormError;
    threshold?: InventoryFormError;
  } = {};

  const name = input.name.trim();
  if (!name) errors.name = 'PRODUCT_NAME_REQUIRED';

  const purchasePaisa = parseNonNegativeAmountToPaisa(input.purchasePriceInput, true);
  if (purchasePaisa === null || purchasePaisa < 0) errors.purchasePrice = 'PRICE_INVALID';

  const sellingPaisa = parseNonNegativeAmountToPaisa(input.sellingPriceInput, true);
  if (sellingPaisa === null || sellingPaisa < 0) errors.sellingPrice = 'PRICE_INVALID';

  let initialStockMilli = 0;
  if (!input.isEditing) {
    const raw = input.initialStockInput.trim();
    const parsed = raw.length === 0 ? 0 : parseQuantityToMilli(raw);
    if (parsed === null || parsed < 0) errors.stock = 'QUANTITY_INVALID';
    else initialStockMilli = parsed;
  }

  const thresholdRaw = input.lowStockThresholdInput.trim();
  const thresholdMilli = thresholdRaw.length === 0 ? 0 : parseQuantityToMilli(thresholdRaw);
  if (thresholdMilli === null || thresholdMilli < 0) errors.threshold = 'QUANTITY_INVALID';

  if (Object.keys(errors).length > 0 || purchasePaisa === null || sellingPaisa === null || thresholdMilli === null) {
    return { valid: false, errors };
  }

  return {
    valid: true,
    data: {
      name,
      sku: input.sku.trim(),
      category: input.category.trim(),
      description: input.description.trim(),
      unit: input.unit,
      purchasePricePaisa: purchasePaisa,
      sellingPricePaisa: sellingPaisa,
      initialStockMilli,
      lowStockThresholdMilli: thresholdMilli,
    },
  };
}

export interface PurchaseFormInput {
  productSyncId: string | null;
  supplierSyncId: string | null;
  quantityInput: string;
  unitPriceInput: string;
  paymentMethod: PaymentMethod;
  dateEpochMillis: number;
}

export function validatePurchaseForm(input: PurchaseFormInput):
  | {
      valid: true;
      data: {
        productSyncId: string;
        quantityMilli: number;
        unitPricePaisa: number;
        totalPaisa: number;
        dateEpochMillis: number;
      };
    }
  | {
      valid: false;
      errors: {
        product?: InventoryFormError;
        quantity?: InventoryFormError;
        price?: InventoryFormError;
        supplier?: InventoryFormError;
        date?: InventoryFormError;
      };
    } {
  const errors: {
    product?: InventoryFormError;
    quantity?: InventoryFormError;
    price?: InventoryFormError;
    supplier?: InventoryFormError;
    date?: InventoryFormError;
  } = {};

  if (!input.productSyncId) errors.product = 'PRODUCT_REQUIRED';

  const qtyMilli = parseQuantityToMilli(input.quantityInput);
  if (!input.quantityInput.trim()) errors.quantity = 'QUANTITY_REQUIRED';
  else if (qtyMilli === null || qtyMilli <= 0) errors.quantity = 'QUANTITY_INVALID';

  const pricePaisa = parseAmountToPaisa(input.unitPriceInput);
  if (pricePaisa === null || pricePaisa <= 0) errors.price = 'PRICE_INVALID';

  if (input.paymentMethod === 'CREDIT' && !input.supplierSyncId) {
    errors.supplier = 'SUPPLIER_REQUIRED_FOR_CREDIT';
  }

  if (!Number.isSafeInteger(input.dateEpochMillis) || input.dateEpochMillis <= 0) {
    errors.date = 'DATE_INVALID';
  }

  if (
    Object.keys(errors).length > 0 ||
    !input.productSyncId ||
    qtyMilli === null ||
    pricePaisa === null
  ) {
    return { valid: false, errors };
  }

  return {
    valid: true,
    data: {
      productSyncId: input.productSyncId,
      quantityMilli: qtyMilli,
      unitPricePaisa: pricePaisa,
      totalPaisa: computeLineTotalPaisa(qtyMilli, pricePaisa),
      dateEpochMillis: input.dateEpochMillis,
    },
  };
}

export interface SaleFormInput {
  productSyncId: string | null;
  customerSyncId: string | null;
  quantityInput: string;
  unitSalePriceInput: string;
  paymentMethod: PaymentMethod;
  dateEpochMillis: number;
}

export function validateSaleForm(
  input: SaleFormInput,
  availableStockMilli: number | null
):
  | {
      valid: true;
      data: {
        productSyncId: string;
        quantityMilli: number;
        unitSalePricePaisa: number;
        totalAmountPaisa: number;
        dateEpochMillis: number;
      };
    }
  | {
      valid: false;
      errors: {
        product?: InventoryFormError;
        quantity?: InventoryFormError;
        price?: InventoryFormError;
        customer?: InventoryFormError;
        date?: InventoryFormError;
      };
    } {
  const errors: {
    product?: InventoryFormError;
    quantity?: InventoryFormError;
    price?: InventoryFormError;
    customer?: InventoryFormError;
    date?: InventoryFormError;
  } = {};

  if (!input.productSyncId) errors.product = 'PRODUCT_REQUIRED';

  const qtyMilli = parseQuantityToMilli(input.quantityInput);
  if (!input.quantityInput.trim()) errors.quantity = 'QUANTITY_REQUIRED';
  else if (qtyMilli === null || qtyMilli <= 0) errors.quantity = 'QUANTITY_INVALID';
  else if (availableStockMilli !== null && qtyMilli > availableStockMilli) {
    errors.quantity = 'INSUFFICIENT_STOCK';
  }

  const pricePaisa = parseAmountToPaisa(input.unitSalePriceInput);
  if (pricePaisa === null || pricePaisa <= 0) errors.price = 'PRICE_INVALID';

  if (input.paymentMethod === 'CREDIT' && !input.customerSyncId) {
    errors.customer = 'CUSTOMER_REQUIRED_FOR_CREDIT';
  }

  if (!Number.isSafeInteger(input.dateEpochMillis) || input.dateEpochMillis <= 0) {
    errors.date = 'DATE_INVALID';
  }

  if (
    Object.keys(errors).length > 0 ||
    !input.productSyncId ||
    qtyMilli === null ||
    pricePaisa === null
  ) {
    return { valid: false, errors };
  }

  return {
    valid: true,
    data: {
      productSyncId: input.productSyncId,
      quantityMilli: qtyMilli,
      unitSalePricePaisa: pricePaisa,
      totalAmountPaisa: computeLineTotalPaisa(qtyMilli, pricePaisa),
      dateEpochMillis: input.dateEpochMillis,
    },
  };
}

export function validateStockAdjustment(
  quantityInput: string,
  isIncrease: boolean,
  currentStockMilli: number
): { valid: true; quantityMilli: number } | { valid: false; error: InventoryFormError } {
  const qtyMilli = parseQuantityToMilli(quantityInput);
  if (!quantityInput.trim()) return { valid: false, error: 'QUANTITY_REQUIRED' };
  if (qtyMilli === null || qtyMilli <= 0) return { valid: false, error: 'QUANTITY_INVALID' };
  if (!isIncrease && qtyMilli > currentStockMilli) {
    return { valid: false, error: 'INSUFFICIENT_STOCK' };
  }
  return { valid: true, quantityMilli: qtyMilli };
}
