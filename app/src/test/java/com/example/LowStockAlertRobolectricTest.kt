package com.example

import android.content.Context
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollToNode
import androidx.lifecycle.ViewModelStore
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.HisabDatabase
import com.example.data.local.InventoryRepository
import com.example.data.local.PartyRepository
import com.example.data.local.TransactionRepository
import com.example.data.local.UserProfileRepository
import com.example.domain.InventoryCalculator
import com.example.model.AppLanguage
import com.example.model.InventoryProductFilter
import com.example.model.InventoryTab
import com.example.model.ProductRecord
import com.example.model.ProductUnit
import com.example.model.StockStatus
import com.example.ui.localization.EnglishStrings
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.screens.InventoryScreen
import com.example.ui.screens.ProductDetailScreen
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
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class LowStockAlertRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context
    private lateinit var db: HisabDatabase
    private lateinit var txRepo: TransactionRepository
    private lateinit var partyRepo: PartyRepository
    private lateinit var profileRepo: UserProfileRepository
    private lateinit var inventoryRepo: InventoryRepository
    private val testDispatcher = UnconfinedTestDispatcher()
    private val dbName = "low_stock_alert_test.db"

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
    fun stockStatus_appliesMinimumThresholdForAboveEqualBelowAndZero() {
        val base = ProductRecord(id = 1L, name = "Rice", unit = ProductUnit.KG, lowStockThresholdMilli = 5_000L)

        assertEquals(StockStatus.IN_STOCK, base.copy(stockQuantityMilli = 5_001L).stockStatus)
        assertEquals(StockStatus.LOW_STOCK, base.copy(stockQuantityMilli = 5_000L).stockStatus) // equal to threshold
        assertEquals(StockStatus.LOW_STOCK, base.copy(stockQuantityMilli = 3_500L).stockStatus) // below threshold
        assertEquals(StockStatus.OUT_OF_STOCK, base.copy(stockQuantityMilli = 0L).stockStatus)

        // Threshold 0 disables low-stock alert while keeping out-of-stock active
        val disabled = base.copy(lowStockThresholdMilli = 0L)
        assertEquals(StockStatus.IN_STOCK, disabled.copy(stockQuantityMilli = 1_000L).stockStatus)
        assertEquals(StockStatus.OUT_OF_STOCK, disabled.copy(stockQuantityMilli = 0L).stockStatus)
    }

    @Test
    fun viewModel_updatesLowStockAlertImmediatelyAcrossSalePurchaseAdjustAndThresholdEdit() = runBlocking {
        val store = ViewModelStore()
        val vm = HisabBondhuViewModel(txRepo, partyRepo, profileRepo, inventoryRepo)
        store.put("vm", vm)
        try {
            vm.openAddProductForm()
            vm.updateProductFormState(
                vm.uiState.value.productFormState!!.copy(
                    name = "মিনিকেট চাল",
                    unit = ProductUnit.KG,
                    purchasePriceInput = "60",
                    sellingPriceInput = "80",
                    initialStockInput = "10",
                    lowStockThresholdInput = "5"
                )
            )
            vm.submitProductForm()
            withTimeout(5_000) {
                vm.uiState.first { it.products.size == 1 && it.feedbackMessage == FeedbackMessageType.PRODUCT_ADDED }
            }

            var prod = vm.uiState.value.products.first()
            assertEquals(5_000L, prod.lowStockThresholdMilli)
            assertEquals(StockStatus.IN_STOCK, prod.stockStatus)
            assertEquals(0, vm.uiState.value.inventorySummary.lowStockCount)

            // 1. Sale bringing stock EQUAL to threshold (10 - 5 = 5)
            vm.openSaleForm(prod)
            vm.updateSaleFormState(
                vm.uiState.value.saleFormState!!.copy(quantityInput = "5", unitSalePriceInput = "80")
            )
            vm.submitSaleForm()
            withTimeout(5_000) {
                vm.uiState.first {
                    !it.isSavingInventory &&
                        it.products.firstOrNull()?.stockQuantityMilli == 5_000L &&
                        it.inventorySummary.lowStockCount == 1
                }
            }
            prod = vm.uiState.value.products.first()
            assertEquals(StockStatus.LOW_STOCK, prod.stockStatus)

            // 2. Purchase lifting stock ABOVE threshold (5 + 3 = 8)
            vm.openPurchaseForm(prod)
            vm.updatePurchaseFormState(
                vm.uiState.value.purchaseFormState!!.copy(quantityInput = "3", unitPriceInput = "60")
            )
            vm.submitPurchaseForm()
            withTimeout(5_000) {
                vm.uiState.first {
                    !it.isSavingInventory &&
                        it.products.firstOrNull()?.stockQuantityMilli == 8_000L &&
                        it.inventorySummary.lowStockCount == 0
                }
            }
            prod = vm.uiState.value.products.first()
            assertEquals(StockStatus.IN_STOCK, prod.stockStatus)

            // 3. Stock adjustment BELOW threshold (8 - 4 = 4)
            vm.openStockAdjustmentForm(prod)
            vm.updateStockAdjustmentFormState(
                vm.uiState.value.stockAdjustmentFormState!!.copy(isIncrease = false, quantityInput = "4")
            )
            vm.submitStockAdjustmentForm()
            withTimeout(5_000) {
                vm.uiState.first {
                    !it.isSavingInventory &&
                        it.products.firstOrNull()?.stockQuantityMilli == 4_000L &&
                        it.inventorySummary.lowStockCount == 1
                }
            }
            prod = vm.uiState.value.products.first()
            assertEquals(StockStatus.LOW_STOCK, prod.stockStatus)

            // 4. Lower Minimum Stock Threshold to 3 -> 4 > 3 => IN_STOCK immediately
            vm.openEditProductForm(prod)
            vm.updateProductFormState(
                vm.uiState.value.productFormState!!.copy(lowStockThresholdInput = "3")
            )
            vm.submitProductForm()
            withTimeout(5_000) {
                vm.uiState.first {
                    !it.isSavingInventory &&
                        it.products.firstOrNull()?.lowStockThresholdMilli == 3_000L &&
                        it.inventorySummary.lowStockCount == 0
                }
            }
            prod = vm.uiState.value.products.first()
            assertEquals(StockStatus.IN_STOCK, prod.stockStatus)

            // 5. Raise Minimum Stock Threshold to 4 -> 4 == 4 => LOW_STOCK immediately
            vm.openEditProductForm(prod)
            vm.updateProductFormState(
                vm.uiState.value.productFormState!!.copy(lowStockThresholdInput = "4")
            )
            vm.submitProductForm()
            withTimeout(5_000) {
                vm.uiState.first {
                    !it.isSavingInventory &&
                        it.products.firstOrNull()?.lowStockThresholdMilli == 4_000L &&
                        it.inventorySummary.lowStockCount == 1
                }
            }
            prod = vm.uiState.value.products.first()
            assertEquals(StockStatus.LOW_STOCK, prod.stockStatus)

            // 6. Adjust down to 0 -> OUT_OF_STOCK
            vm.openStockAdjustmentForm(prod)
            vm.updateStockAdjustmentFormState(
                vm.uiState.value.stockAdjustmentFormState!!.copy(isIncrease = false, quantityInput = "4")
            )
            vm.submitStockAdjustmentForm()
            withTimeout(5_000) {
                vm.uiState.first {
                    !it.isSavingInventory &&
                        it.products.firstOrNull()?.stockQuantityMilli == 0L &&
                        it.inventorySummary.lowStockCount == 0 &&
                        it.inventorySummary.outOfStockCount == 1
                }
            }
            assertEquals(StockStatus.OUT_OF_STOCK, vm.uiState.value.products.first().stockStatus)
        } finally {
            store.clear()
        }
    }

    @Test
    fun productList_displaysWarningForStockEqualAndBelowThreshold_andHidesAbove() {
        val equalProduct = ProductRecord(
            id = 1L,
            name = "Sugar Equal",
            unit = ProductUnit.KG,
            purchasePricePaisa = 10_000L,
            sellingPricePaisa = 12_000L,
            stockQuantityMilli = 5_000L,
            lowStockThresholdMilli = 5_000L
        )
        val belowProduct = ProductRecord(
            id = 2L,
            name = "Salt Below",
            unit = ProductUnit.PACKET,
            purchasePricePaisa = 3_000L,
            sellingPricePaisa = 4_000L,
            stockQuantityMilli = 2_000L,
            lowStockThresholdMilli = 5_000L
        )
        val aboveProduct = ProductRecord(
            id = 3L,
            name = "Oil Above",
            unit = ProductUnit.LITER,
            purchasePricePaisa = 15_000L,
            sellingPricePaisa = 18_000L,
            stockQuantityMilli = 12_000L,
            lowStockThresholdMilli = 5_000L
        )
        val products = listOf(equalProduct, belowProduct, aboveProduct)
        val summary = InventoryCalculator.computeInventorySummary(products, emptyList(), emptyList())

        composeTestRule.setContent {
            CompositionLocalProvider(
                LocalAppLanguage provides AppLanguage.EN,
                LocalAppStrings provides EnglishStrings
            ) {
                HisabBondhuTheme {
                    InventoryScreen(
                        products = products,
                        purchases = emptyList(),
                        sales = emptyList(),
                        summary = summary,
                        activeTab = InventoryTab.PRODUCTS,
                        productFilter = InventoryProductFilter.ALL,
                        searchQuery = "",
                        snackbarHostState = remember { SnackbarHostState() },
                        onBack = {},
                        onTabSelected = {},
                        onFilterSelected = {},
                        onSearchChange = {},
                        onAddProduct = {},
                        onOpenProduct = {},
                        onQuickPurchase = {},
                        onQuickSale = {}
                    )
                }
            }
        }

        // Equal to threshold shows warning and min threshold
        composeTestRule.onNodeWithTag("inventory_list")
            .performScrollToNode(hasTestTag("product_card_1"))
        composeTestRule.onNodeWithTag("product_low_stock_warning_1")
            .assertIsDisplayed()
            .assertTextContains("at minimum threshold", substring = true)
        composeTestRule.onNodeWithTag("product_min_threshold_1", useUnmergedTree = true)
            .assertTextContains("Min: 5 Kg", substring = true)

        // Below threshold shows warning
        composeTestRule.onNodeWithTag("inventory_list")
            .performScrollToNode(hasTestTag("product_card_2"))
        composeTestRule.onNodeWithTag("product_low_stock_warning_2")
            .assertIsDisplayed()
            .assertTextContains("below minimum threshold", substring = true)

        // Above threshold has NO low-stock warning banner
        composeTestRule.onNodeWithTag("inventory_list")
            .performScrollToNode(hasTestTag("product_card_3"))
        composeTestRule.onNodeWithTag("product_low_stock_warning_3").assertDoesNotExist()
        composeTestRule.onNodeWithTag("inventory_list")
            .performScrollToNode(hasTestTag("inventory_low_stock_count"))
        composeTestRule.onNodeWithTag("inventory_low_stock_count").assertTextContains("2")
    }

    @Test
    fun productDetail_updatesWarningImmediatelyForAboveEqualBelowAndZeroStock() {
        var product by mutableStateOf(
            ProductRecord(
                id = 7L,
                name = "Soap",
                unit = ProductUnit.PIECE,
                purchasePricePaisa = 4_000L,
                sellingPricePaisa = 5_500L,
                stockQuantityMilli = 10_000L,
                lowStockThresholdMilli = 5_000L
            )
        )

        composeTestRule.setContent {
            CompositionLocalProvider(
                LocalAppLanguage provides AppLanguage.EN,
                LocalAppStrings provides EnglishStrings
            ) {
                HisabBondhuTheme {
                    ProductDetailScreen(
                        product = product,
                        movements = emptyList(),
                        snackbarHostState = remember { SnackbarHostState() },
                        onBack = {},
                        onEdit = {},
                        onDelete = {},
                        onPurchase = {},
                        onSale = {},
                        onAdjustStock = {}
                    )
                }
            }
        }

        // Above threshold: threshold row displayed, no warning banner
        composeTestRule.onNodeWithTag("product_detail_threshold")
            .assertIsDisplayed()
            .assertTextContains("5 Piece", substring = true)
        composeTestRule.onNodeWithTag("product_detail_low_stock_warning").assertDoesNotExist()

        // Equal to threshold: warning appears immediately
        product = product.copy(stockQuantityMilli = 5_000L)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("product_detail_low_stock_warning")
            .assertIsDisplayed()
            .assertTextContains("at minimum threshold", substring = true)
        composeTestRule.onNodeWithTag("product_detail_status_badge")
            .assertTextContains("Low Stock", substring = true)

        // Below threshold: warning updates to below minimum
        product = product.copy(stockQuantityMilli = 3_000L)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("product_detail_low_stock_warning")
            .assertIsDisplayed()
            .assertTextContains("below minimum threshold", substring = true)

        // Restocked above threshold: warning disappears immediately
        product = product.copy(stockQuantityMilli = 8_000L)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("product_detail_low_stock_warning").assertDoesNotExist()

        // Zero stock: Out of Stock warning appears
        product = product.copy(stockQuantityMilli = 0L)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("product_detail_out_of_stock_warning")
            .assertIsDisplayed()
            .assertTextContains("Out of stock", substring = true)
    }
}
