package com.example

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.HisabDatabase
import com.example.data.local.PartyEntity
import com.example.data.local.PartyTransactionEntity
import com.example.model.FinancialSummary
import com.example.model.PartyEntryType
import com.example.model.PartyType
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DatabaseMigrationRobolectricTest {

    private lateinit var context: Context
    private val dbName = "migration_test_v1_to_v2.db"

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.deleteDatabase(dbName)
    }

    @After
    fun tearDown() {
        context.deleteDatabase(dbName)
    }

    @Test
    fun migration1To2_preservesPhase2TransactionsAndCreatesPhase3TablesWithCascade() = runTest {
        // 1. Create a real v1 SQLite database containing Phase 02 business_transactions rows
        val helperConfig = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(dbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(1) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `business_transactions` (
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
                    db.execSQL(
                        """
                        INSERT INTO `business_transactions`
                        (`type`, `amountPaisa`, `categoryKey`, `dateEpochMillis`, `description`, `partyName`, `paymentMethod`, `referenceCode`, `createdAt`)
                        VALUES
                        ('INCOME', 1000000, 'sales', 1700000001000, 'Phase 2 Sale', 'Customer A', 'CASH', 'INC-001', 1700000001000),
                        ('EXPENSE', 250000, 'rent', 1700000002000, 'Phase 2 Rent', 'Landlord', 'BANK', 'EXP-001', 1700000002000)
                        """.trimIndent()
                    )
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()
        val helper = FrameworkSQLiteOpenHelperFactory().create(helperConfig)
        helper.writableDatabase.close()
        helper.close()

        // 2. Open with Room v5 using full migration chain
        val migratedDb = Room.databaseBuilder(context, HisabDatabase::class.java, dbName)
            .addMigrations(
                HisabDatabase.MIGRATION_1_2,
                HisabDatabase.MIGRATION_2_3,
                HisabDatabase.MIGRATION_3_4,
                HisabDatabase.MIGRATION_4_5,
                HisabDatabase.MIGRATION_5_6,
                HisabDatabase.MIGRATION_6_7,
                HisabDatabase.MIGRATION_7_8,
                HisabDatabase.MIGRATION_8_9,
                HisabDatabase.MIGRATION_9_10
            )
            .allowMainThreadQueries()
            .build()

        try {
            // 3. Assert Phase 02 rows are 100% intact
            val preservedTx = migratedDb.transactionDao().observeAll().first()
            assertEquals(2, preservedTx.size)
            val incomeRow = preservedTx.first { it.type == "INCOME" }
            val expenseRow = preservedTx.first { it.type == "EXPENSE" }
            assertEquals(1000000L, incomeRow.amountPaisa)
            assertEquals(250000L, expenseRow.amountPaisa)
            assertEquals("Phase 2 Sale", incomeRow.description)

            // 4. Assert Phase 03 tables work with foreign key CASCADE
            val partyId = migratedDb.partyDao().insertPartyWithOpening(
                party = PartyEntity(
                    type = PartyType.CUSTOMER.name,
                    name = "Migrated Customer",
                    phone = "01711223344",
                    openingBalancePaisa = 500000L,
                    createdAt = 1700000010000L
                ),
                openingEntryType = PartyEntryType.OPENING_DUE.name,
                openingNote = "Opening"
            )
            migratedDb.partyDao().insertPartyTransaction(
                PartyTransactionEntity(
                    partyId = partyId,
                    entryType = PartyEntryType.PAYMENT_RECEIVED.name,
                    amountPaisa = 200000L,
                    dateEpochMillis = 1700000020000L,
                    note = "Partial payment"
                )
            )
            assertEquals(1, migratedDb.partyDao().countParties())
            assertEquals(2, migratedDb.partyDao().observeAllPartyTransactions().first().size)

            migratedDb.partyDao().deletePartyById(partyId)
            assertEquals(0, migratedDb.partyDao().countParties())
            assertTrue(migratedDb.partyDao().observeAllPartyTransactions().first().isEmpty())
        } finally {
            migratedDb.close()
        }
    }

    @Test
    fun migration2To3_preservesRowsAndAddsNullableCashTransactionFk() = runTest {
        val v2DbName = "migration_test_v2_to_v3.db"
        context.deleteDatabase(v2DbName)
        val helperConfig = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(v2DbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(2) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `business_transactions` (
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
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `parties` (
                            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            `type` TEXT NOT NULL,
                            `name` TEXT NOT NULL,
                            `phone` TEXT NOT NULL,
                            `openingBalancePaisa` INTEGER NOT NULL,
                            `createdAt` INTEGER NOT NULL
                        )
                        """.trimIndent()
                    )
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `party_transactions` (
                            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            `partyId` INTEGER NOT NULL,
                            `entryType` TEXT NOT NULL,
                            `amountPaisa` INTEGER NOT NULL,
                            `dateEpochMillis` INTEGER NOT NULL,
                            `note` TEXT NOT NULL,
                            `createdAt` INTEGER NOT NULL,
                            FOREIGN KEY(`partyId`) REFERENCES `parties`(`id`) ON DELETE CASCADE
                        )
                        """.trimIndent()
                    )
                    db.execSQL(
                        "CREATE INDEX IF NOT EXISTS `index_party_transactions_partyId` ON `party_transactions` (`partyId`)"
                    )
                    db.execSQL(
                        """
                        INSERT INTO `parties` (`id`, `type`, `name`, `phone`, `openingBalancePaisa`, `createdAt`)
                        VALUES (1, 'CUSTOMER', 'Legacy Customer', '01711000111', 800000, 1700000000000)
                        """.trimIndent()
                    )
                    db.execSQL(
                        """
                        INSERT INTO `party_transactions` (`id`, `partyId`, `entryType`, `amountPaisa`, `dateEpochMillis`, `note`, `createdAt`)
                        VALUES (10, 1, 'OPENING_DUE', 800000, 1700000000000, 'Legacy opening', 1700000000000)
                        """.trimIndent()
                    )
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()
        val helper = FrameworkSQLiteOpenHelperFactory().create(helperConfig)
        helper.writableDatabase.close()
        helper.close()

        val migratedDb = Room.databaseBuilder(context, HisabDatabase::class.java, v2DbName)
            .addMigrations(
                HisabDatabase.MIGRATION_2_3,
                HisabDatabase.MIGRATION_3_4,
                HisabDatabase.MIGRATION_4_5,
                HisabDatabase.MIGRATION_5_6,
                HisabDatabase.MIGRATION_6_7,
                HisabDatabase.MIGRATION_7_8,
                HisabDatabase.MIGRATION_8_9,
                HisabDatabase.MIGRATION_9_10
            )
            .allowMainThreadQueries()
            .build()

        try {
            val legacyEntries = migratedDb.partyDao().observeAllPartyTransactions().first()
            assertEquals(1, legacyEntries.size)
            assertEquals(null, legacyEntries.first().cashTransactionId)
            assertEquals(800000L, legacyEntries.first().amountPaisa)

            // Verify FK ON DELETE SET NULL: deleting a linked Cash row nulls the FK without deleting the payment
            val syncedPartyTxId = migratedDb.partyDao().insertPaymentWithCashSync(
                partyTx = PartyTransactionEntity(
                    partyId = 1L,
                    entryType = PartyEntryType.PAYMENT_RECEIVED.name,
                    amountPaisa = 300000L,
                    dateEpochMillis = 1700000050000L,
                    note = "Synced payment"
                ),
                cashTx = com.example.data.local.TransactionEntity(
                    type = "INCOME",
                    amountPaisa = 300000L,
                    categoryKey = "due_collection",
                    dateEpochMillis = 1700000050000L,
                    description = "Legacy Customer — Synced payment",
                    partyName = "Legacy Customer",
                    paymentMethod = "CASH",
                    referenceCode = "INC-SYNC-1"
                )
            )
            val linkedCashId = migratedDb.partyDao().getPartyTransactionById(syncedPartyTxId)?.cashTransactionId
            assertTrue(linkedCashId != null && linkedCashId > 0L)

            migratedDb.transactionDao().deleteById(linkedCashId!!)
            val afterCashDelete = migratedDb.partyDao().getPartyTransactionById(syncedPartyTxId)
            assertEquals(300000L, afterCashDelete?.amountPaisa)
            assertEquals(null, afterCashDelete?.cashTransactionId)
        } finally {
            migratedDb.close()
            context.deleteDatabase(v2DbName)
        }
    }

    @Test
    fun migration3To4_preservesRowsAndAddsNullableDueDateColumn() = runTest {
        val v3DbName = "migration_test_v3_to_v4.db"
        context.deleteDatabase(v3DbName)
        val helperConfig = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(v3DbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(3) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `business_transactions` (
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
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `parties` (
                            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            `type` TEXT NOT NULL,
                            `name` TEXT NOT NULL,
                            `phone` TEXT NOT NULL,
                            `openingBalancePaisa` INTEGER NOT NULL,
                            `createdAt` INTEGER NOT NULL
                        )
                        """.trimIndent()
                    )
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `party_transactions` (
                            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            `partyId` INTEGER NOT NULL,
                            `entryType` TEXT NOT NULL,
                            `amountPaisa` INTEGER NOT NULL,
                            `dateEpochMillis` INTEGER NOT NULL,
                            `note` TEXT NOT NULL,
                            `cashTransactionId` INTEGER,
                            `createdAt` INTEGER NOT NULL,
                            FOREIGN KEY(`partyId`) REFERENCES `parties`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                            FOREIGN KEY(`cashTransactionId`) REFERENCES `business_transactions`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
                        )
                        """.trimIndent()
                    )
                    db.execSQL(
                        "CREATE INDEX IF NOT EXISTS `index_party_transactions_partyId` ON `party_transactions` (`partyId`)"
                    )
                    db.execSQL(
                        "CREATE UNIQUE INDEX IF NOT EXISTS `index_party_transactions_cashTransactionId` ON `party_transactions` (`cashTransactionId`)"
                    )
                    db.execSQL(
                        """
                        INSERT INTO `business_transactions`
                        (`id`, `type`, `amountPaisa`, `categoryKey`, `dateEpochMillis`, `description`, `partyName`, `paymentMethod`, `referenceCode`, `createdAt`)
                        VALUES (50, 'INCOME', 200000, 'due_collection', 1700000010000, 'Linked cash', 'V3 Customer', 'CASH', 'INC-50', 1700000010000)
                        """.trimIndent()
                    )
                    db.execSQL(
                        """
                        INSERT INTO `parties` (`id`, `type`, `name`, `phone`, `openingBalancePaisa`, `createdAt`)
                        VALUES (1, 'CUSTOMER', 'V3 Customer', '01711999888', 600000, 1700000000000)
                        """.trimIndent()
                    )
                    db.execSQL(
                        """
                        INSERT INTO `party_transactions` (`id`, `partyId`, `entryType`, `amountPaisa`, `dateEpochMillis`, `note`, `cashTransactionId`, `createdAt`)
                        VALUES
                        (10, 1, 'OPENING_DUE', 600000, 1700000000000, 'V3 opening', NULL, 1700000000000),
                        (11, 1, 'PAYMENT_RECEIVED', 200000, 1700000010000, 'V3 synced pay', 50, 1700000010000)
                        """.trimIndent()
                    )
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()
        val helper = FrameworkSQLiteOpenHelperFactory().create(helperConfig)
        helper.writableDatabase.close()
        helper.close()

        val migratedDb = Room.databaseBuilder(context, HisabDatabase::class.java, v3DbName)
            .addMigrations(
                HisabDatabase.MIGRATION_3_4,
                HisabDatabase.MIGRATION_4_5,
                HisabDatabase.MIGRATION_5_6,
                HisabDatabase.MIGRATION_6_7,
                HisabDatabase.MIGRATION_7_8,
                HisabDatabase.MIGRATION_8_9,
                HisabDatabase.MIGRATION_9_10
            )
            .allowMainThreadQueries()
            .build()

        try {
            val rows = migratedDb.partyDao().observeAllPartyTransactions().first()
            assertEquals(2, rows.size)

            val opening = rows.first { it.id == 10L }
            assertEquals(600000L, opening.amountPaisa)
            assertEquals(null, opening.cashTransactionId)
            assertEquals(null, opening.dueDateEpochMillis)

            val syncedPay = rows.first { it.id == 11L }
            assertEquals(200000L, syncedPay.amountPaisa)
            assertEquals(50L, syncedPay.cashTransactionId)
            assertEquals(null, syncedPay.dueDateEpochMillis)

            val newDueDate = 1700500000000L
            val newCreditId = migratedDb.partyDao().insertPartyTransaction(
                PartyTransactionEntity(
                    partyId = 1L,
                    entryType = PartyEntryType.CREDIT_SALE.name,
                    amountPaisa = 350000L,
                    dateEpochMillis = 1700000020000L,
                    note = "Phase 4 invoice",
                    dueDateEpochMillis = newDueDate
                )
            )
            val savedCredit = migratedDb.partyDao().getPartyTransactionById(newCreditId)
            assertEquals(350000L, savedCredit?.amountPaisa)
            assertEquals(newDueDate, savedCredit?.dueDateEpochMillis)
        } finally {
            migratedDb.close()
            context.deleteDatabase(v3DbName)
        }
    }

    @Test
    fun migration4To5_preservesAllAccountingDataAndCreatesUserProfileTable() = runTest {
        val v4DbName = "migration_test_v4_to_v5.db"
        context.deleteDatabase(v4DbName)
        val helperConfig = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(v4DbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(4) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `business_transactions` (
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
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `parties` (
                            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            `type` TEXT NOT NULL,
                            `name` TEXT NOT NULL,
                            `phone` TEXT NOT NULL,
                            `openingBalancePaisa` INTEGER NOT NULL,
                            `createdAt` INTEGER NOT NULL
                        )
                        """.trimIndent()
                    )
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `party_transactions` (
                            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            `partyId` INTEGER NOT NULL,
                            `entryType` TEXT NOT NULL,
                            `amountPaisa` INTEGER NOT NULL,
                            `dateEpochMillis` INTEGER NOT NULL,
                            `note` TEXT NOT NULL,
                            `cashTransactionId` INTEGER,
                            `dueDateEpochMillis` INTEGER,
                            `createdAt` INTEGER NOT NULL,
                            FOREIGN KEY(`partyId`) REFERENCES `parties`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                            FOREIGN KEY(`cashTransactionId`) REFERENCES `business_transactions`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
                        )
                        """.trimIndent()
                    )
                    db.execSQL(
                        "CREATE INDEX IF NOT EXISTS `index_party_transactions_partyId` ON `party_transactions` (`partyId`)"
                    )
                    db.execSQL(
                        "CREATE UNIQUE INDEX IF NOT EXISTS `index_party_transactions_cashTransactionId` ON `party_transactions` (`cashTransactionId`)"
                    )
                    db.execSQL(
                        """
                        INSERT INTO `business_transactions`
                        (`id`, `type`, `amountPaisa`, `categoryKey`, `dateEpochMillis`, `description`, `partyName`, `paymentMethod`, `referenceCode`, `createdAt`)
                        VALUES (1, 'INCOME', 500000, 'sales', 1700000000000, 'পণ্য বিক্রয়', 'রহিম স্টোর', 'CASH', 'INC-1', 1700000000000)
                        """.trimIndent()
                    )
                    db.execSQL(
                        """
                        INSERT INTO `parties` (`id`, `type`, `name`, `phone`, `openingBalancePaisa`, `createdAt`)
                        VALUES (1, 'CUSTOMER', 'রহিম স্টোর', '01711000001', 250000, 1700000000000)
                        """.trimIndent()
                    )
                    db.execSQL(
                        """
                        INSERT INTO `party_transactions` (`id`, `partyId`, `entryType`, `amountPaisa`, `dateEpochMillis`, `note`, `cashTransactionId`, `dueDateEpochMillis`, `createdAt`)
                        VALUES (10, 1, 'OPENING_DUE', 250000, 1700000000000, 'বাকি', NULL, 1700500000000, 1700000000000)
                        """.trimIndent()
                    )
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()
        val helper = FrameworkSQLiteOpenHelperFactory().create(helperConfig)
        helper.writableDatabase.close()
        helper.close()

        val migratedDb = Room.databaseBuilder(context, HisabDatabase::class.java, v4DbName)
            .addMigrations(
                HisabDatabase.MIGRATION_4_5,
                HisabDatabase.MIGRATION_5_6,
                HisabDatabase.MIGRATION_6_7,
                HisabDatabase.MIGRATION_7_8,
                HisabDatabase.MIGRATION_8_9,
                HisabDatabase.MIGRATION_9_10
            )
            .allowMainThreadQueries()
            .build()

        try {
            assertEquals(1, migratedDb.transactionDao().observeAll().first().size)
            assertEquals("পণ্য বিক্রয়", migratedDb.transactionDao().observeAll().first().first().description)
            assertEquals(1, migratedDb.partyDao().countParties())
            assertEquals(1700500000000L, migratedDb.partyDao().getPartyTransactionById(10L)?.dueDateEpochMillis)
            assertEquals(null, migratedDb.userProfileDao().getProfile())

            migratedDb.userProfileDao().upsertProfile(
                com.example.data.local.UserProfileEntity(
                    personalName = "নাজমুল হাসান",
                    businessType = "মুদি দোকান",
                    businessName = "হাসান স্টোর",
                    businessAddress = "মিরপুর-১০, ঢাকা",
                    profileImagePath = "/tmp/fake_avatar.jpg"
                )
            )
            val saved = migratedDb.userProfileDao().getProfile()
            assertEquals("নাজমুল হাসান", saved?.personalName)
            assertEquals("হাসান স্টোর", saved?.businessName)
            assertEquals("/tmp/fake_avatar.jpg", saved?.profileImagePath)
            assertEquals("NONE", saved?.defaultAvatar)
        } finally {
            migratedDb.close()
            context.deleteDatabase(v4DbName)
        }
    }

    @Test
    fun migration5To6_preservesAllExistingUserDataAndAddsDefaultAvatarColumn() = runTest {
        val v5DbName = "migration_test_v5_to_v6.db"
        context.deleteDatabase(v5DbName)
        val helperConfig = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(v5DbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(5) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `business_transactions` (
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
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `parties` (
                            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            `type` TEXT NOT NULL,
                            `name` TEXT NOT NULL,
                            `phone` TEXT NOT NULL,
                            `openingBalancePaisa` INTEGER NOT NULL,
                            `createdAt` INTEGER NOT NULL
                        )
                        """.trimIndent()
                    )
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `party_transactions` (
                            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            `partyId` INTEGER NOT NULL,
                            `entryType` TEXT NOT NULL,
                            `amountPaisa` INTEGER NOT NULL,
                            `dateEpochMillis` INTEGER NOT NULL,
                            `note` TEXT NOT NULL,
                            `cashTransactionId` INTEGER,
                            `dueDateEpochMillis` INTEGER,
                            `createdAt` INTEGER NOT NULL,
                            FOREIGN KEY(`partyId`) REFERENCES `parties`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                            FOREIGN KEY(`cashTransactionId`) REFERENCES `business_transactions`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
                        )
                        """.trimIndent()
                    )
                    db.execSQL(
                        "CREATE INDEX IF NOT EXISTS `index_party_transactions_partyId` ON `party_transactions` (`partyId`)"
                    )
                    db.execSQL(
                        "CREATE UNIQUE INDEX IF NOT EXISTS `index_party_transactions_cashTransactionId` ON `party_transactions` (`cashTransactionId`)"
                    )
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `user_profile` (
                            `id` INTEGER NOT NULL,
                            `personalName` TEXT NOT NULL,
                            `businessType` TEXT NOT NULL,
                            `businessName` TEXT NOT NULL,
                            `businessAddress` TEXT NOT NULL,
                            `profileImagePath` TEXT,
                            `updatedAt` INTEGER NOT NULL,
                            PRIMARY KEY(`id`)
                        )
                        """.trimIndent()
                    )
                    db.execSQL(
                        """
                        INSERT INTO `business_transactions`
                        (`id`, `type`, `amountPaisa`, `categoryKey`, `dateEpochMillis`, `description`, `partyName`, `paymentMethod`, `referenceCode`, `createdAt`)
                        VALUES
                        (1, 'INCOME', 1200000, 'sales', 1700000000000, 'নগদে পণ্য বিক্রয়', 'রহিম স্টোর', 'CASH', 'INC-101', 1700000000000),
                        (2, 'EXPENSE', 350000, 'rent', 1700000010000, 'দোকান ভাড়া', 'বাড়িওয়ালা', 'BANK', 'EXP-101', 1700000010000)
                        """.trimIndent()
                    )
                    db.execSQL(
                        """
                        INSERT INTO `parties` (`id`, `type`, `name`, `phone`, `openingBalancePaisa`, `createdAt`)
                        VALUES (1, 'CUSTOMER', 'মেসার্স করিম স্টোর', '01711223344', 500000, 1700000000000)
                        """.trimIndent()
                    )
                    db.execSQL(
                        """
                        INSERT INTO `party_transactions` (`id`, `partyId`, `entryType`, `amountPaisa`, `dateEpochMillis`, `note`, `cashTransactionId`, `dueDateEpochMillis`, `createdAt`)
                        VALUES (10, 1, 'OPENING_DUE', 500000, 1700000000000, 'প্রারম্ভিক বাকি', NULL, 1700500000000, 1700000000000)
                        """.trimIndent()
                    )
                    db.execSQL(
                        """
                        INSERT INTO `user_profile` (`id`, `personalName`, `businessType`, `businessName`, `businessAddress`, `profileImagePath`, `updatedAt`)
                        VALUES (1, 'আহমেদ হাসান', 'মুদি দোকান', 'হাসান ট্রেডার্স', 'মিরপুর-১০, ঢাকা', '/tmp/existing.jpg', 1700000020000)
                        """.trimIndent()
                    )
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()
        val helper = FrameworkSQLiteOpenHelperFactory().create(helperConfig)
        helper.writableDatabase.close()
        helper.close()

        val migratedDb = Room.databaseBuilder(context, HisabDatabase::class.java, v5DbName)
            .addMigrations(
                HisabDatabase.MIGRATION_5_6,
                HisabDatabase.MIGRATION_6_7,
                HisabDatabase.MIGRATION_7_8,
                HisabDatabase.MIGRATION_8_9,
                HisabDatabase.MIGRATION_9_10
            )
            .allowMainThreadQueries()
            .build()

        try {
            // Existing transactions preserved intact
            val txRows = migratedDb.transactionDao().observeAll().first()
            assertEquals(2, txRows.size)
            assertEquals(1200000L, txRows.first { it.type == "INCOME" }.amountPaisa)
            assertEquals(350000L, txRows.first { it.type == "EXPENSE" }.amountPaisa)
            assertEquals("নগদে পণ্য বিক্রয়", txRows.first { it.type == "INCOME" }.description)

            // Existing party & due records preserved intact
            assertEquals(1, migratedDb.partyDao().countParties())
            assertEquals("মেসার্স করিম স্টোর", migratedDb.partyDao().observeAllParties().first().first().name)
            assertEquals(500000L, migratedDb.partyDao().getPartyTransactionById(10L)?.amountPaisa)

            // Existing profile preserved intact + new defaultAvatar column defaults to 'NONE'
            val profile = migratedDb.userProfileDao().getProfile()
            assertEquals("আহমেদ হাসান", profile?.personalName)
            assertEquals("হাসান ট্রেডার্স", profile?.businessName)
            assertEquals("/tmp/existing.jpg", profile?.profileImagePath)
            assertEquals("NONE", profile?.defaultAvatar)

            // Updating defaultAvatar works without disturbing existing profile fields or photo
            migratedDb.userProfileDao().updateDefaultAvatar("MALE", 1700000030000L)
            val afterUpdate = migratedDb.userProfileDao().getProfile()
            assertEquals("MALE", afterUpdate?.defaultAvatar)
            assertEquals("/tmp/existing.jpg", afterUpdate?.profileImagePath)
            assertEquals("আহমেদ হাসান", afterUpdate?.personalName)
        } finally {
            migratedDb.close()
            context.deleteDatabase(v5DbName)
        }
    }

    @Test
    fun migration6To7_preservesAllExistingDataAndCreatesInventoryTables() = runTest {
        val v6DbName = "migration_test_v6_to_v7.db"
        context.deleteDatabase(v6DbName)
        val helperConfig = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(v6DbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(6) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `business_transactions` (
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
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `parties` (
                            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            `type` TEXT NOT NULL,
                            `name` TEXT NOT NULL,
                            `phone` TEXT NOT NULL,
                            `openingBalancePaisa` INTEGER NOT NULL,
                            `createdAt` INTEGER NOT NULL
                        )
                        """.trimIndent()
                    )
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `party_transactions` (
                            `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                            `partyId` INTEGER NOT NULL,
                            `entryType` TEXT NOT NULL,
                            `amountPaisa` INTEGER NOT NULL,
                            `dateEpochMillis` INTEGER NOT NULL,
                            `note` TEXT NOT NULL,
                            `cashTransactionId` INTEGER,
                            `dueDateEpochMillis` INTEGER,
                            `createdAt` INTEGER NOT NULL,
                            FOREIGN KEY(`partyId`) REFERENCES `parties`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                            FOREIGN KEY(`cashTransactionId`) REFERENCES `business_transactions`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
                        )
                        """.trimIndent()
                    )
                    db.execSQL("CREATE INDEX IF NOT EXISTS `index_party_transactions_partyId` ON `party_transactions` (`partyId`)")
                    db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_party_transactions_cashTransactionId` ON `party_transactions` (`cashTransactionId`)")
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `user_profile` (
                            `id` INTEGER NOT NULL,
                            `personalName` TEXT NOT NULL,
                            `businessType` TEXT NOT NULL,
                            `businessName` TEXT NOT NULL,
                            `businessAddress` TEXT NOT NULL,
                            `profileImagePath` TEXT,
                            `defaultAvatar` TEXT NOT NULL DEFAULT 'NONE',
                            `updatedAt` INTEGER NOT NULL,
                            PRIMARY KEY(`id`)
                        )
                        """.trimIndent()
                    )
                    db.execSQL(
                        """
                        INSERT INTO `business_transactions`
                        (`id`, `type`, `amountPaisa`, `categoryKey`, `dateEpochMillis`, `description`, `partyName`, `paymentMethod`, `referenceCode`, `createdAt`)
                        VALUES (1, 'INCOME', 900000, 'sales', 1700000000000, 'পুরনো বিক্রয়', 'রহিম স্টোর', 'CASH', 'INC-601', 1700000000000)
                        """.trimIndent()
                    )
                    db.execSQL(
                        """
                        INSERT INTO `parties` (`id`, `type`, `name`, `phone`, `openingBalancePaisa`, `createdAt`)
                        VALUES (1, 'SUPPLIER', 'পদ্মা ডিস্ট্রিবিউটর', '01811000222', 400000, 1700000000000)
                        """.trimIndent()
                    )
                    db.execSQL(
                        """
                        INSERT INTO `party_transactions` (`id`, `partyId`, `entryType`, `amountPaisa`, `dateEpochMillis`, `note`, `cashTransactionId`, `dueDateEpochMillis`, `createdAt`)
                        VALUES (10, 1, 'OPENING_PAYABLE', 400000, 1700000000000, 'প্রারম্ভিক দেনা', NULL, NULL, 1700000000000)
                        """.trimIndent()
                    )
                    db.execSQL(
                        """
                        INSERT INTO `user_profile` (`id`, `personalName`, `businessType`, `businessName`, `businessAddress`, `profileImagePath`, `defaultAvatar`, `updatedAt`)
                        VALUES (1, 'সালমা আক্তার', 'পোশাক', 'সালমা বুটিক', 'ধানমন্ডি, ঢাকা', NULL, 'FEMALE', 1700000020000)
                        """.trimIndent()
                    )
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()
        val helper = FrameworkSQLiteOpenHelperFactory().create(helperConfig)
        helper.writableDatabase.close()
        helper.close()

        val migratedDb = Room.databaseBuilder(context, HisabDatabase::class.java, v6DbName)
            .addMigrations(
                HisabDatabase.MIGRATION_6_7,
                HisabDatabase.MIGRATION_7_8,
                HisabDatabase.MIGRATION_8_9,
                HisabDatabase.MIGRATION_9_10
            )
            .allowMainThreadQueries()
            .build()

        try {
            // Existing v6 records preserved untouched
            assertEquals(1, migratedDb.transactionDao().observeAll().first().size)
            assertEquals(900000L, migratedDb.transactionDao().observeAll().first().first().amountPaisa)
            assertEquals(1, migratedDb.partyDao().countParties())
            assertEquals("সালমা বুটিক", migratedDb.userProfileDao().getProfile()?.businessName)
            assertEquals("FEMALE", migratedDb.userProfileDao().getProfile()?.defaultAvatar)

            // New inventory tables start empty and accept real inserts
            assertTrue(migratedDb.inventoryDao().observeAllProducts().first().isEmpty())
            val productId = migratedDb.inventoryDao().insertProductWithInitialStock(
                product = com.example.data.local.ProductEntity(
                    name = "মিনিকেট চাল",
                    sku = "RICE-1",
                    category = "মুদি",
                    description = "২৫ কেজি বস্তা",
                    unit = "KG",
                    purchasePricePaisa = 6500L,
                    sellingPricePaisa = 7500L,
                    stockQuantityMilli = 20_000L,
                    lowStockThresholdMilli = 5_000L
                ),
                initialStockNote = "প্রারম্ভিক স্টক"
            )
            assertTrue(productId > 0L)
            assertEquals(1, migratedDb.inventoryDao().observeAllProducts().first().size)
            assertEquals(1, migratedDb.inventoryDao().observeAllStockMovements().first().size)
        } finally {
            migratedDb.close()
            context.deleteDatabase(v6DbName)
        }
    }

    @Test
    fun migration9To10_preservesAllBusinessAndAiDataAndCreatesStudentTables() = runTest {
        val v9DbName = "migration_test_v9_to_v10.db"
        context.deleteDatabase(v9DbName)
        val helperConfig = SupportSQLiteOpenHelper.Configuration.builder(context)
            .name(v9DbName)
            .callback(object : SupportSQLiteOpenHelper.Callback(9) {
                override fun onCreate(db: SupportSQLiteDatabase) {
                    // Start from exact v1 schema and apply the real production migrations up to v9
                    db.execSQL(
                        """
                        CREATE TABLE IF NOT EXISTS `business_transactions` (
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
                    HisabDatabase.MIGRATION_1_2.migrate(db)
                    HisabDatabase.MIGRATION_2_3.migrate(db)
                    HisabDatabase.MIGRATION_3_4.migrate(db)
                    HisabDatabase.MIGRATION_4_5.migrate(db)
                    HisabDatabase.MIGRATION_5_6.migrate(db)
                    HisabDatabase.MIGRATION_6_7.migrate(db)
                    HisabDatabase.MIGRATION_7_8.migrate(db)
                    HisabDatabase.MIGRATION_8_9.migrate(db)

                    db.execSQL(
                        """
                        INSERT INTO `business_transactions`
                        (`id`, `type`, `amountPaisa`, `categoryKey`, `dateEpochMillis`, `description`, `partyName`, `paymentMethod`, `referenceCode`, `createdAt`, `syncId`, `updatedAtMillis`)
                        VALUES (1, 'INCOME', 1500000, 'sales', 1700000000000, 'ব্যবসায়িক বিক্রয়', 'করিম ট্রেডার্স', 'CASH', 'INC-901', 1700000000000, 'tx-sync-901', 1700000000000)
                        """.trimIndent()
                    )
                    db.execSQL(
                        """
                        INSERT INTO `ai_chat_messages`
                        (`id`, `ownerScope`, `mode`, `role`, `content`, `createdAtMillis`)
                        VALUES (1, 'guest', 'STUDENT', 'USER', 'ডেবিট ও ক্রেডিট কী?', 1700000000000)
                        """.trimIndent()
                    )
                }

                override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
            })
            .build()
        val helper = FrameworkSQLiteOpenHelperFactory().create(helperConfig)
        helper.writableDatabase.close()
        helper.close()

        val migratedDb = Room.databaseBuilder(context, HisabDatabase::class.java, v9DbName)
            .addMigrations(HisabDatabase.MIGRATION_9_10)
            .allowMainThreadQueries()
            .build()

        try {
            // Existing Business Mode & AI chat rows preserved untouched
            val txRows = migratedDb.transactionDao().observeAll().first()
            assertEquals(1, txRows.size)
            assertEquals(1500000L, txRows.first().amountPaisa)
            assertEquals("ব্যবসায়িক বিক্রয়", txRows.first().description)

            val aiRows = migratedDb.aiChatDao().observeMessages("guest", "STUDENT").first()
            assertEquals(1, aiRows.size)
            assertEquals("ডেবিট ও ক্রেডিট কী?", aiRows.first().content)

            // New Student Mode tables created cleanly and writable
            val studentDao = migratedDb.studentPracticeDao()
            assertTrue(studentDao.observeLessonProgress("guest").first().isEmpty())
            assertTrue(studentDao.observeQuizAttempts("guest").first().isEmpty())
            assertTrue(studentDao.observePracticeEntries("guest").first().isEmpty())

            studentDao.upsertLessonProgress(
                com.example.data.local.StudentLessonProgressEntity(
                    ownerScope = "guest",
                    lessonId = "l1_equation",
                    completed = true,
                    lastOpenedAtMillis = 1700000010000L,
                    completedAtMillis = 1700000010000L
                )
            )
            assertEquals(1, studentDao.observeLessonProgress("guest").first().size)
            assertEquals(1, migratedDb.transactionDao().observeAll().first().size)
        } finally {
            migratedDb.close()
            context.deleteDatabase(v9DbName)
        }
    }
}
