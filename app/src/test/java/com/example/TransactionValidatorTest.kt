package com.example

import com.example.domain.TransactionValidator
import com.example.domain.ValidationResult
import com.example.model.FormFieldError
import com.example.model.TransactionFormState
import com.example.model.TransactionType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TransactionValidatorTest {

    @Test
    fun validate_failsWhenRequiredFieldsMissing() {
        val form = TransactionFormState(
            type = TransactionType.INCOME,
            amountInput = "",
            categoryKey = "",
            dateEpochMillis = 0L,
            description = "   "
        )
        val result = TransactionValidator.validate(form)
        assertTrue(result is ValidationResult.Invalid)
        val invalid = result as ValidationResult.Invalid
        assertEquals(FormFieldError.AMOUNT_REQUIRED, invalid.amountError)
        assertEquals(FormFieldError.CATEGORY_REQUIRED, invalid.categoryError)
        assertEquals(FormFieldError.DESCRIPTION_REQUIRED, invalid.descriptionError)
        assertEquals(FormFieldError.DATE_INVALID, invalid.dateError)
    }

    @Test
    fun validate_failsForInvalidAmount() {
        val form = TransactionFormState(
            type = TransactionType.EXPENSE,
            amountInput = "-120",
            categoryKey = "rent",
            dateEpochMillis = 1700000000000L,
            description = "Shop rent"
        )
        val result = TransactionValidator.validate(form)
        assertTrue(result is ValidationResult.Invalid)
        assertEquals(FormFieldError.AMOUNT_INVALID, (result as ValidationResult.Invalid).amountError)
    }

    @Test
    fun validate_succeedsForValidBengaliAmountAndDescription() {
        val form = TransactionFormState(
            type = TransactionType.INCOME,
            amountInput = "৩,৫০০.৫০",
            categoryKey = "sales",
            dateEpochMillis = 1700000000000L,
            description = "নগদ বিক্রয়"
        )
        val result = TransactionValidator.validate(form)
        assertTrue(result is ValidationResult.Valid)
        val record = (result as ValidationResult.Valid).record
        assertEquals(350050L, record.amountPaisa)
        assertEquals("নগদ বিক্রয়", record.description)
    }
}
