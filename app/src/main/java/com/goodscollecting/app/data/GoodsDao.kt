package com.goodscollecting.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.goodscollecting.app.model.RecordAllocationOp
import kotlinx.coroutines.flow.Flow

@Dao
interface GoodsDao {

    @Query(
        """
        SELECT w.*,
               COALESCE(SUM(r.amount_cents), 0) AS saved_cents,
               COUNT(r.id) AS record_count
        FROM wish_item w
        LEFT JOIN saving_record r ON r.wish_id = w.id
        WHERE w.status = 0
        GROUP BY w.id
        ORDER BY (COALESCE(SUM(r.amount_cents), 0) >= w.target_cents) DESC, w.id DESC
        """
    )
    fun observeActiveWishes(): Flow<List<WishWithStatsRow>>

    @Query(
        """
        SELECT w.*,
               COALESCE(SUM(r.amount_cents), 0) AS saved_cents,
               COUNT(r.id) AS record_count
        FROM wish_item w
        LEFT JOIN saving_record r ON r.wish_id = w.id
        WHERE w.status = 1
        GROUP BY w.id
        ORDER BY w.completed_date DESC, w.id DESC
        """
    )
    fun observeCompletedWishes(): Flow<List<WishWithStatsRow>>

    @Query(
        """
        SELECT w.*,
               COALESCE(SUM(r.amount_cents), 0) AS saved_cents,
               COUNT(r.id) AS record_count
        FROM wish_item w
        LEFT JOIN saving_record r ON r.wish_id = w.id
        WHERE w.id = :wishId
        GROUP BY w.id
        """
    )
    fun observeWishById(wishId: Long): Flow<WishWithStatsRow?>

    @Query(
        """
        SELECT w.*,
               COALESCE(SUM(r.amount_cents), 0) AS saved_cents,
               COUNT(r.id) AS record_count
        FROM wish_item w
        LEFT JOIN saving_record r ON r.wish_id = w.id
        WHERE w.id = :wishId
        GROUP BY w.id
        """
    )
    suspend fun getWishWithStatsOnce(wishId: Long): WishWithStatsRow?

    @Query("SELECT * FROM saving_record WHERE wish_id = :wishId ORDER BY record_date DESC, id DESC")
    fun observeRecordsForWish(wishId: Long): Flow<List<SavingRecordEntity>>

    @Query("SELECT * FROM saving_record WHERE wish_id IS NULL ORDER BY record_date DESC, id DESC")
    fun observePoolRecords(): Flow<List<SavingRecordEntity>>

    @Query("SELECT * FROM saving_record WHERE wish_id IS NULL ORDER BY record_date ASC, id ASC")
    suspend fun getPoolRecordsOnce(): List<SavingRecordEntity>

    @Query(
        """
        SELECT TRIM(source) AS source,
               SUM(amount_cents) AS total_cents,
               COUNT(id) AS count
        FROM saving_record
        GROUP BY TRIM(source)
        ORDER BY total_cents DESC, count DESC
        LIMIT :limit
        """
    )
    fun observeTopSources(limit: Int = 5): Flow<List<SourceStatRow>>

    @Query(
        """
        SELECT
            (SELECT COALESCE(SUM(amount_cents), 0) FROM saving_record) AS total_saved_cents,
            (SELECT COUNT(id) FROM saving_record) AS total_record_count,
            (SELECT COUNT(id) FROM wish_item WHERE status = 0) AS active_wish_count,
            (SELECT COUNT(id) FROM wish_item WHERE status = 1) AS completed_wish_count,
            (SELECT COALESCE(SUM(amount_cents), 0) FROM saving_record WHERE wish_id IS NULL) AS pool_saved_cents,
            (SELECT COUNT(id) FROM saving_record WHERE wish_id IS NULL) AS pool_record_count,
            (SELECT COALESCE(SUM(points_delta), 0) FROM discipline_ledger) AS discipline_points
        """
    )
    fun observeGlobalSummary(): Flow<GlobalSummaryRow>

    @Insert
    suspend fun insertWish(wish: WishEntity): Long

    @Update
    suspend fun updateWish(wish: WishEntity)

    @Query("SELECT * FROM wish_item WHERE id = :wishId")
    suspend fun getWishEntityOnce(wishId: Long): WishEntity?

    @Query("DELETE FROM wish_item WHERE id = :wishId")
    suspend fun deleteWishById(wishId: Long)

    @Query("UPDATE saving_record SET wish_id = NULL WHERE wish_id = :wishId")
    suspend fun moveAllRecordsOfWishToPool(wishId: Long): Int

    @Query("SELECT COALESCE(SUM(amount_cents), 0) FROM saving_record WHERE wish_id = :wishId")
    suspend fun sumSavedCentsForWish(wishId: Long): Long

    /**
     * Atomically deletes an active wish card while preserving all of its saving records in the Prize Pool.
     * Returns (preservedRecordCount, preservedAmountCents).
     */
    @Transaction
    suspend fun deleteActiveWishPreservingSavingsToPool(wishId: Long): Pair<Int, Long> {
        val count = countRecordsForWish(wishId)
        val savedCents = sumSavedCentsForWish(wishId)
        if (count > 0) {
            moveAllRecordsOfWishToPool(wishId)
        }
        deleteWishById(wishId)
        return count to savedCents
    }

    @Insert
    suspend fun insertSavingRecord(record: SavingRecordEntity): Long

    @Insert
    suspend fun insertSavingRecords(records: List<SavingRecordEntity>)

    @Query("DELETE FROM saving_record WHERE id = :recordId")
    suspend fun deleteSavingRecordById(recordId: Long)

    @Query("SELECT * FROM saving_record WHERE wish_id = :wishId ORDER BY record_date ASC, id ASC")
    suspend fun getRecordsForWishOnce(wishId: Long): List<SavingRecordEntity>

    @Query("UPDATE saving_record SET wish_id = :newWishId, amount_cents = :newAmountCents WHERE id = :recordId")
    suspend fun updateRecordOwnerAndAmount(recordId: Long, newWishId: Long?, newAmountCents: Long)

    @Query("SELECT COUNT(id) FROM saving_record WHERE wish_id = :wishId")
    suspend fun countRecordsForWish(wishId: Long): Int

    // --- Discipline Habits & Points Ledger ---

    @Query(
        """
        SELECT h.*,
               COALESCE(SUM(CASE WHEN l.points_delta > 0 THEN 1 ELSE 0 END), 0) AS check_in_count,
               COALESCE(SUM(CASE WHEN l.points_delta > 0 THEN l.points_delta ELSE 0 END), 0) AS total_points_earned
        FROM discipline_habit h
        LEFT JOIN discipline_ledger l ON l.habit_id = h.id
        GROUP BY h.id
        ORDER BY h.id DESC
        """
    )
    fun observeDisciplineHabits(): Flow<List<DisciplineHabitWithStatsRow>>

    @Query("SELECT * FROM discipline_ledger ORDER BY record_date DESC, id DESC")
    fun observeDisciplineLedger(): Flow<List<DisciplineLedgerEntity>>

    @Query("SELECT COALESCE(SUM(points_delta), 0) FROM discipline_ledger")
    suspend fun getCurrentDisciplinePointsOnce(): Long

    @Query("SELECT * FROM discipline_habit WHERE id = :habitId")
    suspend fun getDisciplineHabitOnce(habitId: Long): DisciplineHabitEntity?

    @Query("SELECT * FROM discipline_ledger WHERE id = :entryId")
    suspend fun getDisciplineLedgerEntryOnce(entryId: Long): DisciplineLedgerEntity?

    @Insert
    suspend fun insertDisciplineHabit(habit: DisciplineHabitEntity): Long

    @Update
    suspend fun updateDisciplineHabit(habit: DisciplineHabitEntity)

    @Query("DELETE FROM discipline_habit WHERE id = :habitId")
    suspend fun deleteDisciplineHabitById(habitId: Long)

    @Insert
    suspend fun insertDisciplineLedgerEntry(entry: DisciplineLedgerEntity): Long

    @Insert
    suspend fun insertDisciplineLedgerEntries(entries: List<DisciplineLedgerEntity>)

    @Query("DELETE FROM discipline_ledger WHERE id = :entryId")
    suspend fun deleteDisciplineLedgerEntryById(entryId: Long)

    @Query("SELECT * FROM discipline_habit ORDER BY id ASC")
    suspend fun getAllDisciplineHabitsOnce(): List<DisciplineHabitEntity>

    @Query("SELECT * FROM discipline_ledger ORDER BY record_date ASC, id ASC")
    suspend fun getAllDisciplineLedgerOnce(): List<DisciplineLedgerEntity>

    @Query("DELETE FROM discipline_ledger")
    suspend fun deleteAllDisciplineLedger()

    @Query("DELETE FROM discipline_habit")
    suspend fun deleteAllDisciplineHabits()

    /**
     * Atomically revokes a positive check-in entry only if enough unredeemed discipline points remain.
     */
    @Transaction
    suspend fun revokeDisciplineCheckInAtomic(entryId: Long): Boolean {
        val entry = getDisciplineLedgerEntryOnce(entryId) ?: return false
        if (entry.pointsDelta <= 0L) return false
        val current = getCurrentDisciplinePointsOnce()
        if (current < entry.pointsDelta) return false
        deleteDisciplineLedgerEntryById(entryId)
        return true
    }

    /**
     * Atomically redeems discipline points 1:1 into Prize Pool cash (1 point = ¥1.00 = 100 cents).
     */
    @Transaction
    suspend fun redeemDisciplinePointsToPoolAtomic(
        points: Long,
        amountCents: Long,
        recordDate: String
    ): Boolean {
        val current = getCurrentDisciplinePointsOnce()
        if (points <= 0L || points > current) return false
        insertDisciplineLedgerEntry(
            DisciplineLedgerEntity(
                habitId = null,
                title = "1:1 兑换奖池奖金",
                pointsDelta = -points,
                recordDate = recordDate
            )
        )
        insertSavingRecord(
            SavingRecordEntity(
                wishId = null,
                source = "自律奖励兑换",
                amountCents = amountCents,
                recordDate = recordDate
            )
        )
        return true
    }

    /**
     * Atomically applies a cent-exact record allocation from a source wish (or Prize Pool when fromWishId == null)
     * into target wish toWishId, routing any excess directly to Prize Pool (wish_id = NULL).
     */
    @Transaction
    suspend fun applyAllocationAtomic(
        fromWishId: Long?,
        toWishId: Long,
        ops: List<RecordAllocationOp>,
        deleteSourceIfEmpty: Boolean
    ): Boolean {
        applyOps(toWishId = toWishId, ops = ops, sourceIsPool = fromWishId == null)
        if (fromWishId == null || !deleteSourceIfEmpty) return false
        val remaining = countRecordsForWish(fromWishId)
        val shouldDelete = remaining == 0
        if (shouldDelete) {
            deleteWishById(fromWishId)
        }
        return shouldDelete
    }

    @Transaction
    suspend fun createWishAndApplyAllocationAtomic(
        newWish: WishEntity,
        fromWishId: Long?,
        ops: List<RecordAllocationOp>,
        deleteSourceIfEmpty: Boolean
    ): Pair<Long, Boolean> {
        val newWishId = insertWish(newWish)
        applyOps(toWishId = newWishId, ops = ops, sourceIsPool = fromWishId == null)
        val shouldDelete = if (fromWishId != null && deleteSourceIfEmpty) {
            val remaining = countRecordsForWish(fromWishId)
            if (remaining == 0) {
                deleteWishById(fromWishId)
                true
            } else {
                false
            }
        } else {
            false
        }
        return newWishId to shouldDelete
    }

    private suspend fun applyOps(
        toWishId: Long,
        ops: List<RecordAllocationOp>,
        sourceIsPool: Boolean
    ) {
        for (op in ops) {
            when {
                op.toTargetCents > 0L && op.toPoolCents == 0L -> {
                    updateRecordOwnerAndAmount(
                        recordId = op.originalId,
                        newWishId = toWishId,
                        newAmountCents = op.toTargetCents
                    )
                }

                op.toTargetCents == 0L && op.toPoolCents > 0L -> {
                    if (!sourceIsPool) {
                        updateRecordOwnerAndAmount(
                            recordId = op.originalId,
                            newWishId = null,
                            newAmountCents = op.toPoolCents
                        )
                    }
                }

                op.toTargetCents > 0L && op.toPoolCents > 0L -> {
                    if (sourceIsPool) {
                        updateRecordOwnerAndAmount(
                            recordId = op.originalId,
                            newWishId = null,
                            newAmountCents = op.toPoolCents
                        )
                        insertSavingRecord(
                            SavingRecordEntity(
                                wishId = toWishId,
                                source = op.source,
                                amountCents = op.toTargetCents,
                                recordDate = op.recordDate
                            )
                        )
                    } else {
                        updateRecordOwnerAndAmount(
                            recordId = op.originalId,
                            newWishId = toWishId,
                            newAmountCents = op.toTargetCents
                        )
                        insertSavingRecord(
                            SavingRecordEntity(
                                wishId = null,
                                source = op.source,
                                amountCents = op.toPoolCents,
                                recordDate = op.recordDate
                            )
                        )
                    }
                }
            }
        }
    }

    @Query("SELECT * FROM wish_item ORDER BY id ASC")
    suspend fun getAllWishesOnce(): List<WishEntity>

    @Query("SELECT * FROM saving_record ORDER BY wish_id ASC, record_date ASC, id ASC")
    suspend fun getAllRecordsOnce(): List<SavingRecordEntity>

    @Query("DELETE FROM saving_record")
    suspend fun deleteAllRecords()

    @Query("DELETE FROM wish_item")
    suspend fun deleteAllWishes()

    @Transaction
    suspend fun replaceAllData(
        wishesWithRecords: List<Pair<WishEntity, List<SavingRecordEntity>>>,
        poolRecords: List<SavingRecordEntity>,
        disciplineHabits: List<DisciplineHabitEntity>,
        disciplineLedger: List<DisciplineLedgerEntity>
    ) {
        deleteAllRecords()
        deleteAllWishes()
        deleteAllDisciplineLedger()
        deleteAllDisciplineHabits()
        insertWishesWithRecords(wishesWithRecords)
        if (poolRecords.isNotEmpty()) {
            insertSavingRecords(poolRecords.map { it.copy(id = 0L, wishId = null) })
        }
        insertDisciplineData(disciplineHabits, disciplineLedger)
    }

    @Transaction
    suspend fun mergeData(
        wishesWithRecords: List<Pair<WishEntity, List<SavingRecordEntity>>>,
        poolRecords: List<SavingRecordEntity>,
        disciplineHabits: List<DisciplineHabitEntity>,
        disciplineLedger: List<DisciplineLedgerEntity>
    ) {
        insertWishesWithRecords(wishesWithRecords)
        if (poolRecords.isNotEmpty()) {
            insertSavingRecords(poolRecords.map { it.copy(id = 0L, wishId = null) })
        }
        insertDisciplineData(disciplineHabits, disciplineLedger)
    }

    private suspend fun insertWishesWithRecords(
        wishesWithRecords: List<Pair<WishEntity, List<SavingRecordEntity>>>
    ) {
        for ((wish, records) in wishesWithRecords) {
            val newWishId = insertWish(wish.copy(id = 0L))
            if (records.isNotEmpty()) {
                insertSavingRecords(records.map { it.copy(id = 0L, wishId = newWishId) })
            }
        }
    }

    private suspend fun insertDisciplineData(
        habits: List<DisciplineHabitEntity>,
        ledger: List<DisciplineLedgerEntity>
    ) {
        val titleToHabitId = mutableMapOf<String, Long>()
        for (habit in habits) {
            val newId = insertDisciplineHabit(habit.copy(id = 0L))
            titleToHabitId.putIfAbsent(habit.title, newId)
        }
        if (ledger.isNotEmpty()) {
            insertDisciplineLedgerEntries(
                ledger.map { entry ->
                    val matchedHabitId = if (entry.pointsDelta > 0L) {
                        titleToHabitId[entry.title] ?: titleToHabitId[entry.title.substringBefore(" · ")]
                    } else null
                    entry.copy(id = 0L, habitId = matchedHabitId)
                }
            )
        }
    }
}
