package com.example.domain

import com.example.model.PartyFormError
import com.example.model.PartyFormState
import com.example.model.PartyPaymentFormState
import java.math.BigDecimal
import java.math.RoundingMode

sealed interface PartyValidationResult {
    data class Valid(
        val name: String,
        val phone: String,
        val openingBalancePaisa: Long
    ) : PartyValidationResult

    data class Invalid(
        val nameError: PartyFormError? = null,
        val phoneError: PartyFormError? = null,
        val openingBalanceError: PartyFormError? = null
    ) : PartyValidationResult
}

sealed interface PartyPaymentValidationResult {
    data class Valid(
        val amountPaisa: Long,
        val dateEpochMillis: Long,
        val note: String
    ) : PartyPaymentValidationResult

    data class Invalid(
        val amountError: PartyFormError? = null,
        val dateError: PartyFormError? = null
    ) : PartyPaymentValidationResult
}

object PartyValidator {

    private const val MAX_OPENING_PAISA: Long = 99_999_999_999L

    /**
     * Parses an optional opening balance (>= 0). Blank evaluates to 0L.
     * Supports Bengali and English digits, optional commas, and max 2 decimals.
     */
    fun parseNonNegativeAmountToPaisa(rawInput: String): Long? {
        val cleaned = CurrencyUtils.normalizeDigits(rawInput)
            .replace("৳", "")
            .replace(",", "")
            .replace(" ", "")
            .trim()

        if (cleaned.isEmpty()) return 0L
        if (!Regex("""^\d+(\.\d{1,2})?$""").matches(cleaned)) return null

        return try {
            val bd = BigDecimal(cleaned).setScale(2, RoundingMode.UNNECESSARY)
            val paisa = bd.movePointRight(2).longValueExact()
            if (paisa < 0L || paisa > MAX_OPENING_PAISA) null else paisa
        } catch (_: ArithmeticException) {
            null
        } catch (_: NumberFormatException) {
            null
        }
    }

    fun normalizePhoneDigits(rawPhone: String): String {
        return CurrencyUtils.normalizeDigits(rawPhone)
            .replace(" ", "")
            .replace("-", "")
            .replace("(", "")
            .replace(")", "")
            .trim()
    }

    fun validatePartyForm(form: PartyFormState): PartyValidationResult {
        var nameError: PartyFormError? = null
        var phoneError: PartyFormError? = null
        var openingError: PartyFormError? = null

        val trimmedName = form.name.trim()
        if (trimmedName.isEmpty()) {
            nameError = PartyFormError.NAME_REQUIRED
        }

        val normalizedPhone = normalizePhoneDigits(form.phone)
        val digitsOnly = normalizedPhone.removePrefix("+")
        if (form.phone.trim().isEmpty()) {
            phoneError = PartyFormError.PHONE_REQUIRED
        } else if (!Regex("""^\d{6,15}$""").matches(digitsOnly)) {
            phoneError = PartyFormError.PHONE_INVALID
        }

        val openingPaisa = if (form.editingPartyId != null) {
            0L
        } else {
            val parsed = parseNonNegativeAmountToPaisa(form.openingBalanceInput)
            if (parsed == null) {
                openingError = PartyFormError.OPENING_BALANCE_INVALID
            }
            parsed
        }

        return if (
            nameError == null &&
            phoneError == null &&
            openingError == null &&
            openingPaisa != null
        ) {
            PartyValidationResult.Valid(
                name = trimmedName,
                phone = CurrencyUtils.normalizeDigits(form.phone.trim()),
                openingBalancePaisa = openingPaisa
            )
        } else {
            PartyValidationResult.Invalid(
                nameError = nameError,
                phoneError = phoneError,
                openingBalanceError = openingError
            )
        }
    }

    fun validatePaymentForm(form: PartyPaymentFormState): PartyPaymentValidationResult {
        var amountError: PartyFormError? = null
        var dateError: PartyFormError? = null

        val trimmedAmount = form.amountInput.trim()
        val parsedPaisa = if (trimmedAmount.isEmpty()) {
            amountError = PartyFormError.AMOUNT_REQUIRED
            null
        } else {
            val value = CurrencyUtils.parseAmountToPaisa(trimmedAmount)
            if (value == null) {
                amountError = PartyFormError.AMOUNT_INVALID
            } else if (form.entryType.isPayment() && value > form.currentOutstandingPaisa) {
                // Prevent accidental negative receivables/payables
                amountError = PartyFormError.AMOUNT_EXCEEDS_DUE
            }
            value
        }

        if (form.dateEpochMillis <= 0L) {
            dateError = PartyFormError.DATE_INVALID
        }

        return if (amountError == null && dateError == null && parsedPaisa != null) {
            PartyPaymentValidationResult.Valid(
                amountPaisa = parsedPaisa,
                dateEpochMillis = form.dateEpochMillis,
                note = form.note.trim()
            )
        } else {
            PartyPaymentValidationResult.Invalid(
                amountError = amountError,
                dateError = dateError
            )
        }
    }
}
