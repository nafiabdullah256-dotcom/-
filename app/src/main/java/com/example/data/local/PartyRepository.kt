package com.example.data.local

import android.content.Context
import com.example.domain.PartyBalanceCalculator
import com.example.domain.PartyValidator
import com.example.model.BusinessRecord
import com.example.model.PartyEntryType
import com.example.model.PartyRecord
import com.example.model.PartyTransaction
import com.example.model.PartyType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.text.Normalizer
import java.util.Calendar

sealed interface QuickCreatePartyResult {
    data class Created(val party: PartyRecord) : QuickCreatePartyResult
    data class Duplicate(val existingParty: PartyRecord) : QuickCreatePartyResult
}

class PartyRepository(
    private val dao: PartyDao,
    private val appContext: Context? = null,
    private val syncDao: SyncDao? = null
) {
    val allPartyTransactions: Flow<List<PartyTransaction>> =
        dao.observeAllPartyTransactions().map { entities ->
            entities.map { it.toDomain() }
        }

    val allParties: Flow<List<PartyRecord>> = combine(
        dao.observeAllParties(),
        allPartyTransactions
    ) { partyEntities, transactions ->
        val txByParty = transactions.groupBy { it.partyId }
        partyEntities.map { entity ->
            val type = runCatching { PartyType.valueOf(entity.type) }.getOrDefault(PartyType.CUSTOMER)
            val entries = txByParty[entity.id].orEmpty()
            val totals = PartyBalanceCalculator.computePartyTotals(
                partyType = type,
                entries = entries,
                fallbackCreatedAt = entity.createdAt
            )
            PartyRecord(
                id = entity.id,
                type = type,
                name = entity.name,
                phone = entity.phone,
                openingBalancePaisa = entity.openingBalancePaisa,
                createdAt = entity.createdAt,
                outstandingBalancePaisa = totals.outstandingPaisa,
                totalBilledPaisa = totals.totalBilledPaisa,
                totalPaidPaisa = totals.totalPaidPaisa,
                entryCount = totals.entryCount,
                lastActivityMillis = totals.lastActivityMillis
            )
        }
    }

    suspend fun createParty(
        type: PartyType,
        name: String,
        phone: String,
        openingBalancePaisa: Long,
        openingNote: String = "",
        openingDueDateEpochMillis: Long? = null
    ): Long {
        val now = System.currentTimeMillis()
        val openingType = if (type == PartyType.CUSTOMER) {
            PartyEntryType.OPENING_DUE.name
        } else {
            PartyEntryType.OPENING_PAYABLE.name
        }
        return dao.insertPartyWithOpening(
            party = PartyEntity(
                type = type.name,
                name = name.trim(),
                phone = phone.trim(),
                openingBalancePaisa = openingBalancePaisa,
                createdAt = now
            ),
            openingEntryType = openingType,
            openingNote = openingNote,
            openingDueDateEpochMillis = if (openingBalancePaisa > 0L) openingDueDateEpochMillis else null
        )
    }

    /**
     * Checks for an existing party of the same type matching either NFC-normalized name
     * or normalized phone digits (handling Bengali ০-৯ digits, spaces, and dashes).
     */
    fun findDuplicateInList(
        existingParties: List<PartyRecord>,
        type: PartyType,
        name: String,
        phone: String
    ): PartyRecord? = findDuplicateParty(existingParties, type, name, phone)

    /**
     * Saves a new supplier or customer with zero opening balance to the existing Room
     * `parties` table, preventing duplicates by normalized name or phone number.
     */
    suspend fun createQuickParty(
        type: PartyType,
        name: String,
        phone: String
    ): QuickCreatePartyResult {
        val existingList = allParties.first()
        val duplicate = findDuplicateInList(existingList, type, name, phone)
        if (duplicate != null) {
            return QuickCreatePartyResult.Duplicate(duplicate)
        }
        val cleanName = name.trim()
        val cleanPhone = com.example.domain.CurrencyUtils.normalizeDigits(phone.trim())
        val now = System.currentTimeMillis()
        val openingType = if (type == PartyType.CUSTOMER) {
            PartyEntryType.OPENING_DUE.name
        } else {
            PartyEntryType.OPENING_PAYABLE.name
        }
        val newId = dao.insertPartyWithOpening(
            party = PartyEntity(
                type = type.name,
                name = cleanName,
                phone = cleanPhone,
                openingBalancePaisa = 0L,
                createdAt = now
            ),
            openingEntryType = openingType,
            openingNote = "",
            openingDueDateEpochMillis = null
        )
        return QuickCreatePartyResult.Created(
            PartyRecord(
                id = newId,
                type = type,
                name = cleanName,
                phone = cleanPhone,
                openingBalancePaisa = 0L,
                createdAt = now
            )
        )
    }

    suspend fun updatePartyDetails(
        existing: PartyRecord,
        newName: String,
        newPhone: String
    ) {
        val current = dao.getPartyById(existing.id)
        val now = System.currentTimeMillis()
        dao.updateParty(
            PartyEntity(
                id = existing.id,
                type = existing.type.name,
                name = newName.trim(),
                phone = newPhone.trim(),
                openingBalancePaisa = existing.openingBalancePaisa,
                createdAt = current?.createdAt ?: existing.createdAt,
                syncId = current?.syncId ?: SyncIds.newId("pty"),
                updatedAtMillis = now
            )
        )
    }

    suspend fun deletePartyById(partyId: Long) {
        val now = System.currentTimeMillis()
        syncDao?.let { sDao ->
            val party = sDao.getPartyById(partyId)
            val childTxs = sDao.getPartyTransactionsByPartyId(partyId)
            val tombstones = mutableListOf<SyncTombstoneEntity>()
            if (party != null) {
                tombstones.add(SyncTombstoneEntity(party.syncId, SyncEntityType.PARTY.name, now, false))
            }
            childTxs.forEach { tx ->
                tombstones.add(SyncTombstoneEntity(tx.syncId, SyncEntityType.PARTY_TRANSACTION.name, now, false))
            }
            if (tombstones.isNotEmpty()) sDao.upsertTombstones(tombstones)
        }
        dao.deletePartyById(partyId)
    }

    suspend fun addPartyTransaction(
        partyId: Long,
        entryType: PartyEntryType,
        amountPaisa: Long,
        dateEpochMillis: Long,
        note: String,
        dueDateEpochMillis: Long? = null
    ): Long {
        return dao.insertPartyTransaction(
            PartyTransactionEntity(
                partyId = partyId,
                entryType = entryType.name,
                amountPaisa = amountPaisa,
                dateEpochMillis = dateEpochMillis,
                note = note.trim(),
                dueDateEpochMillis = if (entryType.isPayment()) null else dueDateEpochMillis
            )
        )
    }

    suspend fun addPartyPaymentWithCashSync(
        partyId: Long,
        entryType: PartyEntryType,
        amountPaisa: Long,
        dateEpochMillis: Long,
        note: String,
        cashRecord: BusinessRecord
    ): Long {
        require(entryType.isPayment()) { "Only payment entries can sync to the Cash Ledger" }
        val refCode = if (cashRecord.referenceCode.isBlank()) {
            TransactionRepository.generateReferenceCode(cashRecord.type)
        } else {
            cashRecord.referenceCode
        }
        return dao.insertPaymentWithCashSync(
            partyTx = PartyTransactionEntity(
                partyId = partyId,
                entryType = entryType.name,
                amountPaisa = amountPaisa,
                dateEpochMillis = dateEpochMillis,
                note = note.trim()
            ),
            cashTx = TransactionEntity(
                type = cashRecord.type.name,
                amountPaisa = cashRecord.amountPaisa,
                categoryKey = cashRecord.categoryKey,
                dateEpochMillis = cashRecord.dateEpochMillis,
                description = cashRecord.description,
                partyName = cashRecord.partyName,
                paymentMethod = cashRecord.paymentMethod.name,
                referenceCode = refCode
            )
        )
    }

    /**
     * Deletes a party transaction and, if it was created with Cash Sync, atomically deletes
     * ONLY its directly linked business_transactions entry (by cashTransactionId).
     * Returns the deleted linked cashTransactionId, or null if the entry was unsynced.
     */
    suspend fun deletePartyTransactionById(entryId: Long): Long? {
        val now = System.currentTimeMillis()
        syncDao?.let { sDao ->
            val existing = sDao.getPartyTransactionById(entryId)
            if (existing != null) {
                sDao.upsertTombstone(
                    SyncTombstoneEntity(existing.syncId, SyncEntityType.PARTY_TRANSACTION.name, now, false)
                )
                existing.cashTransactionId?.let { cashId ->
                    sDao.getTransactionById(cashId)?.let { cashTx ->
                        sDao.upsertTombstone(
                            SyncTombstoneEntity(cashTx.syncId, SyncEntityType.TRANSACTION.name, now, false)
                        )
                    }
                }
            }
        }
        return dao.deletePartyTransactionWithLinkedCash(entryId)
    }

    /**
     * Clean first-time experience: genuinely new users start with zero customers/suppliers (৳0).
     * Existing users' saved Room records are never deleted or modified.
     */
    suspend fun seedInitialPartiesIfNeeded() {
        val prefs = appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (prefs?.getBoolean(KEY_SEEDED_PARTIES_V1, false) == false) {
            prefs.edit().putBoolean(KEY_SEEDED_PARTIES_V1, true).apply()
        }
    }

    private suspend fun seedDefaultParties() {
        // Customer 1: Karim Store — Opening ৳ 15,400 - Paid ৳ 5,000 = Due ৳ 10,400
        val karimId = dao.insertParty(
            PartyEntity(
                type = PartyType.CUSTOMER.name,
                name = "মেসার্স করিম স্টোর",
                phone = "01712-345678",
                openingBalancePaisa = 1_540_000L,
                createdAt = daysAgo(12)
            )
        )
        dao.insertPartyTransactions(
            listOf(
                PartyTransactionEntity(
                    partyId = karimId,
                    entryType = PartyEntryType.OPENING_DUE.name,
                    amountPaisa = 1_540_000L,
                    dateEpochMillis = daysAgo(12),
                    note = "প্রারম্ভিক বাকি (চালান DUE-019)",
                    dueDateEpochMillis = daysAgo(3) // Overdue sample
                ),
                PartyTransactionEntity(
                    partyId = karimId,
                    entryType = PartyEntryType.PAYMENT_RECEIVED.name,
                    amountPaisa = 500_000L,
                    dateEpochMillis = daysAgo(4),
                    note = "বিকাশে আংশিক পরিশোধ"
                )
            )
        )

        // Customer 2: Shobuj Bangla Cafe — Opening ৳ 22,800
        val cafeId = dao.insertParty(
            PartyEntity(
                type = PartyType.CUSTOMER.name,
                name = "সবুজ বাংলা ক্যাফে",
                phone = "01819-876543",
                openingBalancePaisa = 2_280_000L,
                createdAt = daysAgo(9)
            )
        )
        dao.insertPartyTransaction(
            PartyTransactionEntity(
                partyId = cafeId,
                entryType = PartyEntryType.OPENING_DUE.name,
                amountPaisa = 2_280_000L,
                dateEpochMillis = daysAgo(9),
                note = "কাস্টম ইউনিফর্ম অর্ডারের বাকি",
                dueDateEpochMillis = daysFromNow(5)
            )
        )

        // Customer 3: Rafiq Traders — Opening ৳ 12,000 - Paid ৳ 7,000 = Due ৳ 5,000
        val rafiqId = dao.insertParty(
            PartyEntity(
                type = PartyType.CUSTOMER.name,
                name = "রফিক ট্রেডার্স",
                phone = "01911-445566",
                openingBalancePaisa = 1_200_000L,
                createdAt = daysAgo(14)
            )
        )
        dao.insertPartyTransactions(
            listOf(
                PartyTransactionEntity(
                    partyId = rafiqId,
                    entryType = PartyEntryType.OPENING_DUE.name,
                    amountPaisa = 1_200_000L,
                    dateEpochMillis = daysAgo(14),
                    note = "প্রারম্ভিক বকেয়া ব্যালেন্স",
                    dueDateEpochMillis = daysFromNow(0) // Due today
                ),
                PartyTransactionEntity(
                    partyId = rafiqId,
                    entryType = PartyEntryType.PAYMENT_RECEIVED.name,
                    amountPaisa = 700_000L,
                    dateEpochMillis = daysAgo(2),
                    note = "নগদ পরিশোধ গ্রহণ"
                )
            )
        )

        // Supplier 1: New Market Wholesale — Opening ৳ 35,000 - Paid ৳ 15,000 = Payable ৳ 20,000
        val nmId = dao.insertParty(
            PartyEntity(
                type = PartyType.SUPPLIER.name,
                name = "নিউ মার্কেট হোলসেল",
                phone = "01755-667788",
                openingBalancePaisa = 3_500_000L,
                createdAt = daysAgo(16)
            )
        )
        dao.insertPartyTransactions(
            listOf(
                PartyTransactionEntity(
                    partyId = nmId,
                    entryType = PartyEntryType.OPENING_PAYABLE.name,
                    amountPaisa = 3_500_000L,
                    dateEpochMillis = daysAgo(16),
                    note = "ফেব্রিক ও প্যাকেজিং ক্রয় বাকি",
                    dueDateEpochMillis = daysFromNow(4)
                ),
                PartyTransactionEntity(
                    partyId = nmId,
                    entryType = PartyEntryType.PAYMENT_MADE.name,
                    amountPaisa = 1_500_000L,
                    dateEpochMillis = daysAgo(5),
                    note = "ব্যাংক ট্রান্সফারে পরিশোধ"
                )
            )
        )

        // Supplier 2: Al-Madina Textile — Opening ৳ 18,500
        val madinaId = dao.insertParty(
            PartyEntity(
                type = PartyType.SUPPLIER.name,
                name = "আল-মদিনা টেক্সটাইল",
                phone = "01611-223344",
                openingBalancePaisa = 1_850_000L,
                createdAt = daysAgo(10)
            )
        )
        dao.insertPartyTransaction(
            PartyTransactionEntity(
                partyId = madinaId,
                entryType = PartyEntryType.OPENING_PAYABLE.name,
                amountPaisa = 1_850_000L,
                dateEpochMillis = daysAgo(10),
                note = "পাইকারি কাপড়ের প্রারম্ভিক দেনা",
                dueDateEpochMillis = daysAgo(2) // Overdue sample
            )
        )
    }

    private fun PartyTransactionEntity.toDomain(): PartyTransaction {
        val parsedType = runCatching { PartyEntryType.valueOf(entryType) }
            .getOrDefault(PartyEntryType.OPENING_DUE)
        return PartyTransaction(
            id = id,
            partyId = partyId,
            entryType = parsedType,
            amountPaisa = amountPaisa,
            dateEpochMillis = dateEpochMillis,
            note = note,
            cashTransactionId = cashTransactionId,
            dueDateEpochMillis = dueDateEpochMillis
        )
    }

    private fun daysAgo(days: Int): Long {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -days)
        return cal.timeInMillis
    }

    private fun daysFromNow(days: Int): Long {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, days)
        return cal.timeInMillis
    }

    companion object {
        private const val PREFS_NAME = "hisab_bondhu_seed_prefs"
        private const val KEY_SEEDED_PARTIES_V1 = "seeded_parties_v1"

        fun findDuplicateParty(
            existingParties: List<PartyRecord>,
            type: PartyType,
            name: String,
            phone: String
        ): PartyRecord? {
            val normName = Normalizer.normalize(name.trim().lowercase(), Normalizer.Form.NFC)
            val normPhone = PartyValidator.normalizePhoneDigits(phone).removePrefix("+")
            return existingParties.firstOrNull { party ->
                if (party.type != type) return@firstOrNull false
                val existingName = Normalizer.normalize(party.name.trim().lowercase(), Normalizer.Form.NFC)
                val existingPhone = PartyValidator.normalizePhoneDigits(party.phone).removePrefix("+")
                val nameMatches = normName.isNotEmpty() && existingName == normName
                val phoneMatches = normPhone.isNotEmpty() && existingPhone.isNotEmpty() && existingPhone == normPhone
                nameMatches || phoneMatches
            }
        }
    }
}
