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
            (SELECT COUNT(id) FROM saving_record WHERE wish_id IS NULL) AS pool_record_count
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

    /**
     * Atomically applies a cent-exact record allocation from a source wish (or Prize Pool when fromWishId == null)
     * into target wish toWishId, routing any excess directly to Prize Pool (wish_id = NULL).
     * Only deletes fromWishId when non-null, deleteSourceIfEmpty == true, AND 0 records remain on it.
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

    /**
     * Atomically creates a brand-new active wish and applies the cent-exact record allocation into it,
     * spilling any excess over the new wish's target into the Prize Pool (wish_id = NULL).
     */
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
                        // Keep remaining portion in Prize Pool on the existing row, insert transferred portion on target wish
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
                        // Move target portion to target wish on existing row, spill overflow portion into Prize Pool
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
        poolRecords: List<SavingRecordEntity>
    ) {
        deleteAllRecords()
        deleteAllWishes()
        insertWishesWithRecords(wishesWithRecords)
        if (poolRecords.isNotEmpty()) {
            insertSavingRecords(poolRecords.map { it.copy(id = 0L, wishId = null) })
        }
    }

    @Transaction
    suspend fun mergeData(
        wishesWithRecords: List<Pair<WishEntity, List<SavingRecordEntity>>>,
        poolRecords: List<SavingRecordEntity>
    ) {
        insertWishesWithRecords(wishesWithRecords)
        if (poolRecords.isNotEmpty()) {
            insertSavingRecords(poolRecords.map { it.copy(id = 0L, wishId = null) })
        }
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
}
