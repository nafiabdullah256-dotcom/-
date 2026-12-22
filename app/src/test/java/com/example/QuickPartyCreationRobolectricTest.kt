package com.example

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.ViewModelStore
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.HisabDatabase
import com.example.data.local.InventoryRepository
import com.example.data.local.PartyRepository
import com.example.data.local.QuickCreatePartyResult
import com.example.data.local.TransactionRepository
import com.example.data.local.UserProfileRepository
import com.example.model.AppLanguage
import com.example.model.PartyRecord
import com.example.model.PartyType
import com.example.model.ProductRecord
import com.example.model.ProductUnit
import com.example.model.PurchaseFormState
import com.example.model.SaleFormState
import com.example.ui.components.PurchaseFormSheet
import com.example.ui.components.SaleFormSheet
import com.example.ui.localization.EnglishStrings
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.theme.HisabBondhuTheme
import com.example.viewmodel.FeedbackMessageType
import com.example.viewmodel.HisabBondhuViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.text.Normalizer

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class QuickPartyCreationRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var db: HisabDatabase
    private lateinit var txRepo: TransactionRepository
    private lateinit var partyRepo: PartyRepository
    private lateinit var profileRepo: UserProfileRepository
    private lateinit var inventoryRepo: InventoryRepository
    private val testDispatcher = UnconfinedTestDispatcher()
    private val dbName = "quick_party_creation_test.db"

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase(dbName)
        db = Room.databaseBuilder(context, HisabDatabase::class.java, dbName)
            .allowMainThreadQueries()
            .build()
        txRepo = TransactionRepository(db.transactionDao(), context)
        partyRepo = PartyRepository(db.partyDao(), context)
        profileRepo = UserProfileRepository(db.userProfileDao(), context)
        inventoryRepo = InventoryRepository(db.inventoryDao())
    }

    @After
    fun tearDown() {
        db.close()
        context.deleteDatabase(dbName)
        Dispatchers.resetMain()
    }

    @Test
    fun repository_createQuickParty_savesZeroOpening_preservesExisting_andBlocksDuplicates() = runBlocking {
        // Seed existing supplier with opening balance (must remain untouched)
        val existingId = partyRepo.createParty(
            type = PartyType.SUPPLIER,
            name = "Padma Wholesale",
            phone = "01711-223344",
            openingBalancePaisa = 500_000L,
            openingNote = "Opening"
        )

        // Duplicate by case-insensitive English name
        val dupName = partyRepo.createQuickParty(
            type = PartyType.SUPPLIER,
            name = "  padma wholesale  ",
            phone = "01800000000"
        )
        assertTrue(dupName is QuickCreatePartyResult.Duplicate)
        assertEquals(existingId, (dupName as QuickCreatePartyResult.Duplicate).existingParty.id)

        // Duplicate by Bengali digits phone number with spaces/dashes
        val dupPhone = partyRepo.createQuickParty(
            type = PartyType.SUPPLIER,
            name = "Different Supplier",
            phone = "০১৭১১ ২২৩৩৪৪"
        )
        assertTrue(dupPhone is QuickCreatePartyResult.Duplicate)
        assertEquals(existingId, (dupPhone as QuickCreatePartyResult.Duplicate).existingParty.id)

        // Same name allowed for opposite PartyType (Customer)
        val createdCustomer = partyRepo.createQuickParty(
            type = PartyType.CUSTOMER,
            name = "Padma Wholesale",
            phone = "01711-223344"
        )
        assertTrue(createdCustomer is QuickCreatePartyResult.Created)
        val customer = (createdCustomer as QuickCreatePartyResult.Created).party
        assertEquals(PartyType.CUSTOMER, customer.type)
        assertEquals(0L, customer.openingBalancePaisa)

        // Bengali Unicode supplier name NFC duplicate detection
        val banglaSupplier = partyRepo.createQuickParty(
            type = PartyType.SUPPLIER,
            name = "রহমান ট্রেডার্স",
            phone = "০১৯১১-৫৫৬৬৭৭"
        )
        assertTrue(banglaSupplier is QuickCreatePartyResult.Created)
        val savedBangla = (banglaSupplier as QuickCreatePartyResult.Created).party
        assertEquals("01911-556677", savedBangla.phone)
        assertEquals(0L, savedBangla.openingBalancePaisa)

        val decomposed = Normalizer.normalize("রহমান ট্রেডার্স", Normalizer.Form.NFD)
        val dupBangla = partyRepo.createQuickParty(
            type = PartyType.SUPPLIER,
            name = decomposed,
            phone = ""
        )
        assertTrue(dupBangla is QuickCreatePartyResult.Duplicate)
        assertEquals(savedBangla.id, (dupBangla as QuickCreatePartyResult.Duplicate).existingParty.id)

        // Verify all 3 distinct records exist and existing opening balance is preserved
        val allParties = partyRepo.allParties.first()
        assertEquals(3, allParties.size)
        val existingAfter = allParties.first { it.id == existingId }
        assertEquals(500_000L, existingAfter.openingBalancePaisa)
    }

    @Test
    fun viewModel_quickCreatePartyForInventory_autoSelectsAndPersistsInFutureDropdowns() = runBlocking {
        val store = ViewModelStore()
        val vm = HisabBondhuViewModel(txRepo, partyRepo, profileRepo, inventoryRepo)
        store.put("vm", vm)
        try {
            val product = ProductRecord(
                id = 1L,
                name = "মিনিকেট চাল",
                unit = ProductUnit.KG,
                purchasePricePaisa = 6000L,
                sellingPricePaisa = 8000L,
                stockQuantityMilli = 10_000L
            )

            // Purchase form draft with quick supplier creation
            vm.openPurchaseForm(product)
            vm.updatePurchaseFormState(
                vm.uiState.value.purchaseFormState!!.copy(
                    quantityInput = "5",
                    unitPriceInput = "62",
                    note = "Draft purchase"
                )
            )
            var supplierCallbackResult: QuickCreatePartyResult? = null
            vm.quickCreatePartyForInventory(
                type = PartyType.SUPPLIER,
                name = "মেঘনা সাপ্লায়ার",
                phone = "01712345678"
            ) { supplierCallbackResult = it }

            withTimeout(5_000) {
                vm.uiState.first {
                    it.purchaseFormState?.supplierId != null &&
                        it.parties.any { p -> p.name == "মেঘনা সাপ্লায়ার" && p.type == PartyType.SUPPLIER } &&
                        it.feedbackMessage == FeedbackMessageType.SUPPLIER_ADDED
                }
            }
            assertTrue(supplierCallbackResult is QuickCreatePartyResult.Created)
            val createdSupplier = (supplierCallbackResult as QuickCreatePartyResult.Created).party
            val pState = vm.uiState.value.purchaseFormState!!
            assertEquals(createdSupplier.id, pState.supplierId)
            assertEquals("মেঘনা সাপ্লায়ার", pState.supplierNameInput)
            // Draft fields preserved
            assertEquals("5", pState.quantityInput)
            assertEquals("62", pState.unitPriceInput)
            assertEquals("Draft purchase", pState.note)

            // Close and reopen purchase form -> supplier still present in uiState.parties
            vm.closePurchaseForm()
            vm.openPurchaseForm(product)
            assertTrue(vm.uiState.value.parties.any { it.id == createdSupplier.id && it.type == PartyType.SUPPLIER })

            // Sale form draft with quick customer creation
            vm.openSaleForm(product)
            vm.updateSaleFormState(
                vm.uiState.value.saleFormState!!.copy(
                    quantityInput = "2",
                    unitSalePriceInput = "85",
                    note = "Draft sale"
                )
            )
            var customerCallbackResult: QuickCreatePartyResult? = null
            vm.quickCreatePartyForInventory(
                type = PartyType.CUSTOMER,
                name = "Karim Store",
                phone = "01899887766"
            ) { customerCallbackResult = it }

            withTimeout(5_000) {
                vm.uiState.first {
                    it.saleFormState?.customerId != null &&
                        it.parties.any { p -> p.name == "Karim Store" && p.type == PartyType.CUSTOMER } &&
                        it.feedbackMessage == FeedbackMessageType.CUSTOMER_ADDED
                }
            }
            assertTrue(customerCallbackResult is QuickCreatePartyResult.Created)
            val createdCustomer = (customerCallbackResult as QuickCreatePartyResult.Created).party
            val sState = vm.uiState.value.saleFormState!!
            assertEquals(createdCustomer.id, sState.customerId)
            assertEquals("Karim Store", sState.customerNameInput)
            assertEquals("2", sState.quantityInput)
            assertEquals("85", sState.unitSalePriceInput)
            assertEquals("Draft sale", sState.note)

            // Duplicate attempt returns Duplicate without adding extra row
            var dupResult: QuickCreatePartyResult? = null
            vm.quickCreatePartyForInventory(
                type = PartyType.CUSTOMER,
                name = "karim store",
                phone = ""
            ) { dupResult = it }
            withTimeout(5_000) {
                while (dupResult == null) kotlinx.coroutines.delay(20)
            }
            assertTrue(dupResult is QuickCreatePartyResult.Duplicate)
            assertEquals(2, partyRepo.allParties.first().size)
        } finally {
            store.clear()
        }
    }

    @Test
    fun purchaseFormDropdown_quickCreateAndDuplicateUseExistingFlow() {
        val existingSupplier = PartyRecord(
            id = 10L,
            type = PartyType.SUPPLIER,
            name = "Existing Supply",
            phone = "01711000000"
        )
        val product = ProductRecord(
            id = 1L,
            name = "Rice",
            unit = ProductUnit.KG,
            purchasePricePaisa = 6000L,
            sellingPricePaisa = 8000L,
            stockQuantityMilli = 10_000L
        )
        var suppliers by mutableStateOf(listOf(existingSupplier))
        var formState by mutableStateOf(PurchaseFormState(productId = 1L, unitPriceInput = "60"))

        composeTestRule.setContent {
            CompositionLocalProvider(
                LocalAppLanguage provides AppLanguage.EN,
                LocalAppStrings provides EnglishStrings
            ) {
                HisabBondhuTheme {
                    PurchaseFormSheet(
                        formState = formState,
                        products = listOf(product),
                        suppliers = suppliers,
                        onUpdate = { formState = it },
                        onSave = {},
                        onDismiss = {},
                        onQuickCreateSupplier = { name, phone, onResult ->
                            val dup = PartyRepository.findDuplicateParty(suppliers, PartyType.SUPPLIER, name, phone)
                            if (dup != null) {
                                onResult(QuickCreatePartyResult.Duplicate(dup))
                            } else {
                                val created = PartyRecord(id = 20L, type = PartyType.SUPPLIER, name = name, phone = phone)
                                suppliers = suppliers + created
                                formState = formState.copy(supplierId = created.id, supplierNameInput = created.name)
                                onResult(QuickCreatePartyResult.Created(created))
                            }
                        }
                    )
                }
            }
        }

        // 1. Open supplier dropdown and tap "+ Create New Supplier"
        composeTestRule.onNodeWithTag("purchase_supplier_dropdown").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("purchase_create_new_supplier_option").assertIsDisplayed().performClick()

        // 2. Typing duplicate name displays warning and "Use Existing" selects existing supplier
        composeTestRule.onNodeWithTag("quick_party_name_input").performTextInput("existing supply")
        composeTestRule.onNodeWithTag("quick_party_use_existing_button").assertIsDisplayed().performClick()
        composeTestRule.waitForIdle()
        assertEquals(10L, formState.supplierId)
        assertEquals("Existing Supply", formState.supplierNameInput)
        assertEquals(1, suppliers.size)

        // 3. Reopen dropdown, create new Bengali supplier -> auto-selected
        composeTestRule.onNodeWithTag("purchase_supplier_dropdown").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("purchase_create_new_supplier_option").performClick()
        composeTestRule.onNodeWithTag("quick_party_name_input").performTextInput("পদ্মা ট্রেডার্স")
        composeTestRule.onNodeWithTag("quick_party_phone_input").performTextInput("01922334455")
        composeTestRule.onNodeWithTag("quick_party_save_button").performClick()
        composeTestRule.waitForIdle()

        assertEquals(20L, formState.supplierId)
        assertEquals("পদ্মা ট্রেডার্স", formState.supplierNameInput)
        assertEquals(2, suppliers.size)
        composeTestRule.onNodeWithTag("purchase_supplier_dropdown").assertTextContains("পদ্মা ট্রেডার্স", substring = true)
    }

    @Test
    fun saleFormDropdown_quickCreateCustomer_autoSelectsAndSaves() {
        val product = ProductRecord(
            id = 1L,
            name = "Oil",
            unit = ProductUnit.LITER,
            purchasePricePaisa = 15_000L,
            sellingPricePaisa = 18_000L,
            stockQuantityMilli = 5_000L
        )
        var customers by mutableStateOf(emptyList<PartyRecord>())
        var formState by mutableStateOf(SaleFormState(productId = 1L, unitSalePriceInput = "180"))

        composeTestRule.setContent {
            CompositionLocalProvider(
                LocalAppLanguage provides AppLanguage.EN,
                LocalAppStrings provides EnglishStrings
            ) {
                HisabBondhuTheme {
                    SaleFormSheet(
                        formState = formState,
                        products = listOf(product),
                        customers = customers,
                        onUpdate = { formState = it },
                        onSave = {},
                        onDismiss = {},
                        onQuickCreateCustomer = { name, phone, onResult ->
                            val created = PartyRecord(id = 30L, type = PartyType.CUSTOMER, name = name, phone = phone)
                            customers = customers + created
                            formState = formState.copy(customerId = created.id, customerNameInput = created.name)
                            onResult(QuickCreatePartyResult.Created(created))
                        }
                    )
                }
            }
        }

        composeTestRule.onNodeWithTag("sale_customer_dropdown").performScrollTo().performClick()
        composeTestRule.onNodeWithTag("sale_create_new_customer_option").assertIsDisplayed().performClick()

        composeTestRule.onNodeWithTag("quick_party_name_input").performTextInput("নূর স্টোর")
        composeTestRule.onNodeWithTag("quick_party_phone_input").performTextInput("01755667788")
        composeTestRule.onNodeWithTag("quick_party_save_button").performClick()
        composeTestRule.waitForIdle()

        assertEquals(30L, formState.customerId)
        assertEquals("নূর স্টোর", formState.customerNameInput)
        assertEquals(1, customers.size)
        composeTestRule.onNodeWithTag("sale_customer_dropdown").assertTextContains("নূর স্টোর", substring = true)
    }
}
