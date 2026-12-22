package com.example

import com.example.domain.PartyPaymentValidationResult
import com.example.domain.PartyValidationResult
import com.example.domain.PartyValidator
import com.example.model.PartyEntryType
import com.example.model.PartyFormError
import com.example.model.PartyFormState
import com.example.model.PartyPaymentFormState
import com.example.model.PartyType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PartyValidatorTest {

    @Test
    fun validatePartyForm_acceptsBengaliPhoneAndOpeningBalance() {
        val form = PartyFormState(
            type = PartyType.CUSTOMER,
            name = "রহিম স্টোর",
            phone = "০১৭১২-৩৪৫৬৭৮",
            openingBalanceInput = "৫,২৫০.৫০"
        )
        val result = PartyValidator.validatePartyForm(form)
        assertTrue(result is PartyValidationResult.Valid)
        val valid = result as PartyValidationResult.Valid
        assertEquals("রহিম স্টোর", valid.name)
        assertEquals("01712-345678", valid.phone)
        assertEquals(525050L, valid.openingBalancePaisa)
    }

    @Test
    fun validatePartyForm_allowsBlankOrZeroOpeningBalance() {
        val formBlank = PartyFormState(
            type = PartyType.SUPPLIER,
            name = "ABC Supply",
            phone = "01812345678",
            openingBalanceInput = ""
        )
        val result = PartyValidator.validatePartyForm(formBlank)
        assertTrue(result is PartyValidationResult.Valid)
        assertEquals(0L, (result as PartyValidationResult.Valid).openingBalancePaisa)
    }

    @Test
    fun validatePartyForm_rejectsInvalidPhoneAndNegativeOpening() {
        val form = PartyFormState(
            type = PartyType.CUSTOMER,
            name = "",
            phone = "123",
            openingBalanceInput = "-500"
        )
        val result = PartyValidator.validatePartyForm(form)
        assertTrue(result is PartyValidationResult.Invalid)
        val invalid = result as PartyValidationResult.Invalid
        assertEquals(PartyFormError.NAME_REQUIRED, invalid.nameError)
        assertEquals(PartyFormError.PHONE_INVALID, invalid.phoneError)
        assertEquals(PartyFormError.OPENING_BALANCE_INVALID, invalid.openingBalanceError)
    }

    @Test
    fun validatePaymentForm_preventsOverpayment() {
        val form = PartyPaymentFormState(
            partyId = 1L,
            partyName = "Karim Store",
            partyType = PartyType.CUSTOMER,
            entryType = PartyEntryType.PAYMENT_RECEIVED,
            currentOutstandingPaisa = 500000L, // ৳ 5,000
            amountInput = "5001",
            dateEpochMillis = 1700000000000L
        )
        val result = PartyValidator.validatePaymentForm(form)
        assertTrue(result is PartyPaymentValidationResult.Invalid)
        assertEquals(PartyFormError.AMOUNT_EXCEEDS_DUE, (result as PartyPaymentValidationResult.Invalid).amountError)
    }

    @Test
    fun validatePaymentForm_allowsExactFullSettlement() {
        val form = PartyPaymentFormState(
            partyId = 1L,
            partyName = "Karim Store",
            partyType = PartyType.CUSTOMER,
            entryType = PartyEntryType.PAYMENT_RECEIVED,
            currentOutstandingPaisa = 500050L, // ৳ 5,000.50
            amountInput = "৫০০০.৫০",
            dateEpochMillis = 1700000000000L
        )
        val result = PartyValidator.validatePaymentForm(form)
        assertTrue(result is PartyPaymentValidationResult.Valid)
        assertEquals(500050L, (result as PartyPaymentValidationResult.Valid).amountPaisa)
    }

    @Test
    fun validatePaymentForm_allowsNewCreditSaleAboveCurrentDue() {
        val form = PartyPaymentFormState(
            partyId = 1L,
            partyName = "Karim Store",
            partyType = PartyType.CUSTOMER,
            entryType = PartyEntryType.CREDIT_SALE,
            currentOutstandingPaisa = 100000L,
            amountInput = "3000",
            dateEpochMillis = 1700000000000L
        )
        val result = PartyValidator.validatePaymentForm(form)
        assertTrue(result is PartyPaymentValidationResult.Valid)
        assertEquals(300000L, (result as PartyPaymentValidationResult.Valid).amountPaisa)
    }
}
