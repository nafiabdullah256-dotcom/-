package com.example.domain

import com.example.model.BusinessCategories
import com.example.model.BusinessRecord
import com.example.model.FormFieldError
import com.example.model.TransactionFormState

sealed interface ValidationResult {
    data class Valid(val record: BusinessRecord) : ValidationResult
    data class Invalid(
        val amountError: FormFieldError? = null,
        val categoryError: FormFieldError? = null,
        val descriptionError: FormFieldError? = null,
        val dateError: FormFieldError? = null
    ) : ValidationResult
}

object TransactionValidator {

    fun validate(form: TransactionFormState, referenceCode: String = ""): ValidationResult {
        var amountError: FormFieldError? = null
        var categoryError: FormFieldError? = null
        var descriptionError: FormFieldError? = null
        var dateError: FormFieldError? = null

        val trimmedAmount = form.amountInput.trim()
        val parsedPaisa = if (trimmedAmount.isEmpty()) {
            amountError = FormFieldError.AMOUNT_REQUIRED
            null
        } else {
            val value = CurrencyUtils.parseAmountToPaisa(trimmedAmount)
            if (value == null) {
                amountError = FormFieldError.AMOUNT_INVALID
            }
            value
        }

        val validCategoryKeys = BusinessCategories.forType(form.type).map { it.key }.toSet()
        if (form.categoryKey.isBlank() || form.categoryKey !in validCategoryKeys) {
            categoryError = FormFieldError.CATEGORY_REQUIRED
        }

        val trimmedDescription = form.description.trim()
        if (trimmedDescription.isEmpty()) {
            descriptionError = FormFieldError.DESCRIPTION_REQUIRED
        }

        if (form.dateEpochMillis <= 0L) {
            dateError = FormFieldError.DATE_INVALID
        }

        return if (
            amountError == null &&
            categoryError == null &&
            descriptionError == null &&
            dateError == null &&
            parsedPaisa != null
        ) {
            ValidationResult.Valid(
                BusinessRecord(
                    id = form.editingRecordId ?: 0L,
                    type = form.type,
                    amountPaisa = parsedPaisa,
                    categoryKey = form.categoryKey,
                    dateEpochMillis = form.dateEpochMillis,
                    description = trimmedDescription,
                    partyName = form.partyName.trim(),
                    paymentMethod = form.paymentMethod,
                    referenceCode = referenceCode
                )
            )
        } else {
            ValidationResult.Invalid(
                amountError = amountError,
                categoryError = categoryError,
                descriptionError = descriptionError,
                dateError = dateError
            )
        }
    }
}
