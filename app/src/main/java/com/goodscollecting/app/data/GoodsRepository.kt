package com.goodscollecting.app.data

import com.goodscollecting.app.model.BackupImportMode
import com.goodscollecting.app.model.BackupResult
import com.goodscollecting.app.model.CardEmblem
import com.goodscollecting.app.model.DateUtils
import com.goodscollecting.app.model.DeleteWishOutcome
import com.goodscollecting.app.model.DisciplineHabit
import com.goodscollecting.app.model.DisciplineLedgerEntry
import com.goodscollecting.app.model.DisciplineRules
import com.goodscollecting.app.model.GlobalSummary
import com.goodscollecting.app.model.SavingEntry
import com.goodscollecting.app.model.SettlementReward
import com.goodscollecting.app.model.SourceStat
import com.goodscollecting.app.model.TransferPlanner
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

    val poolRecords: Flow<List<SavingEntry>> = dao.observePoolRecords()
        .map { list -> list.map { it.toDomain() } }

    val disciplineHabits: Flow<List<DisciplineHabit>> = dao.observeDisciplineHabits()
        .map { rows -> rows.map { it.toDomain() } }

    val disciplineLedger: Flow<List<DisciplineLedgerEntry>> = dao.observeDisciplineLedger()
        .map { list -> list.map { it.toDomain() } }

    val globalSummary: Flow<GlobalSummary> = dao.observeGlobalSummary()
        .map { row ->
            GlobalSummary(
                totalSavedCents = row.totalSavedCents,
                totalRecordCount = row.totalRecordCount,
                activeWishCount = row.activeWishCount,
                completedWishCount = row.completedWishCount,
                poolSavedCents = row.poolSavedCents,
                poolRecordCount = row.poolRecordCount,
                disciplinePoints = row.disciplinePoints
            )
        }

    val topSources: Flow<List<SourceStat>> = dao.observeTopSources(limit = 5)
        .map { rows ->
            rows.map { SourceStat(source = it.source, totalCents = it.totalCents, count = it.count) }
        }

    fun observeWish(wishId: Long): Flow<WishCard?> =
        dao.observeWishById(wishId).map { it?.toDomain() }

    fun observeRecordsForWish(wishId: Long): Flow<List<SavingEntry>> =
        dao.observeRecordsForWish(wishId).map { list -> list.map { it.toDomain() } }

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

    /**
     * Deletes a wish card.
     * For active wish cards, any existing saving records are atomically preserved in the Prize Pool
     * so accumulated discipline/restraint savings are never lost.
     * For already-settled completed cards, removes the archived trophy card normally.
     */
    suspend fun deleteWish(wishId: Long): DeleteWishOutcome? {
        val entity = dao.getWishEntityOnce(wishId) ?: return null
        val outcome = if (entity.status == WishEntity.STATUS_ACTIVE) {
            val (preservedCount, preservedCents) = dao.deleteActiveWishPreservingSavingsToPool(wishId)
            DeleteWishOutcome(
                title = entity.title,
                preservedRecordCount = preservedCount,
                preservedAmountCents = preservedCents
            )
        } else {
            dao.deleteWishById(wishId)
            DeleteWishOutcome(
                title = entity.title,
                preservedRecordCount = 0,
                preservedAmountCents = 0L
            )
        }
        if (!entity.iconImagePath.isNullOrBlank()) {
            withContext(Dispatchers.IO) { iconStorage.deleteIcon(entity.iconImagePath) }
        }
        return outcome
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

    /**
     * Logs a standalone restraint saving directly into the Prize Pool (wish_id = NULL).
     */
    suspend fun addPoolSaving(
        source: String,
        amountCents: Long,
        recordDate: String
    ): Long {
        return dao.insertSavingRecord(
            SavingRecordEntity(
                wishId = null,
                source = source.trim(),
                amountCents = amountCents,
                recordDate = recordDate
            )
        )
    }

    suspend fun deleteSaving(recordId: Long) {
        dao.deleteSavingRecordById(recordId)
    }

    // --- Custom Discipline Behaviors & 1:1 Prize Pool Redemption ---

    suspend fun createDisciplineHabit(
        title: String,
        pointsPerLog: Long,
        createdDate: String = DateUtils.todayIso()
    ): Long {
        require(pointsPerLog > 0L) { "每次奖励自律值必须大于 0" }
        return dao.insertDisciplineHabit(
            DisciplineHabitEntity(
                title = title.trim(),
                pointsPerLog = pointsPerLog,
                createdDate = createdDate
            )
        )
    }

    suspend fun updateDisciplineHabit(
        habitId: Long,
        title: String,
        pointsPerLog: Long
    ) {
        require(pointsPerLog > 0L) { "每次奖励自律值必须大于 0" }
        val current = dao.getDisciplineHabitOnce(habitId) ?: return
        dao.updateDisciplineHabit(
            current.copy(
                title = title.trim(),
                pointsPerLog = pointsPerLog
            )
        )
    }

    suspend fun deleteDisciplineHabit(habitId: Long) {
        dao.deleteDisciplineHabitById(habitId)
    }

    suspend fun checkInDisciplineHabit(
        habitId: Long,
        note: String? = null,
        recordDate: String = DateUtils.todayIso()
    ): Result<Pair<String, Long>> {
        val habit = dao.getDisciplineHabitOnce(habitId)
            ?: return Result.failure(IllegalArgumentException("该自律行为不存在"))
        val trimmedNote = note?.trim().orEmpty()
        val entryTitle = if (trimmedNote.isNotEmpty()) "${habit.title} · $trimmedNote" else habit.title
        dao.insertDisciplineLedgerEntry(
            DisciplineLedgerEntity(
                habitId = habit.id,
                title = entryTitle,
                pointsDelta = habit.pointsPerLog,
                recordDate = recordDate
            )
        )
        return Result.success(habit.title to habit.pointsPerLog)
    }

    suspend fun deleteDisciplineCheckIn(entryId: Long): Result<Unit> {
        val entry = dao.getDisciplineLedgerEntryOnce(entryId)
            ?: return Result.failure(IllegalArgumentException("记录不存在"))
        if (entry.pointsDelta <= 0L) {
            return Result.failure(IllegalArgumentException("已兑换流水不支持直接撤销"))
        }
        val revoked = dao.revokeDisciplineCheckInAtomic(entryId)
        return if (revoked) {
            Result.success(Unit)
        } else {
            Result.failure(IllegalArgumentException("当前剩余自律值不足，该笔打卡已部分或全部兑换入奖池，无法直接撤销"))
        }
    }

    suspend fun redeemDisciplinePointsToPool(
        points: Long,
        recordDate: String = DateUtils.todayIso()
    ): Result<Long> {
        val available = dao.getCurrentDisciplinePointsOnce()
        if (!DisciplineRules.canRedeem(availablePoints = available, requestedPoints = points)) {
            return Result.failure(IllegalArgumentException("可兑换自律值不足（当前可用 $available 点）"))
        }
        val amountCents = DisciplineRules.pointsToCents(points)
        val ok = dao.redeemDisciplinePointsToPoolAtomic(
            points = points,
            amountCents = amountCents,
            recordDate = recordDate
        )
        return if (ok) {
            Result.success(amountCents)
        } else {
            Result.failure(IllegalArgumentException("自律值余额变动，请重试"))
        }
    }

    /**
     * Transfers selected saving records from an active wish card into another existing active wish card.
     * Any amount exceeding the target wish's remaining needed amount automatically spills into the Prize Pool.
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
        val toWishStats = dao.getWishWithStatsOnce(toWishId)
            ?: return Result.failure(IllegalArgumentException("目标心愿卡不存在"))

        if (fromWish.status != WishEntity.STATUS_ACTIVE) {
            return Result.failure(IllegalArgumentException("已收编藏品卡需先撤销收编后才能转出"))
        }
        if (toWishStats.status != WishEntity.STATUS_ACTIVE) {
            return Result.failure(IllegalArgumentException("只能转入蓄能中的心愿卡"))
        }

        val idSet = recordIds.toSet()
        val toMove = dao.getRecordsForWishOnce(fromWishId)
            .filter { it.id in idSet }
            .map { it.toDomain() }
        if (toMove.isEmpty()) {
            return Result.failure(IllegalArgumentException("没有可转移的蓄能记录"))
        }

        val targetRemaining = (toWishStats.targetCents - toWishStats.savedCents).coerceAtLeast(0L)
        val plan = TransferPlanner.planAllocation(
            selectedRecords = toMove,
            targetCapacityCents = targetRemaining
        )

        val deletedSource = dao.applyAllocationAtomic(
            fromWishId = fromWishId,
            toWishId = toWishId,
            ops = plan.ops,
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
                toTitle = toWishStats.title,
                movedRecordCount = toMove.size,
                toTargetAmountCents = plan.totalToTargetCents,
                overflowToPoolCents = plan.totalToPoolCents,
                sourceDeleted = deletedSource,
                targetReadyToSettle = targetReady
            )
        )
    }

    /**
     * Creates a brand-new wish card and atomically transfers selected records from the abandoned wish into it.
     * Any excess over the new wish's target price spills cleanly into the Prize Pool.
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

        val idSet = recordIds.toSet()
        val toMove = dao.getRecordsForWishOnce(fromWishId)
            .filter { it.id in idSet }
            .map { it.toDomain() }
        if (toMove.isEmpty()) {
            return Result.failure(IllegalArgumentException("没有可转移的蓄能记录"))
        }

        val plan = TransferPlanner.planAllocation(
            selectedRecords = toMove,
            targetCapacityCents = targetCents
        )
        val newEntity = WishEntity(
            title = title.trim(),
            url = url?.trim()?.ifBlank { null },
            targetCents = targetCents,
            emblemId = emblem.id,
            iconImagePath = iconImagePath,
            status = WishEntity.STATUS_ACTIVE,
            createdDate = createdDate
        )

        val (newWishId, deletedSource) = dao.createWishAndApplyAllocationAtomic(
            newWish = newEntity,
            fromWishId = fromWishId,
            ops = plan.ops,
            deleteSourceIfEmpty = deleteSourceIfEmpty
        )
        if (deletedSource && !fromWish.iconImagePath.isNullOrBlank()) {
            withContext(Dispatchers.IO) { iconStorage.deleteIcon(fromWish.iconImagePath) }
        }

        val targetReady = targetCents > 0L && plan.totalToTargetCents >= targetCents
        return Result.success(
            TransferResult(
                fromTitle = fromWish.title,
                toWishId = newWishId,
                toTitle = newEntity.title,
                movedRecordCount = toMove.size,
                toTargetAmountCents = plan.totalToTargetCents,
                overflowToPoolCents = plan.totalToPoolCents,
                sourceDeleted = deletedSource,
                targetReadyToSettle = targetReady
            )
        )
    }

    /**
     * Transfers savings from the Prize Pool into an existing active wish card.
     * Supports transferring either specific selected records or a custom cent-exact amount (FIFO).
     * Never overfills past targetRemainingCents — any excess stays safely in the Prize Pool.
     */
    suspend fun transferFromPoolToExistingWish(
        toWishId: Long,
        recordIds: List<Long>?,
        maxAmountCents: Long?
    ): Result<TransferResult> {
        val toWishStats = dao.getWishWithStatsOnce(toWishId)
            ?: return Result.failure(IllegalArgumentException("目标心愿卡不存在"))
        if (toWishStats.status != WishEntity.STATUS_ACTIVE) {
            return Result.failure(IllegalArgumentException("只能转入蓄能中的心愿卡"))
        }
        val targetRemaining = (toWishStats.targetCents - toWishStats.savedCents).coerceAtLeast(0L)
        if (targetRemaining <= 0L) {
            return Result.failure(IllegalArgumentException("「${toWishStats.title}」已满额，无需再从奖池转入"))
        }

        val allPool = dao.getPoolRecordsOnce().map { it.toDomain() }
        val candidates = if (recordIds != null) {
            val idSet = recordIds.toSet()
            allPool.filter { it.id in idSet }
        } else {
            allPool
        }
        if (candidates.isEmpty()) {
            return Result.failure(IllegalArgumentException("奖池中暂无可转出的记录"))
        }

        val candidateSum = candidates.sumOf { it.amountCents }
        val requestedCap = maxAmountCents?.coerceIn(0L, candidateSum) ?: candidateSum
        if (requestedCap <= 0L) {
            return Result.failure(IllegalArgumentException("请输入大于 0 的转出金额"))
        }
        val effectiveCap = minOf(requestedCap, targetRemaining)

        val plan = TransferPlanner.planAllocation(
            selectedRecords = candidates,
            targetCapacityCents = effectiveCap
        )
        dao.applyAllocationAtomic(
            fromWishId = null,
            toWishId = toWishId,
            ops = plan.ops,
            deleteSourceIfEmpty = false
        )

        val updatedTarget = dao.getWishWithStatsOnce(toWishId)
        val targetReady = updatedTarget != null &&
            updatedTarget.targetCents > 0L &&
            updatedTarget.savedCents >= updatedTarget.targetCents

        val movedCount = plan.ops.count { it.toTargetCents > 0L }
        val remainedInPool = (requestedCap - plan.totalToTargetCents).coerceAtLeast(0L)

        return Result.success(
            TransferResult(
                fromTitle = "奖池",
                toWishId = toWishId,
                toTitle = toWishStats.title,
                movedRecordCount = movedCount,
                toTargetAmountCents = plan.totalToTargetCents,
                overflowToPoolCents = remainedInPool,
                sourceDeleted = false,
                targetReadyToSettle = targetReady
            )
        )
    }

    /**
     * Forges a brand-new wish card and transfers funds from the Prize Pool into it (excess stays in Prize Pool).
     */
    suspend fun createWishAndTransferFromPool(
        recordIds: List<Long>?,
        maxAmountCents: Long?,
        title: String,
        url: String?,
        targetCents: Long,
        emblem: CardEmblem,
        iconImagePath: String?,
        createdDate: String = DateUtils.todayIso()
    ): Result<TransferResult> {
        val allPool = dao.getPoolRecordsOnce().map { it.toDomain() }
        val candidates = if (recordIds != null) {
            val idSet = recordIds.toSet()
            allPool.filter { it.id in idSet }
        } else {
            allPool
        }
        if (candidates.isEmpty()) {
            return Result.failure(IllegalArgumentException("奖池中暂无可转出的记录"))
        }

        val candidateSum = candidates.sumOf { it.amountCents }
        val requestedCap = maxAmountCents?.coerceIn(0L, candidateSum) ?: candidateSum
        if (requestedCap <= 0L) {
            return Result.failure(IllegalArgumentException("请输入大于 0 的转出金额"))
        }
        val effectiveCap = minOf(requestedCap, targetCents)
        val plan = TransferPlanner.planAllocation(
            selectedRecords = candidates,
            targetCapacityCents = effectiveCap
        )

        val newEntity = WishEntity(
            title = title.trim(),
            url = url?.trim()?.ifBlank { null },
            targetCents = targetCents,
            emblemId = emblem.id,
            iconImagePath = iconImagePath,
            status = WishEntity.STATUS_ACTIVE,
            createdDate = createdDate
        )
        val (newWishId, _) = dao.createWishAndApplyAllocationAtomic(
            newWish = newEntity,
            fromWishId = null,
            ops = plan.ops,
            deleteSourceIfEmpty = false
        )

        val movedCount = plan.ops.count { it.toTargetCents > 0L }
        val remainedInPool = (requestedCap - plan.totalToTargetCents).coerceAtLeast(0L)
        val targetReady = targetCents > 0L && plan.totalToTargetCents >= targetCents

        return Result.success(
            TransferResult(
                fromTitle = "奖池",
                toWishId = newWishId,
                toTitle = newEntity.title,
                movedRecordCount = movedCount,
                toTargetAmountCents = plan.totalToTargetCents,
                overflowToPoolCents = remainedInPool,
                sourceDeleted = false,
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
        val habits = dao.getAllDisciplineHabitsOnce()
        val ledger = dao.getAllDisciplineLedgerOnce()
        val json = withContext(Dispatchers.IO) {
            BackupCodec.encode(
                wishes = wishes,
                records = records,
                disciplineHabits = habits,
                disciplineLedger = ledger,
                readIconBytes = { path -> iconStorage.readIconBytes(path) }
            )
        }
        return json to BackupResult(
            wishCount = wishes.size,
            recordCount = records.size,
            habitCount = habits.size
        )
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
                dao.replaceAllData(
                    wishesWithRecords = materialized,
                    poolRecords = parsed.poolRecords,
                    disciplineHabits = parsed.disciplineHabits,
                    disciplineLedger = parsed.disciplineLedger
                )
                val keepIcons = materialized.mapNotNull { it.first.iconImagePath }.toSet()
                withContext(Dispatchers.IO) { iconStorage.pruneUnusedIcons(keepIcons) }
            }
            BackupImportMode.MERGE -> dao.mergeData(
                wishesWithRecords = materialized,
                poolRecords = parsed.poolRecords,
                disciplineHabits = parsed.disciplineHabits,
                disciplineLedger = parsed.disciplineLedger
            )
        }
        return Result.success(
            BackupResult(
                wishCount = parsed.wishCount,
                recordCount = parsed.recordCount,
                habitCount = parsed.disciplineHabits.size
            )
        )
    }

    private fun DisciplineHabitWithStatsRow.toDomain(): DisciplineHabit = DisciplineHabit(
        id = id,
        title = title,
        pointsPerLog = pointsPerLog,
        createdDate = createdDate,
        checkInCount = checkInCount,
        totalPointsEarned = totalPointsEarned
    )

    private fun DisciplineLedgerEntity.toDomain(): DisciplineLedgerEntry = DisciplineLedgerEntry(
        id = id,
        habitId = habitId,
        title = title,
        pointsDelta = pointsDelta,
        recordDate = recordDate
    )

    private fun SavingRecordEntity.toDomain(): SavingEntry = SavingEntry(
        id = id,
        wishId = wishId,
        source = source,
        amountCents = amountCents,
        recordDate = recordDate
    )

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
