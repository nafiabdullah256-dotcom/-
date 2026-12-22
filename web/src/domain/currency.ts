import type { AppLanguage } from '../i18n/strings';

/**
 * Exact monetary utilities using integer paisa (1 BDT = 100 paisa) and BigInt
 * intermediates so zero floating-point rounding drift ever occurs.
 * Mirrors Android `com.example.domain.CurrencyUtils`.
 */
export const UI_MAX_AMOUNT_PAISA = 99_999_999_999; // ৳ 999,999,999.99

const BENGALI_DIGITS = ['০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯'] as const;
const EN_MONTHS_SHORT = [
  'Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun',
  'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec',
] as const;
const BN_MONTHS_SHORT = [
  'জানু', 'ফেব্রু', 'মার্চ', 'এপ্রিল', 'মে', 'জুন',
  'জুলাই', 'আগস্ট', 'সেপ্টে', 'অক্টো', 'নভে', 'ডিসে',
] as const;
const EN_MONTHS_FULL = [
  'January', 'February', 'March', 'April', 'May', 'June',
  'July', 'August', 'September', 'October', 'November', 'December',
] as const;
const BN_MONTHS_FULL = [
  'জানুয়ারি', 'ফেব্রুয়ারি', 'মার্চ', 'এপ্রিল', 'মে', 'জুন',
  'জুলাই', 'আগস্ট', 'সেপ্টেম্বর', 'অক্টোবর', 'নভেম্বর', 'ডিসেম্বর',
] as const;

export function normalizeDigits(input: string): string {
  let out = '';
  for (const ch of input) {
    const idx = BENGALI_DIGITS.indexOf(ch as (typeof BENGALI_DIGITS)[number]);
    out += idx >= 0 ? String(idx) : ch;
  }
  return out;
}

export function normalizeForSearch(input: string): string {
  return normalizeDigits(input.trim().normalize('NFC')).toLowerCase();
}

export function toBengaliDigits(input: string): string {
  let out = '';
  for (const ch of input) {
    const code = ch.charCodeAt(0);
    if (code >= 48 && code <= 57) {
      out += BENGALI_DIGITS[code - 48];
    } else {
      out += ch;
    }
  }
  return out;
}

export function localizeNumber(value: number | string, language: AppLanguage): string {
  const str = String(value);
  return language === 'bn' ? toBengaliDigits(str) : str;
}

/**
 * Parses a positive BDT string (> 0, <= UI_MAX_AMOUNT_PAISA, up to 2 decimals)
 * into exact safe-integer paisa. Supports Bengali and English digits, commas, and ৳.
 */
export function parseAmountToPaisa(rawInput: string): number | null {
  const paisa = parseNonNegativeAmountToPaisa(rawInput, false);
  if (paisa === null || paisa <= 0) return null;
  return paisa;
}

/**
 * Parses a non-negative BDT string (>= 0, <= UI_MAX_AMOUNT_PAISA, up to 2 decimals).
 * When `emptyAsZero` is true, blank string evaluates to 0.
 */
export function parseNonNegativeAmountToPaisa(
  rawInput: string,
  emptyAsZero = true
): number | null {
  const cleaned = normalizeDigits(rawInput)
    .replace(/৳/g, '')
    .replace(/,/g, '')
    .replace(/\s+/g, '')
    .trim();

  if (cleaned.length === 0) return emptyAsZero ? 0 : null;
  if (!/^\d+(\.\d{1,2})?$/.test(cleaned)) return null;

  const [wholeStr, fracRaw = ''] = cleaned.split('.');
  const fracStr = fracRaw.padEnd(2, '0');
  const paisaBig = BigInt(wholeStr) * 100n + BigInt(fracStr);
  if (paisaBig < 0n || paisaBig > BigInt(UI_MAX_AMOUNT_PAISA)) return null;
  const result = Number(paisaBig);
  return Number.isSafeInteger(result) ? result : null;
}

export function formatPaisaForInput(paisa: number): string {
  const big = BigInt(Math.trunc(paisa));
  const abs = big < 0n ? -big : big;
  const whole = abs / 100n;
  const frac = abs % 100n;
  return frac === 0n ? whole.toString() : `${whole.toString()}.${frac.toString().padStart(2, '0')}`;
}

export function formatBangladeshiGrouping(value: bigint | number): string {
  const str = (typeof value === 'bigint' ? value : BigInt(value)).toString();
  if (str.length <= 3) return str;
  const lastThree = str.slice(-3);
  const remaining = str.slice(0, -3);
  const parts: string[] = [];
  for (let i = remaining.length; i > 0; i -= 2) {
    parts.unshift(remaining.slice(Math.max(0, i - 2), i));
  }
  return `${parts.join(',')},${lastThree}`;
}

export function formatTaka(
  paisa: number,
  language: AppLanguage,
  showSign = false
): string {
  const valueBig = BigInt(paisa);
  const isNegative = valueBig < 0n;
  const absBig = isNegative ? -valueBig : valueBig;
  const whole = absBig / 100n;
  const frac = Number(absBig % 100n);
  const grouped = formatBangladeshiGrouping(whole);
  const numStr = frac === 0 ? grouped : `${grouped}.${String(frac).padStart(2, '0')}`;
  const localized = language === 'bn' ? toBengaliDigits(numStr) : numStr;
  const sign = isNegative ? '− ' : showSign && valueBig > 0n ? '+ ' : '';
  return `${sign}৳ ${localized}`;
}

export function formatDateLabel(epochMillis: number, language: AppLanguage): string {
  const d = new Date(epochMillis);
  const day = String(d.getDate()).padStart(2, '0');
  const monthIdx = d.getMonth();
  const year = String(d.getFullYear());
  if (language === 'bn') {
    return `${toBengaliDigits(day)} ${BN_MONTHS_SHORT[monthIdx]}, ${toBengaliDigits(year)}`;
  }
  return `${day} ${EN_MONTHS_SHORT[monthIdx]}, ${year}`;
}

export function formatShortDate(epochMillis: number, language: AppLanguage): string {
  const d = new Date(epochMillis);
  const day = String(d.getDate()).padStart(2, '0');
  const monthIdx = d.getMonth();
  if (language === 'bn') {
    return `${toBengaliDigits(day)} ${BN_MONTHS_SHORT[monthIdx]}`;
  }
  return `${day} ${EN_MONTHS_SHORT[monthIdx]}`;
}

export function formatMonthYearLabel(
  year: number,
  monthZeroIndexed: number,
  language: AppLanguage
): string {
  const safeMonth = Math.min(11, Math.max(0, monthZeroIndexed));
  if (language === 'bn') {
    return `${BN_MONTHS_FULL[safeMonth]} ${toBengaliDigits(String(year))}`;
  }
  return `${EN_MONTHS_FULL[safeMonth]} ${year}`;
}

/**
 * Timezone-safe local calendar helpers. NEVER parses bare `YYYY-MM-DD` via UTC.
 */
export function startOfDayMillis(epochMillis: number): number {
  const d = new Date(epochMillis);
  d.setHours(0, 0, 0, 0);
  return d.getTime();
}

export function endOfDayMillis(epochMillis: number): number {
  const d = new Date(epochMillis);
  d.setHours(23, 59, 59, 999);
  return d.getTime();
}

export function addDaysLocal(epochMillis: number, days: number): number {
  const d = new Date(epochMillis);
  d.setDate(d.getDate() + days);
  return d.getTime();
}

export function startOfMonthMillis(year: number, monthZeroIndexed: number): number {
  return new Date(year, monthZeroIndexed, 1, 0, 0, 0, 0).getTime();
}

export function endOfMonthMillis(year: number, monthZeroIndexed: number): number {
  return new Date(year, monthZeroIndexed + 1, 0, 23, 59, 59, 999).getTime();
}

export function shiftMonth(
  year: number,
  monthZeroIndexed: number,
  deltaMonths: number
): { year: number; month: number } {
  const d = new Date(year, monthZeroIndexed + deltaMonths, 1);
  return { year: d.getFullYear(), month: d.getMonth() };
}

export function localDateKey(epochMillis: number): string {
  const d = new Date(epochMillis);
  const y = d.getFullYear();
  const m = String(d.getMonth() + 1).padStart(2, '0');
  const day = String(d.getDate()).padStart(2, '0');
  return `${y}-${m}-${day}`;
}

export function toDateInputValue(epochMillis: number): string {
  return localDateKey(epochMillis);
}

/**
 * Parses `YYYY-MM-DD` strictly in local timezone (preserving noon to avoid DST edge drift).
 */
export function fromDateInputValue(value: string): number | null {
  const match = /^(\d{4})-(\d{2})-(\d{2})$/.exec(value.trim());
  if (!match) return null;
  const year = Number(match[1]);
  const month = Number(match[2]) - 1;
  const day = Number(match[3]);
  const d = new Date(year, month, day, 12, 0, 0, 0);
  if (
    Number.isNaN(d.getTime()) ||
    d.getFullYear() !== year ||
    d.getMonth() !== month ||
    d.getDate() !== day
  ) {
    return null;
  }
  return d.getTime();
}

export function toSafeInteger(value: bigint, label: string): number {
  const num = Number(value);
  if (!Number.isSafeInteger(num)) {
    throw new Error(`${label} exceeds JavaScript safe integer range`);
  }
  return num;
}
