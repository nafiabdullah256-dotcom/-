package com.example.data.local

import android.content.Context
import com.example.model.BusinessRecord
import com.example.model.PaymentMethod
import com.example.model.TransactionType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.Calendar

class TransactionRepository(
    private val dao: TransactionDao,
    private val appContext: Context? = null,
    private val syncDao: SyncDao? = null
) {
    val allRecords: Flow<List<BusinessRecord>> = dao.observeAll().map { entities ->
        entities.map { it.toDomain() }
    }

    suspend fun insert(record: BusinessRecord): Long {
        val code = if (record.referenceCode.isBlank()) {
            generateRefCode(record.type)
        } else {
            record.referenceCode
        }
        val now = System.currentTimeMillis()
        return dao.insert(record.copy(referenceCode = code).toEntity().copy(createdAt = now, updatedAtMillis = now))
    }

    suspend fun update(record: BusinessRecord) {
        val existing = dao.getById(record.id)
        val now = System.currentTimeMillis()
        val updated = if (existing != null) {
            record.toEntity().copy(
                createdAt = existing.createdAt,
                syncId = existing.syncId,
                updatedAtMillis = now
            )
        } else {
            record.toEntity().copy(updatedAtMillis = now)
        }
        dao.update(updated)
    }

    suspend fun deleteById(id: Long) {
        val existing = dao.getById(id)
        if (existing != null) {
            syncDao?.upsertTombstone(
                SyncTombstoneEntity(
                    syncId = existing.syncId,
                    entityType = SyncEntityType.TRANSACTION.name,
                    deletedAtMillis = System.currentTimeMillis(),
                    synced = false
                )
            )
        }
        dao.deleteById(id)
    }

    /**
     * Clean first-time experience: genuinely new users start with zero transactions (৳0 totals).
     * Existing users' saved Room records are never deleted or modified.
     */
    suspend fun seedInitialSampleDataIfNeeded() {
        val prefs = appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs?.getBoolean(KEY_SEEDED_V1, false) == false) {
            prefs.edit().putBoolean(KEY_SEEDED_V1, true).apply()
        }
    }

    private fun generateRefCode(type: TransactionType): String = generateReferenceCode(type)

    private fun TransactionEntity.toDomain(): BusinessRecord {
        val parsedType = runCatching { TransactionType.valueOf(type) }.getOrDefault(TransactionType.INCOME)
        val parsedMethod = runCatching { PaymentMethod.valueOf(paymentMethod) }.getOrDefault(PaymentMethod.CASH)
        return BusinessRecord(
            id = id,
            type = parsedType,
            amountPaisa = amountPaisa,
            categoryKey = categoryKey,
            dateEpochMillis = dateEpochMillis,
            description = description,
            partyName = partyName,
            paymentMethod = parsedMethod,
            referenceCode = referenceCode
        )
    }

    private fun BusinessRecord.toEntity(): TransactionEntity {
        return TransactionEntity(
            id = id,
            type = type.name,
            amountPaisa = amountPaisa,
            categoryKey = categoryKey,
            dateEpochMillis = dateEpochMillis,
            description = description,
            partyName = partyName,
            paymentMethod = paymentMethod.name,
            referenceCode = referenceCode
        )
    }

    private fun daysAgo(days: Int): Long {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -days)
        return cal.timeInMillis
    }

    private fun defaultSeedEntities(): List<TransactionEntity> = listOf(
        TransactionEntity(
            type = TransactionType.INCOME.name,
            amountPaisa = 14250000L, // ৳ 1,42,500
            categoryKey = "sales",
            dateEpochMillis = daysAgo(0),
            description = "পাইকারি পণ্য বিক্রয় (২৫ পিস লট)",
            partyName = "রফিক ট্রেডার্স",
            paymentMethod = PaymentMethod.BANK.name,
            referenceCode = "INC-2026-084"
        ),
        TransactionEntity(
            type = TransactionType.EXPENSE.name,
            amountPaisa = 2800000L, // ৳ 28,000
            categoryKey = "rent",
            dateEpochMillis = daysAgo(0),
            description = "মাসিক দোকান ভাড়া পরিশোধ",
            partyName = "মিরপুর সিটি প্লাজা",
            paymentMethod = PaymentMethod.BANK.name,
            referenceCode = "EXP-2026-041"
        ),
        TransactionEntity(
            type = TransactionType.INCOME.name,
            amountPaisa = 6860000L, // ৳ 68,600
            categoryKey = "online_sales",
            dateEpochMillis = daysAgo(1),
            description = "অনলাইন অর্ডার কালেকশন (COD)",
            partyName = "পাঠাও কুরিয়ার",
            paymentMethod = PaymentMethod.BKASH.name,
            referenceCode = "INC-2026-312"
        ),
        TransactionEntity(
            type = TransactionType.DUE.name,
            amountPaisa = 1540000L, // ৳ 15,400
            categoryKey = "receivable",
            dateEpochMillis = daysAgo(2),
            description = "বকেয়া চালান (২৫ ডিসেম্বর পরিশোধযোগ্য)",
            partyName = "মেসার্স করিম স্টোর",
            paymentMethod = PaymentMethod.CREDIT.name,
            referenceCode = "DUE-2026-019"
        ),
        TransactionEntity(
            type = TransactionType.EXPENSE.name,
            amountPaisa = 8500000L, // ৳ 85,000
            categoryKey = "purchase",
            dateEpochMillis = daysAgo(3),
            description = "নতুন স্টক ও প্যাকেজিং সামগ্রী ক্রয়",
            partyName = "নিউ মার্কেট হোলসেল",
            paymentMethod = PaymentMethod.CASH.name,
            referenceCode = "EXP-2026-067"
        ),
        TransactionEntity(
            type = TransactionType.EXPENSE.name,
            amountPaisa = 4750000L, // ৳ 47,500
            categoryKey = "salary",
            dateEpochMillis = daysAgo(4),
            description = "স্টাফ বেতন ও বিদ্যুৎ বিল (DESCO)",
            partyName = "দোকান পরিচালনা",
            paymentMethod = PaymentMethod.NAGAD.name,
            referenceCode = "EXP-2026-012"
        ),
        TransactionEntity(
            type = TransactionType.INCOME.name,
            amountPaisa = 7390000L, // ৳ 73,900
            categoryKey = "sales",
            dateEpochMillis = daysAgo(5),
            description = "খুচরা কাউন্টার বিক্রয় জমা",
            partyName = "দোকানের ক্রেতাগণ",
            paymentMethod = PaymentMethod.CASH.name,
            referenceCode = "INC-2026-119"
        ),
        TransactionEntity(
            type = TransactionType.DUE.name,
            amountPaisa = 2280000L, // ৳ 22,800
            categoryKey = "receivable",
            dateEpochMillis = daysAgo(7),
            description = "কাস্টম ইউনিফর্ম অর্ডারের বকেয়া",
            partyName = "সবুজ বাংলা ক্যাফে",
            paymentMethod = PaymentMethod.CREDIT.name,
            referenceCode = "DUE-2026-017"
        )
    )

    companion object {
        private const val PREFS_NAME = "hisab_bondhu_seed_prefs"
        private const val KEY_SEEDED_V1 = "seeded_transactions_v1"

        fun generateReferenceCode(type: TransactionType): String {
            val prefix = when (type) {
                TransactionType.INCOME -> "INC"
                TransactionType.EXPENSE -> "EXP"
                TransactionType.DUE -> "DUE"
            }
            val suffix = (System.currentTimeMillis() % 100000L).toString().padStart(5, '0')
            return "$prefix-$suffix"
        }
    }
}
