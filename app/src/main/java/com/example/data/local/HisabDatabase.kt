package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        TransactionEntity::class,
        PartyEntity::class,
        PartyTransactionEntity::class,
        UserProfileEntity::class,
        ProductEntity::class,
        InventoryPurchaseEntity::class,
        InventorySaleEntity::class,
        StockMovementEntity::class,
        SyncTombstoneEntity::class,
        AiChatMessageEntity::class,
        StudentLessonProgressEntity::class,
        StudentQuizAttemptEntity::class,
        StudentPracticeEntryEntity::class
    ],
    version = 10,
    exportSchema = false
)
abstract class HisabDatabase : RoomDatabase() {
    abstract fun transactionDao(): TransactionDao
    abstract fun partyDao(): PartyDao
    abstract fun userProfileDao(): UserProfileDao
    abstract fun inventoryDao(): InventoryDao
    abstract fun syncDao(): SyncDao
    abstract fun aiChatDao(): AiChatDao
    abstract fun studentPracticeDao(): StudentPracticeDao

    companion object {
        @Volatile
        private var instance: HisabDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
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
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `party_transactions_new` (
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
                    """
                    INSERT INTO `party_transactions_new`
                        (`id`, `partyId`, `entryType`, `amountPaisa`, `dateEpochMillis`, `note`, `cashTransactionId`, `createdAt`)
                    SELECT
                        `id`, `partyId`, `entryType`, `amountPaisa`, `dateEpochMillis`, `note`, NULL, `createdAt`
                    FROM `party_transactions`
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE `party_transactions`")
                db.execSQL("ALTER TABLE `party_transactions_new` RENAME TO `party_transactions`")
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_party_transactions_partyId` ON `party_transactions` (`partyId`)"
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_party_transactions_cashTransactionId` ON `party_transactions` (`cashTransactionId`)"
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `party_transactions` ADD COLUMN `dueDateEpochMillis` INTEGER"
                )
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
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
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `user_profile` ADD COLUMN `defaultAvatar` TEXT NOT NULL DEFAULT 'NONE'"
                )
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `products` (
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
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `inventory_purchases` (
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
                        `createdAt` INTEGER NOT NULL,
                        FOREIGN KEY(`productId`) REFERENCES `products`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(`supplierId`) REFERENCES `parties`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL,
                        FOREIGN KEY(`cashTransactionId`) REFERENCES `business_transactions`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL,
                        FOREIGN KEY(`partyTransactionId`) REFERENCES `party_transactions`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_inventory_purchases_productId` ON `inventory_purchases` (`productId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_inventory_purchases_supplierId` ON `inventory_purchases` (`supplierId`)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_inventory_purchases_cashTransactionId` ON `inventory_purchases` (`cashTransactionId`)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_inventory_purchases_partyTransactionId` ON `inventory_purchases` (`partyTransactionId`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `inventory_sales` (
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
                        `createdAt` INTEGER NOT NULL,
                        FOREIGN KEY(`productId`) REFERENCES `products`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE,
                        FOREIGN KEY(`customerId`) REFERENCES `parties`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL,
                        FOREIGN KEY(`cashTransactionId`) REFERENCES `business_transactions`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL,
                        FOREIGN KEY(`partyTransactionId`) REFERENCES `party_transactions`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_inventory_sales_productId` ON `inventory_sales` (`productId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_inventory_sales_customerId` ON `inventory_sales` (`customerId`)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_inventory_sales_cashTransactionId` ON `inventory_sales` (`cashTransactionId`)")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_inventory_sales_partyTransactionId` ON `inventory_sales` (`partyTransactionId`)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `stock_movements` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `productId` INTEGER NOT NULL,
                        `movementType` TEXT NOT NULL,
                        `quantityDeltaMilli` INTEGER NOT NULL,
                        `resultingStockMilli` INTEGER NOT NULL,
                        `unitCostPaisa` INTEGER NOT NULL,
                        `referenceId` INTEGER,
                        `note` TEXT NOT NULL,
                        `dateEpochMillis` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL,
                        FOREIGN KEY(`productId`) REFERENCES `products`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_stock_movements_productId` ON `stock_movements` (`productId`)")
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // business_transactions
                db.execSQL("ALTER TABLE `business_transactions` ADD COLUMN `syncId` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `business_transactions` ADD COLUMN `updatedAtMillis` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE `business_transactions` SET `syncId` = 'tx_' || `id` || '_' || lower(hex(randomblob(6))) WHERE `syncId` = ''")
                db.execSQL("UPDATE `business_transactions` SET `updatedAtMillis` = `createdAt` WHERE `updatedAtMillis` = 0")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_business_transactions_syncId` ON `business_transactions` (`syncId`)")

                // parties
                db.execSQL("ALTER TABLE `parties` ADD COLUMN `syncId` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `parties` ADD COLUMN `updatedAtMillis` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE `parties` SET `syncId` = 'pty_' || `id` || '_' || lower(hex(randomblob(6))) WHERE `syncId` = ''")
                db.execSQL("UPDATE `parties` SET `updatedAtMillis` = `createdAt` WHERE `updatedAtMillis` = 0")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_parties_syncId` ON `parties` (`syncId`)")

                // party_transactions
                db.execSQL("ALTER TABLE `party_transactions` ADD COLUMN `syncId` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `party_transactions` ADD COLUMN `updatedAtMillis` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE `party_transactions` SET `syncId` = 'ptx_' || `id` || '_' || lower(hex(randomblob(6))) WHERE `syncId` = ''")
                db.execSQL("UPDATE `party_transactions` SET `updatedAtMillis` = `createdAt` WHERE `updatedAtMillis` = 0")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_party_transactions_syncId` ON `party_transactions` (`syncId`)")

                // products (already has updatedAt)
                db.execSQL("ALTER TABLE `products` ADD COLUMN `syncId` TEXT NOT NULL DEFAULT ''")
                db.execSQL("UPDATE `products` SET `syncId` = 'prd_' || `id` || '_' || lower(hex(randomblob(6))) WHERE `syncId` = ''")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_products_syncId` ON `products` (`syncId`)")

                // inventory_purchases
                db.execSQL("ALTER TABLE `inventory_purchases` ADD COLUMN `syncId` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `inventory_purchases` ADD COLUMN `updatedAtMillis` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE `inventory_purchases` SET `syncId` = 'pur_' || `id` || '_' || lower(hex(randomblob(6))) WHERE `syncId` = ''")
                db.execSQL("UPDATE `inventory_purchases` SET `updatedAtMillis` = `createdAt` WHERE `updatedAtMillis` = 0")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_inventory_purchases_syncId` ON `inventory_purchases` (`syncId`)")

                // inventory_sales
                db.execSQL("ALTER TABLE `inventory_sales` ADD COLUMN `syncId` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `inventory_sales` ADD COLUMN `updatedAtMillis` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE `inventory_sales` SET `syncId` = 'sal_' || `id` || '_' || lower(hex(randomblob(6))) WHERE `syncId` = ''")
                db.execSQL("UPDATE `inventory_sales` SET `updatedAtMillis` = `createdAt` WHERE `updatedAtMillis` = 0")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_inventory_sales_syncId` ON `inventory_sales` (`syncId`)")

                // stock_movements
                db.execSQL("ALTER TABLE `stock_movements` ADD COLUMN `syncId` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `stock_movements` ADD COLUMN `updatedAtMillis` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("UPDATE `stock_movements` SET `syncId` = 'mov_' || `id` || '_' || lower(hex(randomblob(6))) WHERE `syncId` = ''")
                db.execSQL("UPDATE `stock_movements` SET `updatedAtMillis` = `createdAt` WHERE `updatedAtMillis` = 0")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_stock_movements_syncId` ON `stock_movements` (`syncId`)")

                // sync_tombstones
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `sync_tombstones` (
                        `syncId` TEXT NOT NULL,
                        `entityType` TEXT NOT NULL,
                        `deletedAtMillis` INTEGER NOT NULL,
                        `synced` INTEGER NOT NULL,
                        PRIMARY KEY(`syncId`)
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `ai_chat_messages` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `ownerScope` TEXT NOT NULL,
                        `mode` TEXT NOT NULL,
                        `role` TEXT NOT NULL,
                        `content` TEXT NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_ai_chat_messages_ownerScope_mode_createdAtMillis` ON `ai_chat_messages` (`ownerScope`, `mode`, `createdAtMillis`)"
                )
            }
        }

        val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `student_lesson_progress` (
                        `ownerScope` TEXT NOT NULL,
                        `lessonId` TEXT NOT NULL,
                        `completed` INTEGER NOT NULL,
                        `lastOpenedAtMillis` INTEGER NOT NULL,
                        `completedAtMillis` INTEGER NOT NULL,
                        PRIMARY KEY(`ownerScope`, `lessonId`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `student_quiz_attempts` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `ownerScope` TEXT NOT NULL,
                        `levelName` TEXT NOT NULL,
                        `topicId` TEXT NOT NULL,
                        `difficulty` TEXT NOT NULL,
                        `totalQuestions` INTEGER NOT NULL,
                        `correctCount` INTEGER NOT NULL,
                        `scorePercent` INTEGER NOT NULL,
                        `completedAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_student_quiz_attempts_ownerScope_completedAtMillis` ON `student_quiz_attempts` (`ownerScope`, `completedAtMillis`)"
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_student_quiz_attempts_ownerScope_levelName` ON `student_quiz_attempts` (`ownerScope`, `levelName`)"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `student_practice_entries` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `ownerScope` TEXT NOT NULL,
                        `dateLabel` TEXT NOT NULL,
                        `narration` TEXT NOT NULL,
                        `entryTag` TEXT NOT NULL,
                        `linesJson` TEXT NOT NULL,
                        `totalAmountPaisa` INTEGER NOT NULL,
                        `createdAtMillis` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_student_practice_entries_ownerScope_createdAtMillis` ON `student_practice_entries` (`ownerScope`, `createdAtMillis`)"
                )
            }
        }

        fun getInstance(context: Context): HisabDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    HisabDatabase::class.java,
                    "hisab_bondhu.db"
                )
                    .addMigrations(
                        MIGRATION_1_2,
                        MIGRATION_2_3,
                        MIGRATION_3_4,
                        MIGRATION_4_5,
                        MIGRATION_5_6,
                        MIGRATION_6_7,
                        MIGRATION_7_8,
                        MIGRATION_8_9,
                        MIGRATION_9_10
                    )
                    .build()
                    .also { instance = it }
            }
        }
    }
}
