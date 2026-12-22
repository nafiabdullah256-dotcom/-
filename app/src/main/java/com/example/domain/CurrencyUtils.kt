package com.example.domain

import com.example.model.AppLanguage
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.Normalizer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Exact monetary utilities using integer paisa (1 BDT = 100 paisa) and BigDecimal
 * to eliminate floating-point rounding errors in all accounting calculations.
 */
object CurrencyUtils {

    private const val MAX_AMOUNT_PAISA: Long = 99_999_999_999L // ৳ 999,999,999.99

    private val BENGALI_DIGITS = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')

    /**
     * Converts Bengali numerals (০-৯) to ASCII digits (0-9).
     */
    fun normalizeDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            val bnIdx = BENGALI_DIGITS.indexOf(ch)
            if (bnIdx >= 0) {
                sb.append(('0' + bnIdx))
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    /**
     * Normalizes text for Unicode-safe search across Bengali (NFC) and English keyboards
     * so precomposed (e.g. য়/ড়) and decomposed sequences match identically.
     */
    fun normalizeForSearch(input: String): String {
        val nfc = Normalizer.normalize(input.trim(), Normalizer.Form.NFC)
        return normalizeDigits(nfc).lowercase(Locale.ROOT)
    }

    /**
     * Converts ASCII digits (0-9) to Bengali numerals (০-৯).
     */
    fun toBengaliDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') {
                sb.append(BENGALI_DIGITS[ch - '0'])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    /**
     * Parses a user-entered BDT string into exact paisa.
     * Supports English and Bengali digits, optional commas, and up to 2 decimal places.
     * Returns null if malformed, zero/negative, >2 decimals, or exceeding maximum limit.
     */
    fun parseAmountToPaisa(rawInput: String): Long? {
        val cleaned = normalizeDigits(rawInput)
            .replace("৳", "")
            .replace(",", "")
            .replace(" ", "")
            .trim()

        if (cleaned.isEmpty()) return null
        if (!Regex("""^\d+(\.\d{1,2})?$""").matches(cleaned)) return null

        return try {
            val bd = BigDecimal(cleaned).setScale(2, RoundingMode.UNNECESSARY)
            val paisaBd = bd.movePointRight(2)
            val paisa = paisaBd.longValueExact()
            if (paisa <= 0L || paisa > MAX_AMOUNT_PAISA) null else paisa
        } catch (_: ArithmeticException) {
            null
        } catch (_: NumberFormatException) {
            null
        }
    }

    /**
     * Formats paisa to an editable plain decimal string (no currency symbol or commas).
     */
    fun formatPaisaForInput(paisa: Long): String {
        val absPaisa = kotlin.math.abs(paisa)
        val whole = absPaisa / 100
        val fraction = absPaisa % 100
        return if (fraction == 0L) {
            whole.toString()
        } else {
            "$whole.${fraction.toString().padStart(2, '0')}"
        }
    }

    /**
     * Formats a paisa value in Bangladeshi Taka using South Asian grouping (e.g. ৳ 1,24,500 or ৳ ১,২৪,৫০০).
     * Includes decimal digits only when non-zero (e.g. ৳ 1,250.50).
     */
    fun formatTaka(
        paisa: Long,
        language: AppLanguage,
        showSign: Boolean = false
    ): String {
        val isNegative = paisa < 0L
        val absBd = BigDecimal.valueOf(paisa).abs()
        val wholePart = absBd.divideToIntegralValue(BigDecimal(100)).longValueExact()
        val fracPart = absBd.remainder(BigDecimal(100)).toInt()

        val groupedWhole = formatBangladeshiGrouping(wholePart)
        val numberStr = if (fracPart == 0) {
            groupedWhole
        } else {
            "$groupedWhole.${fracPart.toString().padStart(2, '0')}"
        }

        val localizedNumber = if (language == AppLanguage.BN) toBengaliDigits(numberStr) else numberStr
        val sign = when {
            isNegative -> "− "
            showSign && paisa > 0L -> "+ "
            else -> ""
        }
        return "${sign}৳ $localizedNumber"
    }

    /**
     * Formats integer whole Taka with Bangladeshi/South Asian grouping:
     * last 3 digits, then pairs (e.g. 124500 -> 1,24,500, 12345678 -> 1,23,45,678).
     */
    fun formatBangladeshiGrouping(value: Long): String {
        val str = value.toString()
        if (str.length <= 3) return str

        val lastThree = str.substring(str.length - 3)
        val remaining = str.substring(0, str.length - 3)
        val groupedRemaining = remaining
            .reversed()
            .chunked(2)
            .joinToString(",")
            .reversed()

        return "$groupedRemaining,$lastThree"
    }

    /**
     * Formats a timestamp into a clean localized date label.
     */
    fun formatDateLabel(epochMillis: Long, language: AppLanguage): String {
        val pattern = "dd MMM, yyyy"
        val formatter = SimpleDateFormat(pattern, Locale.ENGLISH)
        val english = formatter.format(Date(epochMillis))
        if (language == AppLanguage.EN) return english

        val localizedMonth = english
            .replace("Jan", "জানু")
            .replace("Feb", "ফেব্রু")
            .replace("Mar", "মার্চ")
            .replace("Apr", "এপ্রিল")
            .replace("May", "মে")
            .replace("Jun", "জুন")
            .replace("Jul", "জুলাই")
            .replace("Aug", "আগস্ট")
            .replace("Sep", "সেপ্টে")
            .replace("Oct", "অক্টো")
            .replace("Nov", "নভে")
            .replace("Dec", "ডিসে")
        return toBengaliDigits(localizedMonth)
    }

    /**
     * Formats a timestamp into a short date label (for list rows).
     */
    fun formatShortDate(epochMillis: Long, language: AppLanguage): String {
        val formatter = SimpleDateFormat("dd MMM", Locale.ENGLISH)
        val english = formatter.format(Date(epochMillis))
        if (language == AppLanguage.EN) return english

        val localizedMonth = english
            .replace("Jan", "জানু")
            .replace("Feb", "ফেব্রু")
            .replace("Mar", "মার্চ")
            .replace("Apr", "এপ্রিল")
            .replace("May", "মে")
            .replace("Jun", "জুন")
            .replace("Jul", "জুলাই")
            .replace("Aug", "আগস্ট")
            .replace("Sep", "সেপ্টে")
            .replace("Oct", "অক্টো")
            .replace("Nov", "নভে")
            .replace("Dec", "ডিসে")
        return toBengaliDigits(localizedMonth)
    }

    /**
     * Formats a year and 0-indexed Calendar.MONTH into a localized month-year label.
     */
    fun formatMonthYearLabel(year: Int, month: Int, language: AppLanguage): String {
        val enMonths = arrayOf(
            "January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December"
        )
        val bnMonths = arrayOf(
            "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
            "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"
        )
        val safeMonth = month.coerceIn(0, 11)
        return if (language == AppLanguage.BN) {
            "${bnMonths[safeMonth]} ${toBengaliDigits(year.toString())}"
        } else {
            "${enMonths[safeMonth]} $year"
        }
    }
}
