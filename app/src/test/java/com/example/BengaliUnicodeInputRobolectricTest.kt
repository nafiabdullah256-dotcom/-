package com.example

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTextInput
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.HisabDatabase
import com.example.data.local.PartyRepository
import com.example.data.local.TransactionRepository
import com.example.domain.CurrencyUtils
import com.example.domain.PartyValidationResult
import com.example.domain.PartyValidator
import com.example.domain.TransactionValidator
import com.example.domain.ValidationResult
import com.example.model.BusinessRecord
import com.example.model.PartyEntryType
import com.example.model.PartyFormState
import com.example.model.PartyType
import com.example.model.PaymentMethod
import com.example.model.TransactionFormState
import com.example.model.TransactionType
import com.example.ui.components.PartyFormSheet
import com.example.ui.theme.HisabBondhuTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.nio.ByteBuffer
import java.nio.ByteOrder

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class BengaliUnicodeInputRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var db: HisabDatabase
    private lateinit var partyRepo: PartyRepository
    private lateinit var txRepo: TransactionRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, HisabDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        partyRepo = PartyRepository(db.partyDao(), context)
        txRepo = TransactionRepository(db.transactionDao(), context)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun customerNameField_acceptsBengaliUnicodeAndEnglishInput() {
        val banglaCustomer = "করিম স্টোর — মিরপুর ১০ (ক্রেতা)"
        var formState by mutableStateOf(PartyFormState(type = PartyType.CUSTOMER))

        composeTestRule.setContent {
            HisabBondhuTheme {
                PartyFormSheet(
                    formState = formState,
                    onNameChange = { formState = formState.copy(name = it) },
                    onPhoneChange = { formState = formState.copy(phone = it) },
                    onOpeningBalanceChange = { formState = formState.copy(openingBalanceInput = it) },
                    onSave = {},
                    onDismiss = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("party_form_name_input").performTextInput(banglaCustomer)
        composeTestRule.waitForIdle()
        assertEquals(banglaCustomer, formState.name)
        composeTestRule.onNodeWithTag("party_form_name_input").assertTextContains(banglaCustomer)
    }

    @Test
    fun supplierNameField_acceptsBengaliConjunctsAndMixedEnglish() {
        val banglaSupplier = "শ্রীনগর ক্ষুদ্র শিল্প & Traders (র\u200D্যাপিড)"
        var formState by mutableStateOf(PartyFormState(type = PartyType.SUPPLIER))

        composeTestRule.setContent {
            HisabBondhuTheme {
                PartyFormSheet(
                    formState = formState,
                    onNameChange = { formState = formState.copy(name = it) },
                    onPhoneChange = { formState = formState.copy(phone = it) },
                    onOpeningBalanceChange = { formState = formState.copy(openingBalanceInput = it) },
                    onSave = {},
                    onDismiss = {}
                )
            }
        }

        composeTestRule.onNodeWithTag("party_form_name_input").performTextInput(banglaSupplier)
        composeTestRule.waitForIdle()
        assertEquals(banglaSupplier, formState.name)
        composeTestRule.onNodeWithTag("party_form_name_input").assertTextContains(banglaSupplier)
    }

    @Test
    fun roomDatabase_roundTripsComplexBengaliAndEnglishWithoutCorruption() = runTest {
        val customerName = "রহিম উদ্দিন — ক্ষেতলাল, জয়পুরহাট (৳)"
        val supplierName = "বৃহত্তর চট্টগ্রাম টেক্সটাইল & Mills"
        val openingNote = "প্রারম্ভিক বাকি — বিজ্ঞপ্তি নং ১২"
        val paymentNote = "নগদ পরিশোধ (কিস্তি ১/৩)"
        val txDescription = "পাইকারি বিক্রয় — চাল, ডাল ও তেল (Wholesale)"
        val englishCustomer = "Rahim Traders Ltd."

        // Validate Bengali & English forms
        val bnValidation = PartyValidator.validatePartyForm(
            PartyFormState(
                type = PartyType.CUSTOMER,
                name = customerName,
                phone = "০১৭১১-২২৩৩৪৪",
                openingBalanceInput = "১৫০০.৫০"
            )
        )
        assertTrue(bnValidation is PartyValidationResult.Valid)
        val bnValid = bnValidation as PartyValidationResult.Valid
        assertEquals(customerName, bnValid.name)
        assertEquals("01711-223344", bnValid.phone)
        assertEquals(150050L, bnValid.openingBalancePaisa)

        val enValidation = PartyValidator.validatePartyForm(
            PartyFormState(
                type = PartyType.CUSTOMER,
                name = englishCustomer,
                phone = "01811223344",
                openingBalanceInput = "2500"
            )
        )
        assertTrue(enValidation is PartyValidationResult.Valid)

        val txValidation = TransactionValidator.validate(
            TransactionFormState(
                type = TransactionType.INCOME,
                amountInput = "১২৫০",
                categoryKey = "sales",
                description = txDescription,
                partyName = customerName,
                paymentMethod = PaymentMethod.CASH
            )
        )
        assertTrue(txValidation is ValidationResult.Valid)

        // Persist to Room
        val cId = partyRepo.createParty(
            type = PartyType.CUSTOMER,
            name = customerName,
            phone = bnValid.phone,
            openingBalancePaisa = bnValid.openingBalancePaisa,
            openingNote = openingNote
        )
        val sId = partyRepo.createParty(
            type = PartyType.SUPPLIER,
            name = supplierName,
            phone = "01911223344",
            openingBalancePaisa = 500000L,
            openingNote = "প্রারম্ভিক দেনা"
        )
        val enId = partyRepo.createParty(
            type = PartyType.CUSTOMER,
            name = englishCustomer,
            phone = "01811223344",
            openingBalancePaisa = 250000L,
            openingNote = "Opening Due"
        )
        partyRepo.addPartyTransaction(
            partyId = cId,
            entryType = PartyEntryType.PAYMENT_RECEIVED,
            amountPaisa = 50000L,
            dateEpochMillis = 1700000000000L,
            note = paymentNote
        )
        val txId = txRepo.insert((txValidation as ValidationResult.Valid).record)

        // Retrieve & verify exact Unicode fidelity
        val parties = partyRepo.allParties.first()
        assertEquals(customerName, parties.first { it.id == cId }.name)
        assertEquals(supplierName, parties.first { it.id == sId }.name)
        assertEquals(englishCustomer, parties.first { it.id == enId }.name)

        val partyEntries = partyRepo.allPartyTransactions.first()
        assertEquals(openingNote, partyEntries.first { it.partyId == cId && it.entryType == PartyEntryType.OPENING_DUE }.note)
        assertEquals(paymentNote, partyEntries.first { it.partyId == cId && it.entryType == PartyEntryType.PAYMENT_RECEIVED }.note)

        val tx = txRepo.allRecords.first().first { it.id == txId }
        assertEquals(txDescription, tx.description)
        assertEquals(customerName, tx.partyName)
    }

    @Test
    fun searchNormalization_matchesPrecomposedAndDecomposedBengali() {
        val precomposed = "জয়পুরহাট বাড়ি" // U+09DF, U+09DC
        val decomposed = "জ\u09AF\u09BCপুরহাট বা\u09A1\u09BCি" // য+়, ড+়
        assertEquals(
            CurrencyUtils.normalizeForSearch(precomposed),
            CurrencyUtils.normalizeForSearch(decomposed)
        )
        assertEquals(
            CurrencyUtils.normalizeForSearch("০১৭১১ Rahim"),
            CurrencyUtils.normalizeForSearch("01711 rahim")
        )
    }

    @Test
    fun bundledHindSiliguriFont_containsBengaliUnicodeAndTakaGlyphs() {
        val fontBytes = context.resources.openRawResource(R.font.hind_siliguri).use { it.readBytes() }
        val buf = ByteBuffer.wrap(fontBytes).order(ByteOrder.BIG_ENDIAN)
        buf.position(4)
        val numTables = buf.short.toInt() and 0xFFFF
        var cmapOffset = -1
        for (i in 0 until numTables) {
            val pos = 12 + i * 16
            val tag = String(fontBytes, pos, 4, Charsets.US_ASCII)
            val offset = buf.getInt(pos + 8)
            if (tag == "cmap") {
                cmapOffset = offset
                break
            }
        }
        assertTrue("cmap table must exist in hind_siliguri.ttf", cmapOffset > 0)

        val numSubtables = buf.getShort(cmapOffset + 2).toInt() and 0xFFFF
        var hasKa = false
        var hasTaka = false
        for (i in 0 until numSubtables) {
            val subOffset = cmapOffset + buf.getInt(cmapOffset + 4 + i * 8 + 4)
            val format = buf.getShort(subOffset).toInt() and 0xFFFF
            if (format == 4) {
                val segCount = (buf.getShort(subOffset + 6).toInt() and 0xFFFF) / 2
                val endStart = subOffset + 14
                val startStart = endStart + segCount * 2 + 2
                for (s in 0 until segCount) {
                    val endCode = buf.getShort(endStart + s * 2).toInt() and 0xFFFF
                    val startCode = buf.getShort(startStart + s * 2).toInt() and 0xFFFF
                    if (0x0995 in startCode..endCode) hasKa = true // ক
                    if (0x09F3 in startCode..endCode) hasTaka = true // ৳
                }
            }
        }
        assertTrue("hind_siliguri.ttf must contain Bengali letter ক (U+0995)", hasKa)
        assertTrue("hind_siliguri.ttf must contain Taka sign ৳ (U+09F3)", hasTaka)
    }
}
