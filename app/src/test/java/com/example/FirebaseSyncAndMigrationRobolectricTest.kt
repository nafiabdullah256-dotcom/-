package com.example

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.cloud.AuthUserInfo
import com.example.data.cloud.CloudSyncState
import com.example.data.cloud.SyncConflictResolver
import com.example.data.cloud.SyncDecision
import com.example.data.cloud.SyncErrorKind
import com.example.data.cloud.SyncStatus
import com.example.data.local.HisabDatabase
import com.example.data.local.InventoryRepository
import com.example.data.local.PartyRepository
import com.example.data.local.SyncEntityType
import com.example.data.local.TransactionRepository
import com.example.model.AppLanguage
import com.example.model.BusinessRecord
import com.example.model.PartyEntryType
import com.example.model.PartyType
import com.example.model.PaymentMethod
import com.example.model.ProductUnit
import com.example.model.TransactionType
import com.example.ui.components.CloudAccountCard
import com.example.ui.localization.LocalAppLanguage
import com.example.ui.localization.LocalAppStrings
import com.example.ui.localization.stringsFor
import com.example.ui.theme.HisabBondhuTheme
import androidx.compose.runtime.CompositionLocalProvider
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FirebaseSyncAndMigrationRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private var db: HisabDatabase? = null

    @After
    fun tearDown() {
        db?.close()
        db = null
    }

    @Test
    fun conflictResolver_handlesLastWriteWins_tombstones_andDuplicatePrevention() {
        // Guest local record uploaded on first sign-in
        assertEquals(
            SyncDecision.PUSH_LOCAL,
            SyncConflictResolver.decide(
                localUpdatedAtMillis = 1000L,
                localDeletedAtMillis = null,
                remoteUpdatedAtMillis = null,
                remoteDeleted = false
            )
        )
        // Remote newer wins pull
        assertEquals(
            SyncDecision.PULL_REMOTE,
            SyncConflictResolver.decide(
                localUpdatedAtMillis = 1000L,
                localDeletedAtMillis = null,
                remoteUpdatedAtMillis = 2000L,
                remoteDeleted = false
            )
        )
        // Local newer wins push
        assertEquals(
            SyncDecision.PUSH_LOCAL,
            SyncConflictResolver.decide(
                localUpdatedAtMillis = 3000L,
                localDeletedAtMillis = null,
                remoteUpdatedAtMillis = 2000L,
                remoteDeleted = false
            )
        )
        // Equal timestamps do nothing
        assertEquals(
            SyncDecision.NO_OP,
            SyncConflictResolver.decide(
                localUpdatedAtMillis = 2000L,
                localDeletedAtMillis = null,
                remoteUpdatedAtMillis = 2000L,
                remoteDeleted = false
            )
        )
        // Local deletion newer than remote pushes tombstone
        assertEquals(
            SyncDecision.PUSH_DELETE,
            SyncConflictResolver.decide(
                localUpdatedAtMillis = null,
                localDeletedAtMillis = 4000L,
                remoteUpdatedAtMillis = 3000L,
                remoteDeleted = false
            )
        )
        // Remote deletion newer than local deletes locally
        assertEquals(
            SyncDecision.DELETE_LOCAL,
            SyncConflictResolver.decide(
                localUpdatedAtMillis = 3000L,
                localDeletedAtMillis = null,
                remoteUpdatedAtMillis = 4000L,
                remoteDeleted = true
            )
        )
        // Only remote deleted does nothing
        assertEquals(
            SyncDecision.NO_OP,
            SyncConflictResolver.decide(
                localUpdatedAtMillis = null,
                localDeletedAtMillis = null,
                remoteUpdatedAtMillis = 4000L,
                remoteDeleted = true
            )
        )
        // ID validation parity with firestore.rules
        assertTrue(SyncConflictResolver.isValidFirestoreId("tx_1_abcdef123456"))
        assertFalse(SyncConflictResolver.isValidFirestoreId(""))
        assertFalse(SyncConflictResolver.isValidFirestoreId("bad/id"))
        assertFalse(SyncConflictResolver.isValidFirestoreId("a".repeat(129)))
    }

    @Test
    fun migration7to8_preservesAllExistingBengaliRecords_andBackfillsUniqueSyncIds() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val dbFile = context.getDatabasePath("test_migration_7_8.db")
        dbFile.delete()

        val rawDb = SQLiteDatabase.openOrCreateDatabase(dbFile, null)
        // Build minimal v7 schema
        rawDb.execSQL(
            """
            CREATE TABLE `business_transactions` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `type` TEXT NOT NULL,
                `amountPaisa` INTEGER NOT NULL,
                `categoryKey` TEXT NOT NULL,
                `dateEpochMillis` INTEGER NOT NULL,
                `description` TEXT NOT NULL,
                `partyName` TEXT NOT NULL,
                `paymentMethod` TEXT NOT NULL,
                `referenceCode` TEXT NOT NULL,
                `createdAt` INTEGER NOT NULL
            )
            """.trimIndent()
        )
        rawDb.execSQL(
            """
            CREATE TABLE `parties` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `type` TEXT NOT NULL,
                `name` TEXT NOT NULL,
                `phone` TEXT NOT NULL,
                `openingBalancePaisa` INTEGER NOT NULL,
                `createdAt` INTEGER NOT NULL
            )
            """.trimIndent()
        )
        rawDb.execSQL(
            """
            CREATE TABLE `party_transactions` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `partyId` INTEGER NOT NULL,
                `entryType` TEXT NOT NULL,
                `amountPaisa` INTEGER NOT NULL,
                `dateEpochMillis` INTEGER NOT NULL,
                `note` TEXT NOT NULL,
                `cashTransactionId` INTEGER,
                `dueDateEpochMillis` INTEGER,
                `createdAt` INTEGER NOT NULL
            )
            """.trimIndent()
        )
        rawDb.execSQL(
            """
            CREATE TABLE `products` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `name` TEXT NOT NULL,
                `sku` TEXT NOT NULL,
                `category` TEXT NOT NULL,
                `description` TEXT NOT NULL,
                `unit` TEXT NOT NULL,
                `purchasePricePaisa` INTEGER NOT NULL,
                `sellingPricePaisa` INTEGER NOT NULL,
                `stockQuantityMilli` INTEGER NOT NULL,
                `lowStockThresholdMilli` INTEGER NOT NULL,
                `createdAt` INTEGER NOT NULL,
                `updatedAt` INTEGER NOT NULL
            )
            """.trimIndent()
        )
        rawDb.execSQL(
            """
            CREATE TABLE `inventory_purchases` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `productId` INTEGER NOT NULL,
                `supplierId` INTEGER,
                `supplierName` TEXT NOT NULL,
                `quantityMilli` INTEGER NOT NULL,
                `unitPricePaisa` INTEGER NOT NULL,
                `totalPaisa` INTEGER NOT NULL,
                `paymentMethod` TEXT NOT NULL,
                `cashTransactionId` INTEGER,
                `partyTransactionId` INTEGER,
                `dateEpochMillis` INTEGER NOT NULL,
                `note` TEXT NOT NULL,
                `createdAt` INTEGER NOT NULL
            )
            """.trimIndent()
        )
        rawDb.execSQL(
            """
            CREATE TABLE `inventory_sales` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `productId` INTEGER NOT NULL,
                `customerId` INTEGER,
                `customerName` TEXT NOT NULL,
                `quantityMilli` INTEGER NOT NULL,
                `unitSalePricePaisa` INTEGER NOT NULL,
                `unitCostPaisa` INTEGER NOT NULL,
                `totalAmountPaisa` INTEGER NOT NULL,
                `cogsPaisa` INTEGER NOT NULL,
                `paymentMethod` TEXT NOT NULL,
                `cashTransactionId` INTEGER,
                `partyTransactionId` INTEGER,
                `dateEpochMillis` INTEGER NOT NULL,
                `note` TEXT NOT NULL,
                `createdAt` INTEGER NOT NULL
            )
            """.trimIndent()
        )
        rawDb.execSQL(
            """
            CREATE TABLE `stock_movements` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `productId` INTEGER NOT NULL,
                `movementType` TEXT NOT NULL,
                `quantityDeltaMilli` INTEGER NOT NULL,
                `resultingStockMilli` INTEGER NOT NULL,
                `unitCostPaisa` INTEGER NOT NULL,
                `referenceId` INTEGER,
                `note` TEXT NOT NULL,
                `dateEpochMillis` INTEGER NOT NULL,
                `createdAt` INTEGER NOT NULL
            )
            """.trimIndent()
        )

        val fixedCreatedAt = 1_700_000_000_000L
        rawDb.execSQL(
            "INSERT INTO `business_transactions` (`type`,`amountPaisa`,`categoryKey`,`dateEpochMillis`,`description`,`partyName`,`paymentMethod`,`referenceCode`,`createdAt`) VALUES ('INCOME', 50000, 'sales', ?, 'নগদ বিক্রয়', 'করিম স্টোর', 'CASH', 'INC-1', ?)",
            arrayOf(fixedCreatedAt, fixedCreatedAt)
        )
        rawDb.execSQL(
            "INSERT INTO `parties` (`type`,`name`,`phone`,`openingBalancePaisa`,`createdAt`) VALUES ('CUSTOMER', 'রহিম স্টোর', '01711112222', 10000, ?)",
            arrayOf(fixedCreatedAt)
        )
        rawDb.execSQL(
            "INSERT INTO `products` (`name`,`sku`,`category`,`description`,`unit`,`purchasePricePaisa`,`sellingPricePaisa`,`stockQuantityMilli`,`lowStockThresholdMilli`,`createdAt`,`updatedAt`) VALUES ('মিনিকেট চাল', 'R1', 'খাদ্য', '', 'KG', 6500, 7500, 20000, 5000, ?, ?)",
            arrayOf(fixedCreatedAt, fixedCreatedAt)
        )

        rawDb.close()
        val helperConfig = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbFile.absolutePath)
            .callback(object : SupportSQLiteOpenHelper.Callback(7) {
                override fun onCreate(db: SupportSQLiteDatabase) {}
                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
            })
            .build()
        val openHelper = FrameworkSQLiteOpenHelperFactory().create(helperConfig)
        try {
            HisabDatabase.MIGRATION_7_8.migrate(openHelper.writableDatabase)
        } finally {
            openHelper.close()
        }
        val migratedDb = SQLiteDatabase.openDatabase(dbFile.absolutePath, null, SQLiteDatabase.OPEN_READONLY)

        migratedDb.rawQuery("SELECT `description`, `syncId`, `updatedAtMillis` FROM `business_transactions`", null).use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("নগদ বিক্রয়", c.getString(0))
            assertTrue(SyncConflictResolver.isValidFirestoreId(c.getString(1)))
            assertEquals(fixedCreatedAt, c.getLong(2))
        }
        migratedDb.rawQuery("SELECT `name`, `syncId`, `updatedAtMillis` FROM `parties`", null).use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("রহিম স্টোর", c.getString(0))
            assertTrue(SyncConflictResolver.isValidFirestoreId(c.getString(1)))
            assertEquals(fixedCreatedAt, c.getLong(2))
        }
        migratedDb.rawQuery("SELECT `name`, `syncId` FROM `products`", null).use { c ->
            assertTrue(c.moveToFirst())
            assertEquals("মিনিকেট চাল", c.getString(0))
            assertTrue(SyncConflictResolver.isValidFirestoreId(c.getString(1)))
        }
        migratedDb.rawQuery("SELECT name FROM sqlite_master WHERE type='table' AND name='sync_tombstones'", null).use { c ->
            assertTrue(c.moveToFirst())
        }

        migratedDb.close()
        dbFile.delete()
    }

    @Test
    fun repositories_preserveSyncIdOnUpdate_andRecordCascadingTombstonesOnDelete() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = Room.inMemoryDatabaseBuilder(context, HisabDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        db = database
        val syncDao = database.syncDao()
        val txRepo = TransactionRepository(database.transactionDao(), null, syncDao)
        val partyRepo = PartyRepository(database.partyDao(), null, syncDao)
        val invRepo = InventoryRepository(database.inventoryDao(), syncDao)

        // Transaction update preserves syncId & createdAt; delete records tombstone
        val txId = txRepo.insert(
            BusinessRecord(
                id = 0L,
                type = TransactionType.INCOME,
                amountPaisa = 25000L,
                categoryKey = "sales",
                dateEpochMillis = 1_700_000_000_000L,
                description = "প্রাথমিক বিক্রয়",
                partyName = "করিম",
                paymentMethod = PaymentMethod.CASH,
                referenceCode = "INC-1"
            )
        )
        val insertedTx = syncDao.getTransactionById(txId)
        assertNotNull(insertedTx)
        txRepo.update(
            BusinessRecord(
                id = txId,
                type = TransactionType.INCOME,
                amountPaisa = 30000L,
                categoryKey = "sales",
                dateEpochMillis = 1_700_000_000_000L,
                description = "আপডেটেড বিক্রয়",
                partyName = "করিম",
                paymentMethod = PaymentMethod.BKASH,
                referenceCode = "INC-1"
            )
        )
        val updatedTx = syncDao.getTransactionById(txId)
        assertEquals(insertedTx!!.syncId, updatedTx!!.syncId)
        assertEquals(insertedTx.createdAt, updatedTx.createdAt)
        assertEquals(30000L, updatedTx.amountPaisa)

        txRepo.deleteById(txId)
        val txTomb = syncDao.getAllTombstones().firstOrNull { it.syncId == insertedTx.syncId }
        assertNotNull(txTomb)
        assertEquals(SyncEntityType.TRANSACTION.name, txTomb!!.entityType)
        assertFalse(txTomb.synced)

        // Party delete records cascading tombstones
        val partyId = partyRepo.createParty(PartyType.CUSTOMER, "নতুন ক্রেতা", "01710000000", 5000L, "বাকি")
        partyRepo.addPartyTransaction(partyId, PartyEntryType.CREDIT_SALE, 2000L, 1_700_000_100_000L, "ধার")
        val partySyncId = syncDao.getPartyById(partyId)!!.syncId
        val childCount = syncDao.getPartyTransactionsByPartyId(partyId).size
        assertEquals(2, childCount)

        partyRepo.deletePartyById(partyId)
        val allTombs = syncDao.getAllTombstones()
        assertTrue(allTombs.any { it.syncId == partySyncId && it.entityType == SyncEntityType.PARTY.name })
        assertEquals(2, allTombs.count { it.entityType == SyncEntityType.PARTY_TRANSACTION.name })

        // Product delete records cascading tombstones (product + initial stock movement)
        val productId = invRepo.createProduct("চা পাতা", "", "পানীয়", "", ProductUnit.KG, 40000L, 50000L, 5000L, 1000L, "শুরু")
        val prodSyncId = syncDao.getProductById(productId)!!.syncId
        invRepo.deleteProductById(productId)
        val tombsAfterProduct = syncDao.getAllTombstones()
        assertTrue(tombsAfterProduct.any { it.syncId == prodSyncId && it.entityType == SyncEntityType.PRODUCT.name })
        assertTrue(tombsAfterProduct.any { it.entityType == SyncEntityType.STOCK_MOVEMENT.name })
    }

    @Test
    fun cloudAccountCard_guestSignIn_connectedSync_signOutDialog_andMismatchUI() {
        var signInClicked = false
        var syncClicked = false
        var signOutClicked = false
        var mergeClicked = false

        val stateHolder = androidx.compose.runtime.mutableStateOf(
            CloudSyncState(user = null, status = SyncStatus.GUEST_LOCAL_ONLY)
        )

        composeTestRule.setContent {
            HisabBondhuTheme {
                CompositionLocalProvider(
                    LocalAppLanguage provides AppLanguage.EN,
                    LocalAppStrings provides stringsFor(AppLanguage.EN)
                ) {
                    CloudAccountCard(
                        cloudState = stateHolder.value,
                        onSignInClick = { signInClicked = true },
                        onSyncNowClick = { syncClicked = true },
                        onSignOutClick = { signOutClicked = true },
                        onMergeMismatchClick = { mergeClicked = true }
                    )
                }
            }
        }

        // Guest state
        composeTestRule.onNodeWithTag("google_sign_in_button").assertIsDisplayed().performClick()
        assertTrue(signInClicked)

        // Connected state + Sync Now + Sign Out confirmation
        stateHolder.value = CloudSyncState(
            user = AuthUserInfo(uid = "u1", displayName = "Rahim", email = "rahim@example.com"),
            status = SyncStatus.IDLE_SYNCED,
            lastSyncedAtMillis = 1_700_000_000_000L
        )
        composeTestRule.onNodeWithTag("cloud_account_name").assertIsDisplayed()
        composeTestRule.onNodeWithTag("cloud_sync_now_button").performClick()
        assertTrue(syncClicked)
        composeTestRule.onNodeWithTag("google_sign_out_button").performClick()
        composeTestRule.onNodeWithTag("confirm_sign_out_button").assertIsDisplayed().performClick()
        assertTrue(signOutClicked)

        // Account mismatch state
        stateHolder.value = CloudSyncState(
            user = AuthUserInfo(uid = "u2", displayName = "Karim", email = "karim@example.com"),
            status = SyncStatus.ACCOUNT_MISMATCH,
            previousOwnerEmail = "rahim@example.com",
            errorKind = SyncErrorKind.NONE
        )
        composeTestRule.onNodeWithTag("cloud_account_mismatch_banner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("cloud_merge_account_button").performClick()
        assertTrue(mergeClicked)
    }
}
