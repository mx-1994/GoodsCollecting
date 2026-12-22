package com.goodscollecting.app.data

import com.goodscollecting.app.model.BackupImportMode
import com.goodscollecting.app.model.BackupResult
import com.goodscollecting.app.model.CardEmblem
import com.goodscollecting.app.model.DateUtils
import com.goodscollecting.app.model.GlobalSummary
import com.goodscollecting.app.model.SavingEntry
import com.goodscollecting.app.model.SettlementReward
import com.goodscollecting.app.model.SourceStat
import com.goodscollecting.app.model.WishCard
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class GoodsRepository(private val dao: GoodsDao) {

    val activeWishes: Flow<List<WishCard>> = dao.observeActiveWishes()
        .map { rows -> rows.map { it.toDomain() } }

    val completedWishes: Flow<List<WishCard>> = dao.observeCompletedWishes()
        .map { rows -> rows.map { it.toDomain() } }

    val globalSummary: Flow<GlobalSummary> = dao.observeGlobalSummary()
        .map { row ->
            GlobalSummary(
                totalSavedCents = row.totalSavedCents,
                totalRecordCount = row.totalRecordCount,
                activeWishCount = row.activeWishCount,
                completedWishCount = row.completedWishCount
            )
        }

    val topSources: Flow<List<SourceStat>> = dao.observeTopSources(limit = 5)
        .map { rows ->
            rows.map { SourceStat(source = it.source, totalCents = it.totalCents, count = it.count) }
        }

    fun observeWish(wishId: Long): Flow<WishCard?> =
        dao.observeWishById(wishId).map { it?.toDomain() }

    fun observeRecordsForWish(wishId: Long): Flow<List<SavingEntry>> =
        dao.observeRecordsForWish(wishId).map { list ->
            list.map {
                SavingEntry(
                    id = it.id,
                    wishId = it.wishId,
                    source = it.source,
                    amountCents = it.amountCents,
                    recordDate = it.recordDate
                )
            }
        }

    suspend fun createWish(
        title: String,
        url: String?,
        targetCents: Long,
        emblem: CardEmblem,
        createdDate: String = DateUtils.todayIso()
    ): Long {
        return dao.insertWish(
            WishEntity(
                title = title.trim(),
                url = url?.trim()?.ifBlank { null },
                targetCents = targetCents,
                emblemId = emblem.id,
                status = WishEntity.STATUS_ACTIVE,
                createdDate = createdDate
            )
        )
    }

    suspend fun updateWish(
        wishId: Long,
        title: String,
        url: String?,
        targetCents: Long,
        emblem: CardEmblem
    ) {
        val current = dao.getWishEntityOnce(wishId) ?: return
        dao.updateWish(
            current.copy(
                title = title.trim(),
                url = url?.trim()?.ifBlank { null },
                targetCents = targetCents,
                emblemId = emblem.id
            )
        )
    }

    suspend fun deleteWish(wishId: Long) {
        dao.deleteWishById(wishId)
    }

    suspend fun addSaving(
        wishId: Long,
        source: String,
        amountCents: Long,
        recordDate: String
    ): Long {
        return dao.insertSavingRecord(
            SavingRecordEntity(
                wishId = wishId,
                source = source.trim(),
                amountCents = amountCents,
                recordDate = recordDate
            )
        )
    }

    suspend fun deleteSaving(recordId: Long) {
        dao.deleteSavingRecordById(recordId)
    }

    /**
     * Marks an achieved wish card as collected and returns its settlement summary snapshot.
     */
    suspend fun settleWish(
        wishId: Long,
        completedDate: String = DateUtils.todayIso()
    ): SettlementReward? {
        val row = dao.getWishWithStatsOnce(wishId) ?: return null
        val entity = dao.getWishEntityOnce(wishId) ?: return null
        val card = row.toDomain()

        val updated = entity.copy(
            status = WishEntity.STATUS_COMPLETED,
            completedDate = completedDate,
            completedTargetCents = entity.targetCents,
            completedSavedCents = row.savedCents
        )
        dao.updateWish(updated)

        val surplus = (row.savedCents - entity.targetCents).coerceAtLeast(0L)
        return SettlementReward(
            wishId = entity.id,
            title = entity.title,
            url = entity.url,
            emblem = card.emblem,
            rarity = card.rarity,
            targetCents = entity.targetCents,
            savedCents = row.savedCents,
            surplusCents = surplus,
            recordCount = row.recordCount,
            durationDays = DateUtils.daysInclusive(entity.createdDate, completedDate),
            createdDate = entity.createdDate,
            completedDate = completedDate
        )
    }

    /**
     * Allows reverting a collected card back to active status if settled accidentally.
     */
    suspend fun reopenWish(wishId: Long) {
        val entity = dao.getWishEntityOnce(wishId) ?: return
        dao.updateWish(
            entity.copy(
                status = WishEntity.STATUS_ACTIVE,
                completedDate = null,
                completedTargetCents = null,
                completedSavedCents = null
            )
        )
    }

    suspend fun exportBackupJson(): Pair<String, BackupResult> {
        val wishes = dao.getAllWishesOnce()
        val records = dao.getAllRecordsOnce()
        val json = BackupCodec.encode(wishes = wishes, records = records)
        return json to BackupResult(wishCount = wishes.size, recordCount = records.size)
    }

    suspend fun importBackupJson(jsonText: String, mode: BackupImportMode): Result<BackupResult> {
        val parsed = BackupCodec.decode(jsonText).getOrElse { return Result.failure(it) }
        when (mode) {
            BackupImportMode.REPLACE -> dao.replaceAllData(parsed.entries)
            BackupImportMode.MERGE -> dao.mergeData(parsed.entries)
        }
        return Result.success(
            BackupResult(
                wishCount = parsed.wishCount,
                recordCount = parsed.recordCount
            )
        )
    }

    private fun WishWithStatsRow.toDomain(): WishCard = WishCard(
        id = id,
        title = title,
        url = url,
        targetCents = targetCents,
        savedCents = savedCents,
        recordCount = recordCount,
        emblem = CardEmblem.fromId(emblemId),
        isCompleted = status == WishEntity.STATUS_COMPLETED,
        createdDate = createdDate,
        completedDate = completedDate,
        completedTargetCents = completedTargetCents,
        completedSavedCents = completedSavedCents
    )
}
