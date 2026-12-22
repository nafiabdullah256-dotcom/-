package com.example.data.cloud

import android.content.Context
import android.content.SharedPreferences
import com.example.R
import com.example.data.local.InventoryPurchaseEntity
import com.example.data.local.InventorySaleEntity
import com.example.data.local.PartyEntity
import com.example.data.local.PartyTransactionEntity
import com.example.data.local.ProductEntity
import com.example.data.local.StockMovementEntity
import com.example.data.local.SyncDao
import com.example.data.local.SyncEntityType
import com.example.data.local.SyncTombstoneEntity
import com.example.data.local.TransactionEntity
import com.example.data.local.UserProfileDao
import com.example.data.local.UserProfileEntity
import com.example.model.DefaultAvatar
import com.example.model.PaymentMethod
import com.example.model.StockMovementType
import com.example.model.TransactionType
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await

class CloudSyncRepository(
    private val db: FirebaseFirestore,
    private val syncDao: SyncDao,
    private val userProfileDao: UserProfileDao,
    private val prefs: SharedPreferences? = null,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(
        context: Context,
        syncDao: SyncDao,
        userProfileDao: UserProfileDao
    ) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        syncDao = syncDao,
        userProfileDao = userProfileDao,
        prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    )

    private val syncMutex = Mutex()

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("User must be signed in with Google before syncing with Firestore.")
        }
        return uid
    }

    fun getBoundOwnerUid(): String? = prefs?.getString(KEY_OWNER_UID, null)?.takeIf { it.isNotBlank() }

    fun getBoundOwnerEmail(): String? = prefs?.getString(KEY_OWNER_EMAIL, null)?.takeIf { it.isNotBlank() }

    fun getLastSyncedAtMillis(): Long? {
        val value = prefs?.getLong(KEY_LAST_SYNCED_MS, -1L) ?: -1L
        return value.takeIf { it > 0L }
    }

    fun hasAccountMismatch(currentUid: String): Boolean {
        val owner = getBoundOwnerUid() ?: return false
        return owner != currentUid
    }

    fun bindCurrentAccountAsOwner(user: AuthUserInfo) {
        prefs?.edit()
            ?.putString(KEY_OWNER_UID, user.uid)
            ?.putString(KEY_OWNER_EMAIL, user.email)
            ?.apply()
    }

    suspend fun countPendingTombstones(): Int = syncDao.countPendingTombstones()

    /**
     * Full two-way Room <-> Firestore sync in dependency order.
     * - Preserves all local Room records when migrating from Guest Mode.
     * - Uses stable `syncId` as Firestore doc ID (zero duplicates).
     * - Resolves conflicts via last-write-wins (`updatedAtMillis`) with deletion tombstones.
     */
    suspend fun syncAll(allowOwnerRebind: Boolean = false): Result<SyncSummary> = syncMutex.withLock {
        val uid = try {
            requireUserId()
        } catch (e: Exception) {
            return Result.failure(e)
        }

        val currentOwner = getBoundOwnerUid()
        if (currentOwner != null && currentOwner != uid && !allowOwnerRebind) {
            return Result.failure(AccountMismatchException(getBoundOwnerEmail()))
        }

        // Bind Guest Mode or explicit rebind to current authenticated Google user
        if (currentOwner == null || allowOwnerRebind) {
            val user = auth.currentUser
            prefs?.edit()
                ?.putString(KEY_OWNER_UID, uid)
                ?.putString(KEY_OWNER_EMAIL, user?.email.orEmpty())
                ?.apply()
        }

        var pushed = 0
        var pulled = 0
        var deleted = 0

        return try {
            val userRoot = db.collection("users").document(uid)
            val allTombstones = syncDao.getAllTombstones().associateBy { it.syncId }

            // 1. User Profile (text + default avatar only; local image paths stay on device)
            val profileResult = syncProfile(userRoot, uid)
            pushed += profileResult.first
            pulled += profileResult.second

            // 2. Business Transactions
            val txSync = syncTransactions(userRoot, uid, allTombstones)
            pushed += txSync.pushed; pulled += txSync.pulled; deleted += txSync.deleted

            // 3. Parties (Customers & Suppliers)
            val partySync = syncParties(userRoot, uid, allTombstones)
            pushed += partySync.pushed; pulled += partySync.pulled; deleted += partySync.deleted

            // Build lookup maps after pulling parents
            val txIdToSync = syncDao.getAllTransactions().associate { it.id to it.syncId }
            val txSyncToId = syncDao.getAllTransactions().associate { it.syncId to it.id }
            val partyIdToSync = syncDao.getAllParties().associate { it.id to it.syncId }
            val partySyncToId = syncDao.getAllParties().associate { it.syncId to it.id }

            // 4. Party Transactions (Dues & Payments)
            val ptxSync = syncPartyTransactions(userRoot, uid, allTombstones, partyIdToSync, partySyncToId, txIdToSync, txSyncToId)
            pushed += ptxSync.pushed; pulled += ptxSync.pulled; deleted += ptxSync.deleted

            val ptxIdToSync = syncDao.getAllPartyTransactions().associate { it.id to it.syncId }
            val ptxSyncToId = syncDao.getAllPartyTransactions().associate { it.syncId to it.id }

            // 5. Products
            val productSync = syncProducts(userRoot, uid, allTombstones)
            pushed += productSync.pushed; pulled += productSync.pulled; deleted += productSync.deleted

            val productIdToSync = syncDao.getAllProducts().associate { it.id to it.syncId }
            val productSyncToId = syncDao.getAllProducts().associate { it.syncId to it.id }

            // 6. Inventory Purchases
            val purSync = syncPurchases(
                userRoot, uid, allTombstones,
                productIdToSync, productSyncToId,
                partyIdToSync, partySyncToId,
                txIdToSync, txSyncToId,
                ptxIdToSync, ptxSyncToId
            )
            pushed += purSync.pushed; pulled += purSync.pulled; deleted += purSync.deleted

            // 7. Inventory Sales
            val salSync = syncSales(
                userRoot, uid, allTombstones,
                productIdToSync, productSyncToId,
                partyIdToSync, partySyncToId,
                txIdToSync, txSyncToId,
                ptxIdToSync, ptxSyncToId
            )
            pushed += salSync.pushed; pulled += salSync.pulled; deleted += salSync.deleted

            // 8. Stock Movements
            val movSync = syncStockMovements(userRoot, uid, allTombstones, productIdToSync, productSyncToId)
            pushed += movSync.pushed; pulled += movSync.pulled; deleted += movSync.deleted

            val now = System.currentTimeMillis()
            prefs?.edit()?.putLong(KEY_LAST_SYNCED_MS, now)?.apply()
            Result.success(SyncSummary(pushedCount = pushed, pulledCount = pulled, deletedCount = deleted, syncedAtMillis = now))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "users/$uid")
            Result.failure(e)
        }
    }

    private data class CollectionSyncCount(val pushed: Int = 0, val pulled: Int = 0, val deleted: Int = 0)

    private suspend fun syncProfile(userRoot: DocumentReference, uid: String): Pair<Int, Int> {
        val docRef = userRoot.collection("profile").document("main")
        val remoteSnap = try {
            docRef.get().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docRef.path)
            throw e
        }

        val local = userProfileDao.getProfile()
        val hasLocalData = local != null && (
            local.personalName.isNotBlank() ||
                local.businessName.isNotBlank() ||
                local.businessType.isNotBlank() ||
                local.businessAddress.isNotBlank() ||
                local.defaultAvatar != DefaultAvatar.NONE.name
            )
        val remoteExists = remoteSnap.exists()
        val remoteUpdated = if (remoteExists) remoteSnap.longOrZero("updatedAtMillis") else null
        val localUpdated = if (hasLocalData) SyncConflictResolver.sanitizeEpochMillis(local.updatedAt) else null

        var pushed = 0
        var pulled = 0

        when {
            !remoteExists && localUpdated != null -> {
                val payload = mapOf(
                    "userId" to uid,
                    "personalName" to SyncConflictResolver.safeTrim(local!!.personalName, 160),
                    "businessType" to SyncConflictResolver.safeTrim(local.businessType, 160),
                    "businessName" to SyncConflictResolver.safeTrim(local.businessName, 200),
                    "businessAddress" to SyncConflictResolver.safeTrim(local.businessAddress, 400),
                    "defaultAvatar" to safeAvatar(local.defaultAvatar),
                    "updatedAtMillis" to localUpdated,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
                pushed++
            }
            remoteExists && (localUpdated == null || (remoteUpdated ?: 0L) > localUpdated) -> {
                val merged = UserProfileEntity(
                    id = UserProfileEntity.SINGLETON_ID,
                    personalName = remoteSnap.getString("personalName").orEmpty(),
                    businessType = remoteSnap.getString("businessType").orEmpty(),
                    businessName = remoteSnap.getString("businessName").orEmpty(),
                    businessAddress = remoteSnap.getString("businessAddress").orEmpty(),
                    profileImagePath = local?.profileImagePath, // Preserve local device photo
                    defaultAvatar = safeAvatar(remoteSnap.getString("defaultAvatar")),
                    updatedAt = remoteUpdated ?: System.currentTimeMillis()
                )
                userProfileDao.upsertProfile(merged)
                pulled++
            }
            remoteExists && localUpdated != null && localUpdated > (remoteUpdated ?: 0L) -> {
                val update = mapOf(
                    "personalName" to SyncConflictResolver.safeTrim(local!!.personalName, 160),
                    "businessType" to SyncConflictResolver.safeTrim(local.businessType, 160),
                    "businessName" to SyncConflictResolver.safeTrim(local.businessName, 200),
                    "businessAddress" to SyncConflictResolver.safeTrim(local.businessAddress, 400),
                    "defaultAvatar" to safeAvatar(local.defaultAvatar),
                    "updatedAtMillis" to localUpdated,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(update).await()
                pushed++
            }
        }
        return pushed to pulled
    }

    private suspend fun syncTransactions(
        userRoot: DocumentReference,
        uid: String,
        allTombstones: Map<String, SyncTombstoneEntity>
    ): CollectionSyncCount {
        val col = userRoot.collection(SyncEntityType.TRANSACTION.collectionName)
        val remoteDocs = col.get().await().documents.associateBy { it.id }
        val localMap = syncDao.getAllTransactions().associateBy { it.syncId }
        val tombstones = allTombstones.filterValues { it.entityType == SyncEntityType.TRANSACTION.name }
        val allIds = (remoteDocs.keys + localMap.keys + tombstones.keys).filter { SyncConflictResolver.isValidFirestoreId(it) }

        var pushed = 0; var pulled = 0; var deleted = 0

        for (syncId in allIds) {
            val local = localMap[syncId]
            val tomb = tombstones[syncId]
            val remote = remoteDocs[syncId]
            val remoteUpdated = remote?.longOrZero("updatedAtMillis")
            val remoteDeleted = remote?.getBoolean("deleted") == true

            when (SyncConflictResolver.decide(local?.updatedAtMillis, tomb?.deletedAtMillis, remoteUpdated, remoteDeleted)) {
                SyncDecision.PUSH_LOCAL -> if (local != null) {
                    val docRef = col.document(syncId)
                    if (remote == null) {
                        docRef.set(local.toCreateMap(uid)).await()
                    } else {
                        docRef.update(local.toUpdateMap()).await()
                    }
                    if (tomb != null) syncDao.deleteTombstone(syncId)
                    pushed++
                }
                SyncDecision.PUSH_DELETE -> if (tomb != null) {
                    val docRef = col.document(syncId)
                    if (remote == null) {
                        val base = TransactionEntity(
                            type = TransactionType.EXPENSE.name,
                            amountPaisa = 0L,
                            categoryKey = "other",
                            dateEpochMillis = tomb.deletedAtMillis,
                            description = "",
                            partyName = "",
                            paymentMethod = PaymentMethod.CASH.name,
                            referenceCode = "",
                            createdAt = tomb.deletedAtMillis,
                            syncId = syncId,
                            updatedAtMillis = tomb.deletedAtMillis
                        )
                        docRef.set(base.toCreateMap(uid, deleted = true)).await()
                    } else if (!remoteDeleted) {
                        docRef.update(
                            mapOf(
                                "deleted" to true,
                                "updatedAtMillis" to SyncConflictResolver.sanitizeEpochMillis(tomb.deletedAtMillis),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                    syncDao.markTombstoneSynced(syncId)
                    pushed++
                }
                SyncDecision.PULL_REMOTE -> if (remote != null && !remoteDeleted) {
                    val entity = TransactionEntity(
                        id = local?.id ?: 0L,
                        type = safeEnumName<TransactionType>(remote.getString("type"), TransactionType.INCOME.name),
                        amountPaisa = remote.longOrZero("amountPaisa").coerceAtLeast(0L),
                        categoryKey = remote.getString("categoryKey").orEmpty(),
                        dateEpochMillis = remote.longOrZero("dateEpochMillis"),
                        description = remote.getString("description").orEmpty(),
                        partyName = remote.getString("partyName").orEmpty(),
                        paymentMethod = safeEnumName<PaymentMethod>(remote.getString("paymentMethod"), PaymentMethod.CASH.name),
                        referenceCode = remote.getString("referenceCode").orEmpty(),
                        createdAt = remote.longOrZero("createdAtMillis"),
                        syncId = syncId,
                        updatedAtMillis = remote.longOrZero("updatedAtMillis")
                    )
                    syncDao.upsertTransaction(entity)
                    if (tomb != null) syncDao.deleteTombstone(syncId)
                    pulled++
                }
                SyncDecision.DELETE_LOCAL -> {
                    syncDao.deleteTransactionBySyncId(syncId)
                    syncDao.upsertTombstone(
                        SyncTombstoneEntity(syncId, SyncEntityType.TRANSACTION.name, remoteUpdated ?: System.currentTimeMillis(), true)
                    )
                    deleted++
                }
                SyncDecision.NO_OP -> Unit
            }
        }
        return CollectionSyncCount(pushed, pulled, deleted)
    }

    private suspend fun syncParties(
        userRoot: DocumentReference,
        uid: String,
        allTombstones: Map<String, SyncTombstoneEntity>
    ): CollectionSyncCount {
        val col = userRoot.collection(SyncEntityType.PARTY.collectionName)
        val remoteDocs = col.get().await().documents.associateBy { it.id }
        val localMap = syncDao.getAllParties().associateBy { it.syncId }
        val tombstones = allTombstones.filterValues { it.entityType == SyncEntityType.PARTY.name }
        val allIds = (remoteDocs.keys + localMap.keys + tombstones.keys).filter { SyncConflictResolver.isValidFirestoreId(it) }

        var pushed = 0; var pulled = 0; var deleted = 0

        for (syncId in allIds) {
            val local = localMap[syncId]
            val tomb = tombstones[syncId]
            val remote = remoteDocs[syncId]
            val remoteUpdated = remote?.longOrZero("updatedAtMillis")
            val remoteDeleted = remote?.getBoolean("deleted") == true

            when (SyncConflictResolver.decide(local?.updatedAtMillis, tomb?.deletedAtMillis, remoteUpdated, remoteDeleted)) {
                SyncDecision.PUSH_LOCAL -> if (local != null) {
                    val docRef = col.document(syncId)
                    if (remote == null) docRef.set(local.toCreateMap(uid)).await()
                    else docRef.update(local.toUpdateMap()).await()
                    if (tomb != null) syncDao.deleteTombstone(syncId)
                    pushed++
                }
                SyncDecision.PUSH_DELETE -> if (tomb != null) {
                    val docRef = col.document(syncId)
                    if (remote == null) {
                        val base = PartyEntity(
                            type = "CUSTOMER", name = "", phone = "", openingBalancePaisa = 0L,
                            createdAt = tomb.deletedAtMillis, syncId = syncId, updatedAtMillis = tomb.deletedAtMillis
                        )
                        docRef.set(base.toCreateMap(uid, deleted = true)).await()
                    } else if (!remoteDeleted) {
                        docRef.update(
                            mapOf(
                                "deleted" to true,
                                "updatedAtMillis" to SyncConflictResolver.sanitizeEpochMillis(tomb.deletedAtMillis),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                    syncDao.markTombstoneSynced(syncId)
                    pushed++
                }
                SyncDecision.PULL_REMOTE -> if (remote != null && !remoteDeleted) {
                    val partyType = remote.getString("type").takeIf { it == "CUSTOMER" || it == "SUPPLIER" } ?: "CUSTOMER"
                    val entity = PartyEntity(
                        id = local?.id ?: 0L,
                        type = partyType,
                        name = remote.getString("name").orEmpty(),
                        phone = remote.getString("phone").orEmpty(),
                        openingBalancePaisa = remote.longOrZero("openingBalancePaisa").coerceAtLeast(0L),
                        createdAt = remote.longOrZero("createdAtMillis"),
                        syncId = syncId,
                        updatedAtMillis = remote.longOrZero("updatedAtMillis")
                    )
                    syncDao.upsertParty(entity)
                    if (tomb != null) syncDao.deleteTombstone(syncId)
                    pulled++
                }
                SyncDecision.DELETE_LOCAL -> {
                    syncDao.deletePartyBySyncId(syncId)
                    syncDao.upsertTombstone(
                        SyncTombstoneEntity(syncId, SyncEntityType.PARTY.name, remoteUpdated ?: System.currentTimeMillis(), true)
                    )
                    deleted++
                }
                SyncDecision.NO_OP -> Unit
            }
        }
        return CollectionSyncCount(pushed, pulled, deleted)
    }

    private suspend fun syncPartyTransactions(
        userRoot: DocumentReference,
        uid: String,
        allTombstones: Map<String, SyncTombstoneEntity>,
        partyIdToSync: Map<Long, String>,
        partySyncToId: Map<String, Long>,
        txIdToSync: Map<Long, String>,
        txSyncToId: Map<String, Long>
    ): CollectionSyncCount {
        val col = userRoot.collection(SyncEntityType.PARTY_TRANSACTION.collectionName)
        val remoteDocs = col.get().await().documents.associateBy { it.id }
        val localMap = syncDao.getAllPartyTransactions().associateBy { it.syncId }
        val tombstones = allTombstones.filterValues { it.entityType == SyncEntityType.PARTY_TRANSACTION.name }
        val allIds = (remoteDocs.keys + localMap.keys + tombstones.keys).filter { SyncConflictResolver.isValidFirestoreId(it) }

        var pushed = 0; var pulled = 0; var deleted = 0

        for (syncId in allIds) {
            val local = localMap[syncId]
            val tomb = tombstones[syncId]
            val remote = remoteDocs[syncId]
            val remoteUpdated = remote?.longOrZero("updatedAtMillis")
            val remoteDeleted = remote?.getBoolean("deleted") == true

            when (SyncConflictResolver.decide(local?.updatedAtMillis, tomb?.deletedAtMillis, remoteUpdated, remoteDeleted)) {
                SyncDecision.PUSH_LOCAL -> if (local != null) {
                    val partySyncId = partyIdToSync[local.partyId] ?: continue
                    val cashSyncId = local.cashTransactionId?.let { txIdToSync[it] }
                    val docRef = col.document(syncId)
                    if (remote == null) docRef.set(local.toCreateMap(uid, partySyncId, cashSyncId)).await()
                    else docRef.update(local.toUpdateMap(partySyncId, cashSyncId)).await()
                    if (tomb != null) syncDao.deleteTombstone(syncId)
                    pushed++
                }
                SyncDecision.PUSH_DELETE -> if (tomb != null) {
                    val docRef = col.document(syncId)
                    if (remote != null && !remoteDeleted) {
                        docRef.update(
                            mapOf(
                                "deleted" to true,
                                "updatedAtMillis" to SyncConflictResolver.sanitizeEpochMillis(tomb.deletedAtMillis),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                    syncDao.markTombstoneSynced(syncId)
                    pushed++
                }
                SyncDecision.PULL_REMOTE -> if (remote != null && !remoteDeleted) {
                    val partySyncId = remote.getString("partySyncId").orEmpty()
                    val localPartyId = partySyncToId[partySyncId] ?: continue
                    val cashSyncId = remote.getString("cashTransactionSyncId")
                    val localCashId = cashSyncId?.let { txSyncToId[it] }
                    val entryType = remote.getString("entryType")
                        .takeIf { it in VALID_PARTY_ENTRY_TYPES } ?: "OPENING_DUE"
                    val entity = PartyTransactionEntity(
                        id = local?.id ?: 0L,
                        partyId = localPartyId,
                        entryType = entryType,
                        amountPaisa = remote.longOrZero("amountPaisa").coerceAtLeast(0L),
                        dateEpochMillis = remote.longOrZero("dateEpochMillis"),
                        note = remote.getString("note").orEmpty(),
                        cashTransactionId = localCashId,
                        dueDateEpochMillis = remote.getLong("dueDateEpochMillis"),
                        createdAt = remote.longOrZero("createdAtMillis"),
                        syncId = syncId,
                        updatedAtMillis = remote.longOrZero("updatedAtMillis")
                    )
                    syncDao.upsertPartyTransaction(entity)
                    if (tomb != null) syncDao.deleteTombstone(syncId)
                    pulled++
                }
                SyncDecision.DELETE_LOCAL -> {
                    syncDao.deletePartyTransactionBySyncId(syncId)
                    syncDao.upsertTombstone(
                        SyncTombstoneEntity(syncId, SyncEntityType.PARTY_TRANSACTION.name, remoteUpdated ?: System.currentTimeMillis(), true)
                    )
                    deleted++
                }
                SyncDecision.NO_OP -> Unit
            }
        }
        return CollectionSyncCount(pushed, pulled, deleted)
    }

    private suspend fun syncProducts(
        userRoot: DocumentReference,
        uid: String,
        allTombstones: Map<String, SyncTombstoneEntity>
    ): CollectionSyncCount {
        val col = userRoot.collection(SyncEntityType.PRODUCT.collectionName)
        val remoteDocs = col.get().await().documents.associateBy { it.id }
        val localMap = syncDao.getAllProducts().associateBy { it.syncId }
        val tombstones = allTombstones.filterValues { it.entityType == SyncEntityType.PRODUCT.name }
        val allIds = (remoteDocs.keys + localMap.keys + tombstones.keys).filter { SyncConflictResolver.isValidFirestoreId(it) }

        var pushed = 0; var pulled = 0; var deleted = 0

        for (syncId in allIds) {
            val local = localMap[syncId]
            val tomb = tombstones[syncId]
            val remote = remoteDocs[syncId]
            val remoteUpdated = remote?.longOrZero("updatedAtMillis")
            val remoteDeleted = remote?.getBoolean("deleted") == true

            when (SyncConflictResolver.decide(local?.updatedAt, tomb?.deletedAtMillis, remoteUpdated, remoteDeleted)) {
                SyncDecision.PUSH_LOCAL -> if (local != null) {
                    val docRef = col.document(syncId)
                    if (remote == null) docRef.set(local.toCreateMap(uid)).await()
                    else docRef.update(local.toUpdateMap()).await()
                    if (tomb != null) syncDao.deleteTombstone(syncId)
                    pushed++
                }
                SyncDecision.PUSH_DELETE -> if (tomb != null) {
                    val docRef = col.document(syncId)
                    if (remote == null) {
                        val base = ProductEntity(
                            name = "", createdAt = tomb.deletedAtMillis,
                            updatedAt = tomb.deletedAtMillis, syncId = syncId
                        )
                        docRef.set(base.toCreateMap(uid, deleted = true)).await()
                    } else if (!remoteDeleted) {
                        docRef.update(
                            mapOf(
                                "deleted" to true,
                                "updatedAtMillis" to SyncConflictResolver.sanitizeEpochMillis(tomb.deletedAtMillis),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                    syncDao.markTombstoneSynced(syncId)
                    pushed++
                }
                SyncDecision.PULL_REMOTE -> if (remote != null && !remoteDeleted) {
                    val entity = ProductEntity(
                        id = local?.id ?: 0L,
                        name = remote.getString("name").orEmpty(),
                        sku = remote.getString("sku").orEmpty(),
                        category = remote.getString("category").orEmpty(),
                        description = remote.getString("description").orEmpty(),
                        unit = remote.getString("unit").orEmpty().ifBlank { "PIECE" },
                        purchasePricePaisa = remote.longOrZero("purchasePricePaisa").coerceAtLeast(0L),
                        sellingPricePaisa = remote.longOrZero("sellingPricePaisa").coerceAtLeast(0L),
                        stockQuantityMilli = remote.longOrZero("stockQuantityMilli").coerceAtLeast(0L),
                        lowStockThresholdMilli = remote.longOrZero("lowStockThresholdMilli").coerceAtLeast(0L),
                        createdAt = remote.longOrZero("createdAtMillis"),
                        updatedAt = remote.longOrZero("updatedAtMillis"),
                        syncId = syncId
                    )
                    syncDao.upsertProduct(entity)
                    if (tomb != null) syncDao.deleteTombstone(syncId)
                    pulled++
                }
                SyncDecision.DELETE_LOCAL -> {
                    syncDao.deleteProductBySyncId(syncId)
                    syncDao.upsertTombstone(
                        SyncTombstoneEntity(syncId, SyncEntityType.PRODUCT.name, remoteUpdated ?: System.currentTimeMillis(), true)
                    )
                    deleted++
                }
                SyncDecision.NO_OP -> Unit
            }
        }
        return CollectionSyncCount(pushed, pulled, deleted)
    }

    private suspend fun syncPurchases(
        userRoot: DocumentReference,
        uid: String,
        allTombstones: Map<String, SyncTombstoneEntity>,
        productIdToSync: Map<Long, String>,
        productSyncToId: Map<String, Long>,
        partyIdToSync: Map<Long, String>,
        partySyncToId: Map<String, Long>,
        txIdToSync: Map<Long, String>,
        txSyncToId: Map<String, Long>,
        ptxIdToSync: Map<Long, String>,
        ptxSyncToId: Map<String, Long>
    ): CollectionSyncCount {
        val col = userRoot.collection(SyncEntityType.PURCHASE.collectionName)
        val remoteDocs = col.get().await().documents.associateBy { it.id }
        val localMap = syncDao.getAllPurchases().associateBy { it.syncId }
        val tombstones = allTombstones.filterValues { it.entityType == SyncEntityType.PURCHASE.name }
        val allIds = (remoteDocs.keys + localMap.keys + tombstones.keys).filter { SyncConflictResolver.isValidFirestoreId(it) }

        var pushed = 0; var pulled = 0; var deleted = 0

        for (syncId in allIds) {
            val local = localMap[syncId]
            val tomb = tombstones[syncId]
            val remote = remoteDocs[syncId]
            val remoteUpdated = remote?.longOrZero("updatedAtMillis")
            val remoteDeleted = remote?.getBoolean("deleted") == true

            when (SyncConflictResolver.decide(local?.updatedAtMillis, tomb?.deletedAtMillis, remoteUpdated, remoteDeleted)) {
                SyncDecision.PUSH_LOCAL -> if (local != null) {
                    val productSyncId = productIdToSync[local.productId] ?: continue
                    val docRef = col.document(syncId)
                    val supSync = local.supplierId?.let { partyIdToSync[it] }
                    val cashSync = local.cashTransactionId?.let { txIdToSync[it] }
                    val ptxSync = local.partyTransactionId?.let { ptxIdToSync[it] }
                    if (remote == null) docRef.set(local.toCreateMap(uid, productSyncId, supSync, cashSync, ptxSync)).await()
                    else docRef.update(local.toUpdateMap(productSyncId, supSync, cashSync, ptxSync)).await()
                    if (tomb != null) syncDao.deleteTombstone(syncId)
                    pushed++
                }
                SyncDecision.PUSH_DELETE -> if (tomb != null) {
                    if (remote != null && !remoteDeleted) {
                        col.document(syncId).update(
                            mapOf(
                                "deleted" to true,
                                "updatedAtMillis" to SyncConflictResolver.sanitizeEpochMillis(tomb.deletedAtMillis),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                    syncDao.markTombstoneSynced(syncId)
                    pushed++
                }
                SyncDecision.PULL_REMOTE -> if (remote != null && !remoteDeleted) {
                    val localProductId = productSyncToId[remote.getString("productSyncId").orEmpty()] ?: continue
                    val entity = InventoryPurchaseEntity(
                        id = local?.id ?: 0L,
                        productId = localProductId,
                        supplierId = remote.getString("supplierSyncId")?.let { partySyncToId[it] },
                        supplierName = remote.getString("supplierName").orEmpty(),
                        quantityMilli = remote.longOrZero("quantityMilli").coerceAtLeast(0L),
                        unitPricePaisa = remote.longOrZero("unitPricePaisa").coerceAtLeast(0L),
                        totalPaisa = remote.longOrZero("totalPaisa").coerceAtLeast(0L),
                        paymentMethod = safeEnumName<PaymentMethod>(remote.getString("paymentMethod"), PaymentMethod.CASH.name),
                        cashTransactionId = remote.getString("cashTransactionSyncId")?.let { txSyncToId[it] },
                        partyTransactionId = remote.getString("partyTransactionSyncId")?.let { ptxSyncToId[it] },
                        dateEpochMillis = remote.longOrZero("dateEpochMillis"),
                        note = remote.getString("note").orEmpty(),
                        createdAt = remote.longOrZero("createdAtMillis"),
                        syncId = syncId,
                        updatedAtMillis = remote.longOrZero("updatedAtMillis")
                    )
                    syncDao.upsertPurchase(entity)
                    if (tomb != null) syncDao.deleteTombstone(syncId)
                    pulled++
                }
                SyncDecision.DELETE_LOCAL -> {
                    syncDao.deletePurchaseBySyncId(syncId)
                    syncDao.upsertTombstone(
                        SyncTombstoneEntity(syncId, SyncEntityType.PURCHASE.name, remoteUpdated ?: System.currentTimeMillis(), true)
                    )
                    deleted++
                }
                SyncDecision.NO_OP -> Unit
            }
        }
        return CollectionSyncCount(pushed, pulled, deleted)
    }

    private suspend fun syncSales(
        userRoot: DocumentReference,
        uid: String,
        allTombstones: Map<String, SyncTombstoneEntity>,
        productIdToSync: Map<Long, String>,
        productSyncToId: Map<String, Long>,
        partyIdToSync: Map<Long, String>,
        partySyncToId: Map<String, Long>,
        txIdToSync: Map<Long, String>,
        txSyncToId: Map<String, Long>,
        ptxIdToSync: Map<Long, String>,
        ptxSyncToId: Map<String, Long>
    ): CollectionSyncCount {
        val col = userRoot.collection(SyncEntityType.SALE.collectionName)
        val remoteDocs = col.get().await().documents.associateBy { it.id }
        val localMap = syncDao.getAllSales().associateBy { it.syncId }
        val tombstones = allTombstones.filterValues { it.entityType == SyncEntityType.SALE.name }
        val allIds = (remoteDocs.keys + localMap.keys + tombstones.keys).filter { SyncConflictResolver.isValidFirestoreId(it) }

        var pushed = 0; var pulled = 0; var deleted = 0

        for (syncId in allIds) {
            val local = localMap[syncId]
            val tomb = tombstones[syncId]
            val remote = remoteDocs[syncId]
            val remoteUpdated = remote?.longOrZero("updatedAtMillis")
            val remoteDeleted = remote?.getBoolean("deleted") == true

            when (SyncConflictResolver.decide(local?.updatedAtMillis, tomb?.deletedAtMillis, remoteUpdated, remoteDeleted)) {
                SyncDecision.PUSH_LOCAL -> if (local != null) {
                    val productSyncId = productIdToSync[local.productId] ?: continue
                    val docRef = col.document(syncId)
                    val custSync = local.customerId?.let { partyIdToSync[it] }
                    val cashSync = local.cashTransactionId?.let { txIdToSync[it] }
                    val ptxSync = local.partyTransactionId?.let { ptxIdToSync[it] }
                    if (remote == null) docRef.set(local.toCreateMap(uid, productSyncId, custSync, cashSync, ptxSync)).await()
                    else docRef.update(local.toUpdateMap(productSyncId, custSync, cashSync, ptxSync)).await()
                    if (tomb != null) syncDao.deleteTombstone(syncId)
                    pushed++
                }
                SyncDecision.PUSH_DELETE -> if (tomb != null) {
                    if (remote != null && !remoteDeleted) {
                        col.document(syncId).update(
                            mapOf(
                                "deleted" to true,
                                "updatedAtMillis" to SyncConflictResolver.sanitizeEpochMillis(tomb.deletedAtMillis),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                    syncDao.markTombstoneSynced(syncId)
                    pushed++
                }
                SyncDecision.PULL_REMOTE -> if (remote != null && !remoteDeleted) {
                    val localProductId = productSyncToId[remote.getString("productSyncId").orEmpty()] ?: continue
                    val entity = InventorySaleEntity(
                        id = local?.id ?: 0L,
                        productId = localProductId,
                        customerId = remote.getString("customerSyncId")?.let { partySyncToId[it] },
                        customerName = remote.getString("customerName").orEmpty(),
                        quantityMilli = remote.longOrZero("quantityMilli").coerceAtLeast(0L),
                        unitSalePricePaisa = remote.longOrZero("unitSalePricePaisa").coerceAtLeast(0L),
                        unitCostPaisa = remote.longOrZero("unitCostPaisa").coerceAtLeast(0L),
                        totalAmountPaisa = remote.longOrZero("totalAmountPaisa").coerceAtLeast(0L),
                        cogsPaisa = remote.longOrZero("cogsPaisa").coerceAtLeast(0L),
                        paymentMethod = safeEnumName<PaymentMethod>(remote.getString("paymentMethod"), PaymentMethod.CASH.name),
                        cashTransactionId = remote.getString("cashTransactionSyncId")?.let { txSyncToId[it] },
                        partyTransactionId = remote.getString("partyTransactionSyncId")?.let { ptxSyncToId[it] },
                        dateEpochMillis = remote.longOrZero("dateEpochMillis"),
                        note = remote.getString("note").orEmpty(),
                        createdAt = remote.longOrZero("createdAtMillis"),
                        syncId = syncId,
                        updatedAtMillis = remote.longOrZero("updatedAtMillis")
                    )
                    syncDao.upsertSale(entity)
                    if (tomb != null) syncDao.deleteTombstone(syncId)
                    pulled++
                }
                SyncDecision.DELETE_LOCAL -> {
                    syncDao.deleteSaleBySyncId(syncId)
                    syncDao.upsertTombstone(
                        SyncTombstoneEntity(syncId, SyncEntityType.SALE.name, remoteUpdated ?: System.currentTimeMillis(), true)
                    )
                    deleted++
                }
                SyncDecision.NO_OP -> Unit
            }
        }
        return CollectionSyncCount(pushed, pulled, deleted)
    }

    private suspend fun syncStockMovements(
        userRoot: DocumentReference,
        uid: String,
        allTombstones: Map<String, SyncTombstoneEntity>,
        productIdToSync: Map<Long, String>,
        productSyncToId: Map<String, Long>
    ): CollectionSyncCount {
        val col = userRoot.collection(SyncEntityType.STOCK_MOVEMENT.collectionName)
        val remoteDocs = col.get().await().documents.associateBy { it.id }
        val localMap = syncDao.getAllStockMovements().associateBy { it.syncId }
        val tombstones = allTombstones.filterValues { it.entityType == SyncEntityType.STOCK_MOVEMENT.name }
        val allIds = (remoteDocs.keys + localMap.keys + tombstones.keys).filter { SyncConflictResolver.isValidFirestoreId(it) }

        var pushed = 0; var pulled = 0; var deleted = 0

        for (syncId in allIds) {
            val local = localMap[syncId]
            val tomb = tombstones[syncId]
            val remote = remoteDocs[syncId]
            val remoteUpdated = remote?.longOrZero("updatedAtMillis")
            val remoteDeleted = remote?.getBoolean("deleted") == true

            when (SyncConflictResolver.decide(local?.updatedAtMillis, tomb?.deletedAtMillis, remoteUpdated, remoteDeleted)) {
                SyncDecision.PUSH_LOCAL -> if (local != null) {
                    val productSyncId = productIdToSync[local.productId] ?: continue
                    val docRef = col.document(syncId)
                    if (remote == null) docRef.set(local.toCreateMap(uid, productSyncId)).await()
                    else docRef.update(local.toUpdateMap(productSyncId)).await()
                    if (tomb != null) syncDao.deleteTombstone(syncId)
                    pushed++
                }
                SyncDecision.PUSH_DELETE -> if (tomb != null) {
                    if (remote != null && !remoteDeleted) {
                        col.document(syncId).update(
                            mapOf(
                                "deleted" to true,
                                "updatedAtMillis" to SyncConflictResolver.sanitizeEpochMillis(tomb.deletedAtMillis),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                    syncDao.markTombstoneSynced(syncId)
                    pushed++
                }
                SyncDecision.PULL_REMOTE -> if (remote != null && !remoteDeleted) {
                    val localProductId = productSyncToId[remote.getString("productSyncId").orEmpty()] ?: continue
                    val entity = StockMovementEntity(
                        id = local?.id ?: 0L,
                        productId = localProductId,
                        movementType = safeEnumName<StockMovementType>(remote.getString("movementType"), StockMovementType.ADJUST_IN.name),
                        quantityDeltaMilli = remote.longOrZero("quantityDeltaMilli"),
                        resultingStockMilli = remote.longOrZero("resultingStockMilli").coerceAtLeast(0L),
                        unitCostPaisa = remote.longOrZero("unitCostPaisa").coerceAtLeast(0L),
                        referenceId = null,
                        note = remote.getString("note").orEmpty(),
                        dateEpochMillis = remote.longOrZero("dateEpochMillis"),
                        createdAt = remote.longOrZero("createdAtMillis"),
                        syncId = syncId,
                        updatedAtMillis = remote.longOrZero("updatedAtMillis")
                    )
                    syncDao.upsertStockMovement(entity)
                    if (tomb != null) syncDao.deleteTombstone(syncId)
                    pulled++
                }
                SyncDecision.DELETE_LOCAL -> {
                    syncDao.deleteStockMovementBySyncId(syncId)
                    syncDao.upsertTombstone(
                        SyncTombstoneEntity(syncId, SyncEntityType.STOCK_MOVEMENT.name, remoteUpdated ?: System.currentTimeMillis(), true)
                    )
                    deleted++
                }
                SyncDecision.NO_OP -> Unit
            }
        }
        return CollectionSyncCount(pushed, pulled, deleted)
    }

    // --- Payload Mappers (1:1 parity with firestore.rules, NO "id" field, null keys stripped) ---

    private fun TransactionEntity.toCreateMap(uid: String, deleted: Boolean = false): Map<String, Any> = mapOf(
        "userId" to uid,
        "type" to safeEnumName<TransactionType>(type, TransactionType.INCOME.name),
        "amountPaisa" to amountPaisa.coerceAtLeast(0L),
        "categoryKey" to SyncConflictResolver.safeTrim(categoryKey, 80),
        "dateEpochMillis" to SyncConflictResolver.sanitizeEpochMillis(dateEpochMillis),
        "description" to SyncConflictResolver.safeTrim(description, 600),
        "partyName" to SyncConflictResolver.safeTrim(partyName, 200),
        "paymentMethod" to safeEnumName<PaymentMethod>(paymentMethod, PaymentMethod.CASH.name),
        "referenceCode" to SyncConflictResolver.safeTrim(referenceCode, 80),
        "deleted" to deleted,
        "createdAtMillis" to SyncConflictResolver.sanitizeEpochMillis(createdAt),
        "updatedAtMillis" to SyncConflictResolver.sanitizeEpochMillis(updatedAtMillis),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun TransactionEntity.toUpdateMap(): Map<String, Any> = mapOf(
        "type" to safeEnumName<TransactionType>(type, TransactionType.INCOME.name),
        "amountPaisa" to amountPaisa.coerceAtLeast(0L),
        "categoryKey" to SyncConflictResolver.safeTrim(categoryKey, 80),
        "dateEpochMillis" to SyncConflictResolver.sanitizeEpochMillis(dateEpochMillis),
        "description" to SyncConflictResolver.safeTrim(description, 600),
        "partyName" to SyncConflictResolver.safeTrim(partyName, 200),
        "paymentMethod" to safeEnumName<PaymentMethod>(paymentMethod, PaymentMethod.CASH.name),
        "referenceCode" to SyncConflictResolver.safeTrim(referenceCode, 80),
        "deleted" to false,
        "updatedAtMillis" to SyncConflictResolver.sanitizeEpochMillis(updatedAtMillis),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun PartyEntity.toCreateMap(uid: String, deleted: Boolean = false): Map<String, Any> = mapOf(
        "userId" to uid,
        "type" to (type.takeIf { it == "CUSTOMER" || it == "SUPPLIER" } ?: "CUSTOMER"),
        "name" to SyncConflictResolver.safeTrim(name, 200),
        "phone" to SyncConflictResolver.safeTrim(phone, 40),
        "openingBalancePaisa" to openingBalancePaisa.coerceAtLeast(0L),
        "deleted" to deleted,
        "createdAtMillis" to SyncConflictResolver.sanitizeEpochMillis(createdAt),
        "updatedAtMillis" to SyncConflictResolver.sanitizeEpochMillis(updatedAtMillis),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun PartyEntity.toUpdateMap(): Map<String, Any> = mapOf(
        "type" to (type.takeIf { it == "CUSTOMER" || it == "SUPPLIER" } ?: "CUSTOMER"),
        "name" to SyncConflictResolver.safeTrim(name, 200),
        "phone" to SyncConflictResolver.safeTrim(phone, 40),
        "openingBalancePaisa" to openingBalancePaisa.coerceAtLeast(0L),
        "deleted" to false,
        "updatedAtMillis" to SyncConflictResolver.sanitizeEpochMillis(updatedAtMillis),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    @Suppress("UNCHECKED_CAST")
    private fun PartyTransactionEntity.toCreateMap(
        uid: String,
        partySyncId: String,
        cashTransactionSyncId: String?
    ): Map<String, Any> = mapOf(
        "userId" to uid,
        "partySyncId" to partySyncId,
        "entryType" to (entryType.takeIf { it in VALID_PARTY_ENTRY_TYPES } ?: "OPENING_DUE"),
        "amountPaisa" to amountPaisa.coerceAtLeast(0L),
        "dateEpochMillis" to SyncConflictResolver.sanitizeEpochMillis(dateEpochMillis),
        "note" to SyncConflictResolver.safeTrim(note, 600),
        "cashTransactionSyncId" to cashTransactionSyncId?.takeIf { SyncConflictResolver.isValidFirestoreId(it) },
        "dueDateEpochMillis" to dueDateEpochMillis?.let { SyncConflictResolver.sanitizeEpochMillis(it) },
        "deleted" to false,
        "createdAtMillis" to SyncConflictResolver.sanitizeEpochMillis(createdAt),
        "updatedAtMillis" to SyncConflictResolver.sanitizeEpochMillis(updatedAtMillis),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>

    @Suppress("UNCHECKED_CAST")
    private fun PartyTransactionEntity.toUpdateMap(
        partySyncId: String,
        cashTransactionSyncId: String?
    ): Map<String, Any> = mapOf(
        "partySyncId" to partySyncId,
        "entryType" to (entryType.takeIf { it in VALID_PARTY_ENTRY_TYPES } ?: "OPENING_DUE"),
        "amountPaisa" to amountPaisa.coerceAtLeast(0L),
        "dateEpochMillis" to SyncConflictResolver.sanitizeEpochMillis(dateEpochMillis),
        "note" to SyncConflictResolver.safeTrim(note, 600),
        "cashTransactionSyncId" to cashTransactionSyncId?.takeIf { SyncConflictResolver.isValidFirestoreId(it) },
        "dueDateEpochMillis" to dueDateEpochMillis?.let { SyncConflictResolver.sanitizeEpochMillis(it) },
        "deleted" to false,
        "updatedAtMillis" to SyncConflictResolver.sanitizeEpochMillis(updatedAtMillis),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>

    private fun ProductEntity.toCreateMap(uid: String, deleted: Boolean = false): Map<String, Any> = mapOf(
        "userId" to uid,
        "name" to SyncConflictResolver.safeTrim(name, 200),
        "sku" to SyncConflictResolver.safeTrim(sku, 80),
        "category" to SyncConflictResolver.safeTrim(category, 120),
        "description" to SyncConflictResolver.safeTrim(description, 800),
        "unit" to SyncConflictResolver.safeTrim(unit, 40).ifBlank { "PIECE" },
        "purchasePricePaisa" to purchasePricePaisa.coerceAtLeast(0L),
        "sellingPricePaisa" to sellingPricePaisa.coerceAtLeast(0L),
        "stockQuantityMilli" to stockQuantityMilli.coerceAtLeast(0L),
        "lowStockThresholdMilli" to lowStockThresholdMilli.coerceAtLeast(0L),
        "deleted" to deleted,
        "createdAtMillis" to SyncConflictResolver.sanitizeEpochMillis(createdAt),
        "updatedAtMillis" to SyncConflictResolver.sanitizeEpochMillis(updatedAt),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun ProductEntity.toUpdateMap(): Map<String, Any> = mapOf(
        "name" to SyncConflictResolver.safeTrim(name, 200),
        "sku" to SyncConflictResolver.safeTrim(sku, 80),
        "category" to SyncConflictResolver.safeTrim(category, 120),
        "description" to SyncConflictResolver.safeTrim(description, 800),
        "unit" to SyncConflictResolver.safeTrim(unit, 40).ifBlank { "PIECE" },
        "purchasePricePaisa" to purchasePricePaisa.coerceAtLeast(0L),
        "sellingPricePaisa" to sellingPricePaisa.coerceAtLeast(0L),
        "stockQuantityMilli" to stockQuantityMilli.coerceAtLeast(0L),
        "lowStockThresholdMilli" to lowStockThresholdMilli.coerceAtLeast(0L),
        "deleted" to false,
        "updatedAtMillis" to SyncConflictResolver.sanitizeEpochMillis(updatedAt),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    @Suppress("UNCHECKED_CAST")
    private fun InventoryPurchaseEntity.toCreateMap(
        uid: String,
        productSyncId: String,
        supplierSyncId: String?,
        cashTransactionSyncId: String?,
        partyTransactionSyncId: String?
    ): Map<String, Any> = mapOf(
        "userId" to uid,
        "productSyncId" to productSyncId,
        "supplierSyncId" to supplierSyncId?.takeIf { SyncConflictResolver.isValidFirestoreId(it) },
        "supplierName" to SyncConflictResolver.safeTrim(supplierName, 200),
        "quantityMilli" to quantityMilli.coerceAtLeast(0L),
        "unitPricePaisa" to unitPricePaisa.coerceAtLeast(0L),
        "totalPaisa" to totalPaisa.coerceAtLeast(0L),
        "paymentMethod" to safeEnumName<PaymentMethod>(paymentMethod, PaymentMethod.CASH.name),
        "cashTransactionSyncId" to cashTransactionSyncId?.takeIf { SyncConflictResolver.isValidFirestoreId(it) },
        "partyTransactionSyncId" to partyTransactionSyncId?.takeIf { SyncConflictResolver.isValidFirestoreId(it) },
        "dateEpochMillis" to SyncConflictResolver.sanitizeEpochMillis(dateEpochMillis),
        "note" to SyncConflictResolver.safeTrim(note, 600),
        "deleted" to false,
        "createdAtMillis" to SyncConflictResolver.sanitizeEpochMillis(createdAt),
        "updatedAtMillis" to SyncConflictResolver.sanitizeEpochMillis(updatedAtMillis),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>

    @Suppress("UNCHECKED_CAST")
    private fun InventoryPurchaseEntity.toUpdateMap(
        productSyncId: String,
        supplierSyncId: String?,
        cashTransactionSyncId: String?,
        partyTransactionSyncId: String?
    ): Map<String, Any> = mapOf(
        "productSyncId" to productSyncId,
        "supplierSyncId" to supplierSyncId?.takeIf { SyncConflictResolver.isValidFirestoreId(it) },
        "supplierName" to SyncConflictResolver.safeTrim(supplierName, 200),
        "quantityMilli" to quantityMilli.coerceAtLeast(0L),
        "unitPricePaisa" to unitPricePaisa.coerceAtLeast(0L),
        "totalPaisa" to totalPaisa.coerceAtLeast(0L),
        "paymentMethod" to safeEnumName<PaymentMethod>(paymentMethod, PaymentMethod.CASH.name),
        "cashTransactionSyncId" to cashTransactionSyncId?.takeIf { SyncConflictResolver.isValidFirestoreId(it) },
        "partyTransactionSyncId" to partyTransactionSyncId?.takeIf { SyncConflictResolver.isValidFirestoreId(it) },
        "dateEpochMillis" to SyncConflictResolver.sanitizeEpochMillis(dateEpochMillis),
        "note" to SyncConflictResolver.safeTrim(note, 600),
        "deleted" to false,
        "updatedAtMillis" to SyncConflictResolver.sanitizeEpochMillis(updatedAtMillis),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>

    @Suppress("UNCHECKED_CAST")
    private fun InventorySaleEntity.toCreateMap(
        uid: String,
        productSyncId: String,
        customerSyncId: String?,
        cashTransactionSyncId: String?,
        partyTransactionSyncId: String?
    ): Map<String, Any> = mapOf(
        "userId" to uid,
        "productSyncId" to productSyncId,
        "customerSyncId" to customerSyncId?.takeIf { SyncConflictResolver.isValidFirestoreId(it) },
        "customerName" to SyncConflictResolver.safeTrim(customerName, 200),
        "quantityMilli" to quantityMilli.coerceAtLeast(0L),
        "unitSalePricePaisa" to unitSalePricePaisa.coerceAtLeast(0L),
        "unitCostPaisa" to unitCostPaisa.coerceAtLeast(0L),
        "totalAmountPaisa" to totalAmountPaisa.coerceAtLeast(0L),
        "cogsPaisa" to cogsPaisa.coerceAtLeast(0L),
        "paymentMethod" to safeEnumName<PaymentMethod>(paymentMethod, PaymentMethod.CASH.name),
        "cashTransactionSyncId" to cashTransactionSyncId?.takeIf { SyncConflictResolver.isValidFirestoreId(it) },
        "partyTransactionSyncId" to partyTransactionSyncId?.takeIf { SyncConflictResolver.isValidFirestoreId(it) },
        "dateEpochMillis" to SyncConflictResolver.sanitizeEpochMillis(dateEpochMillis),
        "note" to SyncConflictResolver.safeTrim(note, 600),
        "deleted" to false,
        "createdAtMillis" to SyncConflictResolver.sanitizeEpochMillis(createdAt),
        "updatedAtMillis" to SyncConflictResolver.sanitizeEpochMillis(updatedAtMillis),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>

    @Suppress("UNCHECKED_CAST")
    private fun InventorySaleEntity.toUpdateMap(
        productSyncId: String,
        customerSyncId: String?,
        cashTransactionSyncId: String?,
        partyTransactionSyncId: String?
    ): Map<String, Any> = mapOf(
        "productSyncId" to productSyncId,
        "customerSyncId" to customerSyncId?.takeIf { SyncConflictResolver.isValidFirestoreId(it) },
        "customerName" to SyncConflictResolver.safeTrim(customerName, 200),
        "quantityMilli" to quantityMilli.coerceAtLeast(0L),
        "unitSalePricePaisa" to unitSalePricePaisa.coerceAtLeast(0L),
        "unitCostPaisa" to unitCostPaisa.coerceAtLeast(0L),
        "totalAmountPaisa" to totalAmountPaisa.coerceAtLeast(0L),
        "cogsPaisa" to cogsPaisa.coerceAtLeast(0L),
        "paymentMethod" to safeEnumName<PaymentMethod>(paymentMethod, PaymentMethod.CASH.name),
        "cashTransactionSyncId" to cashTransactionSyncId?.takeIf { SyncConflictResolver.isValidFirestoreId(it) },
        "partyTransactionSyncId" to partyTransactionSyncId?.takeIf { SyncConflictResolver.isValidFirestoreId(it) },
        "dateEpochMillis" to SyncConflictResolver.sanitizeEpochMillis(dateEpochMillis),
        "note" to SyncConflictResolver.safeTrim(note, 600),
        "deleted" to false,
        "updatedAtMillis" to SyncConflictResolver.sanitizeEpochMillis(updatedAtMillis),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null } as Map<String, Any>

    private fun StockMovementEntity.toCreateMap(uid: String, productSyncId: String): Map<String, Any> = mapOf(
        "userId" to uid,
        "productSyncId" to productSyncId,
        "movementType" to safeEnumName<StockMovementType>(movementType, StockMovementType.ADJUST_IN.name),
        "quantityDeltaMilli" to quantityDeltaMilli,
        "resultingStockMilli" to resultingStockMilli.coerceAtLeast(0L),
        "unitCostPaisa" to unitCostPaisa.coerceAtLeast(0L),
        "note" to SyncConflictResolver.safeTrim(note, 600),
        "dateEpochMillis" to SyncConflictResolver.sanitizeEpochMillis(dateEpochMillis),
        "deleted" to false,
        "createdAtMillis" to SyncConflictResolver.sanitizeEpochMillis(createdAt),
        "updatedAtMillis" to SyncConflictResolver.sanitizeEpochMillis(updatedAtMillis),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun StockMovementEntity.toUpdateMap(productSyncId: String): Map<String, Any> = mapOf(
        "productSyncId" to productSyncId,
        "movementType" to safeEnumName<StockMovementType>(movementType, StockMovementType.ADJUST_IN.name),
        "quantityDeltaMilli" to quantityDeltaMilli,
        "resultingStockMilli" to resultingStockMilli.coerceAtLeast(0L),
        "unitCostPaisa" to unitCostPaisa.coerceAtLeast(0L),
        "note" to SyncConflictResolver.safeTrim(note, 600),
        "dateEpochMillis" to SyncConflictResolver.sanitizeEpochMillis(dateEpochMillis),
        "deleted" to false,
        "updatedAtMillis" to SyncConflictResolver.sanitizeEpochMillis(updatedAtMillis),
        "updatedAt" to FieldValue.serverTimestamp()
    )

    private fun DocumentSnapshot.longOrZero(field: String): Long {
        return (get(field) as? Number)?.toLong() ?: 0L
    }

    private fun safeAvatar(raw: String?): String {
        return DefaultAvatar.fromStored(raw).name
    }

    private inline fun <reified T : Enum<T>> safeEnumName(raw: String?, fallback: String): String {
        return enumValues<T>().firstOrNull { it.name == raw }?.name ?: fallback
    }

    class AccountMismatchException(val previousOwnerEmail: String?) :
        IllegalStateException("Local data is currently bound to a different Google account.")

    companion object {
        private const val PREFS_NAME = "hisab_bondhu_sync_prefs"
        private const val KEY_OWNER_UID = "sync_owner_uid"
        private const val KEY_OWNER_EMAIL = "sync_owner_email"
        private const val KEY_LAST_SYNCED_MS = "sync_last_synced_ms"

        private val VALID_PARTY_ENTRY_TYPES = setOf(
            "OPENING_DUE",
            "CREDIT_SALE",
            "PAYMENT_RECEIVED",
            "OPENING_PAYABLE",
            "CREDIT_PURCHASE",
            "PAYMENT_MADE"
        )
    }
}
