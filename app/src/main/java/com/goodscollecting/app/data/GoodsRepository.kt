package com.goodscollecting.app.data

import com.goodscollecting.app.model.BackupImportMode
import com.goodscollecting.app.model.BackupResult
import com.goodscollecting.app.model.CardEmblem
import com.goodscollecting.app.model.DateUtils
import com.goodscollecting.app.model.GlobalSummary
import com.goodscollecting.app.model.SavingEntry
import com.goodscollecting.app.model.SettlementReward
import com.goodscollecting.app.model.SourceStat
import com.goodscollecting.app.model.TransferResult
import com.goodscollecting.app.model.WishCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class GoodsRepository(
    private val dao: GoodsDao,
    private val iconStorage: CardIconStorage
) {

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
        iconImagePath: String?,
        createdDate: String = DateUtils.todayIso()
    ): Long {
        return dao.insertWish(
            WishEntity(
                title = title.trim(),
                url = url?.trim()?.ifBlank { null },
                targetCents = targetCents,
                emblemId = emblem.id,
                iconImagePath = iconImagePath,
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
        emblem: CardEmblem,
        iconImagePath: String?
    ) {
        val current = dao.getWishEntityOnce(wishId) ?: return
        val oldPath = current.iconImagePath
        dao.updateWish(
            current.copy(
                title = title.trim(),
                url = url?.trim()?.ifBlank { null },
                targetCents = targetCents,
                emblemId = emblem.id,
                iconImagePath = iconImagePath
            )
        )
        if (!oldPath.isNullOrBlank() && oldPath != iconImagePath) {
            withContext(Dispatchers.IO) { iconStorage.deleteIcon(oldPath) }
        }
    }

    suspend fun deleteWish(wishId: Long) {
        val oldPath = dao.getWishEntityOnce(wishId)?.iconImagePath
        dao.deleteWishById(wishId)
        if (!oldPath.isNullOrBlank()) {
            withContext(Dispatchers.IO) { iconStorage.deleteIcon(oldPath) }
        }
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
     * Transfers selected saving records from an active wish card into another existing active wish card.
     */
    suspend fun transferSavingsToExistingWish(
        fromWishId: Long,
        toWishId: Long,
        recordIds: List<Long>,
        deleteSourceIfEmpty: Boolean
    ): Result<TransferResult> {
        if (fromWishId == toWishId) {
            return Result.failure(IllegalArgumentException("不能转移到同一张心愿卡"))
        }
        if (recordIds.isEmpty()) {
            return Result.failure(IllegalArgumentException("请至少选择一条蓄能记录"))
        }
        val fromWish = dao.getWishEntityOnce(fromWishId)
            ?: return Result.failure(IllegalArgumentException("原心愿卡不存在"))
        val toWish = dao.getWishEntityOnce(toWishId)
            ?: return Result.failure(IllegalArgumentException("目标心愿卡不存在"))

        if (fromWish.status != WishEntity.STATUS_ACTIVE) {
            return Result.failure(IllegalArgumentException("已收编藏品卡需先撤销收编后才能转出"))
        }
        if (toWish.status != WishEntity.STATUS_ACTIVE) {
            return Result.failure(IllegalArgumentException("只能转入蓄能中的心愿卡"))
        }

        val sourceRecords = dao.getRecordsForWishOnce(fromWishId)
        val idSet = recordIds.toSet()
        val toMove = sourceRecords.filter { it.id in idSet }
        if (toMove.isEmpty()) {
            return Result.failure(IllegalArgumentException("没有可转移的蓄能记录"))
        }

        val movedCents = toMove.sumOf { it.amountCents }
        val deletedSource = dao.transferRecordsAtomic(
            fromWishId = fromWishId,
            toWishId = toWishId,
            recordIds = toMove.map { it.id },
            deleteSourceIfEmpty = deleteSourceIfEmpty
        )
        if (deletedSource && !fromWish.iconImagePath.isNullOrBlank()) {
            withContext(Dispatchers.IO) { iconStorage.deleteIcon(fromWish.iconImagePath) }
        }

        val updatedTarget = dao.getWishWithStatsOnce(toWishId)
        val targetReady = updatedTarget != null &&
            updatedTarget.targetCents > 0L &&
            updatedTarget.savedCents >= updatedTarget.targetCents

        return Result.success(
            TransferResult(
                fromTitle = fromWish.title,
                toWishId = toWishId,
                toTitle = toWish.title,
                movedRecordCount = toMove.size,
                movedAmountCents = movedCents,
                sourceDeleted = deletedSource,
                targetReadyToSettle = targetReady
            )
        )
    }

    /**
     * Creates a brand-new wish card and atomically transfers selected records from the abandoned wish into it.
     */
    suspend fun createWishAndTransferSavings(
        fromWishId: Long,
        recordIds: List<Long>,
        deleteSourceIfEmpty: Boolean,
        title: String,
        url: String?,
        targetCents: Long,
        emblem: CardEmblem,
        iconImagePath: String?,
        createdDate: String = DateUtils.todayIso()
    ): Result<TransferResult> {
        if (recordIds.isEmpty()) {
            return Result.failure(IllegalArgumentException("请至少选择一条蓄能记录"))
        }
        val fromWish = dao.getWishEntityOnce(fromWishId)
            ?: return Result.failure(IllegalArgumentException("原心愿卡不存在"))
        if (fromWish.status != WishEntity.STATUS_ACTIVE) {
            return Result.failure(IllegalArgumentException("已收编藏品卡需先撤销收编后才能转出"))
        }

        val sourceRecords = dao.getRecordsForWishOnce(fromWishId)
        val idSet = recordIds.toSet()
        val toMove = sourceRecords.filter { it.id in idSet }
        if (toMove.isEmpty()) {
            return Result.failure(IllegalArgumentException("没有可转移的蓄能记录"))
        }

        val movedCents = toMove.sumOf { it.amountCents }
        val newEntity = WishEntity(
            title = title.trim(),
            url = url?.trim()?.ifBlank { null },
            targetCents = targetCents,
            emblemId = emblem.id,
            iconImagePath = iconImagePath,
            status = WishEntity.STATUS_ACTIVE,
            createdDate = createdDate
        )

        val (newWishId, deletedSource) = dao.createWishAndTransferAtomic(
            newWish = newEntity,
            fromWishId = fromWishId,
            recordIds = toMove.map { it.id },
            deleteSourceIfEmpty = deleteSourceIfEmpty
        )
        if (deletedSource && !fromWish.iconImagePath.isNullOrBlank()) {
            withContext(Dispatchers.IO) { iconStorage.deleteIcon(fromWish.iconImagePath) }
        }

        val targetReady = targetCents > 0L && movedCents >= targetCents
        return Result.success(
            TransferResult(
                fromTitle = fromWish.title,
                toWishId = newWishId,
                toTitle = newEntity.title,
                movedRecordCount = toMove.size,
                movedAmountCents = movedCents,
                sourceDeleted = deletedSource,
                targetReadyToSettle = targetReady
            )
        )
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
            iconImagePath = entity.iconImagePath,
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
        val json = withContext(Dispatchers.IO) {
            BackupCodec.encode(
                wishes = wishes,
                records = records,
                readIconBytes = { path -> iconStorage.readIconBytes(path) }
            )
        }
        return json to BackupResult(wishCount = wishes.size, recordCount = records.size)
    }

    suspend fun importBackupJson(jsonText: String, mode: BackupImportMode): Result<BackupResult> {
        val parsed = BackupCodec.decode(jsonText).getOrElse { return Result.failure(it) }
        val materialized = withContext(Dispatchers.IO) {
            parsed.entries.map { entry ->
                val restoredPath = BackupCodec.decodeBase64Bytes(entry.iconImageBase64)
                    ?.let { bytes -> iconStorage.saveImportedIconBytes(bytes) }
                entry.wish.copy(iconImagePath = restoredPath) to entry.records
            }
        }
        when (mode) {
            BackupImportMode.REPLACE -> {
                dao.replaceAllData(materialized)
                val keepIcons = materialized.mapNotNull { it.first.iconImagePath }.toSet()
                withContext(Dispatchers.IO) { iconStorage.pruneUnusedIcons(keepIcons) }
            }
            BackupImportMode.MERGE -> dao.mergeData(materialized)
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
        iconImagePath = iconImagePath,
        isCompleted = status == WishEntity.STATUS_COMPLETED,
        createdDate = createdDate,
        completedDate = completedDate,
        completedTargetCents = completedTargetCents,
        completedSavedCents = completedSavedCents
    )
}
