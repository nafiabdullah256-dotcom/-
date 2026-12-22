package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.People
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Quiz
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.AppMode
import com.example.model.AppScreen
import com.example.model.MainTab
import com.example.model.PartyEntryType
import com.example.model.PartyType
import com.example.model.TransactionType
import com.example.ui.components.BusinessRecordDetailSheet
import com.example.ui.components.DeleteConfirmationDialog
import com.example.ui.components.PartyFormSheet
import com.example.ui.components.PartyPaymentSheet
import com.example.ui.components.ProductFormSheet
import com.example.ui.components.ProfileEditSheet
import com.example.ui.components.PurchaseFormSheet
import com.example.ui.components.SaleFormSheet
import com.example.ui.components.StockAdjustmentSheet
import com.example.ui.components.TransactionFormSheet
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.localization.ai
import com.example.ui.localization.cloud
import com.example.ui.localization.inventory
import com.example.ui.localization.profile
import com.example.ui.localization.stringsFor
import com.example.ui.screens.AiAssistantScreen
import com.example.ui.screens.BusinessDashboardScreen
import com.example.ui.screens.DueManagementScreen
import com.example.ui.screens.FinancialReportsScreen
import com.example.ui.screens.InventoryScreen
import com.example.ui.screens.ModuleDetailScreen
import com.example.ui.screens.PartiesScreen
import com.example.ui.screens.PartyDetailScreen
import com.example.ui.screens.ProductDetailScreen
import com.example.ui.screens.ProfileSettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.StudentCurriculumScreen
import com.example.ui.screens.StudentDashboardScreen
import com.example.ui.screens.StudentLessonDetailScreen
import com.example.ui.screens.StudentPracticeScreen
import com.example.ui.screens.StudentQuizScreen
import com.example.ui.screens.StudentWorkshopScreen
import com.example.ui.screens.TransactionsScreen
import com.example.ui.screens.WelcomeScreen
import com.example.ui.theme.ExpenseRose
import com.example.viewmodel.FeedbackMessageType
import com.example.viewmodel.HisabBondhuUiState
import com.example.viewmodel.HisabBondhuViewModel
import com.example.viewmodel.HisabBondhuViewModelFactory

private data class NavDestinationItem(
    val tab: MainTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

@Composable
fun HisabBondhuApp(
    viewModel: HisabBondhuViewModel = viewModel(
        factory = HisabBondhuViewModelFactory(LocalContext.current)
    )
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val appStrings = stringsFor(uiState.language)
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.feedbackMessage, uiState.language) {
        val messageType = uiState.feedbackMessage ?: return@LaunchedEffect
        val text = when (messageType) {
            FeedbackMessageType.INCOME_ADDED -> appStrings.msgIncomeAdded
            FeedbackMessageType.EXPENSE_ADDED -> appStrings.msgExpenseAdded
            FeedbackMessageType.TRANSACTION_UPDATED -> appStrings.msgTransactionUpdated
            FeedbackMessageType.TRANSACTION_DELETED -> appStrings.msgTransactionDeleted
            FeedbackMessageType.CUSTOMER_ADDED -> appStrings.msgCustomerAdded
            FeedbackMessageType.SUPPLIER_ADDED -> appStrings.msgSupplierAdded
            FeedbackMessageType.PARTY_UPDATED -> appStrings.msgPartyUpdated
            FeedbackMessageType.PARTY_DELETED -> appStrings.msgPartyDeleted
            FeedbackMessageType.PAYMENT_RECORDED -> appStrings.msgPaymentRecorded
            FeedbackMessageType.CREDIT_ENTRY_ADDED -> appStrings.msgCreditEntryAdded
            FeedbackMessageType.PARTY_ENTRY_DELETED -> appStrings.msgPartyEntryDeleted
            FeedbackMessageType.CANNOT_DELETE_ENTRY_BELOW_PAYMENTS -> appStrings.msgCannotDeleteEntryBelowPayments
            FeedbackMessageType.PROFILE_UPDATED -> appStrings.profile.msgProfileUpdated
            FeedbackMessageType.PROFILE_PHOTO_UPDATED -> appStrings.profile.msgProfilePhotoUpdated
            FeedbackMessageType.PROFILE_PHOTO_REMOVED -> appStrings.profile.msgProfilePhotoRemoved
            FeedbackMessageType.PROFILE_PHOTO_FAILED -> appStrings.profile.msgProfilePhotoFailed
            FeedbackMessageType.PROFILE_AVATAR_UPDATED -> appStrings.profile.msgAvatarUpdated
            FeedbackMessageType.PRODUCT_ADDED -> appStrings.inventory.msgProductAdded
            FeedbackMessageType.PRODUCT_UPDATED -> appStrings.inventory.msgProductUpdated
            FeedbackMessageType.PRODUCT_DELETED -> appStrings.inventory.msgProductDeleted
            FeedbackMessageType.PURCHASE_RECORDED -> appStrings.inventory.msgPurchaseRecorded
            FeedbackMessageType.SALE_RECORDED -> appStrings.inventory.msgSaleRecorded
            FeedbackMessageType.STOCK_ADJUSTED -> appStrings.inventory.msgStockAdjusted
            FeedbackMessageType.INSUFFICIENT_STOCK -> appStrings.inventory.msgInsufficientStock
            FeedbackMessageType.CLOUD_SIGN_IN_SUCCESS -> appStrings.cloud.msgSignInSuccess
            FeedbackMessageType.CLOUD_SIGN_OUT_SUCCESS -> appStrings.cloud.msgSignOutSuccess
            FeedbackMessageType.CLOUD_SYNC_SUCCESS -> appStrings.cloud.msgSyncSuccess
            FeedbackMessageType.AI_CHAT_CLEARED -> appStrings.ai.clearedSnackbar
        }
        snackbarHostState.showSnackbar(text)
        viewModel.consumeFeedbackMessage()
    }

    CompositionLocalProvider(
        LocalAppStrings provides appStrings,
        LocalAppLanguage provides uiState.language
    ) {
        BackHandler(
            enabled = uiState.currentScreen == AppScreen.Main ||
                uiState.currentScreen is AppScreen.ModuleDetail ||
                uiState.currentScreen is AppScreen.PartyDetail ||
                uiState.currentScreen is AppScreen.DueManagement ||
                uiState.currentScreen is AppScreen.FinancialReports ||
                uiState.currentScreen is AppScreen.Inventory ||
                uiState.currentScreen is AppScreen.ProductDetail ||
                uiState.currentScreen is AppScreen.AiAssistant ||
                uiState.currentScreen is AppScreen.StudentCurriculum ||
                uiState.currentScreen is AppScreen.StudentLessonDetail ||
                uiState.currentScreen is AppScreen.StudentWorkshop ||
                uiState.currentScreen is AppScreen.StudentQuiz ||
                uiState.selectedRecord != null ||
                uiState.formState != null ||
                uiState.pendingDeleteRecord != null ||
                uiState.partyFormState != null ||
                uiState.profileFormState != null ||
                uiState.partyPaymentFormState != null ||
                uiState.pendingDeleteParty != null ||
                uiState.pendingDeletePartyEntry != null ||
                uiState.productFormState != null ||
                uiState.purchaseFormState != null ||
                uiState.saleFormState != null ||
                uiState.stockAdjustmentFormState != null ||
                uiState.pendingDeleteProduct != null
        ) {
            viewModel.navigateBack()
        }

        AnimatedContent(
            targetState = uiState.currentScreen,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "root_screen_transition"
        ) { screen ->
            when (screen) {
                is AppScreen.Splash -> {
                    SplashScreen(onFinished = viewModel::finishSplash)
                }

                is AppScreen.Welcome -> {
                    WelcomeScreen(
                        language = uiState.language,
                        onToggleLanguage = viewModel::toggleLanguage,
                        onSelectMode = viewModel::selectModeAndEnter
                    )
                }

                is AppScreen.ModuleDetail -> {
                    ModuleDetailScreen(
                        moduleId = screen.moduleId,
                        revealedExerciseIds = uiState.revealedExerciseIds,
                        onToggleAnswer = viewModel::toggleExerciseAnswer,
                        onBack = viewModel::navigateBack
                    )
                }

                is AppScreen.StudentCurriculum -> {
                    val sState = uiState.studentState
                    StudentCurriculumScreen(
                        searchQuery = sState.curriculumSearchQuery,
                        activeLevel = sState.activeCurriculumLevel,
                        difficultyFilter = sState.curriculumDifficultyFilter,
                        completedLessonIds = sState.progress.completedLessonIds,
                        onSearchChange = viewModel::updateCurriculumSearch,
                        onSelectLevel = viewModel::selectCurriculumLevelFilter,
                        onSelectDifficulty = viewModel::selectCurriculumDifficultyFilter,
                        onLessonClick = viewModel::openStudentLesson,
                        onBack = viewModel::navigateBack
                    )
                }

                is AppScreen.StudentLessonDetail -> {
                    val sState = uiState.studentState
                    StudentLessonDetailScreen(
                        lessonId = screen.lessonId,
                        isCompleted = screen.lessonId in sState.progress.completedLessonIds,
                        onToggleComplete = viewModel::toggleLessonCompleted,
                        onOpenLesson = viewModel::openStudentLesson,
                        onTakeChapterQuiz = viewModel::openStudentChapterQuiz,
                        onAskAiTutor = viewModel::askAiTutorAboutTopic,
                        onBack = viewModel::navigateBack
                    )
                }

                is AppScreen.StudentWorkshop -> {
                    val sState = uiState.studentState
                    StudentWorkshopScreen(
                        activeTab = sState.activeWorkshopTab,
                        practiceEntries = sState.practiceEntries,
                        onSelectTab = viewModel::selectWorkshopTab,
                        onSaveEntry = viewModel::savePracticeJournalEntry,
                        onDeleteEntry = viewModel::deletePracticeJournalEntry,
                        onLoadSampleCycle = viewModel::loadSampleWorkshopCycle,
                        onClearEntries = viewModel::clearPracticeWorkshop,
                        onBack = viewModel::navigateBack
                    )
                }

                is AppScreen.StudentQuiz -> {
                    val sState = uiState.studentState
                    StudentQuizScreen(
                        activeLevel = sState.activeQuizLevel,
                        activeChapterId = sState.activeQuizChapterId,
                        difficultyFilter = sState.quizDifficultyFilter,
                        typeFilter = sState.quizTypeFilter,
                        quizHistory = sState.progress.quizAttempts,
                        onSelectLevel = viewModel::selectQuizLevelFilter,
                        onSelectChapter = viewModel::selectQuizChapterFilter,
                        onSelectDifficulty = viewModel::selectQuizDifficultyFilter,
                        onSelectType = viewModel::selectQuizTypeFilter,
                        onSaveAttempt = viewModel::saveQuizAttempt,
                        onAskAiTutor = viewModel::askAiTutorAboutTopic,
                        onBack = viewModel::navigateBack
                    )
                }

                is AppScreen.DueManagement -> {
                    DueManagementScreen(
                        overview = uiState.dueOverview,
                        activeTab = uiState.dueManagementTab,
                        filterState = uiState.dueFilterState,
                        onBack = viewModel::navigateBack,
                        onTabSelected = viewModel::selectDueManagementTab,
                        onPartyScopeChange = viewModel::updateDuePartyScope,
                        onStatusFilterChange = viewModel::updateDueStatusFilter,
                        onDateFilterChange = viewModel::updateDueDateFilter,
                        onSearchQueryChange = viewModel::updateDueSearchQuery,
                        onResetFilters = viewModel::resetDueFilters,
                        onOpenParty = { partyId -> viewModel.openPartyDetail(partyId, fromDueManagement = true) },
                        onRecordPaymentForItem = viewModel::openPaymentForDueItem,
                        snackbarHostState = snackbarHostState
                    )
                }

                is AppScreen.FinancialReports -> {
                    FinancialReportsScreen(
                        bundle = uiState.financialReportsBundle,
                        filterState = uiState.reportFilterState,
                        onBack = viewModel::navigateBack,
                        onTabSelected = viewModel::selectReportTab,
                        onDateRangeChange = viewModel::updateReportDateRange,
                        onDailyDateChange = viewModel::updateReportDailyDate,
                        onShiftMonth = viewModel::shiftReportMonth,
                        onRecordClick = viewModel::openRecordDetail,
                        onOpenParty = { partyId -> viewModel.openPartyDetail(partyId, fromFinancialReports = true) }
                    )
                }

                is AppScreen.AiAssistant -> {
                    AiAssistantScreen(
                        mode = uiState.selectedMode,
                        aiState = uiState.aiState,
                        onBack = viewModel::navigateBack,
                        onInputChange = viewModel::updateAiInput,
                        onSendPrompt = viewModel::sendAiPrompt,
                        onRetry = viewModel::retryLastAiPrompt,
                        onClearChat = viewModel::clearAiChat,
                        snackbarHostState = snackbarHostState
                    )
                }

                is AppScreen.Inventory -> {
                    InventoryScreen(
                        products = uiState.products,
                        purchases = uiState.inventoryPurchases,
                        sales = uiState.inventorySales,
                        summary = uiState.inventorySummary,
                        activeTab = uiState.inventoryTab,
                        productFilter = uiState.inventoryProductFilter,
                        searchQuery = uiState.inventorySearchQuery,
                        snackbarHostState = snackbarHostState,
                        onBack = viewModel::navigateBack,
                        onTabSelected = viewModel::selectInventoryTab,
                        onFilterSelected = viewModel::selectInventoryProductFilter,
                        onSearchChange = viewModel::updateInventorySearchQuery,
                        onAddProduct = viewModel::openAddProductForm,
                        onOpenProduct = { product -> viewModel.openProductDetail(product.id) },
                        onQuickPurchase = viewModel::openPurchaseForm,
                        onQuickSale = viewModel::openSaleForm
                    )
                }

                is AppScreen.ProductDetail -> {
                    val product = uiState.products.firstOrNull { it.id == screen.productId }
                    if (product != null) {
                        val productMovements = remember(uiState.stockMovements, product.id) {
                            uiState.stockMovements.filter { it.productId == product.id }
                        }
                        ProductDetailScreen(
                            product = product,
                            movements = productMovements,
                            snackbarHostState = snackbarHostState,
                            onBack = viewModel::navigateBack,
                            onEdit = { viewModel.openEditProductForm(product) },
                            onDelete = { viewModel.requestDeleteProduct(product) },
                            onPurchase = { viewModel.openPurchaseForm(product) },
                            onSale = { viewModel.openSaleForm(product) },
                            onAdjustStock = { viewModel.openStockAdjustmentForm(product) }
                        )
                    } else if (uiState.isProductsLoaded) {
                        LaunchedEffect(screen.productId) {
                            viewModel.navigateBack()
                        }
                    }
                }

                is AppScreen.PartyDetail -> {
                    val party = uiState.parties.firstOrNull { it.id == screen.partyId }
                    if (party != null) {
                        val entries = uiState.partyTransactions.filter { it.partyId == party.id }
                        val dueMap = remember(uiState.dueOverview.items, party.id) {
                            uiState.dueOverview.items
                                .filter { it.partyId == party.id }
                                .associateBy { it.entryId }
                        }
                        PartyDetailScreen(
                            party = party,
                            entries = entries,
                            onBack = viewModel::navigateBack,
                            onEditParty = { viewModel.openEditPartyForm(party) },
                            onDeleteParty = { viewModel.requestDeleteParty(party) },
                            onRecordPayment = {
                                val paymentType = if (party.type == PartyType.CUSTOMER) {
                                    PartyEntryType.PAYMENT_RECEIVED
                                } else {
                                    PartyEntryType.PAYMENT_MADE
                                }
                                viewModel.openPartyPaymentForm(party, paymentType)
                            },
                            onAddCreditDue = {
                                val creditType = if (party.type == PartyType.CUSTOMER) {
                                    PartyEntryType.CREDIT_SALE
                                } else {
                                    PartyEntryType.CREDIT_PURCHASE
                                }
                                viewModel.openPartyPaymentForm(party, creditType)
                            },
                            onDeleteEntry = viewModel::requestDeletePartyEntry,
                            snackbarHostState = snackbarHostState,
                            dueItemsByEntryId = dueMap
                        )
                    } else if (uiState.isPartiesLoaded) {
                        LaunchedEffect(screen.partyId) {
                            viewModel.navigateBack()
                        }
                    }
                }

                is AppScreen.Main -> {
                    MainWorkspaceScaffold(
                        uiState = uiState,
                        snackbarHostState = snackbarHostState,
                        viewModel = viewModel
                    )
                }
            }
        }

        // Income/Expense sheets & dialogs
        uiState.selectedRecord?.let { record ->
            BusinessRecordDetailSheet(
                record = record,
                onEdit = { viewModel.openEditTransactionForm(record) },
                onDelete = { viewModel.requestDeleteRecord(record) },
                onDismiss = viewModel::dismissRecordDetail
            )
        }

        uiState.formState?.let { form ->
            TransactionFormSheet(
                formState = form,
                onTypeChange = viewModel::updateFormType,
                onAmountChange = viewModel::updateFormAmount,
                onCategoryChange = viewModel::updateFormCategory,
                onDateChange = viewModel::updateFormDate,
                onDescriptionChange = viewModel::updateFormDescription,
                onPartyNameChange = viewModel::updateFormPartyName,
                onPaymentMethodChange = viewModel::updateFormPaymentMethod,
                onSave = viewModel::submitTransactionForm,
                onDismiss = viewModel::closeTransactionForm,
                isSaving = uiState.isSavingTransaction
            )
        }

        uiState.pendingDeleteRecord?.let { record ->
            DeleteConfirmationDialog(
                record = record,
                onConfirm = viewModel::confirmDeleteRecord,
                onDismiss = viewModel::dismissDeleteDialog
            )
        }

        // Customer/Supplier sheets & dialogs
        uiState.partyFormState?.let { form ->
            PartyFormSheet(
                formState = form,
                onNameChange = viewModel::updatePartyFormName,
                onPhoneChange = viewModel::updatePartyFormPhone,
                onOpeningBalanceChange = viewModel::updatePartyFormOpeningBalance,
                onSave = viewModel::submitPartyForm,
                onDismiss = viewModel::closePartyForm,
                onOpeningDueDateChange = viewModel::updatePartyFormOpeningDueDate
            )
        }

        uiState.partyPaymentFormState?.let { form ->
            PartyPaymentSheet(
                formState = form,
                onAmountChange = viewModel::updatePartyPaymentAmount,
                onDateChange = viewModel::updatePartyPaymentDate,
                onNoteChange = viewModel::updatePartyPaymentNote,
                onAlsoRecordCashChange = viewModel::updatePartyPaymentAlsoCash,
                onSave = viewModel::submitPartyPaymentForm,
                onDismiss = viewModel::closePartyPaymentForm,
                onDueDateChange = viewModel::updatePartyPaymentDueDate
            )
        }

        uiState.profileFormState?.let { form ->
            ProfileEditSheet(
                formState = form,
                onPersonalNameChange = viewModel::updateProfilePersonalName,
                onBusinessTypeChange = viewModel::updateProfileBusinessType,
                onBusinessNameChange = viewModel::updateProfileBusinessName,
                onBusinessAddressChange = viewModel::updateProfileBusinessAddress,
                onSave = viewModel::submitProfileForm,
                onDismiss = viewModel::closeProfileForm
            )
        }

        uiState.pendingDeleteParty?.let { party ->
            AlertDialog(
                onDismissRequest = viewModel::dismissDeletePartyDialog,
                containerColor = MaterialTheme.colorScheme.surface,
                title = { Text(appStrings.confirmDeletePartyTitle) },
                text = { Text("${party.name}\n\n${appStrings.confirmDeletePartyBody}") },
                confirmButton = {
                    Button(
                        onClick = viewModel::confirmDeleteParty,
                        colors = ButtonDefaults.buttonColors(containerColor = ExpenseRose, contentColor = Color.White),
                        modifier = Modifier.testTag("confirm_delete_party_button")
                    ) {
                        Text(appStrings.deleteAction)
                    }
                },
                dismissButton = {
                    TextButton(onClick = viewModel::dismissDeletePartyDialog) {
                        Text(appStrings.cancelAction)
                    }
                }
            )
        }

        uiState.pendingDeletePartyEntry?.let { entry ->
            AlertDialog(
                onDismissRequest = viewModel::dismissDeletePartyEntryDialog,
                containerColor = MaterialTheme.colorScheme.surface,
                title = { Text(appStrings.confirmDeleteEntryTitle) },
                text = {
                    Text(
                        if (entry.cashTransactionId != null) {
                            appStrings.confirmDeleteSyncedEntryBody
                        } else {
                            appStrings.confirmDeleteEntryBody
                        }
                    )
                },
                confirmButton = {
                    Button(
                        onClick = viewModel::confirmDeletePartyEntry,
                        colors = ButtonDefaults.buttonColors(containerColor = ExpenseRose, contentColor = Color.White),
                        modifier = Modifier.testTag("confirm_delete_party_entry_button")
                    ) {
                        Text(appStrings.deleteAction)
                    }
                },
                dismissButton = {
                    TextButton(onClick = viewModel::dismissDeletePartyEntryDialog) {
                        Text(appStrings.cancelAction)
                    }
                }
            )
        }

        // Phase 06: Inventory sheets & delete dialog
        uiState.productFormState?.let { form ->
            ProductFormSheet(
                formState = form,
                isSaving = uiState.isSavingInventory,
                onUpdate = viewModel::updateProductFormState,
                onSave = viewModel::submitProductForm,
                onDismiss = viewModel::closeProductForm
            )
        }

        uiState.purchaseFormState?.let { form ->
            val suppliers = remember(uiState.parties) {
                uiState.parties.filter { it.type == PartyType.SUPPLIER }
            }
            PurchaseFormSheet(
                formState = form,
                products = uiState.products,
                suppliers = suppliers,
                isSaving = uiState.isSavingInventory,
                onUpdate = viewModel::updatePurchaseFormState,
                onSave = viewModel::submitPurchaseForm,
                onDismiss = viewModel::closePurchaseForm,
                onQuickCreateSupplier = { name, phone, onResult ->
                    viewModel.quickCreatePartyForInventory(PartyType.SUPPLIER, name, phone, onResult)
                }
            )
        }

        uiState.saleFormState?.let { form ->
            val customers = remember(uiState.parties) {
                uiState.parties.filter { it.type == PartyType.CUSTOMER }
            }
            SaleFormSheet(
                formState = form,
                products = uiState.products,
                customers = customers,
                isSaving = uiState.isSavingInventory,
                onUpdate = viewModel::updateSaleFormState,
                onSave = viewModel::submitSaleForm,
                onDismiss = viewModel::closeSaleForm,
                onQuickCreateCustomer = { name, phone, onResult ->
                    viewModel.quickCreatePartyForInventory(PartyType.CUSTOMER, name, phone, onResult)
                }
            )
        }

        uiState.stockAdjustmentFormState?.let { form ->
            StockAdjustmentSheet(
                formState = form,
                isSaving = uiState.isSavingInventory,
                onUpdate = viewModel::updateStockAdjustmentFormState,
                onSave = viewModel::submitStockAdjustmentForm,
                onDismiss = viewModel::closeStockAdjustmentForm
            )
        }

        uiState.pendingDeleteProduct?.let { product ->
            AlertDialog(
                onDismissRequest = viewModel::dismissDeleteProductDialog,
                containerColor = MaterialTheme.colorScheme.surface,
                title = { Text(appStrings.inventory.confirmDeleteProductTitle) },
                text = { Text("${product.name}\n\n${appStrings.inventory.confirmDeleteProductBody}") },
                confirmButton = {
                    Button(
                        onClick = viewModel::confirmDeleteProduct,
                        colors = ButtonDefaults.buttonColors(containerColor = ExpenseRose, contentColor = Color.White),
                        modifier = Modifier.testTag("confirm_delete_product_button")
                    ) {
                        Text(appStrings.deleteAction)
                    }
                },
                dismissButton = {
                    TextButton(onClick = viewModel::dismissDeleteProductDialog) {
                        Text(appStrings.cancelAction)
                    }
                }
            )
        }
    }
}

@Composable
private fun MainWorkspaceScaffold(
    uiState: HisabBondhuUiState,
    snackbarHostState: SnackbarHostState,
    viewModel: HisabBondhuViewModel
) {
    val strings = LocalAppStrings.current

    val navItems = if (uiState.selectedMode == AppMode.BUSINESS) {
        listOf(
            NavDestinationItem(
                tab = MainTab.DASHBOARD,
                label = strings.navBusiness,
                selectedIcon = Icons.Rounded.Storefront,
                unselectedIcon = Icons.Outlined.Storefront,
                testTag = "nav_tab_dashboard"
            ),
            NavDestinationItem(
                tab = MainTab.ACTIVITY,
                label = strings.navTransactions,
                selectedIcon = Icons.Rounded.ReceiptLong,
                unselectedIcon = Icons.Outlined.ReceiptLong,
                testTag = "nav_tab_activity"
            ),
            NavDestinationItem(
                tab = MainTab.PARTIES,
                label = strings.navParties,
                selectedIcon = Icons.Rounded.People,
                unselectedIcon = Icons.Outlined.People,
                testTag = "nav_tab_parties"
            ),
            NavDestinationItem(
                tab = MainTab.PROFILE,
                label = strings.navProfile,
                selectedIcon = Icons.Rounded.Person,
                unselectedIcon = Icons.Outlined.Person,
                testTag = "nav_tab_profile"
            )
        )
    } else {
        listOf(
            NavDestinationItem(
                tab = MainTab.DASHBOARD,
                label = strings.navStudy,
                selectedIcon = Icons.Rounded.MenuBook,
                unselectedIcon = Icons.Outlined.MenuBook,
                testTag = "nav_tab_dashboard"
            ),
            NavDestinationItem(
                tab = MainTab.ACTIVITY,
                label = strings.navPractice,
                selectedIcon = Icons.Rounded.Quiz,
                unselectedIcon = Icons.Outlined.Quiz,
                testTag = "nav_tab_activity"
            ),
            NavDestinationItem(
                tab = MainTab.PROFILE,
                label = strings.navProfile,
                selectedIcon = Icons.Rounded.Person,
                unselectedIcon = Icons.Outlined.Person,
                testTag = "nav_tab_profile"
            )
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        if (useNavRail) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
                    .windowInsetsPadding(WindowInsets.statusBars)
            ) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxHeight()
                        .windowInsetsPadding(WindowInsets.navigationBars)
                ) {
                    navItems.forEach { item ->
                        val selected = uiState.activeTab == item.tab
                        NavigationRailItem(
                            selected = selected,
                            onClick = { viewModel.selectTab(item.tab) },
                            icon = {
                                Icon(
                                    imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                    contentDescription = item.label
                                )
                            },
                            label = {
                                Text(
                                    text = item.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier.testTag(item.testTag)
                        )
                    }
                }

                VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                Scaffold(
                    modifier = Modifier.weight(1f),
                    containerColor = MaterialTheme.colorScheme.background,
                    snackbarHost = { SnackbarHost(snackbarHostState) }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        MainTabContent(uiState = uiState, viewModel = viewModel)
                    }
                }
            }
        } else {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.statusBars,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    Box {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 0.dp,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            navItems.forEach { item ->
                                val selected = uiState.activeTab == item.tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(item.tab) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = item.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag(item.testTag)
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    MainTabContent(uiState = uiState, viewModel = viewModel)
                }
            }
        }
    }
}

@Composable
private fun MainTabContent(
    uiState: HisabBondhuUiState,
    viewModel: HisabBondhuViewModel
) {
    AnimatedContent(
        targetState = Pair(uiState.selectedMode, uiState.activeTab),
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "main_tab_transition"
    ) { (mode, tab) ->
        when (tab) {
            MainTab.DASHBOARD -> {
                if (mode == AppMode.BUSINESS) {
                    BusinessDashboardScreen(
                        records = uiState.businessRecords,
                        summary = uiState.financialSummary,
                        partySummary = uiState.partySummary,
                        onAddIncome = { viewModel.openAddTransactionForm(TransactionType.INCOME) },
                        onAddExpense = { viewModel.openAddTransactionForm(TransactionType.EXPENSE) },
                        onRecordClick = viewModel::openRecordDetail,
                        onSeeAllTransactions = { viewModel.selectTab(MainTab.ACTIVITY) },
                        onOpenParties = { type -> viewModel.openPartiesTab(type) },
                        onSwitchToStudentMode = { viewModel.switchMode(AppMode.STUDENT) },
                        onOpenDueManager = { viewModel.openDueManagement() },
                        overduePaisa = uiState.dueOverview.summary.totalOverduePaisa,
                        onOpenReports = { viewModel.openFinancialReports() },
                        netProfitLossPaisa = uiState.financialReportsBundle.overview.netProfitLossPaisa,
                        onOpenInventory = { viewModel.openInventory() },
                        inventorySummary = uiState.inventorySummary,
                        userProfile = uiState.userProfile,
                        onOpenAiAssistant = viewModel::openAiAssistant
                    )
                } else {
                    StudentDashboardScreen(
                        onModuleClick = viewModel::openStudentModule,
                        onSwitchToBusinessMode = { viewModel.switchMode(AppMode.BUSINESS) },
                        userProfile = uiState.userProfile,
                        onOpenAiAssistant = viewModel::openAiAssistant,
                        studentState = uiState.studentState,
                        onOpenCurriculum = viewModel::openStudentCurriculum,
                        onOpenLesson = viewModel::openStudentLesson,
                        onOpenWorkshop = viewModel::openStudentWorkshop,
                        onOpenQuiz = viewModel::openStudentQuiz
                    )
                }
            }

            MainTab.ACTIVITY -> {
                if (mode == AppMode.BUSINESS) {
                    TransactionsScreen(
                        records = uiState.businessRecords,
                        activeFilter = uiState.transactionFilter,
                        onFilterSelected = viewModel::setTransactionFilter,
                        onRecordClick = viewModel::openRecordDetail,
                        onAddIncome = { viewModel.openAddTransactionForm(TransactionType.INCOME) },
                        onAddExpense = { viewModel.openAddTransactionForm(TransactionType.EXPENSE) }
                    )
                } else {
                    StudentPracticeScreen(
                        revealedExerciseIds = uiState.revealedExerciseIds,
                        onToggleAnswer = viewModel::toggleExerciseAnswer,
                        onOpenWorkshop = { viewModel.openStudentWorkshop() },
                        onOpenQuiz = { viewModel.openStudentQuiz() }
                    )
                }
            }

            MainTab.PARTIES -> {
                if (mode == AppMode.BUSINESS) {
                    PartiesScreen(
                        parties = uiState.parties,
                        summary = uiState.partySummary,
                        activeTab = uiState.activePartyTab,
                        searchQuery = uiState.partySearchQuery,
                        onTabSelected = viewModel::selectPartyTab,
                        onSearchQueryChange = viewModel::updatePartySearchQuery,
                        onAddParty = viewModel::openAddPartyForm,
                        onPartyClick = { party -> viewModel.openPartyDetail(party.id) },
                        onOpenDueManager = { viewModel.openDueManagement() },
                        overduePaisa = uiState.dueOverview.summary.totalOverduePaisa,
                        overdueCount = uiState.dueOverview.summary.overdueCount
                    )
                } else {
                    StudentDashboardScreen(
                        onModuleClick = viewModel::openStudentModule,
                        onSwitchToBusinessMode = { viewModel.switchMode(AppMode.BUSINESS) },
                        userProfile = uiState.userProfile,
                        onOpenAiAssistant = viewModel::openAiAssistant,
                        studentState = uiState.studentState,
                        onOpenCurriculum = viewModel::openStudentCurriculum,
                        onOpenLesson = viewModel::openStudentLesson,
                        onOpenWorkshop = viewModel::openStudentWorkshop,
                        onOpenQuiz = viewModel::openStudentQuiz
                    )
                }
            }

            MainTab.PROFILE -> {
                val context = LocalContext.current
                ProfileSettingsScreen(
                    language = uiState.language,
                    selectedMode = uiState.selectedMode,
                    userProfile = uiState.userProfile,
                    onLanguageSelected = viewModel::setLanguage,
                    onModeSelected = viewModel::switchMode,
                    onEditProfile = viewModel::openEditProfileForm,
                    onUpdateProfileField = viewModel::updateProfileField,
                    onProfileImagePicked = viewModel::onProfileImagePicked,
                    onRemoveProfileImage = viewModel::removeProfileImage,
                    onSelectDefaultAvatar = viewModel::setDefaultAvatar,
                    onReturnToWelcome = viewModel::navigateToWelcome,
                    cloudSyncState = uiState.cloudSyncState,
                    onGoogleSignInClick = { viewModel.signInWithGoogle(context) },
                    onGoogleSignOutClick = { viewModel.signOutFromGoogle(context) },
                    onSyncNowClick = { viewModel.syncCloudNow(allowOwnerRebind = false, showSuccessSnackbar = true) },
                    onMergeAccountClick = { viewModel.syncCloudNow(allowOwnerRebind = true, showSuccessSnackbar = true) }
                )
            }
        }
    }
}
