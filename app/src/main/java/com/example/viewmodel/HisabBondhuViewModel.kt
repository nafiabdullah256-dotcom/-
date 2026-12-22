package com.example.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.CreationExtras
import com.example.data.ai.AiAssistantRepository
import com.example.data.ai.AiAssistantUiState
import com.example.data.ai.AiErrorClassifier
import com.example.data.ai.AiErrorKind
import com.example.data.ai.AiFinancialContextBuilder
import com.example.data.ai.AiServiceException
import com.example.data.cloud.CloudSyncRepository
import com.example.data.cloud.CloudSyncState
import com.example.data.cloud.GoogleAuthManager
import com.example.data.cloud.GoogleSignInResult
import com.example.data.cloud.NetworkMonitor
import com.example.data.cloud.SyncErrorKind
import com.example.data.cloud.SyncStatus
import com.example.data.cloud.isFirestoreOfflineError
import com.example.data.cloud.isFirestorePermissionDenied
import com.example.data.cloud.isFirestoreQuotaExceeded
import com.example.data.local.HisabDatabase
import com.example.data.local.InventoryRepository
import com.example.data.local.PartyRepository
import com.example.data.local.QuickCreatePartyResult
import com.example.data.local.TransactionRepository
import com.example.data.local.UserProfileRepository
import com.example.domain.AdjustmentValidationResult
import com.example.domain.CurrencyUtils
import com.example.domain.DueManagementCalculator
import com.example.domain.FinancialReportsCalculator
import com.example.domain.InventoryCalculator
import com.example.domain.PartyBalanceCalculator
import com.example.domain.PartyPaymentValidationResult
import com.example.domain.PartyValidationResult
import com.example.domain.PartyValidator
import com.example.domain.ProductValidationResult
import com.example.domain.PurchaseValidationResult
import com.example.domain.SaleValidationResult
import com.example.domain.TransactionValidator
import com.example.domain.ValidationResult
import com.example.model.AppLanguage
import com.example.model.AppMode
import com.example.model.AppScreen
import com.example.model.BusinessCategories
import com.example.model.BusinessRecord
import com.example.model.DefaultAvatar
import com.example.model.DueDateFilter
import com.example.model.DueFilterState
import com.example.model.DueItem
import com.example.model.DueManagementTab
import com.example.model.DueOverview
import com.example.model.DuePartyScope
import com.example.model.DueStatusFilter
import com.example.model.FinancialReportsBundle
import com.example.model.FinancialSummary
import com.example.model.InventoryFormError
import com.example.model.InventoryOperationResult
import com.example.model.InventoryProductFilter
import com.example.model.InventoryPurchaseRecord
import com.example.model.InventorySaleRecord
import com.example.model.InventorySummary
import com.example.model.InventoryTab
import com.example.model.MainTab
import com.example.model.PartyEntryType
import com.example.model.PartyFormState
import com.example.model.PartyPaymentFormState
import com.example.model.PartyRecord
import com.example.model.PartySummary
import com.example.model.PartyTransaction
import com.example.model.PartyType
import com.example.model.PaymentMethod
import com.example.model.ProductFormState
import com.example.model.ProductRecord
import com.example.model.ProfileFieldType
import com.example.model.ProfileFormError
import com.example.model.ProfileFormState
import com.example.model.PurchaseFormState
import com.example.model.ReportDateRange
import com.example.model.ReportFilterState
import com.example.model.ReportTab
import com.example.model.SaleFormState
import com.example.model.StockAdjustmentFormState
import com.example.model.StockMovementRecord
import com.example.data.student.StudentLearningRepository
import com.example.model.CurriculumLevel
import com.example.model.DifficultyTier
import com.example.model.PracticeJournalEntry
import com.example.model.QuizQuestionType
import com.example.model.StudentLearningUiState
import com.example.model.StudentModuleId
import com.example.model.TransactionFilter
import com.example.model.TransactionFormState
import com.example.model.TransactionType
import com.example.model.UserProfile
import com.example.model.WorkshopTab
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class FeedbackMessageType {
    INCOME_ADDED,
    EXPENSE_ADDED,
    TRANSACTION_UPDATED,
    TRANSACTION_DELETED,
    CUSTOMER_ADDED,
    SUPPLIER_ADDED,
    PARTY_UPDATED,
    PARTY_DELETED,
    PAYMENT_RECORDED,
    CREDIT_ENTRY_ADDED,
    PARTY_ENTRY_DELETED,
    CANNOT_DELETE_ENTRY_BELOW_PAYMENTS,
    PROFILE_UPDATED,
    PROFILE_PHOTO_UPDATED,
    PROFILE_PHOTO_REMOVED,
    PROFILE_PHOTO_FAILED,
    PROFILE_AVATAR_UPDATED,
    PRODUCT_ADDED,
    PRODUCT_UPDATED,
    PRODUCT_DELETED,
    PURCHASE_RECORDED,
    SALE_RECORDED,
    STOCK_ADJUSTED,
    INSUFFICIENT_STOCK,
    CLOUD_SIGN_IN_SUCCESS,
    CLOUD_SIGN_OUT_SUCCESS,
    CLOUD_SYNC_SUCCESS,
    AI_CHAT_CLEARED
}

data class HisabBondhuUiState(
    val currentScreen: AppScreen = AppScreen.Splash,
    val selectedMode: AppMode = AppMode.BUSINESS,
    val activeTab: MainTab = MainTab.DASHBOARD,
    val language: AppLanguage = AppLanguage.BN,
    val transactionFilter: TransactionFilter = TransactionFilter.ALL,
    val businessRecords: List<BusinessRecord> = emptyList(),
    val financialSummary: FinancialSummary = FinancialSummary(),
    val isRecordsLoaded: Boolean = false,
    val selectedRecord: BusinessRecord? = null,
    val formState: TransactionFormState? = null,
    val isSavingTransaction: Boolean = false,
    val pendingDeleteRecord: BusinessRecord? = null,
    // Customer & Supplier Management state
    val activePartyTab: PartyType = PartyType.CUSTOMER,
    val partySearchQuery: String = "",
    val parties: List<PartyRecord> = emptyList(),
    val partyTransactions: List<PartyTransaction> = emptyList(),
    val isPartiesLoaded: Boolean = false,
    val partySummary: PartySummary = PartySummary(),
    val partyFormState: PartyFormState? = null,
    val partyPaymentFormState: PartyPaymentFormState? = null,
    val pendingDeleteParty: PartyRecord? = null,
    val pendingDeletePartyEntry: PartyTransaction? = null,
    // Phase 04: Due Management state
    val dueOverview: DueOverview = DueOverview(),
    val dueManagementTab: DueManagementTab = DueManagementTab.TRACKER,
    val dueFilterState: DueFilterState = DueFilterState(),
    val returnToDueManagement: Boolean = false,
    // Phase 05: Financial Reports state
    val reportFilterState: ReportFilterState = ReportFilterState(),
    val financialReportsBundle: FinancialReportsBundle = FinancialReportsBundle(),
    val returnToFinancialReports: Boolean = false,
    // Phase 06: Inventory Management state
    val products: List<ProductRecord> = emptyList(),
    val inventoryPurchases: List<InventoryPurchaseRecord> = emptyList(),
    val inventorySales: List<InventorySaleRecord> = emptyList(),
    val stockMovements: List<StockMovementRecord> = emptyList(),
    val inventorySummary: InventorySummary = InventorySummary(),
    val inventoryTab: InventoryTab = InventoryTab.PRODUCTS,
    val inventoryProductFilter: InventoryProductFilter = InventoryProductFilter.ALL,
    val inventorySearchQuery: String = "",
    val productFormState: ProductFormState? = null,
    val purchaseFormState: PurchaseFormState? = null,
    val saleFormState: SaleFormState? = null,
    val stockAdjustmentFormState: StockAdjustmentFormState? = null,
    val pendingDeleteProduct: ProductRecord? = null,
    val isSavingInventory: Boolean = false,
    val isProductsLoaded: Boolean = false,
    val returnToInventory: Boolean = false,
    // User Profile state (persisted in Room)
    val userProfile: UserProfile = UserProfile(),
    val profileFormState: ProfileFormState? = null,
    // Cloud Auth & Two-Way Sync state
    val cloudSyncState: CloudSyncState = CloudSyncState(),
    // Gemini AI Assistant state (strictly scoped by owner & mode)
    val aiState: AiAssistantUiState = AiAssistantUiState(),
    val feedbackMessage: FeedbackMessageType? = null,
    val revealedExerciseIds: Set<String> = emptySet(),
    // Comprehensive Student Mode state (isolated from Business Mode)
    val studentState: StudentLearningUiState = StudentLearningUiState(),
    val returnToLessonId: String? = null
)

class HisabBondhuViewModel(
    private val repository: TransactionRepository? = null,
    private val partyRepository: PartyRepository? = null,
    private val userProfileRepository: UserProfileRepository? = null,
    private val inventoryRepository: InventoryRepository? = null,
    private val cloudSyncRepository: CloudSyncRepository? = null,
    private val networkMonitor: NetworkMonitor? = null,
    private val aiAssistantRepository: AiAssistantRepository? = null,
    private val studentLearningRepository: StudentLearningRepository? = null,
    private val savedStateHandle: SavedStateHandle = SavedStateHandle()
) : ViewModel() {

    private val _uiState = MutableStateFlow(restoreInitialUiState(savedStateHandle))
    val uiState: StateFlow<HisabBondhuUiState> = _uiState.asStateFlow()

    private var autoSyncJob: Job? = null
    private var suppressAutoSyncUntilMillis: Long = 0L
    private var hasInitializedCloudAuth: Boolean = false
    private var aiChatObserverJob: Job? = null
    private var aiRequestJob: Job? = null
    private var studentObserverJob: Job? = null
    private var pendingStudentTutorContext: String? = null

    init {
        observeAndPersistNavigationState()
        repository?.let { repo ->
            viewModelScope.launch {
                repo.seedInitialSampleDataIfNeeded()
            }
            viewModelScope.launch {
                repo.allRecords.collect { records ->
                    val summary = FinancialSummary.calculate(records)
                    _uiState.update { state ->
                        val refreshedSelected = state.selectedRecord?.let { sel ->
                            records.firstOrNull { it.id == sel.id }
                        }
                        val next = state.copy(
                            businessRecords = records,
                            financialSummary = summary,
                            isRecordsLoaded = true,
                            selectedRecord = refreshedSelected
                        )
                        next.copy(financialReportsBundle = recomputeReports(next))
                    }
                    scheduleAutoSyncIfSignedIn()
                }
            }
        }

        partyRepository?.let { repo ->
            viewModelScope.launch {
                repo.seedInitialPartiesIfNeeded()
            }
            viewModelScope.launch {
                combine(repo.allParties, repo.allPartyTransactions) { partyList, txList ->
                    partyList to txList
                }.collect { (partyList, txList) ->
                    val summary = PartyBalanceCalculator.computeSummary(partyList)
                    val overview = DueManagementCalculator.computeOverview(partyList, txList)
                    _uiState.update { state ->
                        val next = state.copy(
                            parties = partyList,
                            partyTransactions = txList,
                            isPartiesLoaded = true,
                            partySummary = summary,
                            dueOverview = overview
                        )
                        next.copy(financialReportsBundle = recomputeReports(next))
                    }
                    scheduleAutoSyncIfSignedIn()
                }
            }
        }

        userProfileRepository?.let { repo ->
            viewModelScope.launch {
                repo.profileFlow.collect { savedProfile ->
                    _uiState.update { state ->
                        state.copy(userProfile = savedProfile ?: UserProfile())
                    }
                    scheduleAutoSyncIfSignedIn()
                }
            }
        }

        inventoryRepository?.let { repo ->
            viewModelScope.launch {
                combine(
                    repo.allProducts,
                    repo.allPurchases,
                    repo.allSales,
                    repo.allStockMovements
                ) { products, purchases, sales, movements ->
                    InventorySnapshot(products, purchases, sales, movements)
                }.collect { snap ->
                    val summary = InventoryCalculator.computeInventorySummary(
                        products = snap.products,
                        purchases = snap.purchases,
                        sales = snap.sales
                    )
                    _uiState.update { state ->
                        val next = state.copy(
                            products = snap.products,
                            inventoryPurchases = snap.purchases,
                            inventorySales = snap.sales,
                            stockMovements = snap.movements,
                            isProductsLoaded = true,
                            inventorySummary = summary
                        )
                        next.copy(financialReportsBundle = recomputeReports(next))
                    }
                    scheduleAutoSyncIfSignedIn()
                }
            }
        }

        cloudSyncRepository?.let { syncRepo ->
            val initialOnline = networkMonitor?.isCurrentlyOnline() ?: true
            val initialLastSync = syncRepo.getLastSyncedAtMillis()
            _uiState.update { state ->
                state.copy(
                    cloudSyncState = state.cloudSyncState.copy(
                        isOnline = initialOnline,
                        lastSyncedAtMillis = initialLastSync
                    )
                )
            }

            viewModelScope.launch {
                GoogleAuthManager.observeAuthState().collect { user ->
                    val previousUser = _uiState.value.cloudSyncState.user
                    if (user == null) {
                        autoSyncJob?.cancel()
                        _uiState.update { state ->
                            state.copy(
                                cloudSyncState = state.cloudSyncState.copy(
                                    user = null,
                                    status = SyncStatus.GUEST_LOCAL_ONLY,
                                    isAuthLoading = false,
                                    previousOwnerEmail = null,
                                    errorKind = SyncErrorKind.NONE,
                                    errorMessage = null
                                )
                            )
                        }
                    } else {
                        val isMismatch = syncRepo.hasAccountMismatch(user.uid)
                        val online = _uiState.value.cloudSyncState.isOnline
                        _uiState.update { state ->
                            state.copy(
                                cloudSyncState = state.cloudSyncState.copy(
                                    user = user,
                                    status = when {
                                        isMismatch -> SyncStatus.ACCOUNT_MISMATCH
                                        !online -> SyncStatus.OFFLINE_PENDING
                                        else -> SyncStatus.IDLE_SYNCED
                                    },
                                    isAuthLoading = false,
                                    previousOwnerEmail = if (isMismatch) syncRepo.getBoundOwnerEmail() else null,
                                    lastSyncedAtMillis = syncRepo.getLastSyncedAtMillis(),
                                    errorKind = SyncErrorKind.NONE,
                                    errorMessage = null
                                )
                            )
                        }
                        if (!isMismatch && online && (previousUser?.uid != user.uid || !hasInitializedCloudAuth)) {
                            hasInitializedCloudAuth = true
                            syncCloudNow(showSuccessSnackbar = false)
                        }
                    }
                    hasInitializedCloudAuth = true
                }
            }

            networkMonitor?.let { monitor ->
                viewModelScope.launch {
                    monitor.isOnlineFlow.collect { isOnline ->
                        val wasOnline = _uiState.value.cloudSyncState.isOnline
                        val signedInUser = _uiState.value.cloudSyncState.user
                        _uiState.update { state ->
                            val nextStatus = when {
                                signedInUser == null -> SyncStatus.GUEST_LOCAL_ONLY
                                state.cloudSyncState.status == SyncStatus.ACCOUNT_MISMATCH -> SyncStatus.ACCOUNT_MISMATCH
                                !isOnline -> SyncStatus.OFFLINE_PENDING
                                state.cloudSyncState.status == SyncStatus.OFFLINE_PENDING -> SyncStatus.IDLE_SYNCED
                                else -> state.cloudSyncState.status
                            }
                            state.copy(
                                cloudSyncState = state.cloudSyncState.copy(
                                    isOnline = isOnline,
                                    status = nextStatus,
                                    errorKind = if (isOnline && state.cloudSyncState.errorKind == SyncErrorKind.OFFLINE) {
                                        SyncErrorKind.NONE
                                    } else {
                                        state.cloudSyncState.errorKind
                                    }
                                )
                            )
                        }
                        if (!wasOnline && isOnline && signedInUser != null &&
                            _uiState.value.cloudSyncState.status != SyncStatus.ACCOUNT_MISMATCH
                        ) {
                            syncCloudNow(showSuccessSnackbar = false)
                        }
                    }
                }
            }
        }

        // Observe active user scope + mode + mismatch flag to isolate AI chat history strictly.
        viewModelScope.launch {
            _uiState
                .map { state ->
                    Triple(
                        AiAssistantUiState.ownerScopeForUid(state.cloudSyncState.user?.uid),
                        state.selectedMode,
                        state.cloudSyncState.status == SyncStatus.ACCOUNT_MISMATCH
                    )
                }
                .distinctUntilChanged()
                .collect { (ownerScope, mode, isMismatch) ->
                    aiRequestJob?.cancel()
                    aiChatObserverJob?.cancel()
                    val contextAllowed = mode == AppMode.BUSINESS && !isMismatch
                    _uiState.update { state ->
                        state.copy(
                            aiState = state.aiState.copy(
                                ownerScope = ownerScope,
                                isLoading = false,
                                streamingText = "",
                                errorKind = AiErrorKind.NONE,
                                errorDetail = null,
                                lastFailedPrompt = null,
                                isReportContextAllowed = contextAllowed,
                                isContextBlockedByMismatch = mode == AppMode.BUSINESS && isMismatch,
                                messages = if (aiAssistantRepository != null) emptyList() else state.aiState.messages
                            )
                        )
                    }
                    studentLearningRepository?.let { studentRepo ->
                        studentObserverJob?.cancel()
                        studentObserverJob = viewModelScope.launch {
                            combine(
                                studentRepo.observeProgress(ownerScope),
                                studentRepo.observePracticeEntries(ownerScope)
                            ) { progress, entries ->
                                progress to entries
                            }.collect { (progress, entries) ->
                                _uiState.update { state ->
                                    state.copy(
                                        studentState = state.studentState.copy(
                                            progress = progress,
                                            practiceEntries = entries
                                        )
                                    )
                                }
                            }
                        }
                    }
                    aiAssistantRepository?.let { aiRepo ->
                        aiChatObserverJob = viewModelScope.launch {
                            aiRepo.observeMessages(ownerScope, mode).collect { messages ->
                                _uiState.update { state ->
                                    if (state.aiState.ownerScope == ownerScope && state.selectedMode == mode) {
                                        state.copy(aiState = state.aiState.copy(messages = messages))
                                    } else {
                                        state
                                    }
                                }
                            }
                        }
                    }
                }
        }
    }

    private fun scheduleAutoSyncIfSignedIn() {
        val syncRepo = cloudSyncRepository ?: return
        if (System.currentTimeMillis() < suppressAutoSyncUntilMillis) return
        val cloudState = _uiState.value.cloudSyncState
        val user = cloudState.user ?: return
        if (syncRepo.hasAccountMismatch(user.uid)) return

        if (!cloudState.isOnline) {
            viewModelScope.launch {
                val pending = runCatching { syncRepo.countPendingTombstones() }.getOrDefault(0)
                _uiState.update { state ->
                    if (state.cloudSyncState.user != null &&
                        state.cloudSyncState.status != SyncStatus.ACCOUNT_MISMATCH
                    ) {
                        state.copy(
                            cloudSyncState = state.cloudSyncState.copy(
                                status = SyncStatus.OFFLINE_PENDING,
                                pendingTombstoneCount = pending
                            )
                        )
                    } else state
                }
            }
            return
        }

        autoSyncJob?.cancel()
        autoSyncJob = viewModelScope.launch {
            delay(1800L)
            syncCloudNow(showSuccessSnackbar = false)
        }
    }

    fun signInWithGoogle(context: Context) {
        val syncRepo = cloudSyncRepository ?: return
        if (_uiState.value.cloudSyncState.isAuthLoading) return
        _uiState.update { state ->
            state.copy(
                cloudSyncState = state.cloudSyncState.copy(
                    isAuthLoading = true,
                    errorKind = SyncErrorKind.NONE,
                    errorMessage = null
                )
            )
        }
        viewModelScope.launch {
            when (val result = GoogleAuthManager.signInInteractive(context)) {
                is GoogleSignInResult.Success -> {
                    val user = result.user
                    val isMismatch = syncRepo.hasAccountMismatch(user.uid)
                    _uiState.update { state ->
                        state.copy(
                            cloudSyncState = state.cloudSyncState.copy(
                                user = user,
                                isAuthLoading = false,
                                status = when {
                                    isMismatch -> SyncStatus.ACCOUNT_MISMATCH
                                    !state.cloudSyncState.isOnline -> SyncStatus.OFFLINE_PENDING
                                    else -> SyncStatus.IDLE_SYNCED
                                },
                                previousOwnerEmail = if (isMismatch) syncRepo.getBoundOwnerEmail() else null,
                                errorKind = SyncErrorKind.NONE,
                                errorMessage = null
                            ),
                            feedbackMessage = FeedbackMessageType.CLOUD_SIGN_IN_SUCCESS
                        )
                    }
                    if (!isMismatch && _uiState.value.cloudSyncState.isOnline) {
                        syncCloudNow(showSuccessSnackbar = false)
                    }
                }
                is GoogleSignInResult.Cancelled -> {
                    _uiState.update { state ->
                        state.copy(
                            cloudSyncState = state.cloudSyncState.copy(
                                isAuthLoading = false
                            )
                        )
                    }
                }
                is GoogleSignInResult.Error -> {
                    _uiState.update { state ->
                        state.copy(
                            cloudSyncState = state.cloudSyncState.copy(
                                isAuthLoading = false,
                                errorKind = result.kind,
                                errorMessage = result.message
                            )
                        )
                    }
                }
            }
        }
    }

    fun signOutFromGoogle(context: Context) {
        if (cloudSyncRepository == null) return
        autoSyncJob?.cancel()
        _uiState.update { state ->
            state.copy(cloudSyncState = state.cloudSyncState.copy(isAuthLoading = true))
        }
        viewModelScope.launch {
            GoogleAuthManager.signOut(context) {
                autoSyncJob?.cancel()
            }
            _uiState.update { state ->
                state.copy(
                    cloudSyncState = state.cloudSyncState.copy(
                        user = null,
                        status = SyncStatus.GUEST_LOCAL_ONLY,
                        isAuthLoading = false,
                        previousOwnerEmail = null,
                        errorKind = SyncErrorKind.NONE,
                        errorMessage = null
                    ),
                    feedbackMessage = FeedbackMessageType.CLOUD_SIGN_OUT_SUCCESS
                )
            }
        }
    }

    fun syncCloudNow(
        allowOwnerRebind: Boolean = false,
        showSuccessSnackbar: Boolean = true
    ) {
        val syncRepo = cloudSyncRepository ?: return
        val cloudState = _uiState.value.cloudSyncState
        val user = cloudState.user ?: return
        if (cloudState.status == SyncStatus.SYNCING) return

        if (!cloudState.isOnline) {
            _uiState.update { state ->
                state.copy(
                    cloudSyncState = state.cloudSyncState.copy(
                        status = SyncStatus.OFFLINE_PENDING,
                        errorKind = SyncErrorKind.OFFLINE,
                        errorMessage = null
                    )
                )
            }
            return
        }

        _uiState.update { state ->
            state.copy(
                cloudSyncState = state.cloudSyncState.copy(
                    status = SyncStatus.SYNCING,
                    errorKind = SyncErrorKind.NONE,
                    errorMessage = null
                )
            )
        }

        viewModelScope.launch {
            // Suppress reactive Room-emission re-push while pulling remote changes into Room
            suppressAutoSyncUntilMillis = System.currentTimeMillis() + 4000L
            val result = try {
                syncRepo.syncAll(allowOwnerRebind = allowOwnerRebind)
            } catch (e: CancellationException) {
                throw e
            }
            suppressAutoSyncUntilMillis = System.currentTimeMillis() + 1000L
            val pendingDeletes = runCatching { syncRepo.countPendingTombstones() }.getOrDefault(0)

            result.onSuccess { summary ->
                _uiState.update { state ->
                    state.copy(
                        cloudSyncState = state.cloudSyncState.copy(
                            status = SyncStatus.IDLE_SYNCED,
                            lastSyncedAtMillis = summary.syncedAtMillis,
                            pendingTombstoneCount = pendingDeletes,
                            previousOwnerEmail = null,
                            errorKind = SyncErrorKind.NONE,
                            errorMessage = null,
                            lastSummary = summary
                        ),
                        feedbackMessage = if (showSuccessSnackbar) FeedbackMessageType.CLOUD_SYNC_SUCCESS else state.feedbackMessage
                    )
                }
            }.onFailure { error ->
                if (error is CloudSyncRepository.AccountMismatchException) {
                    _uiState.update { state ->
                        state.copy(
                            cloudSyncState = state.cloudSyncState.copy(
                                status = SyncStatus.ACCOUNT_MISMATCH,
                                previousOwnerEmail = error.previousOwnerEmail,
                                pendingTombstoneCount = pendingDeletes
                            )
                        )
                    }
                    return@onFailure
                }
                val kind = when {
                    isFirestoreQuotaExceeded(error) -> SyncErrorKind.QUOTA_EXCEEDED
                    isFirestorePermissionDenied(error) -> SyncErrorKind.PERMISSION_DENIED
                    isFirestoreOfflineError(error) || !_uiState.value.cloudSyncState.isOnline -> SyncErrorKind.OFFLINE
                    else -> SyncErrorKind.GENERIC
                }
                _uiState.update { state ->
                    state.copy(
                        cloudSyncState = state.cloudSyncState.copy(
                            status = if (kind == SyncErrorKind.OFFLINE) SyncStatus.OFFLINE_PENDING else SyncStatus.ERROR,
                            pendingTombstoneCount = pendingDeletes,
                            errorKind = kind,
                            errorMessage = error.localizedMessage
                        )
                    )
                }
            }
        }
    }

    private data class InventorySnapshot(
        val products: List<ProductRecord>,
        val purchases: List<InventoryPurchaseRecord>,
        val sales: List<InventorySaleRecord>,
        val movements: List<StockMovementRecord>
    )

    fun finishSplash() {
        val alreadyInitialized = savedStateHandle.get<Boolean>(KEY_COMPLETED_ONBOARDING) == true
        _uiState.update { state ->
            if (state.currentScreen == AppScreen.Splash) {
                state.copy(
                    currentScreen = if (alreadyInitialized) AppScreen.Main else AppScreen.Welcome
                )
            } else {
                state
            }
        }
    }

    fun selectModeAndEnter(mode: AppMode) {
        savedStateHandle[KEY_COMPLETED_ONBOARDING] = true
        _uiState.update {
            it.copy(
                selectedMode = mode,
                activeTab = MainTab.DASHBOARD,
                currentScreen = AppScreen.Main
            )
        }
    }

    fun switchMode(mode: AppMode) {
        _uiState.update {
            it.copy(
                selectedMode = mode,
                activeTab = MainTab.DASHBOARD,
                currentScreen = AppScreen.Main
            )
        }
    }

    fun selectTab(tab: MainTab) {
        _uiState.update { it.copy(activeTab = tab, currentScreen = AppScreen.Main) }
    }

    fun setLanguage(language: AppLanguage) {
        _uiState.update { it.copy(language = language) }
    }

    fun toggleLanguage() {
        _uiState.update {
            val next = if (it.language == AppLanguage.BN) AppLanguage.EN else AppLanguage.BN
            it.copy(language = next)
        }
    }

    fun setTransactionFilter(filter: TransactionFilter) {
        _uiState.update { it.copy(transactionFilter = filter) }
    }

    fun openRecordDetail(record: BusinessRecord) {
        _uiState.update { it.copy(selectedRecord = record) }
    }

    fun dismissRecordDetail() {
        _uiState.update { it.copy(selectedRecord = null) }
    }

    // --- Add / Edit / Delete Income & Expense Management ---

    fun openAddTransactionForm(type: TransactionType) {
        val defaultCategory = BusinessCategories.forType(type).first().key
        _uiState.update {
            it.copy(
                selectedRecord = null,
                formState = TransactionFormState(
                    editingRecordId = null,
                    type = type,
                    amountInput = "",
                    categoryKey = defaultCategory,
                    dateEpochMillis = System.currentTimeMillis(),
                    description = "",
                    partyName = "",
                    paymentMethod = if (type == TransactionType.DUE) PaymentMethod.CREDIT else PaymentMethod.CASH
                )
            )
        }
    }

    fun openEditTransactionForm(record: BusinessRecord) {
        _uiState.update {
            it.copy(
                selectedRecord = null,
                formState = TransactionFormState(
                    editingRecordId = record.id,
                    type = record.type,
                    amountInput = CurrencyUtils.formatPaisaForInput(record.amountPaisa),
                    categoryKey = record.categoryKey,
                    dateEpochMillis = record.dateEpochMillis,
                    description = record.description,
                    partyName = record.partyName,
                    paymentMethod = record.paymentMethod
                )
            )
        }
    }

    fun closeTransactionForm() {
        _uiState.update { it.copy(formState = null, isSavingTransaction = false) }
    }

    fun updateFormType(type: TransactionType) {
        _uiState.update { state ->
            val current = state.formState ?: return@update state
            if (current.type == TransactionType.DUE || type == TransactionType.DUE) {
                return@update state
            }
            val categories = BusinessCategories.forType(type)
            val nextCategory = if (categories.any { it.key == current.categoryKey }) {
                current.categoryKey
            } else {
                categories.first().key
            }
            val nextMethod = if (current.paymentMethod == PaymentMethod.CREDIT) {
                PaymentMethod.CASH
            } else {
                current.paymentMethod
            }
            state.copy(
                formState = current.copy(
                    type = type,
                    categoryKey = nextCategory,
                    categoryError = null,
                    paymentMethod = nextMethod
                )
            )
        }
    }

    fun updateFormAmount(value: String) {
        _uiState.update { state ->
            val current = state.formState ?: return@update state
            state.copy(formState = current.copy(amountInput = value, amountError = null))
        }
    }

    fun updateFormCategory(categoryKey: String) {
        _uiState.update { state ->
            val current = state.formState ?: return@update state
            state.copy(formState = current.copy(categoryKey = categoryKey, categoryError = null))
        }
    }

    fun updateFormDate(epochMillis: Long) {
        _uiState.update { state ->
            val current = state.formState ?: return@update state
            state.copy(formState = current.copy(dateEpochMillis = epochMillis, dateError = null))
        }
    }

    fun updateFormDescription(value: String) {
        _uiState.update { state ->
            val current = state.formState ?: return@update state
            state.copy(formState = current.copy(description = value, descriptionError = null))
        }
    }

    fun updateFormPartyName(value: String) {
        _uiState.update { state ->
            val current = state.formState ?: return@update state
            state.copy(formState = current.copy(partyName = value))
        }
    }

    fun updateFormPaymentMethod(method: PaymentMethod) {
        _uiState.update { state ->
            val current = state.formState ?: return@update state
            state.copy(formState = current.copy(paymentMethod = method))
        }
    }

    fun submitTransactionForm() {
        val currentState = _uiState.value
        if (currentState.isSavingTransaction) return
        val currentForm = currentState.formState ?: return
        val existingRef = currentForm.editingRecordId?.let { id ->
            currentState.businessRecords.firstOrNull { it.id == id }?.referenceCode
        }.orEmpty()

        when (val result = TransactionValidator.validate(currentForm, existingRef)) {
            is ValidationResult.Invalid -> {
                _uiState.update { state ->
                    state.copy(
                        isSavingTransaction = false,
                        formState = currentForm.copy(
                            amountError = result.amountError,
                            categoryError = result.categoryError,
                            descriptionError = result.descriptionError,
                            dateError = result.dateError
                        )
                    )
                }
            }

            is ValidationResult.Valid -> {
                val repo = repository ?: return
                val isEditing = currentForm.editingRecordId != null
                _uiState.update { it.copy(isSavingTransaction = true) }
                viewModelScope.launch {
                    try {
                        if (isEditing) {
                            repo.update(result.record)
                        } else {
                            repo.insert(result.record)
                        }
                        val message = when {
                            isEditing -> FeedbackMessageType.TRANSACTION_UPDATED
                            result.record.type == TransactionType.EXPENSE -> FeedbackMessageType.EXPENSE_ADDED
                            else -> FeedbackMessageType.INCOME_ADDED
                        }
                        _uiState.update {
                            it.copy(
                                formState = null,
                                isSavingTransaction = false,
                                feedbackMessage = message
                            )
                        }
                    } catch (e: Exception) {
                        _uiState.update { it.copy(isSavingTransaction = false) }
                        throw e
                    }
                }
            }
        }
    }

    fun requestDeleteRecord(record: BusinessRecord) {
        _uiState.update { it.copy(selectedRecord = null, pendingDeleteRecord = record) }
    }

    fun dismissDeleteDialog() {
        _uiState.update { it.copy(pendingDeleteRecord = null) }
    }

    fun confirmDeleteRecord() {
        val record = _uiState.value.pendingDeleteRecord ?: return
        val repo = repository ?: return
        viewModelScope.launch {
            repo.deleteById(record.id)
            _uiState.update {
                it.copy(
                    pendingDeleteRecord = null,
                    feedbackMessage = FeedbackMessageType.TRANSACTION_DELETED
                )
            }
        }
    }

    // --- Customer & Supplier Management ---

    fun selectPartyTab(type: PartyType) {
        _uiState.update { it.copy(activePartyTab = type) }
    }

    fun updatePartySearchQuery(query: String) {
        _uiState.update { it.copy(partySearchQuery = query) }
    }

    fun openPartiesTab(type: PartyType? = null) {
        _uiState.update { state ->
            state.copy(
                activeTab = MainTab.PARTIES,
                currentScreen = AppScreen.Main,
                activePartyTab = type ?: state.activePartyTab
            )
        }
    }

    fun openPartyDetail(
        partyId: Long,
        fromDueManagement: Boolean = false,
        fromFinancialReports: Boolean = false
    ) {
        _uiState.update {
            it.copy(
                currentScreen = AppScreen.PartyDetail(partyId),
                returnToDueManagement = fromDueManagement,
                returnToFinancialReports = fromFinancialReports
            )
        }
    }

    fun openDueManagement(initialTab: DueManagementTab = DueManagementTab.TRACKER) {
        _uiState.update {
            it.copy(
                currentScreen = AppScreen.DueManagement,
                dueManagementTab = initialTab,
                returnToDueManagement = false,
                returnToFinancialReports = false
            )
        }
    }

    // --- Phase 05: Financial Reports ---

    private fun recomputeReports(state: HisabBondhuUiState): FinancialReportsBundle {
        return FinancialReportsCalculator.computeBundle(
            businessRecords = state.businessRecords,
            parties = state.parties,
            partyTransactions = state.partyTransactions,
            filterState = state.reportFilterState,
            inventorySales = state.inventorySales,
            products = state.products
        )
    }

    fun openFinancialReports(initialTab: ReportTab = ReportTab.OVERVIEW) {
        _uiState.update { state ->
            val nextFilter = state.reportFilterState.copy(activeTab = initialTab)
            val next = state.copy(
                currentScreen = AppScreen.FinancialReports,
                reportFilterState = nextFilter,
                returnToDueManagement = false,
                returnToFinancialReports = false
            )
            next.copy(financialReportsBundle = recomputeReports(next))
        }
    }

    fun selectReportTab(tab: ReportTab) {
        _uiState.update { state ->
            val next = state.copy(reportFilterState = state.reportFilterState.copy(activeTab = tab))
            next.copy(financialReportsBundle = recomputeReports(next))
        }
    }

    fun updateReportDateRange(range: ReportDateRange) {
        _uiState.update { state ->
            val normalized = FinancialReportsCalculator.normalizeDateRange(range)
            val next = state.copy(reportFilterState = state.reportFilterState.copy(dateRange = normalized))
            next.copy(financialReportsBundle = recomputeReports(next))
        }
    }

    fun updateReportDailyDate(epochMillis: Long) {
        _uiState.update { state ->
            val next = state.copy(
                reportFilterState = state.reportFilterState.copy(
                    selectedDailyDateMillis = FinancialReportsCalculator.startOfDayMillis(epochMillis)
                )
            )
            next.copy(financialReportsBundle = recomputeReports(next))
        }
    }

    fun shiftReportMonth(deltaMonths: Int) {
        _uiState.update { state ->
            val (nextYear, nextMonth) = FinancialReportsCalculator.shiftMonth(
                year = state.reportFilterState.selectedYear,
                month = state.reportFilterState.selectedMonth,
                deltaMonths = deltaMonths
            )
            val next = state.copy(
                reportFilterState = state.reportFilterState.copy(
                    selectedYear = nextYear,
                    selectedMonth = nextMonth
                )
            )
            next.copy(financialReportsBundle = recomputeReports(next))
        }
    }

    fun selectDueManagementTab(tab: DueManagementTab) {
        _uiState.update { it.copy(dueManagementTab = tab) }
    }

    fun updateDuePartyScope(scope: DuePartyScope) {
        _uiState.update { state ->
            state.copy(dueFilterState = state.dueFilterState.copy(partyScope = scope))
        }
    }

    fun updateDueStatusFilter(status: DueStatusFilter) {
        _uiState.update { state ->
            state.copy(dueFilterState = state.dueFilterState.copy(statusFilter = status))
        }
    }

    fun updateDueDateFilter(dateFilter: DueDateFilter) {
        _uiState.update { state ->
            state.copy(dueFilterState = state.dueFilterState.copy(dateFilter = dateFilter))
        }
    }

    fun updateDueSearchQuery(query: String) {
        _uiState.update { state ->
            state.copy(dueFilterState = state.dueFilterState.copy(searchQuery = query))
        }
    }

    fun resetDueFilters() {
        _uiState.update { it.copy(dueFilterState = DueFilterState()) }
    }

    fun openPaymentForDueItem(item: DueItem) {
        val party = _uiState.value.parties.firstOrNull { it.id == item.partyId } ?: return
        val paymentType = if (party.type == PartyType.CUSTOMER) {
            PartyEntryType.PAYMENT_RECEIVED
        } else {
            PartyEntryType.PAYMENT_MADE
        }
        openPartyPaymentForm(party, paymentType)
    }

    fun openAddPartyForm(type: PartyType) {
        _uiState.update {
            it.copy(
                partyFormState = PartyFormState(
                    editingPartyId = null,
                    type = type,
                    name = "",
                    phone = "",
                    openingBalanceInput = ""
                )
            )
        }
    }

    fun openEditPartyForm(party: PartyRecord) {
        _uiState.update {
            it.copy(
                partyFormState = PartyFormState(
                    editingPartyId = party.id,
                    type = party.type,
                    name = party.name,
                    phone = party.phone,
                    openingBalanceInput = CurrencyUtils.formatPaisaForInput(party.openingBalancePaisa)
                )
            )
        }
    }

    fun closePartyForm() {
        _uiState.update { it.copy(partyFormState = null) }
    }

    fun updatePartyFormName(value: String) {
        _uiState.update { state ->
            val current = state.partyFormState ?: return@update state
            state.copy(partyFormState = current.copy(name = value, nameError = null))
        }
    }

    fun updatePartyFormPhone(value: String) {
        _uiState.update { state ->
            val current = state.partyFormState ?: return@update state
            state.copy(partyFormState = current.copy(phone = value, phoneError = null))
        }
    }

    fun updatePartyFormOpeningBalance(value: String) {
        _uiState.update { state ->
            val current = state.partyFormState ?: return@update state
            state.copy(partyFormState = current.copy(openingBalanceInput = value, openingBalanceError = null))
        }
    }

    fun updatePartyFormOpeningDueDate(epochMillis: Long?) {
        _uiState.update { state ->
            val current = state.partyFormState ?: return@update state
            state.copy(partyFormState = current.copy(openingDueDateEpochMillis = epochMillis))
        }
    }

    fun submitPartyForm() {
        val currentForm = _uiState.value.partyFormState ?: return
        when (val result = PartyValidator.validatePartyForm(currentForm)) {
            is PartyValidationResult.Invalid -> {
                _uiState.update { state ->
                    state.copy(
                        partyFormState = currentForm.copy(
                            nameError = result.nameError,
                            phoneError = result.phoneError,
                            openingBalanceError = result.openingBalanceError
                        )
                    )
                }
            }

            is PartyValidationResult.Valid -> {
                val repo = partyRepository ?: return
                val editingId = currentForm.editingPartyId
                viewModelScope.launch {
                    if (editingId != null) {
                        val existing = _uiState.value.parties.firstOrNull { it.id == editingId }
                        if (existing != null) {
                            repo.updatePartyDetails(existing, result.name, result.phone)
                        }
                        _uiState.update {
                            it.copy(
                                partyFormState = null,
                                feedbackMessage = FeedbackMessageType.PARTY_UPDATED
                            )
                        }
                    } else {
                        val openingNote = if (currentForm.type == PartyType.CUSTOMER) {
                            if (_uiState.value.language == AppLanguage.BN) "প্রারম্ভিক বাকি" else "Opening Due"
                        } else {
                            if (_uiState.value.language == AppLanguage.BN) "প্রারম্ভিক দেনা" else "Opening Payable"
                        }
                        repo.createParty(
                            type = currentForm.type,
                            name = result.name,
                            phone = result.phone,
                            openingBalancePaisa = result.openingBalancePaisa,
                            openingNote = openingNote,
                            openingDueDateEpochMillis = currentForm.openingDueDateEpochMillis
                        )
                        val msg = if (currentForm.type == PartyType.CUSTOMER) {
                            FeedbackMessageType.CUSTOMER_ADDED
                        } else {
                            FeedbackMessageType.SUPPLIER_ADDED
                        }
                        _uiState.update {
                            it.copy(
                                partyFormState = null,
                                activePartyTab = currentForm.type,
                                feedbackMessage = msg
                            )
                        }
                    }
                }
            }
        }
    }

    fun openPartyPaymentForm(party: PartyRecord, entryType: PartyEntryType) {
        _uiState.update {
            it.copy(
                partyPaymentFormState = PartyPaymentFormState(
                    partyId = party.id,
                    partyName = party.name,
                    partyType = party.type,
                    entryType = entryType,
                    currentOutstandingPaisa = party.outstandingBalancePaisa,
                    amountInput = "",
                    dateEpochMillis = System.currentTimeMillis(),
                    note = "",
                    alsoRecordInCashLedger = false
                )
            )
        }
    }

    fun closePartyPaymentForm() {
        _uiState.update { it.copy(partyPaymentFormState = null) }
    }

    fun updatePartyPaymentAmount(value: String) {
        _uiState.update { state ->
            val current = state.partyPaymentFormState ?: return@update state
            state.copy(partyPaymentFormState = current.copy(amountInput = value, amountError = null))
        }
    }

    fun updatePartyPaymentDate(epochMillis: Long) {
        _uiState.update { state ->
            val current = state.partyPaymentFormState ?: return@update state
            state.copy(partyPaymentFormState = current.copy(dateEpochMillis = epochMillis, dateError = null))
        }
    }

    fun updatePartyPaymentNote(value: String) {
        _uiState.update { state ->
            val current = state.partyPaymentFormState ?: return@update state
            state.copy(partyPaymentFormState = current.copy(note = value))
        }
    }

    fun updatePartyPaymentAlsoCash(checked: Boolean) {
        _uiState.update { state ->
            val current = state.partyPaymentFormState ?: return@update state
            state.copy(partyPaymentFormState = current.copy(alsoRecordInCashLedger = checked))
        }
    }

    fun updatePartyPaymentDueDate(epochMillis: Long?) {
        _uiState.update { state ->
            val current = state.partyPaymentFormState ?: return@update state
            state.copy(partyPaymentFormState = current.copy(dueDateEpochMillis = epochMillis))
        }
    }

    fun submitPartyPaymentForm() {
        val currentForm = _uiState.value.partyPaymentFormState ?: return
        // Re-verify live outstanding balance right before committing to guard against stale form state
        val liveOutstanding = _uiState.value.parties
            .firstOrNull { it.id == currentForm.partyId }
            ?.outstandingBalancePaisa
            ?: currentForm.currentOutstandingPaisa
        val validatedForm = currentForm.copy(currentOutstandingPaisa = liveOutstanding)

        when (val result = PartyValidator.validatePaymentForm(validatedForm)) {
            is PartyPaymentValidationResult.Invalid -> {
                _uiState.update { state ->
                    state.copy(
                        partyPaymentFormState = validatedForm.copy(
                            amountError = result.amountError,
                            dateError = result.dateError
                        )
                    )
                }
            }

            is PartyPaymentValidationResult.Valid -> {
                val repo = partyRepository ?: return
                viewModelScope.launch {
                    val defaultNote = defaultNoteForEntry(validatedForm.entryType, _uiState.value.language)
                    val noteToSave = result.note.ifBlank { defaultNote }
                    // Optional opt-in atomic sync to Business Cash Income/Expense ledger
                    val shouldSyncCash = validatedForm.alsoRecordInCashLedger &&
                        validatedForm.entryType.isPayment() &&
                        repository != null

                    if (shouldSyncCash) {
                        val isCustomerPayment = validatedForm.entryType == PartyEntryType.PAYMENT_RECEIVED
                        repo.addPartyPaymentWithCashSync(
                            partyId = validatedForm.partyId,
                            entryType = validatedForm.entryType,
                            amountPaisa = result.amountPaisa,
                            dateEpochMillis = result.dateEpochMillis,
                            note = noteToSave,
                            cashRecord = BusinessRecord(
                                type = if (isCustomerPayment) TransactionType.INCOME else TransactionType.EXPENSE,
                                amountPaisa = result.amountPaisa,
                                categoryKey = if (isCustomerPayment) "due_collection" else "purchase",
                                dateEpochMillis = result.dateEpochMillis,
                                description = "${validatedForm.partyName} — $noteToSave",
                                partyName = validatedForm.partyName,
                                paymentMethod = PaymentMethod.CASH
                            )
                        )
                    } else {
                        repo.addPartyTransaction(
                            partyId = validatedForm.partyId,
                            entryType = validatedForm.entryType,
                            amountPaisa = result.amountPaisa,
                            dateEpochMillis = result.dateEpochMillis,
                            note = noteToSave,
                            dueDateEpochMillis = validatedForm.dueDateEpochMillis
                        )
                    }

                    val msg = if (validatedForm.entryType.isPayment()) {
                        FeedbackMessageType.PAYMENT_RECORDED
                    } else {
                        FeedbackMessageType.CREDIT_ENTRY_ADDED
                    }
                    _uiState.update { it.copy(partyPaymentFormState = null, feedbackMessage = msg) }
                }
            }
        }
    }

    private fun defaultNoteForEntry(entryType: PartyEntryType, language: AppLanguage): String {
        return if (language == AppLanguage.BN) {
            when (entryType) {
                PartyEntryType.PAYMENT_RECEIVED -> "পেমেন্ট গ্রহণ"
                PartyEntryType.PAYMENT_MADE -> "পেমেন্ট পরিশোধ"
                PartyEntryType.CREDIT_SALE -> "বাকিতে বিক্রয়"
                PartyEntryType.CREDIT_PURCHASE -> "বাকিতে ক্রয়"
                PartyEntryType.OPENING_DUE -> "প্রারম্ভিক বাকি"
                PartyEntryType.OPENING_PAYABLE -> "প্রারম্ভিক দেনা"
            }
        } else {
            when (entryType) {
                PartyEntryType.PAYMENT_RECEIVED -> "Payment Received"
                PartyEntryType.PAYMENT_MADE -> "Payment Made"
                PartyEntryType.CREDIT_SALE -> "Credit Sale"
                PartyEntryType.CREDIT_PURCHASE -> "Credit Purchase"
                PartyEntryType.OPENING_DUE -> "Opening Due"
                PartyEntryType.OPENING_PAYABLE -> "Opening Payable"
            }
        }
    }

    fun requestDeleteParty(party: PartyRecord) {
        _uiState.update { it.copy(pendingDeleteParty = party) }
    }

    fun dismissDeletePartyDialog() {
        _uiState.update { it.copy(pendingDeleteParty = null) }
    }

    fun confirmDeleteParty() {
        val party = _uiState.value.pendingDeleteParty ?: return
        val repo = partyRepository ?: return
        viewModelScope.launch {
            repo.deletePartyById(party.id)
            _uiState.update { state ->
                val nextScreen = if (state.currentScreen is AppScreen.PartyDetail &&
                    state.currentScreen.partyId == party.id
                ) {
                    AppScreen.Main
                } else {
                    state.currentScreen
                }
                state.copy(
                    pendingDeleteParty = null,
                    currentScreen = nextScreen,
                    feedbackMessage = FeedbackMessageType.PARTY_DELETED
                )
            }
        }
    }

    fun requestDeletePartyEntry(entry: PartyTransaction) {
        _uiState.update { it.copy(pendingDeletePartyEntry = entry) }
    }

    fun dismissDeletePartyEntryDialog() {
        _uiState.update { it.copy(pendingDeletePartyEntry = null) }
    }

    fun confirmDeletePartyEntry() {
        val entry = _uiState.value.pendingDeletePartyEntry ?: return
        val repo = partyRepository ?: return
        if (!entry.entryType.isPayment()) {
            val party = _uiState.value.parties.firstOrNull { it.id == entry.partyId }
            if (party != null && (party.totalBilledPaisa - entry.amountPaisa) < party.totalPaidPaisa) {
                _uiState.update {
                    it.copy(
                        pendingDeletePartyEntry = null,
                        feedbackMessage = FeedbackMessageType.CANNOT_DELETE_ENTRY_BELOW_PAYMENTS
                    )
                }
                return
            }
        }
        viewModelScope.launch {
            repo.deletePartyTransactionById(entry.id)
            _uiState.update {
                it.copy(
                    pendingDeletePartyEntry = null,
                    feedbackMessage = FeedbackMessageType.PARTY_ENTRY_DELETED
                )
            }
        }
    }

    // --- User Profile Editing & Photo Management ---

    fun openEditProfileForm() {
        val current = _uiState.value.userProfile
        _uiState.update {
            it.copy(
                profileFormState = ProfileFormState(
                    personalName = current.personalName,
                    businessType = current.businessType,
                    businessName = current.businessName,
                    businessAddress = current.businessAddress
                )
            )
        }
    }

    fun closeProfileForm() {
        _uiState.update { it.copy(profileFormState = null) }
    }

    fun updateProfilePersonalName(value: String) {
        _uiState.update { state ->
            val current = state.profileFormState ?: return@update state
            state.copy(profileFormState = current.copy(personalName = value, personalNameError = null))
        }
    }

    fun updateProfileBusinessType(value: String) {
        _uiState.update { state ->
            val current = state.profileFormState ?: return@update state
            state.copy(profileFormState = current.copy(businessType = value))
        }
    }

    fun updateProfileBusinessName(value: String) {
        _uiState.update { state ->
            val current = state.profileFormState ?: return@update state
            state.copy(profileFormState = current.copy(businessName = value))
        }
    }

    fun updateProfileBusinessAddress(value: String) {
        _uiState.update { state ->
            val current = state.profileFormState ?: return@update state
            state.copy(profileFormState = current.copy(businessAddress = value))
        }
    }

    fun submitProfileForm() {
        val form = _uiState.value.profileFormState ?: return
        if (form.personalName.trim().isEmpty()) {
            _uiState.update { state ->
                state.copy(profileFormState = form.copy(personalNameError = ProfileFormError.PERSONAL_NAME_REQUIRED))
            }
            return
        }
        val repo = userProfileRepository ?: return
        viewModelScope.launch {
            repo.saveProfileDetails(
                personalName = form.personalName,
                businessType = form.businessType,
                businessName = form.businessName,
                businessAddress = form.businessAddress
            )
            _uiState.update {
                it.copy(
                    profileFormState = null,
                    feedbackMessage = FeedbackMessageType.PROFILE_UPDATED
                )
            }
        }
    }

    fun updateProfileField(field: ProfileFieldType, value: String) {
        if (field == ProfileFieldType.PERSONAL_NAME && value.trim().isEmpty()) {
            return
        }
        val repo = userProfileRepository ?: return
        viewModelScope.launch {
            repo.updateProfileField(field, value)
            _uiState.update {
                it.copy(feedbackMessage = FeedbackMessageType.PROFILE_UPDATED)
            }
        }
    }

    fun onProfileImagePicked(uri: Uri) {
        val repo = userProfileRepository ?: return
        viewModelScope.launch {
            val savedPath = repo.saveProfileImageFromUri(uri)
            val msg = if (savedPath != null) {
                FeedbackMessageType.PROFILE_PHOTO_UPDATED
            } else {
                FeedbackMessageType.PROFILE_PHOTO_FAILED
            }
            _uiState.update { it.copy(feedbackMessage = msg) }
        }
    }

    fun removeProfileImage() {
        val repo = userProfileRepository ?: return
        viewModelScope.launch {
            repo.removeProfileImage()
            _uiState.update { it.copy(feedbackMessage = FeedbackMessageType.PROFILE_PHOTO_REMOVED) }
        }
    }

    fun setDefaultAvatar(avatar: DefaultAvatar) {
        val repo = userProfileRepository ?: return
        viewModelScope.launch {
            repo.setDefaultAvatar(avatar)
            _uiState.update { it.copy(feedbackMessage = FeedbackMessageType.PROFILE_AVATAR_UPDATED) }
        }
    }

    fun consumeFeedbackMessage() {
        _uiState.update { it.copy(feedbackMessage = null) }
    }

    // --- Student Mode ---

    fun openStudentModule(moduleId: StudentModuleId) {
        _uiState.update { it.copy(currentScreen = AppScreen.ModuleDetail(moduleId)) }
    }

    fun toggleExerciseAnswer(exerciseId: String) {
        _uiState.update { state ->
            val updated = if (exerciseId in state.revealedExerciseIds) {
                state.revealedExerciseIds - exerciseId
            } else {
                state.revealedExerciseIds + exerciseId
            }
            state.copy(revealedExerciseIds = updated)
        }
    }

    private fun currentOwnerScope(): String =
        AiAssistantUiState.ownerScopeForUid(_uiState.value.cloudSyncState.user?.uid)

    fun openStudentCurriculum(initialLevel: CurriculumLevel? = null) {
        _uiState.update { state ->
            state.copy(
                currentScreen = AppScreen.StudentCurriculum(initialLevel),
                studentState = state.studentState.copy(activeCurriculumLevel = initialLevel)
            )
        }
    }

    fun updateCurriculumSearch(query: String) {
        _uiState.update { state ->
            state.copy(studentState = state.studentState.copy(curriculumSearchQuery = query))
        }
    }

    fun selectCurriculumLevelFilter(level: CurriculumLevel?) {
        _uiState.update { state ->
            state.copy(studentState = state.studentState.copy(activeCurriculumLevel = level))
        }
    }

    fun selectCurriculumDifficultyFilter(tier: DifficultyTier?) {
        _uiState.update { state ->
            state.copy(studentState = state.studentState.copy(curriculumDifficultyFilter = tier))
        }
    }

    fun openStudentLesson(lessonId: String) {
        val ownerScope = currentOwnerScope()
        _uiState.update { it.copy(currentScreen = AppScreen.StudentLessonDetail(lessonId)) }
        studentLearningRepository?.let { repo ->
            viewModelScope.launch {
                repo.markLessonOpened(ownerScope, lessonId)
            }
        }
    }

    fun toggleLessonCompleted(lessonId: String) {
        val ownerScope = currentOwnerScope()
        val currentlyCompleted = lessonId in _uiState.value.studentState.progress.completedLessonIds
        val nextCompleted = !currentlyCompleted
        // Optimistic UI update keeps interaction crisp even before Room emits.
        _uiState.update { state ->
            val updated = if (nextCompleted) {
                state.studentState.progress.completedLessonIds + lessonId
            } else {
                state.studentState.progress.completedLessonIds - lessonId
            }
            state.copy(
                studentState = state.studentState.copy(
                    progress = state.studentState.progress.copy(
                        completedLessonIds = updated,
                        lastOpenedLessonId = lessonId
                    )
                )
            )
        }
        studentLearningRepository?.let { repo ->
            viewModelScope.launch {
                repo.setLessonCompleted(ownerScope, lessonId, nextCompleted)
            }
        }
    }

    fun openStudentWorkshop(initialTab: WorkshopTab = WorkshopTab.JOURNAL) {
        _uiState.update { state ->
            state.copy(
                currentScreen = AppScreen.StudentWorkshop(initialTab),
                studentState = state.studentState.copy(activeWorkshopTab = initialTab)
            )
        }
    }

    fun selectWorkshopTab(tab: WorkshopTab) {
        _uiState.update { state ->
            state.copy(studentState = state.studentState.copy(activeWorkshopTab = tab))
        }
    }

    fun savePracticeJournalEntry(entry: PracticeJournalEntry) {
        val ownerScope = currentOwnerScope()
        studentLearningRepository?.let { repo ->
            viewModelScope.launch {
                repo.savePracticeEntry(ownerScope, entry)
            }
        }
    }

    fun deletePracticeJournalEntry(entryId: Long) {
        val ownerScope = currentOwnerScope()
        studentLearningRepository?.let { repo ->
            viewModelScope.launch {
                repo.deletePracticeEntry(ownerScope, entryId)
            }
        }
    }

    fun loadSampleWorkshopCycle() {
        val ownerScope = currentOwnerScope()
        studentLearningRepository?.let { repo ->
            viewModelScope.launch {
                repo.loadSampleCycle(ownerScope)
            }
        }
    }

    fun clearPracticeWorkshop() {
        val ownerScope = currentOwnerScope()
        studentLearningRepository?.let { repo ->
            viewModelScope.launch {
                repo.clearPracticeEntries(ownerScope)
            }
        }
    }

    fun openStudentQuiz(initialLevel: CurriculumLevel? = null) {
        _uiState.update { state ->
            state.copy(
                currentScreen = AppScreen.StudentQuiz(initialLevel = initialLevel, initialLessonId = null),
                returnToLessonId = null,
                studentState = state.studentState.copy(
                    activeQuizLevel = initialLevel,
                    activeQuizChapterId = null
                )
            )
        }
    }

    fun openStudentChapterQuiz(lessonId: String) {
        val lesson = com.example.data.student.StudentCurriculumCatalog.getLesson(lessonId)
        val level = lesson?.level
        _uiState.update { state ->
            state.copy(
                currentScreen = AppScreen.StudentQuiz(initialLevel = level, initialLessonId = lessonId),
                returnToLessonId = lessonId,
                studentState = state.studentState.copy(
                    activeQuizLevel = level,
                    activeQuizChapterId = lessonId,
                    quizDifficultyFilter = null,
                    quizTypeFilter = null
                )
            )
        }
    }

    fun selectQuizChapterFilter(chapterId: String?) {
        _uiState.update { state ->
            state.copy(
                studentState = state.studentState.copy(activeQuizChapterId = chapterId)
            )
        }
    }

    fun selectQuizLevelFilter(level: CurriculumLevel?) {
        _uiState.update { state ->
            state.copy(
                studentState = state.studentState.copy(
                    activeQuizLevel = level,
                    activeQuizChapterId = if (level != state.studentState.activeQuizLevel) null else state.studentState.activeQuizChapterId
                )
            )
        }
    }

    fun selectQuizDifficultyFilter(tier: DifficultyTier?) {
        _uiState.update { state ->
            state.copy(studentState = state.studentState.copy(quizDifficultyFilter = tier))
        }
    }

    fun selectQuizTypeFilter(type: QuizQuestionType?) {
        _uiState.update { state ->
            state.copy(studentState = state.studentState.copy(quizTypeFilter = type))
        }
    }

    fun saveQuizAttempt(
        levelName: String,
        topicId: String,
        difficulty: String,
        totalQuestions: Int,
        correctCount: Int
    ) {
        val ownerScope = currentOwnerScope()
        studentLearningRepository?.let { repo ->
            viewModelScope.launch {
                repo.saveQuizAttempt(
                    ownerScope = ownerScope,
                    levelName = levelName,
                    topicId = topicId,
                    difficulty = difficulty,
                    totalQuestions = totalQuestions,
                    correctCount = correctCount
                )
            }
        }
    }

    /**
     * Opens Student Mode AI Tutor pre-filled with an educational prompt and topic metadata ONLY.
     * Strictly guarantees NO Business Mode financial data is ever attached.
     */
    fun askAiTutorAboutTopic(
        topicTitle: String,
        levelLabel: String,
        difficultyLabel: String,
        suggestedPrompt: String
    ) {
        pendingStudentTutorContext = buildString {
            appendLine("[STUDENT TOPIC CONTEXT — NO BUSINESS DATA]")
            appendLine("Curriculum Level: $levelLabel")
            appendLine("Difficulty Tier: $difficultyLabel")
            append("Topic: $topicTitle")
        }
        _uiState.update { state ->
            val ownerScope = AiAssistantUiState.ownerScopeForUid(state.cloudSyncState.user?.uid)
            state.copy(
                selectedMode = AppMode.STUDENT,
                currentScreen = AppScreen.AiAssistant,
                aiState = state.aiState.copy(
                    ownerScope = ownerScope,
                    inputText = suggestedPrompt,
                    isReportContextAllowed = false,
                    isContextBlockedByMismatch = false
                )
            )
        }
    }

    // --- Phase 06: Inventory Management ---

    fun openInventory(initialTab: InventoryTab = InventoryTab.PRODUCTS) {
        _uiState.update {
            it.copy(
                currentScreen = AppScreen.Inventory,
                inventoryTab = initialTab,
                returnToInventory = false,
                returnToDueManagement = false,
                returnToFinancialReports = false
            )
        }
    }

    fun openProductDetail(productId: Long) {
        _uiState.update {
            it.copy(
                currentScreen = AppScreen.ProductDetail(productId),
                returnToInventory = true
            )
        }
    }

    fun selectInventoryTab(tab: InventoryTab) {
        _uiState.update { it.copy(inventoryTab = tab) }
    }

    fun selectInventoryProductFilter(filter: InventoryProductFilter) {
        _uiState.update { it.copy(inventoryProductFilter = filter) }
    }

    fun updateInventorySearchQuery(query: String) {
        _uiState.update { it.copy(inventorySearchQuery = query) }
    }

    fun openAddProductForm() {
        _uiState.update { it.copy(productFormState = ProductFormState()) }
    }

    fun openEditProductForm(product: ProductRecord) {
        _uiState.update {
            it.copy(
                productFormState = ProductFormState(
                    editingProductId = product.id,
                    name = product.name,
                    sku = product.sku,
                    category = product.category,
                    description = product.description,
                    unit = product.unit,
                    purchasePriceInput = CurrencyUtils.formatPaisaForInput(product.purchasePricePaisa),
                    sellingPriceInput = CurrencyUtils.formatPaisaForInput(product.sellingPricePaisa),
                    initialStockInput = InventoryCalculator.formatQuantityForInput(product.stockQuantityMilli),
                    lowStockThresholdInput = InventoryCalculator.formatQuantityForInput(product.lowStockThresholdMilli)
                )
            )
        }
    }

    fun updateProductFormState(next: ProductFormState) {
        _uiState.update { it.copy(productFormState = next) }
    }

    fun closeProductForm() {
        _uiState.update { it.copy(productFormState = null, isSavingInventory = false) }
    }

    fun submitProductForm() {
        val currentState = _uiState.value
        if (currentState.isSavingInventory) return
        val form = currentState.productFormState ?: return

        when (val result = InventoryCalculator.validateProductForm(form)) {
            is ProductValidationResult.Invalid -> {
                _uiState.update {
                    it.copy(
                        isSavingInventory = false,
                        productFormState = form.copy(
                            nameError = result.nameError,
                            purchasePriceError = result.purchasePriceError,
                            sellingPriceError = result.sellingPriceError,
                            stockError = result.stockError,
                            thresholdError = result.thresholdError
                        )
                    )
                }
            }
            is ProductValidationResult.Valid -> {
                val repo = inventoryRepository ?: return
                val editingId = form.editingProductId
                _uiState.update { it.copy(isSavingInventory = true) }
                viewModelScope.launch {
                    try {
                        if (editingId != null) {
                            val existing = _uiState.value.products.firstOrNull { it.id == editingId }
                            if (existing != null) {
                                repo.updateProduct(
                                    existing = existing,
                                    name = result.name,
                                    sku = result.sku,
                                    category = result.category,
                                    description = result.description,
                                    unit = result.unit,
                                    purchasePricePaisa = result.purchasePricePaisa,
                                    sellingPricePaisa = result.sellingPricePaisa,
                                    lowStockThresholdMilli = result.lowStockThresholdMilli
                                )
                            }
                            val refreshed = repo.getProductById(editingId)
                            _uiState.update { state ->
                                applyRefreshedProduct(state, refreshed).copy(
                                    productFormState = null,
                                    isSavingInventory = false,
                                    feedbackMessage = FeedbackMessageType.PRODUCT_UPDATED
                                )
                            }
                        } else {
                            val openingNote = if (_uiState.value.language == AppLanguage.BN) {
                                "প্রারম্ভিক স্টক"
                            } else {
                                "Initial stock"
                            }
                            repo.createProduct(
                                name = result.name,
                                sku = result.sku,
                                category = result.category,
                                description = result.description,
                                unit = result.unit,
                                purchasePricePaisa = result.purchasePricePaisa,
                                sellingPricePaisa = result.sellingPricePaisa,
                                initialStockMilli = result.initialStockMilli,
                                lowStockThresholdMilli = result.lowStockThresholdMilli,
                                initialStockNote = openingNote
                            )
                            _uiState.update {
                                it.copy(
                                    productFormState = null,
                                    isSavingInventory = false,
                                    feedbackMessage = FeedbackMessageType.PRODUCT_ADDED
                                )
                            }
                        }
                    } catch (e: Exception) {
                        _uiState.update { it.copy(isSavingInventory = false) }
                        throw e
                    }
                }
            }
        }
    }

    fun requestDeleteProduct(product: ProductRecord) {
        _uiState.update { it.copy(pendingDeleteProduct = product) }
    }

    fun dismissDeleteProductDialog() {
        _uiState.update { it.copy(pendingDeleteProduct = null) }
    }

    fun confirmDeleteProduct() {
        val product = _uiState.value.pendingDeleteProduct ?: return
        val repo = inventoryRepository ?: return
        viewModelScope.launch {
            repo.deleteProductById(product.id)
            _uiState.update { state ->
                val nextScreen = if (state.currentScreen is AppScreen.ProductDetail &&
                    state.currentScreen.productId == product.id
                ) {
                    AppScreen.Inventory
                } else {
                    state.currentScreen
                }
                state.copy(
                    pendingDeleteProduct = null,
                    currentScreen = nextScreen,
                    feedbackMessage = FeedbackMessageType.PRODUCT_DELETED
                )
            }
        }
    }

    fun openPurchaseForm(product: ProductRecord? = null) {
        val chosen = product ?: _uiState.value.products.firstOrNull()
        _uiState.update {
            it.copy(
                purchaseFormState = PurchaseFormState(
                    productId = chosen?.id,
                    unitPriceInput = chosen?.let { p -> CurrencyUtils.formatPaisaForInput(p.purchasePricePaisa) }.orEmpty(),
                    dateEpochMillis = System.currentTimeMillis()
                )
            )
        }
    }

    fun updatePurchaseFormState(next: PurchaseFormState) {
        _uiState.update { it.copy(purchaseFormState = next) }
    }

    fun closePurchaseForm() {
        _uiState.update { it.copy(purchaseFormState = null, isSavingInventory = false) }
    }

    fun submitPurchaseForm() {
        val currentState = _uiState.value
        if (currentState.isSavingInventory) return
        val form = currentState.purchaseFormState ?: return

        when (val result = InventoryCalculator.validatePurchaseForm(form)) {
            is PurchaseValidationResult.Invalid -> {
                _uiState.update {
                    it.copy(
                        isSavingInventory = false,
                        purchaseFormState = form.copy(
                            productError = result.productError,
                            quantityError = result.quantityError,
                            priceError = result.priceError,
                            supplierError = result.supplierError,
                            dateError = result.dateError
                        )
                    )
                }
            }
            is PurchaseValidationResult.Valid -> {
                val repo = inventoryRepository ?: return
                val product = currentState.products.firstOrNull { it.id == result.productId }
                val supplier = form.supplierId?.let { id ->
                    currentState.parties.firstOrNull { it.id == id && it.type == PartyType.SUPPLIER }
                }
                if (form.paymentMethod == PaymentMethod.CREDIT && supplier == null) {
                    _uiState.update {
                        it.copy(
                            isSavingInventory = false,
                            purchaseFormState = form.copy(supplierError = InventoryFormError.SUPPLIER_REQUIRED_FOR_CREDIT)
                        )
                    }
                    return
                }
                val supplierDisplayName = supplier?.name ?: form.supplierNameInput.trim()
                val label = if (currentState.language == AppLanguage.BN) "পণ্য ক্রয়" else "Inventory purchase"
                val desc = if (product != null) "$label: ${product.name}" else label
                _uiState.update { it.copy(isSavingInventory = true) }
                viewModelScope.launch {
                    try {
                        val op = repo.recordPurchase(
                            productId = result.productId,
                            supplierId = supplier?.id,
                            supplierName = supplierDisplayName,
                            quantityMilli = result.quantityMilli,
                            unitPricePaisa = result.unitPricePaisa,
                            totalPaisa = result.totalPaisa,
                            paymentMethod = form.paymentMethod,
                            dateEpochMillis = result.dateEpochMillis,
                            dueDateEpochMillis = form.dueDateEpochMillis,
                            note = form.note.ifBlank { desc },
                            cashDescription = desc
                        )
                        val refreshed = if (op is InventoryOperationResult.Success) {
                            repo.getProductById(result.productId)
                        } else null
                        _uiState.update { state ->
                            if (op is InventoryOperationResult.Success) {
                                applyRefreshedProduct(state, refreshed).copy(
                                    purchaseFormState = null,
                                    isSavingInventory = false,
                                    feedbackMessage = FeedbackMessageType.PURCHASE_RECORDED
                                )
                            } else {
                                state.copy(
                                    isSavingInventory = false,
                                    purchaseFormState = form.copy(productError = InventoryFormError.PRODUCT_REQUIRED)
                                )
                            }
                        }
                    } catch (e: Exception) {
                        _uiState.update { it.copy(isSavingInventory = false) }
                        throw e
                    }
                }
            }
        }
    }

    fun openSaleForm(product: ProductRecord? = null) {
        val chosen = product ?: _uiState.value.products.firstOrNull { it.stockQuantityMilli > 0L }
            ?: _uiState.value.products.firstOrNull()
        _uiState.update {
            it.copy(
                saleFormState = SaleFormState(
                    productId = chosen?.id,
                    unitSalePriceInput = chosen?.let { p -> CurrencyUtils.formatPaisaForInput(p.sellingPricePaisa) }.orEmpty(),
                    dateEpochMillis = System.currentTimeMillis()
                )
            )
        }
    }

    fun updateSaleFormState(next: SaleFormState) {
        _uiState.update { it.copy(saleFormState = next) }
    }

    fun closeSaleForm() {
        _uiState.update { it.copy(saleFormState = null, isSavingInventory = false) }
    }

    fun submitSaleForm() {
        val currentState = _uiState.value
        if (currentState.isSavingInventory) return
        val form = currentState.saleFormState ?: return
        val selectedProduct = form.productId?.let { id -> currentState.products.firstOrNull { it.id == id } }

        when (val result = InventoryCalculator.validateSaleForm(form, selectedProduct?.stockQuantityMilli)) {
            is SaleValidationResult.Invalid -> {
                _uiState.update {
                    it.copy(
                        isSavingInventory = false,
                        saleFormState = form.copy(
                            productError = result.productError,
                            quantityError = result.quantityError,
                            priceError = result.priceError,
                            customerError = result.customerError,
                            dateError = result.dateError
                        )
                    )
                }
            }
            is SaleValidationResult.Valid -> {
                val repo = inventoryRepository ?: return
                val customer = form.customerId?.let { id ->
                    currentState.parties.firstOrNull { it.id == id && it.type == PartyType.CUSTOMER }
                }
                if (form.paymentMethod == PaymentMethod.CREDIT && customer == null) {
                    _uiState.update {
                        it.copy(
                            isSavingInventory = false,
                            saleFormState = form.copy(customerError = InventoryFormError.CUSTOMER_REQUIRED_FOR_CREDIT)
                        )
                    }
                    return
                }
                val customerDisplayName = customer?.name ?: form.customerNameInput.trim()
                val label = if (currentState.language == AppLanguage.BN) "পণ্য বিক্রয়" else "Inventory sale"
                val desc = if (selectedProduct != null) "$label: ${selectedProduct.name}" else label
                _uiState.update { it.copy(isSavingInventory = true) }
                viewModelScope.launch {
                    try {
                        val op = repo.recordSale(
                            productId = result.productId,
                            customerId = customer?.id,
                            customerName = customerDisplayName,
                            quantityMilli = result.quantityMilli,
                            unitSalePricePaisa = result.unitSalePricePaisa,
                            totalAmountPaisa = result.totalAmountPaisa,
                            paymentMethod = form.paymentMethod,
                            dateEpochMillis = result.dateEpochMillis,
                            dueDateEpochMillis = form.dueDateEpochMillis,
                            note = form.note.ifBlank { desc },
                            cashDescription = desc
                        )
                        val refreshed = if (op is InventoryOperationResult.Success) {
                            repo.getProductById(result.productId)
                        } else null
                        _uiState.update { state ->
                            when (op) {
                                is InventoryOperationResult.Success -> applyRefreshedProduct(state, refreshed).copy(
                                    saleFormState = null,
                                    isSavingInventory = false,
                                    feedbackMessage = FeedbackMessageType.SALE_RECORDED
                                )
                                is InventoryOperationResult.InsufficientStock -> state.copy(
                                    isSavingInventory = false,
                                    saleFormState = form.copy(quantityError = InventoryFormError.INSUFFICIENT_STOCK),
                                    feedbackMessage = FeedbackMessageType.INSUFFICIENT_STOCK
                                )
                                InventoryOperationResult.ProductNotFound -> state.copy(
                                    isSavingInventory = false,
                                    saleFormState = form.copy(productError = InventoryFormError.PRODUCT_REQUIRED)
                                )
                            }
                        }
                    } catch (e: Exception) {
                        _uiState.update { it.copy(isSavingInventory = false) }
                        throw e
                    }
                }
            }
        }
    }

    fun openStockAdjustmentForm(product: ProductRecord) {
        _uiState.update {
            it.copy(
                stockAdjustmentFormState = StockAdjustmentFormState(
                    productId = product.id,
                    productName = product.name,
                    currentStockMilli = product.stockQuantityMilli,
                    productUnit = product.unit,
                    isIncrease = true,
                    quantityInput = "",
                    note = "",
                    dateEpochMillis = System.currentTimeMillis()
                )
            )
        }
    }

    fun updateStockAdjustmentFormState(next: StockAdjustmentFormState) {
        _uiState.update { it.copy(stockAdjustmentFormState = next) }
    }

    fun closeStockAdjustmentForm() {
        _uiState.update { it.copy(stockAdjustmentFormState = null, isSavingInventory = false) }
    }

    fun submitStockAdjustmentForm() {
        val currentState = _uiState.value
        if (currentState.isSavingInventory) return
        val form = currentState.stockAdjustmentFormState ?: return
        val liveStock = currentState.products.firstOrNull { it.id == form.productId }?.stockQuantityMilli
            ?: form.currentStockMilli
        val liveForm = form.copy(currentStockMilli = liveStock)

        when (val result = InventoryCalculator.validateAdjustmentForm(liveForm)) {
            is AdjustmentValidationResult.Invalid -> {
                _uiState.update {
                    it.copy(
                        isSavingInventory = false,
                        stockAdjustmentFormState = liveForm.copy(quantityError = result.quantityError)
                    )
                }
            }
            is AdjustmentValidationResult.Valid -> {
                val repo = inventoryRepository ?: return
                val defaultNote = if (currentState.language == AppLanguage.BN) "স্টক সমন্বয়" else "Stock adjustment"
                _uiState.update { it.copy(isSavingInventory = true) }
                viewModelScope.launch {
                    try {
                        val op = repo.adjustStock(
                            productId = liveForm.productId,
                            isIncrease = liveForm.isIncrease,
                            quantityMilli = result.quantityMilli,
                            note = liveForm.note.ifBlank { defaultNote },
                            dateEpochMillis = liveForm.dateEpochMillis
                        )
                        val refreshed = if (op is InventoryOperationResult.Success) {
                            repo.getProductById(liveForm.productId)
                        } else null
                        _uiState.update { state ->
                            when (op) {
                                is InventoryOperationResult.Success -> applyRefreshedProduct(state, refreshed).copy(
                                    stockAdjustmentFormState = null,
                                    isSavingInventory = false,
                                    feedbackMessage = FeedbackMessageType.STOCK_ADJUSTED
                                )
                                is InventoryOperationResult.InsufficientStock -> state.copy(
                                    isSavingInventory = false,
                                    stockAdjustmentFormState = liveForm.copy(quantityError = InventoryFormError.INSUFFICIENT_STOCK),
                                    feedbackMessage = FeedbackMessageType.INSUFFICIENT_STOCK
                                )
                                InventoryOperationResult.ProductNotFound -> state.copy(
                                    isSavingInventory = false,
                                    stockAdjustmentFormState = null
                                )
                            }
                        }
                    } catch (e: Exception) {
                        _uiState.update { it.copy(isSavingInventory = false) }
                        throw e
                    }
                }
            }
        }
    }

    private fun applyRefreshedProduct(
        state: HisabBondhuUiState,
        refreshed: ProductRecord?
    ): HisabBondhuUiState {
        if (refreshed == null) return state
        val updatedProducts = if (state.products.any { it.id == refreshed.id }) {
            state.products.map { if (it.id == refreshed.id) refreshed else it }
        } else {
            state.products + refreshed
        }
        val updatedSummary = InventoryCalculator.computeInventorySummary(
            products = updatedProducts,
            purchases = state.inventoryPurchases,
            sales = state.inventorySales
        )
        return state.copy(
            products = updatedProducts,
            inventorySummary = updatedSummary
        )
    }

    fun quickCreatePartyForInventory(
        type: PartyType,
        name: String,
        phone: String,
        onResult: (QuickCreatePartyResult) -> Unit = {}
    ) {
        val repo = partyRepository ?: return
        viewModelScope.launch {
            val result = repo.createQuickParty(type = type, name = name, phone = phone)
            if (result is QuickCreatePartyResult.Created) {
                val party = result.party
                _uiState.update { state ->
                    val updatedParties = if (state.parties.any { it.id == party.id }) {
                        state.parties
                    } else {
                        state.parties + party
                    }
                    when (type) {
                        PartyType.SUPPLIER -> state.copy(
                            parties = updatedParties,
                            purchaseFormState = state.purchaseFormState?.copy(
                                supplierId = party.id,
                                supplierNameInput = party.name,
                                supplierError = null
                            ),
                            feedbackMessage = FeedbackMessageType.SUPPLIER_ADDED
                        )
                        PartyType.CUSTOMER -> state.copy(
                            parties = updatedParties,
                            saleFormState = state.saleFormState?.copy(
                                customerId = party.id,
                                customerNameInput = party.name,
                                customerError = null
                            ),
                            feedbackMessage = FeedbackMessageType.CUSTOMER_ADDED
                        )
                    }
                }
            }
            onResult(result)
        }
    }

    fun navigateToWelcome() {
        _uiState.update {
            it.copy(
                currentScreen = AppScreen.Welcome,
                selectedRecord = null,
                formState = null,
                pendingDeleteRecord = null,
                partyFormState = null,
                partyPaymentFormState = null,
                pendingDeleteParty = null,
                pendingDeletePartyEntry = null,
                productFormState = null,
                purchaseFormState = null,
                saleFormState = null,
                stockAdjustmentFormState = null,
                pendingDeleteProduct = null
            )
        }
    }

    fun navigateBack() {
        _uiState.update { state ->
            when {
                state.pendingDeleteProduct != null -> state.copy(pendingDeleteProduct = null)
                state.stockAdjustmentFormState != null -> state.copy(stockAdjustmentFormState = null)
                state.saleFormState != null -> state.copy(saleFormState = null)
                state.purchaseFormState != null -> state.copy(purchaseFormState = null)
                state.productFormState != null -> state.copy(productFormState = null)
                state.pendingDeletePartyEntry != null -> state.copy(pendingDeletePartyEntry = null)
                state.pendingDeleteParty != null -> state.copy(pendingDeleteParty = null)
                state.partyPaymentFormState != null -> state.copy(partyPaymentFormState = null)
                state.partyFormState != null -> state.copy(partyFormState = null)
                state.profileFormState != null -> state.copy(profileFormState = null)
                state.pendingDeleteRecord != null -> state.copy(pendingDeleteRecord = null)
                state.formState != null -> state.copy(formState = null)
                state.selectedRecord != null -> state.copy(selectedRecord = null)
                state.currentScreen is AppScreen.ProductDetail -> state.copy(
                    currentScreen = AppScreen.Inventory,
                    returnToInventory = false
                )
                state.currentScreen is AppScreen.Inventory -> state.copy(
                    currentScreen = AppScreen.Main,
                    returnToInventory = false
                )
                state.currentScreen is AppScreen.PartyDetail -> {
                    when {
                        state.returnToFinancialReports -> state.copy(
                            currentScreen = AppScreen.FinancialReports,
                            returnToFinancialReports = false
                        )
                        state.returnToDueManagement -> state.copy(
                            currentScreen = AppScreen.DueManagement,
                            returnToDueManagement = false
                        )
                        else -> state.copy(currentScreen = AppScreen.Main)
                    }
                }
                state.currentScreen is AppScreen.FinancialReports -> state.copy(
                    currentScreen = AppScreen.Main,
                    returnToFinancialReports = false
                )
                state.currentScreen is AppScreen.AiAssistant -> state.copy(currentScreen = AppScreen.Main)
                state.currentScreen is AppScreen.DueManagement -> state.copy(currentScreen = AppScreen.Main, returnToDueManagement = false)
                state.currentScreen is AppScreen.ModuleDetail -> state.copy(currentScreen = AppScreen.Main)
                state.currentScreen is AppScreen.StudentLessonDetail -> state.copy(
                    currentScreen = AppScreen.StudentCurriculum(state.studentState.activeCurriculumLevel)
                )
                state.currentScreen is AppScreen.StudentCurriculum -> state.copy(currentScreen = AppScreen.Main)
                state.currentScreen is AppScreen.StudentWorkshop -> state.copy(currentScreen = AppScreen.Main)
                state.currentScreen is AppScreen.StudentQuiz -> {
                    val backLessonId = state.returnToLessonId
                    if (backLessonId != null) {
                        state.copy(
                            currentScreen = AppScreen.StudentLessonDetail(backLessonId),
                            returnToLessonId = null
                        )
                    } else {
                        state.copy(currentScreen = AppScreen.Main)
                    }
                }
                state.currentScreen == AppScreen.Main && state.activeTab != MainTab.DASHBOARD -> {
                    state.copy(activeTab = MainTab.DASHBOARD)
                }
                state.currentScreen == AppScreen.Main -> state.copy(currentScreen = AppScreen.Welcome)
                else -> state
            }
        }
    }

    // ---- Gemini AI Assistant Actions ----

    fun openAiAssistant() {
        _uiState.update { state ->
            val isMismatch = state.cloudSyncState.status == SyncStatus.ACCOUNT_MISMATCH
            val ownerScope = AiAssistantUiState.ownerScopeForUid(state.cloudSyncState.user?.uid)
            state.copy(
                currentScreen = AppScreen.AiAssistant,
                aiState = state.aiState.copy(
                    ownerScope = ownerScope,
                    isReportContextAllowed = state.selectedMode == AppMode.BUSINESS && !isMismatch,
                    isContextBlockedByMismatch = state.selectedMode == AppMode.BUSINESS && isMismatch
                )
            )
        }
    }

    fun updateAiInput(text: String) {
        _uiState.update { state ->
            state.copy(aiState = state.aiState.copy(inputText = text))
        }
    }

    fun sendAiPrompt(rawPrompt: String, saveUserMessageToHistory: Boolean = true) {
        val prompt = rawPrompt.trim()
        if (prompt.isEmpty()) return
        val aiRepo = aiAssistantRepository ?: run {
            _uiState.update { state ->
                state.copy(
                    aiState = state.aiState.copy(
                        errorKind = AiErrorKind.GENERIC,
                        errorDetail = "AI service is not initialized.",
                        lastFailedPrompt = prompt
                    )
                )
            }
            return
        }
        val snapshot = _uiState.value
        if (snapshot.aiState.isBusy) return

        val ownerScope = AiAssistantUiState.ownerScopeForUid(snapshot.cloudSyncState.user?.uid)
        val mode = snapshot.selectedMode
        val language = snapshot.language
        val isOnline = networkMonitor?.isCurrentlyOnline() ?: snapshot.cloudSyncState.isOnline
        val historyBeforePrompt = snapshot.aiState.messages.toList()
        val isMismatch = snapshot.cloudSyncState.status == SyncStatus.ACCOUNT_MISMATCH

        val financialContext = AiFinancialContextBuilder.build(
            mode = mode,
            language = language,
            isAccountMismatch = isMismatch,
            isAuthenticated = snapshot.cloudSyncState.user != null,
            userProfile = snapshot.userProfile,
            summary = snapshot.financialSummary,
            reportsBundle = snapshot.financialReportsBundle,
            partySummary = snapshot.partySummary,
            dueOverview = snapshot.dueOverview,
            inventorySummary = snapshot.inventorySummary,
            records = snapshot.businessRecords,
            parties = snapshot.parties,
            products = snapshot.products
        )

        if (!isOnline) {
            _uiState.update { state ->
                state.copy(
                    aiState = state.aiState.copy(
                        inputText = if (saveUserMessageToHistory) "" else state.aiState.inputText,
                        isLoading = false,
                        streamingText = "",
                        errorKind = AiErrorKind.OFFLINE,
                        errorDetail = "No internet connection.",
                        lastFailedPrompt = prompt
                    )
                )
            }
            if (saveUserMessageToHistory) {
                viewModelScope.launch {
                    aiRepo.saveUserMessage(ownerScope, mode, prompt)
                }
            }
            return
        }

        aiRequestJob?.cancel()
        aiRequestJob = viewModelScope.launch {
            _uiState.update { state ->
                state.copy(
                    aiState = state.aiState.copy(
                        inputText = "",
                        isLoading = true,
                        streamingText = "",
                        errorKind = AiErrorKind.NONE,
                        errorDetail = null,
                        lastFailedPrompt = null,
                        isReportContextAllowed = financialContext.isAllowed,
                        isContextBlockedByMismatch = financialContext.isBlockedByMismatch
                    )
                )
            }

            try {
                if (saveUserMessageToHistory) {
                    aiRepo.saveUserMessage(ownerScope, mode, prompt)
                }

                val effectiveContextBlock = if (mode == AppMode.STUDENT) {
                    val topicCtx = pendingStudentTutorContext.orEmpty()
                    pendingStudentTutorContext = null
                    topicCtx
                } else {
                    financialContext.promptBlock
                }

                aiRepo.generateAndSaveReply(
                    ownerScope = ownerScope,
                    mode = mode,
                    language = language,
                    historyBeforePrompt = historyBeforePrompt,
                    userPrompt = prompt,
                    financialContextBlock = effectiveContextBlock,
                    onChunk = { accumulated ->
                        _uiState.update { state ->
                            if (state.aiState.ownerScope == ownerScope && state.selectedMode == mode) {
                                state.copy(
                                    aiState = state.aiState.copy(
                                        isLoading = false,
                                        streamingText = accumulated
                                    )
                                )
                            } else {
                                state
                            }
                        }
                    }
                )

                _uiState.update { state ->
                    if (state.aiState.ownerScope == ownerScope && state.selectedMode == mode) {
                        state.copy(
                            aiState = state.aiState.copy(
                                isLoading = false,
                                streamingText = "",
                                errorKind = AiErrorKind.NONE,
                                errorDetail = null,
                                lastFailedPrompt = null
                            )
                        )
                    } else {
                        state
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: AiServiceException) {
                _uiState.update { state ->
                    if (state.aiState.ownerScope == ownerScope && state.selectedMode == mode) {
                        state.copy(
                            aiState = state.aiState.copy(
                                isLoading = false,
                                streamingText = "",
                                errorKind = e.kind,
                                errorDetail = e.message,
                                lastFailedPrompt = prompt
                            )
                        )
                    } else {
                        state
                    }
                }
            } catch (e: Exception) {
                val kind = AiErrorClassifier.classify(e)
                _uiState.update { state ->
                    if (state.aiState.ownerScope == ownerScope && state.selectedMode == mode) {
                        state.copy(
                            aiState = state.aiState.copy(
                                isLoading = false,
                                streamingText = "",
                                errorKind = kind,
                                errorDetail = e.localizedMessage ?: "AI request failed.",
                                lastFailedPrompt = prompt
                            )
                        )
                    } else {
                        state
                    }
                }
            }
        }
    }

    fun retryLastAiPrompt() {
        val lastFailed = _uiState.value.aiState.lastFailedPrompt ?: return
        sendAiPrompt(lastFailed, saveUserMessageToHistory = false)
    }

    fun clearAiChat() {
        val aiRepo = aiAssistantRepository ?: return
        val snapshot = _uiState.value
        val ownerScope = AiAssistantUiState.ownerScopeForUid(snapshot.cloudSyncState.user?.uid)
        val mode = snapshot.selectedMode
        aiRequestJob?.cancel()
        viewModelScope.launch {
            aiRepo.clearConversation(ownerScope, mode)
            _uiState.update { state ->
                state.copy(
                    aiState = state.aiState.copy(
                        messages = emptyList(),
                        isLoading = false,
                        streamingText = "",
                        errorKind = AiErrorKind.NONE,
                        errorDetail = null,
                        lastFailedPrompt = null
                    ),
                    feedbackMessage = FeedbackMessageType.AI_CHAT_CLEARED
                )
            }
        }
    }
    private fun observeAndPersistNavigationState() {
        viewModelScope.launch {
            _uiState
                .map { state ->
                    PersistedUiSnapshot(
                        screen = state.currentScreen,
                        mode = state.selectedMode,
                        tab = state.activeTab,
                        language = state.language,
                        activePartyTab = state.activePartyTab,
                        partySearchQuery = state.partySearchQuery,
                        inventoryTab = state.inventoryTab,
                        inventoryProductFilter = state.inventoryProductFilter,
                        inventorySearchQuery = state.inventorySearchQuery,
                        returnToDueManagement = state.returnToDueManagement,
                        returnToFinancialReports = state.returnToFinancialReports,
                        returnToInventory = state.returnToInventory,
                        returnToLessonId = state.returnToLessonId,
                        studentCurriculumLevel = state.studentState.activeCurriculumLevel,
                        studentCurriculumSearch = state.studentState.curriculumSearchQuery,
                        studentCurriculumDifficulty = state.studentState.curriculumDifficultyFilter,
                        studentWorkshopTab = state.studentState.activeWorkshopTab,
                        studentQuizLevel = state.studentState.activeQuizLevel,
                        studentQuizChapterId = state.studentState.activeQuizChapterId,
                        studentQuizDifficulty = state.studentState.quizDifficultyFilter,
                        studentQuizType = state.studentState.quizTypeFilter,
                        aiInputDraft = state.aiState.inputText
                    )
                }
                .distinctUntilChanged()
                .collect { snap ->
                    persistSnapshot(savedStateHandle, snap)
                }
        }
    }

    private data class PersistedUiSnapshot(
        val screen: AppScreen,
        val mode: AppMode,
        val tab: MainTab,
        val language: AppLanguage,
        val activePartyTab: PartyType,
        val partySearchQuery: String,
        val inventoryTab: InventoryTab,
        val inventoryProductFilter: InventoryProductFilter,
        val inventorySearchQuery: String,
        val returnToDueManagement: Boolean,
        val returnToFinancialReports: Boolean,
        val returnToInventory: Boolean,
        val returnToLessonId: String?,
        val studentCurriculumLevel: CurriculumLevel?,
        val studentCurriculumSearch: String,
        val studentCurriculumDifficulty: DifficultyTier?,
        val studentWorkshopTab: WorkshopTab,
        val studentQuizLevel: CurriculumLevel?,
        val studentQuizChapterId: String?,
        val studentQuizDifficulty: DifficultyTier?,
        val studentQuizType: QuizQuestionType?,
        val aiInputDraft: String
    )

    companion object {
        internal const val KEY_COMPLETED_ONBOARDING = "nav_completed_onboarding"
        private const val KEY_SCREEN = "nav_screen"
        private const val KEY_ARG_LONG = "nav_arg_long"
        private const val KEY_ARG_STR = "nav_arg_str"
        private const val KEY_ARG_STR2 = "nav_arg_str2"
        private const val KEY_MODE = "nav_mode"
        private const val KEY_TAB = "nav_tab"
        private const val KEY_LANG = "nav_lang"
        private const val KEY_PARTY_TAB = "nav_party_tab"
        private const val KEY_PARTY_SEARCH = "nav_party_search"
        private const val KEY_INV_TAB = "nav_inv_tab"
        private const val KEY_INV_FILTER = "nav_inv_filter"
        private const val KEY_INV_SEARCH = "nav_inv_search"
        private const val KEY_RETURN_DUE = "nav_return_due"
        private const val KEY_RETURN_REPORTS = "nav_return_reports"
        private const val KEY_RETURN_INV = "nav_return_inv"
        private const val KEY_RETURN_LESSON = "nav_return_lesson"
        private const val KEY_STU_CURR_LEVEL = "stu_curr_level"
        private const val KEY_STU_CURR_SEARCH = "stu_curr_search"
        private const val KEY_STU_CURR_DIFF = "stu_curr_diff"
        private const val KEY_STU_WORKSHOP_TAB = "stu_workshop_tab"
        private const val KEY_STU_QUIZ_LEVEL = "stu_quiz_level"
        private const val KEY_STU_QUIZ_CHAPTER = "stu_quiz_chapter"
        private const val KEY_STU_QUIZ_DIFF = "stu_quiz_diff"
        private const val KEY_STU_QUIZ_TYPE = "stu_quiz_type"
        private const val KEY_AI_INPUT_DRAFT = "ai_input_draft"

        private fun persistSnapshot(handle: SavedStateHandle, snap: PersistedUiSnapshot) {
            val isPostWelcome = snap.screen !is AppScreen.Splash && snap.screen !is AppScreen.Welcome
            if (isPostWelcome) {
                handle[KEY_COMPLETED_ONBOARDING] = true
            }
            when (val s = snap.screen) {
                is AppScreen.Splash -> handle[KEY_SCREEN] = "SPLASH"
                is AppScreen.Welcome -> handle[KEY_SCREEN] = "WELCOME"
                is AppScreen.Main -> handle[KEY_SCREEN] = "MAIN"
                is AppScreen.ModuleDetail -> {
                    handle[KEY_SCREEN] = "MODULE_DETAIL"
                    handle[KEY_ARG_STR] = s.moduleId.name
                }
                is AppScreen.PartyDetail -> {
                    handle[KEY_SCREEN] = "PARTY_DETAIL"
                    handle[KEY_ARG_LONG] = s.partyId
                }
                is AppScreen.DueManagement -> handle[KEY_SCREEN] = "DUE_MANAGEMENT"
                is AppScreen.FinancialReports -> handle[KEY_SCREEN] = "FINANCIAL_REPORTS"
                is AppScreen.Inventory -> handle[KEY_SCREEN] = "INVENTORY"
                is AppScreen.ProductDetail -> {
                    handle[KEY_SCREEN] = "PRODUCT_DETAIL"
                    handle[KEY_ARG_LONG] = s.productId
                }
                is AppScreen.AiAssistant -> handle[KEY_SCREEN] = "AI_ASSISTANT"
                is AppScreen.StudentCurriculum -> {
                    handle[KEY_SCREEN] = "STUDENT_CURRICULUM"
                    handle[KEY_ARG_STR] = s.initialLevel?.name ?: ""
                }
                is AppScreen.StudentLessonDetail -> {
                    handle[KEY_SCREEN] = "STUDENT_LESSON_DETAIL"
                    handle[KEY_ARG_STR] = s.lessonId
                }
                is AppScreen.StudentWorkshop -> {
                    handle[KEY_SCREEN] = "STUDENT_WORKSHOP"
                    handle[KEY_ARG_STR] = s.initialTab.name
                }
                is AppScreen.StudentQuiz -> {
                    handle[KEY_SCREEN] = "STUDENT_QUIZ"
                    handle[KEY_ARG_STR] = s.initialLevel?.name ?: ""
                    handle[KEY_ARG_STR2] = s.initialLessonId ?: ""
                }
            }
            handle[KEY_MODE] = snap.mode.name
            handle[KEY_TAB] = snap.tab.name
            handle[KEY_LANG] = snap.language.name
            handle[KEY_PARTY_TAB] = snap.activePartyTab.name
            handle[KEY_PARTY_SEARCH] = snap.partySearchQuery
            handle[KEY_INV_TAB] = snap.inventoryTab.name
            handle[KEY_INV_FILTER] = snap.inventoryProductFilter.name
            handle[KEY_INV_SEARCH] = snap.inventorySearchQuery
            handle[KEY_RETURN_DUE] = snap.returnToDueManagement
            handle[KEY_RETURN_REPORTS] = snap.returnToFinancialReports
            handle[KEY_RETURN_INV] = snap.returnToInventory
            handle[KEY_RETURN_LESSON] = snap.returnToLessonId ?: ""
            handle[KEY_STU_CURR_LEVEL] = snap.studentCurriculumLevel?.name ?: ""
            handle[KEY_STU_CURR_SEARCH] = snap.studentCurriculumSearch
            handle[KEY_STU_CURR_DIFF] = snap.studentCurriculumDifficulty?.name ?: ""
            handle[KEY_STU_WORKSHOP_TAB] = snap.studentWorkshopTab.name
            handle[KEY_STU_QUIZ_LEVEL] = snap.studentQuizLevel?.name ?: ""
            handle[KEY_STU_QUIZ_CHAPTER] = snap.studentQuizChapterId ?: ""
            handle[KEY_STU_QUIZ_DIFF] = snap.studentQuizDifficulty?.name ?: ""
            handle[KEY_STU_QUIZ_TYPE] = snap.studentQuizType?.name ?: ""
            handle[KEY_AI_INPUT_DRAFT] = snap.aiInputDraft
        }

        private fun restoreInitialUiState(handle: SavedStateHandle): HisabBondhuUiState {
            val completedOnboarding = handle.get<Boolean>(KEY_COMPLETED_ONBOARDING) == true
            val screenKey = handle.get<String>(KEY_SCREEN)
            val argLong = handle.get<Long>(KEY_ARG_LONG) ?: -1L
            val argStr = handle.get<String>(KEY_ARG_STR).orEmpty()
            val argStr2 = handle.get<String>(KEY_ARG_STR2).orEmpty()

            val restoredScreen: AppScreen = when (screenKey) {
                "MAIN" -> AppScreen.Main
                "MODULE_DETAIL" -> enumOrNull<StudentModuleId>(argStr)?.let { AppScreen.ModuleDetail(it) } ?: AppScreen.Main
                "PARTY_DETAIL" -> if (argLong > 0L) AppScreen.PartyDetail(argLong) else AppScreen.Main
                "DUE_MANAGEMENT" -> AppScreen.DueManagement
                "FINANCIAL_REPORTS" -> AppScreen.FinancialReports
                "INVENTORY" -> AppScreen.Inventory
                "PRODUCT_DETAIL" -> if (argLong > 0L) AppScreen.ProductDetail(argLong) else AppScreen.Inventory
                "AI_ASSISTANT" -> AppScreen.AiAssistant
                "STUDENT_CURRICULUM" -> AppScreen.StudentCurriculum(enumOrNull<CurriculumLevel>(argStr))
                "STUDENT_LESSON_DETAIL" -> if (argStr.isNotBlank()) AppScreen.StudentLessonDetail(argStr) else AppScreen.StudentCurriculum()
                "STUDENT_WORKSHOP" -> AppScreen.StudentWorkshop(enumOrNull<WorkshopTab>(argStr) ?: WorkshopTab.JOURNAL)
                "STUDENT_QUIZ" -> AppScreen.StudentQuiz(
                    initialLevel = enumOrNull<CurriculumLevel>(argStr),
                    initialLessonId = argStr2.takeIf { it.isNotBlank() }
                )
                "WELCOME" -> if (completedOnboarding) AppScreen.Main else AppScreen.Welcome
                "SPLASH" -> if (completedOnboarding) AppScreen.Main else AppScreen.Splash
                else -> if (completedOnboarding) AppScreen.Main else AppScreen.Splash
            }

            val restoredMode = enumOrNull<AppMode>(handle.get<String>(KEY_MODE)) ?: AppMode.BUSINESS
            val restoredTab = enumOrNull<MainTab>(handle.get<String>(KEY_TAB)) ?: MainTab.DASHBOARD
            val restoredLang = enumOrNull<AppLanguage>(handle.get<String>(KEY_LANG)) ?: AppLanguage.BN
            val restoredPartyTab = enumOrNull<PartyType>(handle.get<String>(KEY_PARTY_TAB)) ?: PartyType.CUSTOMER
            val restoredInvTab = enumOrNull<InventoryTab>(handle.get<String>(KEY_INV_TAB)) ?: InventoryTab.PRODUCTS
            val restoredInvFilter = enumOrNull<InventoryProductFilter>(handle.get<String>(KEY_INV_FILTER)) ?: InventoryProductFilter.ALL
            val restoredCurrLevel = enumOrNull<CurriculumLevel>(handle.get<String>(KEY_STU_CURR_LEVEL))
            val restoredCurrDiff = enumOrNull<DifficultyTier>(handle.get<String>(KEY_STU_CURR_DIFF))
            val restoredWorkshopTab = enumOrNull<WorkshopTab>(handle.get<String>(KEY_STU_WORKSHOP_TAB)) ?: WorkshopTab.JOURNAL
            val restoredQuizLevel = enumOrNull<CurriculumLevel>(handle.get<String>(KEY_STU_QUIZ_LEVEL))
            val restoredQuizChapter = handle.get<String>(KEY_STU_QUIZ_CHAPTER)?.takeIf { it.isNotBlank() }
            val restoredQuizDiff = enumOrNull<DifficultyTier>(handle.get<String>(KEY_STU_QUIZ_DIFF))
            val restoredQuizType = enumOrNull<QuizQuestionType>(handle.get<String>(KEY_STU_QUIZ_TYPE))

            return HisabBondhuUiState(
                currentScreen = restoredScreen,
                selectedMode = restoredMode,
                activeTab = restoredTab,
                language = restoredLang,
                activePartyTab = restoredPartyTab,
                partySearchQuery = handle.get<String>(KEY_PARTY_SEARCH).orEmpty(),
                inventoryTab = restoredInvTab,
                inventoryProductFilter = restoredInvFilter,
                inventorySearchQuery = handle.get<String>(KEY_INV_SEARCH).orEmpty(),
                returnToDueManagement = handle.get<Boolean>(KEY_RETURN_DUE) ?: false,
                returnToFinancialReports = handle.get<Boolean>(KEY_RETURN_REPORTS) ?: false,
                returnToInventory = handle.get<Boolean>(KEY_RETURN_INV) ?: false,
                returnToLessonId = handle.get<String>(KEY_RETURN_LESSON)?.takeIf { it.isNotBlank() },
                aiState = AiAssistantUiState(inputText = handle.get<String>(KEY_AI_INPUT_DRAFT).orEmpty()),
                studentState = StudentLearningUiState(
                    activeCurriculumLevel = restoredCurrLevel,
                    curriculumSearchQuery = handle.get<String>(KEY_STU_CURR_SEARCH).orEmpty(),
                    curriculumDifficultyFilter = restoredCurrDiff,
                    activeWorkshopTab = restoredWorkshopTab,
                    activeQuizLevel = restoredQuizLevel,
                    activeQuizChapterId = restoredQuizChapter,
                    quizDifficultyFilter = restoredQuizDiff,
                    quizTypeFilter = restoredQuizType
                )
            )
        }

        private inline fun <reified E : Enum<E>> enumOrNull(value: String?): E? {
            if (value.isNullOrBlank()) return null
            return runCatching { enumValueOf<E>(value) }.getOrNull()
        }
    }
}

class HisabBondhuViewModelFactory(
    private val context: Context
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
        val savedStateHandle = extras.createSavedStateHandle()
        return buildViewModel(modelClass, savedStateHandle)
    }

    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return buildViewModel(modelClass, SavedStateHandle())
    }

    @Suppress("UNCHECKED_CAST")
    private fun <T : ViewModel> buildViewModel(
        modelClass: Class<T>,
        savedStateHandle: SavedStateHandle
    ): T {
        val appContext = context.applicationContext
        val db = HisabDatabase.getInstance(appContext)
        val syncDao = db.syncDao()
        val txRepository = TransactionRepository(db.transactionDao(), appContext, syncDao)
        val partyRepository = PartyRepository(db.partyDao(), appContext, syncDao)
        val profileRepository = UserProfileRepository(db.userProfileDao(), appContext)
        val inventoryRepository = InventoryRepository(db.inventoryDao(), syncDao)
        val cloudSyncRepository = CloudSyncRepository(appContext, syncDao, db.userProfileDao())
        val networkMonitor = NetworkMonitor(appContext)
        val aiAssistantRepository = AiAssistantRepository(db.aiChatDao())
        val studentLearningRepository = StudentLearningRepository(db.studentPracticeDao())
        return HisabBondhuViewModel(
            repository = txRepository,
            partyRepository = partyRepository,
            userProfileRepository = profileRepository,
            inventoryRepository = inventoryRepository,
            cloudSyncRepository = cloudSyncRepository,
            networkMonitor = networkMonitor,
            aiAssistantRepository = aiAssistantRepository,
            studentLearningRepository = studentLearningRepository,
            savedStateHandle = savedStateHandle
        ) as T
    }
}
