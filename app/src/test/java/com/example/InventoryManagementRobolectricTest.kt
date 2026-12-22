package com.example

import android.content.Context
import androidx.lifecycle.ViewModelStore
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.HisabDatabase
import com.example.data.local.InventoryRepository
import com.example.data.local.PartyRepository
import com.example.data.local.TransactionRepository
import com.example.data.local.UserProfileRepository
import com.example.domain.FinancialReportsCalculator
import com.example.domain.InventoryCalculator
import com.example.domain.PartyBalanceCalculator
import com.example.domain.ProductValidationResult
import com.example.domain.SaleValidationResult
import com.example.model.InventoryFormError
import com.example.model.InventoryOperationResult
import com.example.model.PartyEntryType
import com.example.model.PartyType
import com.example.model.PaymentMethod
import com.example.model.ProductFormState
import com.example.model.ProductUnit
import com.example.model.ReportFilterState
import com.example.model.SaleFormState
import com.example.model.StockMovementType
import com.example.model.StockStatus
import com.example.model.TransactionType
import com.example.viewmodel.FeedbackMessageType
import com.example.viewmodel.HisabBondhuViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Calendar

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class InventoryManagementRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: HisabDatabase
    private lateinit var txRepo: TransactionRepository
    private lateinit var partyRepo: PartyRepository
    private lateinit var profileRepo: UserProfileRepository
    private lateinit var inventoryRepo: InventoryRepository
    private val testDispatcher = UnconfinedTestDispatcher()
    private val dbName = "inventory_phase6_test.db"

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase(dbName)
        db = buildDb()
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

    private fun buildDb(): HisabDatabase {
        return Room.databaseBuilder(context, HisabDatabase::class.java, dbName)
            .allowMainThreadQueries()
            .build()
    }

    @Test
    fun calculator_parsesBengaliDigits_computesWeightedAverageCost_andLineTotals() {
        assertEquals(2500L, InventoryCalculator.parseQuantityToMilli("২.৫"))
        assertEquals(10_000L, InventoryCalculator.parseQuantityToMilli("১০"))
        assertEquals(null, InventoryCalculator.parseQuantityToMilli("abc"))
        assertEquals(null, InventoryCalculator.parseQuantityToMilli("-5"))

        // 2.5 * ৳80.50 = ৳201.25 (20125 paisa)
        assertEquals(20_125L, InventoryCalculator.computeLineTotalPaisa(2500L, 8050L))

        // 10 units @ ৳50 + 10 units @ ৳70 = 20 units @ ৳60 weighted avg
        assertEquals(
            6000L,
            InventoryCalculator.computeWeightedAverageCostPaisa(
                existingQtyMilli = 10_000L,
                existingUnitCostPaisa = 5000L,
                addedQtyMilli = 10_000L,
                purchaseUnitPricePaisa = 7000L
            )
        )

        // 10 units @ ৳100 + 5 units @ ৳130 = (1000+650)/15 = ৳110
        assertEquals(
            11_000L,
            InventoryCalculator.computeWeightedAverageCostPaisa(
                existingQtyMilli = 10_000L,
                existingUnitCostPaisa = 10_000L,
                addedQtyMilli = 5_000L,
                purchaseUnitPricePaisa = 13_000L
            )
        )

        // Invalid product form rejects blank name
        val invalidProduct = InventoryCalculator.validateProductForm(ProductFormState(name = "  "))
        assertTrue(invalidProduct is ProductValidationResult.Invalid)
        assertEquals(
            InventoryFormError.PRODUCT_NAME_REQUIRED,
            (invalidProduct as ProductValidationResult.Invalid).nameError
        )
    }

    @Test
    fun freshStart_hasZeroInventoryProductsPurchasesSales() = runTest {
        assertTrue(inventoryRepo.allProducts.first().isEmpty())
        assertTrue(inventoryRepo.allPurchases.first().isEmpty())
        assertTrue(inventoryRepo.allSales.first().isEmpty())
        assertTrue(inventoryRepo.allStockMovements.first().isEmpty())
    }

    @Test
    fun productPurchaseSaleAndStockAlerts_updateStockValuationAndAccountingWithoutDoubleCounting() = runTest {
        // Setup: supplier & customer (opening balances = 0)
        val supplierId = partyRepo.createParty(
            type = PartyType.SUPPLIER,
            name = "পদ্মা সরবরাহকারী",
            phone = "01711111111",
            openingBalancePaisa = 0L,
            openingNote = "Opening"
        )
        val customerId = partyRepo.createParty(
            type = PartyType.CUSTOMER,
            name = "রহিম ট্রেডার্স",
            phone = "01822222222",
            openingBalancePaisa = 0L,
            openingNote = "Opening"
        )

        val todayCal = Calendar.getInstance()
        val todayMillis = todayCal.timeInMillis

        // 1. Add product with initial stock 10 @ ৳50 cost, ৳80 sell, low-stock threshold 6
        val productId = inventoryRepo.createProduct(
            name = "মিনিকেট চাল",
            sku = "RICE-01",
            category = "মুদি",
            description = "প্রিমিয়াম চাল",
            unit = ProductUnit.KG,
            purchasePricePaisa = 5000L,
            sellingPricePaisa = 8000L,
            initialStockMilli = 10_000L,
            lowStockThresholdMilli = 6_000L,
            initialStockNote = "প্রারম্ভিক স্টক"
        )

        // 2. Cash purchase: 10 kg @ ৳70 = ৳700 -> stock 20 kg, weighted avg cost ৳60
        val cashPurchase = inventoryRepo.recordPurchase(
            productId = productId,
            supplierId = supplierId,
            supplierName = "পদ্মা সরবরাহকারী",
            quantityMilli = 10_000L,
            unitPricePaisa = 7000L,
            totalPaisa = 70_000L,
            paymentMethod = PaymentMethod.CASH,
            dateEpochMillis = todayMillis,
            dueDateEpochMillis = null,
            note = "নগদ ক্রয়",
            cashDescription = "পণ্য ক্রয়: মিনিকেট চাল"
        )
        assertTrue(cashPurchase is InventoryOperationResult.Success)

        var product = inventoryRepo.allProducts.first().first { it.id == productId }
        assertEquals(20_000L, product.stockQuantityMilli)
        assertEquals(6000L, product.purchasePricePaisa) // weighted avg: (10*50 + 10*70)/20 = 60
        assertEquals(StockStatus.IN_STOCK, product.stockStatus)

        // 3. Credit purchase: 5 kg @ ৳60 = ৳300 -> stock 25 kg, supplier payable = ৳300
        val creditPurchase = inventoryRepo.recordPurchase(
            productId = productId,
            supplierId = supplierId,
            supplierName = "পদ্মা সরবরাহকারী",
            quantityMilli = 5_000L,
            unitPricePaisa = 6000L,
            totalPaisa = 30_000L,
            paymentMethod = PaymentMethod.CREDIT,
            dateEpochMillis = todayMillis,
            dueDateEpochMillis = todayMillis + 86_400_000L * 7,
            note = "বাকিতে ক্রয়",
            cashDescription = "পণ্য ক্রয়: মিনিকেট চাল"
        )
        assertTrue(creditPurchase is InventoryOperationResult.Success)

        product = inventoryRepo.allProducts.first().first { it.id == productId }
        assertEquals(25_000L, product.stockQuantityMilli)
        assertEquals(6000L, product.purchasePricePaisa)

        // 4. Cash sale: 10 kg @ ৳100 = ৳1000, COGS = 10 * ৳60 = ৳600 -> gross profit ৳400, stock 15 kg
        val cashSale = inventoryRepo.recordSale(
            productId = productId,
            customerId = customerId,
            customerName = "রহিম ট্রেডার্স",
            quantityMilli = 10_000L,
            unitSalePricePaisa = 10_000L,
            totalAmountPaisa = 100_000L,
            paymentMethod = PaymentMethod.CASH,
            dateEpochMillis = todayMillis,
            dueDateEpochMillis = null,
            note = "নগদ বিক্রয়",
            cashDescription = "পণ্য বিক্রয়: মিনিকেট চাল"
        )
        assertTrue(cashSale is InventoryOperationResult.Success)

        // 5. Credit sale: 10 kg @ ৳90 = ৳900, COGS = 10 * ৳60 = ৳600 -> gross profit ৳300, stock 5 kg (LOW_STOCK!)
        val creditSale = inventoryRepo.recordSale(
            productId = productId,
            customerId = customerId,
            customerName = "রহিম ট্রেডার্স",
            quantityMilli = 10_000L,
            unitSalePricePaisa = 9000L,
            totalAmountPaisa = 90_000L,
            paymentMethod = PaymentMethod.CREDIT,
            dateEpochMillis = todayMillis,
            dueDateEpochMillis = todayMillis + 86_400_000L * 5,
            note = "বাকিতে বিক্রয়",
            cashDescription = "পণ্য বিক্রয়: মিনিকেট চাল"
        )
        assertTrue(creditSale is InventoryOperationResult.Success)

        // Verify low-stock alert triggered (5 kg <= 6 kg threshold)
        product = inventoryRepo.allProducts.first().first { it.id == productId }
        assertEquals(5_000L, product.stockQuantityMilli)
        assertEquals(StockStatus.LOW_STOCK, product.stockStatus)

        // 6. Customer pays ৳400 cash (synced) -> receivable drops from ৳900 to ৳500; NOT double-counted as Revenue!
        partyRepo.addPartyPaymentWithCashSync(
            partyId = customerId,
            entryType = PartyEntryType.PAYMENT_RECEIVED,
            amountPaisa = 40_000L,
            dateEpochMillis = todayMillis,
            note = "আংশিক আদায়",
            cashRecord = com.example.model.BusinessRecord(
                type = TransactionType.INCOME,
                amountPaisa = 40_000L,
                categoryKey = "due_collection",
                dateEpochMillis = todayMillis,
                description = "রহিম ট্রেডার্স — আংশিক আদায়",
                partyName = "রহিম ট্রেডার্স",
                paymentMethod = PaymentMethod.CASH
            )
        )

        // 7. Verify Financial Reports reconciliation
        val allBusinessRecords = txRepo.allRecords.first()
        val allParties = partyRepo.allParties.first()
        val allPartyTx = partyRepo.allPartyTransactions.first()
        val allProducts = inventoryRepo.allProducts.first()
        val allSales = inventoryRepo.allSales.first()
        val allPurchases = inventoryRepo.allPurchases.first()

        val partySummary = PartyBalanceCalculator.computeSummary(allParties)
        assertEquals(50_000L, partySummary.totalReceivablesPaisa) // ৳900 credit sale - ৳400 payment
        assertEquals(30_000L, partySummary.totalPayablesPaisa)    // ৳300 credit purchase

        val invSummary = InventoryCalculator.computeInventorySummary(allProducts, allPurchases, allSales)
        assertEquals(1, invSummary.lowStockCount)
        assertEquals(0, invSummary.outOfStockCount)
        assertEquals(30_000L, invSummary.totalStockValuePaisa)    // 5 kg * ৳60 = ৳300
        assertEquals(190_000L, invSummary.totalSalesRevenuePaisa) // ৳1000 cash + ৳900 credit
        assertEquals(120_000L, invSummary.totalCogsPaisa)         // 20 kg * ৳60 = ৳1200
        assertEquals(70_000L, invSummary.totalGrossProfitPaisa)   // ৳1900 - ৳1200 = ৳700

        val reports = FinancialReportsCalculator.computeBundle(
            businessRecords = allBusinessRecords,
            parties = allParties,
            partyTransactions = allPartyTx,
            filterState = ReportFilterState(
                selectedDailyDateMillis = todayMillis,
                selectedYear = todayCal.get(Calendar.YEAR),
                selectedMonth = todayCal.get(Calendar.MONTH)
            ),
            inventorySales = allSales,
            products = allProducts
        )

        // Operating Revenue = ৳1000 cash sale + ৳900 credit sale = ৳1900 (synced ৳400 collection EXCLUDED!)
        assertEquals(190_000L, reports.overview.totalIncomePaisa)
        // Operating Expense = ৳0 (unsold/capitalized ৳700 cash purchase is Asset, NOT Expense!)
        assertEquals(0L, reports.overview.totalExpensePaisa)
        // COGS = ৳1200
        assertEquals(120_000L, reports.overview.costOfGoodsSoldPaisa)
        // Gross & Net Profit = ৳1900 - ৳1200 = ৳700
        assertEquals(70_000L, reports.overview.grossProfitPaisa)
        assertEquals(70_000L, reports.overview.netProfitLossPaisa)
        // Cash Inflow = ৳1000 cash sale + ৳400 due collection = ৳1400
        assertEquals(140_000L, reports.overview.cashInflowPaisa)
        // Cash Outflow = ৳700 stock purchase
        assertEquals(70_000L, reports.overview.cashOutflowPaisa)
        // Net Cash Flow = ৳1400 - ৳700 = ৳700
        assertEquals(70_000L, reports.overview.netCashFlowPaisa)
        assertEquals(70_000L, reports.overview.inventoryPurchasesCashOutflowPaisa)
        assertEquals(30_000L, reports.overview.inventoryValuationPaisa)
        assertEquals(50_000L, reports.overview.totalCustomerReceivablesPaisa)
        assertEquals(30_000L, reports.overview.totalSupplierPayablesPaisa)

        // Daily & Monthly reports match identically
        assertEquals(190_000L, reports.dailyReport.totalIncomePaisa)
        assertEquals(70_000L, reports.dailyReport.netProfitLossPaisa)
        assertEquals(190_000L, reports.monthlyReport.totalIncomePaisa)
        assertEquals(70_000L, reports.monthlyReport.netProfitLossPaisa)

        // 8. Verify insufficient stock prevention (validator + atomic DAO)
        val invalidSale = InventoryCalculator.validateSaleForm(
            SaleFormState(
                productId = productId,
                quantityInput = "6", // available is 5
                unitSalePriceInput = "100",
                paymentMethod = PaymentMethod.CASH
            ),
            availableStockMilli = 5_000L
        )
        assertTrue(invalidSale is SaleValidationResult.Invalid)
        assertEquals(
            InventoryFormError.INSUFFICIENT_STOCK,
            (invalidSale as SaleValidationResult.Invalid).quantityError
        )

        val daoOversellResult = inventoryRepo.recordSale(
            productId = productId,
            customerId = null,
            customerName = "Walk-in",
            quantityMilli = 6_000L,
            unitSalePricePaisa = 10_000L,
            totalAmountPaisa = 60_000L,
            paymentMethod = PaymentMethod.CASH,
            dateEpochMillis = todayMillis,
            dueDateEpochMillis = null,
            note = "Should fail",
            cashDescription = "Should fail"
        )
        assertTrue(daoOversellResult is InventoryOperationResult.InsufficientStock)
        assertEquals(5_000L, (daoOversellResult as InventoryOperationResult.InsufficientStock).availableMilli)
        // Stock remains unchanged at 5 kg
        assertEquals(5_000L, inventoryRepo.allProducts.first().first { it.id == productId }.stockQuantityMilli)

        // 9. Stock adjustment down to 0 triggers OUT_OF_STOCK & records movement
        val adjustOut = inventoryRepo.adjustStock(
            productId = productId,
            isIncrease = false,
            quantityMilli = 5_000L,
            note = "ক্ষতিগ্রস্ত পণ্য",
            dateEpochMillis = todayMillis
        )
        assertTrue(adjustOut is InventoryOperationResult.Success)
        product = inventoryRepo.allProducts.first().first { it.id == productId }
        assertEquals(0L, product.stockQuantityMilli)
        assertEquals(StockStatus.OUT_OF_STOCK, product.stockStatus)

        val movements = inventoryRepo.allStockMovements.first().filter { it.productId == productId }
        assertEquals(6, movements.size) // opening + cash buy + credit buy + cash sell + credit sell + adjust out
        assertTrue(movements.any { it.movementType == StockMovementType.ADJUST_OUT && it.quantityDeltaMilli == -5_000L })

        // 10. Persist across Room database reopen (simulated app restart)
        db.close()
        db = buildDb()
        val reopenedRepo = InventoryRepository(db.inventoryDao())
        val reopenedProduct = reopenedRepo.allProducts.first().first { it.id == productId }
        assertEquals("মিনিকেট চাল", reopenedProduct.name)
        assertEquals(0L, reopenedProduct.stockQuantityMilli)
        assertEquals(StockStatus.OUT_OF_STOCK, reopenedProduct.stockStatus)
        assertEquals(2, reopenedRepo.allPurchases.first().size)
        assertEquals(2, reopenedRepo.allSales.first().size)
        assertEquals(6, reopenedRepo.allStockMovements.first().size)
    }

    @Test
    fun monthlyReport_includesDayWithOnlyCreditInventorySale() = runTest {
        val cal = Calendar.getInstance()
        cal.set(2026, Calendar.MARCH, 15, 12, 0, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val creditSaleDay = cal.timeInMillis

        val customerId = partyRepo.createParty(
            type = PartyType.CUSTOMER,
            name = "ক্রেডিট ক্রেতা",
            phone = "01911223344",
            openingBalancePaisa = 0L,
            openingNote = "Opening"
        )
        val productId = inventoryRepo.createProduct(
            name = "চিনি",
            sku = "SUG-1",
            category = "মুদি",
            description = "",
            unit = ProductUnit.KG,
            purchasePricePaisa = 10_000L, // ৳100
            sellingPricePaisa = 13_000L,  // ৳130
            initialStockMilli = 10_000L,
            lowStockThresholdMilli = 2_000L,
            initialStockNote = "Opening"
        )
        inventoryRepo.recordSale(
            productId = productId,
            customerId = customerId,
            customerName = "ক্রেডিট ক্রেতা",
            quantityMilli = 2_000L,
            unitSalePricePaisa = 13_000L,
            totalAmountPaisa = 26_000L,
            paymentMethod = PaymentMethod.CREDIT,
            dateEpochMillis = creditSaleDay,
            dueDateEpochMillis = null,
            note = "বাকি বিক্রয়",
            cashDescription = "বাকি বিক্রয়"
        )

        val bundle = FinancialReportsCalculator.computeBundle(
            businessRecords = emptyList(),
            parties = partyRepo.allParties.first(),
            partyTransactions = partyRepo.allPartyTransactions.first(),
            filterState = ReportFilterState(
                selectedDailyDateMillis = creditSaleDay,
                selectedYear = 2026,
                selectedMonth = Calendar.MARCH
            ),
            inventorySales = inventoryRepo.allSales.first(),
            products = inventoryRepo.allProducts.first()
        )
        assertEquals(1, bundle.monthlyReport.dailyBreakdown.size)
        val row = bundle.monthlyReport.dailyBreakdown.first()
        assertEquals("2026-03-15", row.dateKey)
        assertEquals(26_000L, row.incomePaisa)
        assertEquals(6_000L, row.netPaisa) // ৳260 rev - ৳200 COGS = ৳60 profit
    }

    @Test
    fun viewModel_addEditPurchaseSellAndPreventOversell_endToEnd() = runBlocking {
        val store = ViewModelStore()
        val vm = HisabBondhuViewModel(txRepo, partyRepo, profileRepo, inventoryRepo)
        store.put("vm", vm)
        try {
            vm.openInventory()
            vm.openAddProductForm()
            vm.updateProductFormState(
                vm.uiState.value.productFormState!!.copy(
                    name = "সয়াবিন তেল",
                    unit = ProductUnit.LITER,
                    purchasePriceInput = "150",
                    sellingPriceInput = "180",
                    initialStockInput = "4",
                    lowStockThresholdInput = "2"
                )
            )
            vm.submitProductForm()

            withTimeout(5_000) {
                vm.uiState.first { it.products.size == 1 && it.feedbackMessage == FeedbackMessageType.PRODUCT_ADDED }
            }
            val prod = vm.uiState.value.products.first()
            assertEquals("সয়াবিন তেল", prod.name)
            assertEquals(4_000L, prod.stockQuantityMilli)
            assertEquals(60_000L, vm.uiState.value.inventorySummary.totalStockValuePaisa)

            // Attempt oversell of 10 liters (only 4 available)
            vm.openSaleForm(prod)
            vm.updateSaleFormState(
                vm.uiState.value.saleFormState!!.copy(
                    quantityInput = "10",
                    unitSalePriceInput = "180"
                )
            )
            vm.submitSaleForm()
            assertEquals(
                InventoryFormError.INSUFFICIENT_STOCK,
                vm.uiState.value.saleFormState?.quantityError
            )
            assertEquals(4_000L, vm.uiState.value.products.first().stockQuantityMilli)

            // Valid sale of 3 liters -> 1 liter left (LOW_STOCK)
            vm.updateSaleFormState(vm.uiState.value.saleFormState!!.copy(quantityInput = "3", quantityError = null))
            vm.submitSaleForm()
            withTimeout(5_000) {
                vm.uiState.first {
                    it.products.firstOrNull()?.stockQuantityMilli == 1_000L &&
                        it.inventorySales.size == 1 &&
                        it.businessRecords.size == 1 &&
                        it.feedbackMessage == FeedbackMessageType.SALE_RECORDED
                }
            }
            assertEquals(1, vm.uiState.value.inventorySummary.lowStockCount)
            assertEquals(9_000L, vm.uiState.value.financialReportsBundle.overview.grossProfitPaisa) // 3 * (180-150) = ৳90
        } finally {
            store.clear()
        }
    }

    @Test
    fun finalReview_zeroPriceEdit_deletedCashSaleNoPhantomRevenue_andMissingCreditPartyBlocked() = runBlocking {
        // 1. Zero purchase & selling price allowed in ProductFormState (both English & Bengali digits)
        val zeroValid = InventoryCalculator.validateProductForm(
            ProductFormState(
                editingProductId = 1L,
                name = "নমুনা পণ্য",
                purchasePriceInput = "0",
                sellingPriceInput = "০",
                lowStockThresholdInput = "5"
            )
        )
        assertTrue(zeroValid is ProductValidationResult.Valid)
        assertEquals(0L, (zeroValid as ProductValidationResult.Valid).purchasePricePaisa)
        assertEquals(0L, zeroValid.sellingPricePaisa)

        val negativeInvalid = InventoryCalculator.validateProductForm(
            ProductFormState(name = "Invalid", purchasePriceInput = "-10", sellingPriceInput = "20")
        )
        assertTrue(negativeInvalid is ProductValidationResult.Invalid)
        assertEquals(InventoryFormError.PRICE_INVALID, (negativeInvalid as ProductValidationResult.Invalid).purchasePriceError)

        // 2. Deleted cash sale entry in business_transactions must NOT be misclassified as Credit Revenue
        val today = Calendar.getInstance()
        val todayMillis = today.timeInMillis
        val supplierId = partyRepo.createParty(PartyType.SUPPLIER, "Alpha Supply", "01711110000", 0L)
        val customerId = partyRepo.createParty(PartyType.CUSTOMER, "Beta Buyer", "01822220000", 0L)
        val productId = inventoryRepo.createProduct(
            name = "Tea",
            sku = "TEA-1",
            category = "Drink",
            description = "",
            unit = ProductUnit.PACKET,
            purchasePricePaisa = 10_000L,
            sellingPricePaisa = 15_000L,
            initialStockMilli = 10_000L,
            lowStockThresholdMilli = 2_000L,
            initialStockNote = "Opening"
        )
        inventoryRepo.recordPurchase(
            productId = productId,
            supplierId = supplierId,
            supplierName = "Alpha Supply",
            quantityMilli = 2_000L,
            unitPricePaisa = 10_000L,
            totalPaisa = 20_000L,
            paymentMethod = PaymentMethod.CASH,
            dateEpochMillis = todayMillis,
            dueDateEpochMillis = null,
            note = "Cash buy",
            cashDescription = "Cash buy"
        )
        inventoryRepo.recordSale(
            productId = productId,
            customerId = customerId,
            customerName = "Beta Buyer",
            quantityMilli = 1_000L,
            unitSalePricePaisa = 15_000L,
            totalAmountPaisa = 15_000L,
            paymentMethod = PaymentMethod.CASH,
            dateEpochMillis = todayMillis,
            dueDateEpochMillis = null,
            note = "Cash sell",
            cashDescription = "Cash sell"
        )
        val cashSaleId = inventoryRepo.allSales.first().single().cashTransactionId!!
        txRepo.deleteById(cashSaleId)

        // Room FK SET_NULL cleared cashTransactionId, but paymentMethod stays CASH
        val saleAfterCashDelete = inventoryRepo.allSales.first().single()
        assertEquals(null, saleAfterCashDelete.cashTransactionId)
        assertEquals(PaymentMethod.CASH, saleAfterCashDelete.paymentMethod)

        val reportsAfterCashDelete = FinancialReportsCalculator.computeBundle(
            businessRecords = txRepo.allRecords.first(),
            parties = partyRepo.allParties.first(),
            partyTransactions = partyRepo.allPartyTransactions.first(),
            filterState = ReportFilterState(
                selectedDailyDateMillis = todayMillis,
                selectedYear = today.get(Calendar.YEAR),
                selectedMonth = today.get(Calendar.MONTH)
            ),
            inventorySales = inventoryRepo.allSales.first(),
            products = inventoryRepo.allProducts.first()
        )
        assertEquals(0L, reportsAfterCashDelete.overview.creditInventorySalesRevenuePaisa)
        assertEquals(0L, reportsAfterCashDelete.overview.totalIncomePaisa)

        // 3. Deleting Supplier/Customer preserves purchase/sale history name snapshot (FK SET_NULL)
        partyRepo.deletePartyById(supplierId)
        partyRepo.deletePartyById(customerId)
        val purchaseSnapshot = inventoryRepo.allPurchases.first().single()
        assertEquals(null, purchaseSnapshot.supplierId)
        assertEquals("Alpha Supply", purchaseSnapshot.supplierName)
        val saleSnapshot = inventoryRepo.allSales.first().single()
        assertEquals(null, saleSnapshot.customerId)
        assertEquals("Beta Buyer", saleSnapshot.customerName)

        // 4. ViewModel rejects CREDIT purchase/sale when selected party is missing or wrong type
        val store = ViewModelStore()
        val vm = HisabBondhuViewModel(txRepo, partyRepo, profileRepo, inventoryRepo)
        store.put("vm", vm)
        try {
            val prod = inventoryRepo.allProducts.first().single()
            vm.openPurchaseForm(prod)
            vm.updatePurchaseFormState(
                vm.uiState.value.purchaseFormState!!.copy(
                    supplierId = 999_999L,
                    quantityInput = "1",
                    unitPriceInput = "100",
                    paymentMethod = PaymentMethod.CREDIT
                )
            )
            vm.submitPurchaseForm()
            assertEquals(
                InventoryFormError.SUPPLIER_REQUIRED_FOR_CREDIT,
                vm.uiState.value.purchaseFormState?.supplierError
            )

            vm.openSaleForm(prod)
            vm.updateSaleFormState(
                vm.uiState.value.saleFormState!!.copy(
                    customerId = 999_999L,
                    quantityInput = "1",
                    unitSalePriceInput = "150",
                    paymentMethod = PaymentMethod.CREDIT
                )
            )
            vm.submitSaleForm()
            assertEquals(
                InventoryFormError.CUSTOMER_REQUIRED_FOR_CREDIT,
                vm.uiState.value.saleFormState?.customerError
            )
            assertEquals(1, inventoryRepo.allPurchases.first().size)
            assertEquals(1, inventoryRepo.allSales.first().size)
        } finally {
            store.clear()
        }

        // 5. Deleting a Product cascades its movements/history but preserves linked Cash Ledger entries
        val cashRowsBeforeDelete = txRepo.allRecords.first().size
        assertEquals(1, cashRowsBeforeDelete) // the cash purchase entry
        inventoryRepo.deleteProductById(productId)
        assertTrue(inventoryRepo.allProducts.first().isEmpty())
        assertTrue(inventoryRepo.allPurchases.first().isEmpty())
        assertTrue(inventoryRepo.allSales.first().isEmpty())
        assertTrue(inventoryRepo.allStockMovements.first().isEmpty())
        assertEquals(cashRowsBeforeDelete, txRepo.allRecords.first().size)
    }
}
