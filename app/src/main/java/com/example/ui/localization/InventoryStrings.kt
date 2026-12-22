package com.example.ui.localization

import com.example.model.AppLanguage
import com.example.model.InventoryFormError
import com.example.model.ProductUnit
import com.example.model.StockMovementType

data class InventoryStrings(
    val screenTitle: String,
    val dashboardSubtitle: String,
    val tabProducts: String,
    val tabPurchases: String,
    val tabSales: String,
    val inventoryValueLabel: String,
    val potentialSalesLabel: String,
    val totalProductsLabel: String,
    val lowStockAlertLabel: String,
    val outOfStockLabel: String,
    val inStockLabel: String,
    val filterAll: String,
    val filterLowStock: String,
    val filterOutOfStock: String,
    val searchPlaceholder: String,
    val addProductAction: String,
    val editProductTitle: String,
    val addProductTitle: String,
    val recordPurchaseAction: String,
    val recordSaleAction: String,
    val adjustStockAction: String,
    val purchaseTitle: String,
    val saleTitle: String,
    val stockAdjustTitle: String,
    val productNameLabel: String,
    val productNamePlaceholder: String,
    val skuLabel: String,
    val skuPlaceholder: String,
    val categoryLabel: String,
    val categoryPlaceholder: String,
    val descriptionLabel: String,
    val descriptionPlaceholder: String,
    val unitLabel: String,
    val purchasePriceLabel: String,
    val sellingPriceLabel: String,
    val initialStockLabel: String,
    val lowStockThresholdLabel: String,
    val currentStockLabel: String,
    val availableStockLabel: String,
    val selectProductLabel: String,
    val selectSupplierLabel: String,
    val selectCustomerLabel: String,
    val noPartyOption: String,
    val quantityLabel: String,
    val unitCostLabel: String,
    val unitSalePriceLabel: String,
    val totalAmountLabel: String,
    val estimatedCogsLabel: String,
    val estimatedProfitLabel: String,
    val paymentMethodLabel: String,
    val adjustIncreaseLabel: String,
    val adjustDecreaseLabel: String,
    val noteLabel: String,
    val notePlaceholder: String,
    val stockValueLabel: String,
    val profitPerUnitLabel: String,
    val movementHistoryTitle: String,
    val purchaseHistoryTitle: String,
    val salesHistoryTitle: String,
    val cogsLabel: String,
    val grossProfitLabel: String,
    val accountingNotePurchaseCash: String,
    val accountingNotePurchaseCredit: String,
    val accountingNoteSaleCash: String,
    val accountingNoteSaleCredit: String,
    val emptyProductsTitle: String,
    val emptyProductsSubtitle: String,
    val emptyPurchasesTitle: String,
    val emptyPurchasesSubtitle: String,
    val emptySalesTitle: String,
    val emptySalesSubtitle: String,
    val emptyMovementsSubtitle: String,
    val confirmDeleteProductTitle: String,
    val confirmDeleteProductBody: String,
    val errorNameRequired: String,
    val errorProductRequired: String,
    val errorPriceInvalid: String,
    val errorQuantityRequired: String,
    val errorQuantityInvalid: String,
    val errorInsufficientStock: String,
    val errorSupplierRequiredForCredit: String,
    val errorCustomerRequiredForCredit: String,
    val errorDateInvalid: String,
    val msgProductAdded: String,
    val msgProductUpdated: String,
    val msgProductDeleted: String,
    val msgPurchaseRecorded: String,
    val msgSaleRecorded: String,
    val msgStockAdjusted: String,
    val msgInsufficientStock: String,
    val itemsSuffix: String,
    val alertsBadgeSuffix: String
)

val BengaliInventoryStrings = InventoryStrings(
    screenTitle = "ইনভেন্টরি ও স্টক",
    dashboardSubtitle = "পণ্য, ক্রয়, বিক্রয় ও স্টক মূল্যায়ন",
    tabProducts = "পণ্য",
    tabPurchases = "ক্রয়",
    tabSales = "বিক্রয়",
    inventoryValueLabel = "মোট স্টক মূল্য (ক্রয়মূল্যে)",
    potentialSalesLabel = "সম্ভাব্য বিক্রয়মূল্য",
    totalProductsLabel = "মোট পণ্য",
    lowStockAlertLabel = "কম স্টক",
    outOfStockLabel = "স্টক শেষ",
    inStockLabel = "পর্যাপ্ত স্টক",
    filterAll = "সব",
    filterLowStock = "কম স্টক",
    filterOutOfStock = "স্টক শেষ",
    searchPlaceholder = "পণ্য, SKU বা বিভাগ খুঁজুন...",
    addProductAction = "পণ্য যোগ",
    editProductTitle = "পণ্য সম্পাদনা",
    addProductTitle = "নতুন পণ্য যোগ করুন",
    recordPurchaseAction = "ক্রয়",
    recordSaleAction = "বিক্রয়",
    adjustStockAction = "স্টক সমন্বয়",
    purchaseTitle = "পণ্য ক্রয় এন্ট্রি",
    saleTitle = "পণ্য বিক্রয় এন্ট্রি",
    stockAdjustTitle = "স্টক সমন্বয়",
    productNameLabel = "পণ্যের নাম *",
    productNamePlaceholder = "যেমন: মিনিকেট চাল ২৫ কেজি",
    skuLabel = "SKU / কোড (ঐচ্ছিক)",
    skuPlaceholder = "যেমন: RICE-025",
    categoryLabel = "বিভাগ",
    categoryPlaceholder = "যেমন: মুদি, পোশাক, ইলেকট্রনিক্স",
    descriptionLabel = "বিবরণ (ঐচ্ছিক)",
    descriptionPlaceholder = "পণ্যের সংক্ষিপ্ত বিবরণ লিখুন",
    unitLabel = "একক (Unit)",
    purchasePriceLabel = "ক্রয়মূল্য (৳)",
    sellingPriceLabel = "বিক্রয়মূল্য (৳)",
    initialStockLabel = "প্রারম্ভিক স্টক",
    lowStockThresholdLabel = "কম স্টক সতর্কতা সীমা",
    currentStockLabel = "বর্তমান স্টক",
    availableStockLabel = "উপলব্ধ স্টক",
    selectProductLabel = "পণ্য নির্বাচন করুন *",
    selectSupplierLabel = "সরবরাহকারী নির্বাচন করুন",
    selectCustomerLabel = "ক্রেতা নির্বাচন করুন",
    noPartyOption = "সাধারণ / নির্বাচন নেই",
    quantityLabel = "পরিমাণ *",
    unitCostLabel = "প্রতি একক ক্রয়মূল্য (৳)",
    unitSalePriceLabel = "প্রতি একক বিক্রয়মূল্য (৳)",
    totalAmountLabel = "মোট পরিমাণ",
    estimatedCogsLabel = "বিক্রিত পণ্যের ব্যয় (COGS)",
    estimatedProfitLabel = "সম্ভাব্য মুনাফা",
    paymentMethodLabel = "পেমেন্ট মাধ্যম",
    adjustIncreaseLabel = "স্টক বাড়ান (+)",
    adjustDecreaseLabel = "স্টক কমান (−)",
    noteLabel = "নোট / কারণ",
    notePlaceholder = "যেমন: ক্ষতিগ্রস্ত পণ্য / নতুন চালান",
    stockValueLabel = "স্টক মূল্য",
    profitPerUnitLabel = "একক মুনাফা",
    movementHistoryTitle = "স্টক মুভমেন্ট ইতিহাস",
    purchaseHistoryTitle = "ক্রয় ইতিহাস",
    salesHistoryTitle = "বিক্রয় ইতিহাস",
    cogsLabel = "COGS (বিক্রয় ব্যয়)",
    grossProfitLabel = "মোট লাভ",
    accountingNotePurchaseCash = "নগদ/ব্যাংক ক্রয় সম্পদ (স্টক) হিসেবে নগদ প্রবাহে যুক্ত হবে — বিক্রি না হওয়া পর্যন্ত ব্যয় হিসেবে গণনা হবে না।",
    accountingNotePurchaseCredit = "বাকিতে ক্রয় সরবরাহকারীর দেনা (Payable) বাড়াবে এবং স্টক বৃদ্ধি করবে।",
    accountingNoteSaleCash = "নগদ/ব্যাংক বিক্রয় আয় হিসেবে নগদ প্রবাহে যুক্ত হবে এবং COGS স্বয়ংক্রিয়ভাবে হিসাব হবে।",
    accountingNoteSaleCredit = "বাকিতে বিক্রয় ক্রেতার প্রাপ্য (Receivable) বাড়াবে, স্টক কমাবে ও COGS হিসাব করবে।",
    emptyProductsTitle = "কোনো পণ্য নেই",
    emptyProductsSubtitle = "আপনার প্রথম পণ্য যোগ করে স্টক ও ক্রয়-বিক্রয় হিসাব শুরু করুন।",
    emptyPurchasesTitle = "কোনো ক্রয় রেকর্ড নেই",
    emptyPurchasesSubtitle = "পণ্য ক্রয় রেকর্ড করলে স্টক স্বয়ংক্রিয়ভাবে বেড়ে যাবে।",
    emptySalesTitle = "কোনো বিক্রয় রেকর্ড নেই",
    emptySalesSubtitle = "পণ্য বিক্রয় রেকর্ড করলে স্টক ও লাভ-ক্ষতি স্বয়ংক্রিয়ভাবে আপডেট হবে।",
    emptyMovementsSubtitle = "ক্রয়, বিক্রয় বা স্টক সমন্বয় করলে এখানে ইতিহাস দেখা যাবে।",
    confirmDeleteProductTitle = "পণ্য মুছে ফেলবেন?",
    confirmDeleteProductBody = "এই পণ্য ও এর স্টক মুভমেন্ট ইতিহাস মুছে যাবে। সংযুক্ত নগদ বা পার্টি হিসাব সংরক্ষিত থাকবে।",
    errorNameRequired = "অনুগ্রহ করে পণ্যের নাম লিখুন।",
    errorProductRequired = "অনুগ্রহ করে একটি পণ্য নির্বাচন করুন।",
    errorPriceInvalid = "সঠিক মূল্য লিখুন (৳)।",
    errorQuantityRequired = "অনুগ্রহ করে পরিমাণ লিখুন।",
    errorQuantityInvalid = "সঠিক ধনাত্মক পরিমাণ লিখুন।",
    errorInsufficientStock = "পর্যাপ্ত স্টক নেই! উপলব্ধ স্টকের চেয়ে বেশি বিক্রি বা কমানো যাবে না।",
    errorSupplierRequiredForCredit = "বাকিতে ক্রয়ের জন্য একটি সরবরাহকারী নির্বাচন করুন।",
    errorCustomerRequiredForCredit = "বাকিতে বিক্রয়ের জন্য একটি ক্রেতা নির্বাচন করুন।",
    errorDateInvalid = "সঠিক তারিখ নির্বাচন করুন।",
    msgProductAdded = "পণ্য সফলভাবে যোগ হয়েছে",
    msgProductUpdated = "পণ্যের তথ্য আপডেট হয়েছে",
    msgProductDeleted = "পণ্য মুছে ফেলা হয়েছে",
    msgPurchaseRecorded = "ক্রয় সংরক্ষিত ও স্টক বৃদ্ধি পেয়েছে",
    msgSaleRecorded = "বিক্রয় সংরক্ষিত ও স্টক আপডেট হয়েছে",
    msgStockAdjusted = "স্টক সমন্বয় সম্পন্ন হয়েছে",
    msgInsufficientStock = "অপর্যাপ্ত স্টক — লেনদেন সম্পন্ন হয়নি",
    itemsSuffix = "টি পণ্য",
    alertsBadgeSuffix = "টি সতর্কতা"
)

val EnglishInventoryStrings = InventoryStrings(
    screenTitle = "Inventory & Stock",
    dashboardSubtitle = "Products, purchases, sales & valuation",
    tabProducts = "Products",
    tabPurchases = "Purchases",
    tabSales = "Sales",
    inventoryValueLabel = "Inventory Value (at Cost)",
    potentialSalesLabel = "Est. Sales Value",
    totalProductsLabel = "Products",
    lowStockAlertLabel = "Low Stock",
    outOfStockLabel = "Out of Stock",
    inStockLabel = "In Stock",
    filterAll = "All",
    filterLowStock = "Low Stock",
    filterOutOfStock = "Out of Stock",
    searchPlaceholder = "Search product, SKU, or category...",
    addProductAction = "Add Product",
    editProductTitle = "Edit Product",
    addProductTitle = "Add New Product",
    recordPurchaseAction = "Purchase",
    recordSaleAction = "Sell",
    adjustStockAction = "Adjust Stock",
    purchaseTitle = "Record Purchase",
    saleTitle = "Record Sale",
    stockAdjustTitle = "Stock Adjustment",
    productNameLabel = "Product Name *",
    productNamePlaceholder = "e.g. Miniket Rice 25kg",
    skuLabel = "SKU / Code (Optional)",
    skuPlaceholder = "e.g. RICE-025",
    categoryLabel = "Category",
    categoryPlaceholder = "e.g. Grocery, Apparel, Electronics",
    descriptionLabel = "Description (Optional)",
    descriptionPlaceholder = "Short note about this product",
    unitLabel = "Unit",
    purchasePriceLabel = "Purchase Price (৳)",
    sellingPriceLabel = "Selling Price (৳)",
    initialStockLabel = "Initial Stock Qty",
    lowStockThresholdLabel = "Low Stock Alert At",
    currentStockLabel = "Current Stock",
    availableStockLabel = "Available Stock",
    selectProductLabel = "Select Product *",
    selectSupplierLabel = "Select Supplier",
    selectCustomerLabel = "Select Customer",
    noPartyOption = "Walk-in / None",
    quantityLabel = "Quantity *",
    unitCostLabel = "Unit Purchase Price (৳)",
    unitSalePriceLabel = "Unit Selling Price (৳)",
    totalAmountLabel = "Total Amount",
    estimatedCogsLabel = "Cost of Goods Sold (COGS)",
    estimatedProfitLabel = "Estimated Gross Profit",
    paymentMethodLabel = "Payment Method",
    adjustIncreaseLabel = "Increase Stock (+)",
    adjustDecreaseLabel = "Decrease Stock (−)",
    noteLabel = "Note / Reason",
    notePlaceholder = "e.g. Damaged units / Stock count",
    stockValueLabel = "Stock Value",
    profitPerUnitLabel = "Profit / Unit",
    movementHistoryTitle = "Stock Movement History",
    purchaseHistoryTitle = "Purchase History",
    salesHistoryTitle = "Sales History",
    cogsLabel = "COGS",
    grossProfitLabel = "Gross Profit",
    accountingNotePurchaseCash = "Cash/Bank stock purchases are recorded as Cash Outflow (Inventory Asset) — not as an immediate expense while unsold.",
    accountingNotePurchaseCredit = "Credit purchases increase Supplier Payables and stock quantity without cash outflow.",
    accountingNoteSaleCash = "Cash/Bank sales record Sales Revenue and cash inflow while automatically recognizing COGS.",
    accountingNoteSaleCredit = "Credit sales increase Customer Receivables, deduct stock, and recognize Revenue & COGS.",
    emptyProductsTitle = "No products yet",
    emptyProductsSubtitle = "Add your first product to start tracking stock, purchases, and sales.",
    emptyPurchasesTitle = "No purchases recorded",
    emptyPurchasesSubtitle = "Record a product purchase to automatically increase stock.",
    emptySalesTitle = "No sales recorded",
    emptySalesSubtitle = "Record a product sale to deduct stock and calculate profit.",
    emptyMovementsSubtitle = "Purchases, sales, and adjustments will appear here.",
    confirmDeleteProductTitle = "Delete product?",
    confirmDeleteProductBody = "This product and its stock movement history will be removed. Linked cash or party ledger entries remain safe.",
    errorNameRequired = "Please enter a product name.",
    errorProductRequired = "Please select a product.",
    errorPriceInvalid = "Enter a valid price (৳).",
    errorQuantityRequired = "Please enter a quantity.",
    errorQuantityInvalid = "Enter a valid positive quantity.",
    errorInsufficientStock = "Insufficient stock! Quantity exceeds available stock.",
    errorSupplierRequiredForCredit = "Select a supplier for credit purchases.",
    errorCustomerRequiredForCredit = "Select a customer for credit sales.",
    errorDateInvalid = "Please choose a valid date.",
    msgProductAdded = "Product added successfully",
    msgProductUpdated = "Product updated",
    msgProductDeleted = "Product deleted",
    msgPurchaseRecorded = "Purchase recorded & stock increased",
    msgSaleRecorded = "Sale recorded & stock updated",
    msgStockAdjusted = "Stock adjusted successfully",
    msgInsufficientStock = "Insufficient stock — sale prevented",
    itemsSuffix = " items",
    alertsBadgeSuffix = " alerts"
)

val AppStrings.inventory: InventoryStrings
    get() = if (language == AppLanguage.BN) BengaliInventoryStrings else EnglishInventoryStrings

fun productUnitLabel(unit: ProductUnit, language: AppLanguage): String = when (language) {
    AppLanguage.BN -> when (unit) {
        ProductUnit.PIECE -> "পিস"
        ProductUnit.KG -> "কেজি"
        ProductUnit.GRAM -> "গ্রাম"
        ProductUnit.LITER -> "লিটার"
        ProductUnit.BOX -> "বক্স"
        ProductUnit.PACKET -> "প্যাকেট"
        ProductUnit.DOZEN -> "ডজন"
        ProductUnit.METER -> "মিটার"
    }
    AppLanguage.EN -> when (unit) {
        ProductUnit.PIECE -> "Piece"
        ProductUnit.KG -> "Kg"
        ProductUnit.GRAM -> "Gram"
        ProductUnit.LITER -> "Liter"
        ProductUnit.BOX -> "Box"
        ProductUnit.PACKET -> "Packet"
        ProductUnit.DOZEN -> "Dozen"
        ProductUnit.METER -> "Meter"
    }
}

fun stockMovementLabel(type: StockMovementType, language: AppLanguage): String = when (language) {
    AppLanguage.BN -> when (type) {
        StockMovementType.INITIAL_STOCK -> "প্রারম্ভিক স্টক"
        StockMovementType.PURCHASE -> "পণ্য ক্রয়"
        StockMovementType.SALE -> "পণ্য বিক্রয়"
        StockMovementType.ADJUST_IN -> "স্টক বৃদ্ধি (সমন্বয়)"
        StockMovementType.ADJUST_OUT -> "স্টক হ্রাস (সমন্বয়)"
    }
    AppLanguage.EN -> when (type) {
        StockMovementType.INITIAL_STOCK -> "Opening Stock"
        StockMovementType.PURCHASE -> "Purchase"
        StockMovementType.SALE -> "Sale"
        StockMovementType.ADJUST_IN -> "Adjustment (+)"
        StockMovementType.ADJUST_OUT -> "Adjustment (−)"
    }
}

fun inventoryErrorMessage(error: InventoryFormError, strings: InventoryStrings): String = when (error) {
    InventoryFormError.PRODUCT_NAME_REQUIRED -> strings.errorNameRequired
    InventoryFormError.PRODUCT_REQUIRED -> strings.errorProductRequired
    InventoryFormError.PRICE_INVALID -> strings.errorPriceInvalid
    InventoryFormError.QUANTITY_REQUIRED -> strings.errorQuantityRequired
    InventoryFormError.QUANTITY_INVALID -> strings.errorQuantityInvalid
    InventoryFormError.INSUFFICIENT_STOCK -> strings.errorInsufficientStock
    InventoryFormError.SUPPLIER_REQUIRED_FOR_CREDIT -> strings.errorSupplierRequiredForCredit
    InventoryFormError.CUSTOMER_REQUIRED_FOR_CREDIT -> strings.errorCustomerRequiredForCredit
    InventoryFormError.DATE_INVALID -> strings.errorDateInvalid
}

data class QuickPartyStrings(
    val createNewSupplierOption: String,
    val createNewCustomerOption: String,
    val quickCreateSupplierTitle: String,
    val quickCreateCustomerTitle: String,
    val supplierNameLabel: String,
    val customerNameLabel: String,
    val phoneLabel: String,
    val phonePlaceholder: String,
    val nameRequiredError: String,
    val phoneInvalidError: String,
    val duplicateFoundPrefix: String,
    val useExistingAction: String,
    val selectHintSupplier: String,
    val selectHintCustomer: String
)

val BengaliQuickPartyStrings = QuickPartyStrings(
    createNewSupplierOption = "+ নতুন সরবরাহকারী যোগ করুন",
    createNewCustomerOption = "+ নতুন ক্রেতা যোগ করুন",
    quickCreateSupplierTitle = "নতুন সরবরাহকারী",
    quickCreateCustomerTitle = "নতুন ক্রেতা",
    supplierNameLabel = "সরবরাহকারীর নাম *",
    customerNameLabel = "ক্রেতার নাম *",
    phoneLabel = "মোবাইল নম্বর",
    phonePlaceholder = "যেমন: 01711-000000",
    nameRequiredError = "অনুগ্রহ করে নাম লিখুন।",
    phoneInvalidError = "সঠিক মোবাইল নম্বর লিখুন (৬–১৫ ডিজিট)।",
    duplicateFoundPrefix = "ইতিমধ্যে সংরক্ষিত আছে: ",
    useExistingAction = "এটি নির্বাচন করুন",
    selectHintSupplier = "সরবরাহকারী বেছে নিন",
    selectHintCustomer = "ক্রেতা বেছে নিন"
)

val EnglishQuickPartyStrings = QuickPartyStrings(
    createNewSupplierOption = "+ Create New Supplier",
    createNewCustomerOption = "+ Create New Customer",
    quickCreateSupplierTitle = "New Supplier",
    quickCreateCustomerTitle = "New Customer",
    supplierNameLabel = "Supplier Name *",
    customerNameLabel = "Customer Name *",
    phoneLabel = "Phone Number",
    phonePlaceholder = "e.g. 01711-000000",
    nameRequiredError = "Please enter a name.",
    phoneInvalidError = "Enter a valid phone number (6–15 digits).",
    duplicateFoundPrefix = "Already exists: ",
    useExistingAction = "Use Existing",
    selectHintSupplier = "Choose a supplier",
    selectHintCustomer = "Choose a customer"
)

val AppStrings.quickParty: QuickPartyStrings
    get() = if (language == AppLanguage.BN) BengaliQuickPartyStrings else EnglishQuickPartyStrings

data class LowStockStrings(
    val minThresholdRowLabel: String,
    val minThresholdShortPrefix: String,
    val thresholdDisabledLabel: String,
    val lowStockWarningAtThreshold: String,
    val lowStockWarningBelowThreshold: String,
    val outOfStockWarning: String,
    val outOfStockWithMinSuffix: String
)

val BengaliLowStockStrings = LowStockStrings(
    minThresholdRowLabel = "সর্বনিম্ন স্টক সীমা",
    minThresholdShortPrefix = "সর্বনিম্ন:",
    thresholdDisabledLabel = "বন্ধ",
    lowStockWarningAtThreshold = "কম স্টক সতর্কতা: বর্তমান স্টক সর্বনিম্ন সীমায় পৌঁছেছে (%1\$s / সর্বনিম্ন %2\$s)।",
    lowStockWarningBelowThreshold = "কম স্টক সতর্কতা: বর্তমান স্টক সর্বনিম্ন সীমার নিচে (%1\$s / সর্বনিম্ন %2\$s)।",
    outOfStockWarning = "স্টক শেষ: পুনরায় স্টক যোগ করুন।",
    outOfStockWithMinSuffix = " (সর্বনিম্ন %1\$s)"
)

val EnglishLowStockStrings = LowStockStrings(
    minThresholdRowLabel = "Minimum Stock Threshold",
    minThresholdShortPrefix = "Min:",
    thresholdDisabledLabel = "Off",
    lowStockWarningAtThreshold = "Low stock warning: Stock is at minimum threshold (%1\$s / min %2\$s).",
    lowStockWarningBelowThreshold = "Low stock warning: Stock is below minimum threshold (%1\$s / min %2\$s).",
    outOfStockWarning = "Out of stock: Please restock this product.",
    outOfStockWithMinSuffix = " (min %1\$s)"
)

val AppStrings.lowStock: LowStockStrings
    get() = if (language == AppLanguage.BN) BengaliLowStockStrings else EnglishLowStockStrings
