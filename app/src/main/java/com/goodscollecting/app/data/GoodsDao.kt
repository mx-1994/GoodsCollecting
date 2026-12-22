package com.goodscollecting.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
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
            (SELECT COUNT(id) FROM wish_item WHERE status = 1) AS completed_wish_count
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

    @Query("SELECT * FROM saving_record WHERE wish_id = :wishId ORDER BY record_date DESC, id DESC")
    suspend fun getRecordsForWishOnce(wishId: Long): List<SavingRecordEntity>

    @Query("UPDATE saving_record SET wish_id = :toWishId WHERE wish_id = :fromWishId AND id IN (:recordIds)")
    suspend fun reassignRecords(fromWishId: Long, toWishId: Long, recordIds: List<Long>): Int

    @Query("SELECT COUNT(id) FROM saving_record WHERE wish_id = :wishId")
    suspend fun countRecordsForWish(wishId: Long): Int

    /**
     * Atomically transfers selected saving records from an active wish to another active wish.
     * Only deletes the source wish when deleteSourceIfEmpty is true AND zero records remain on it.
     */
    @Transaction
    suspend fun transferRecordsAtomic(
        fromWishId: Long,
        toWishId: Long,
        recordIds: List<Long>,
        deleteSourceIfEmpty: Boolean
    ): Boolean {
        if (fromWishId == toWishId || recordIds.isEmpty()) return false
        reassignRecords(fromWishId = fromWishId, toWishId = toWishId, recordIds = recordIds)
        val remaining = countRecordsForWish(fromWishId)
        val shouldDelete = deleteSourceIfEmpty && remaining == 0
        if (shouldDelete) {
            deleteWishById(fromWishId)
        }
        return shouldDelete
    }

    /**
     * Atomically creates a brand-new active wish and transfers selected records into it.
     */
    @Transaction
    suspend fun createWishAndTransferAtomic(
        newWish: WishEntity,
        fromWishId: Long,
        recordIds: List<Long>,
        deleteSourceIfEmpty: Boolean
    ): Pair<Long, Boolean> {
        val newWishId = insertWish(newWish)
        if (recordIds.isNotEmpty()) {
            reassignRecords(fromWishId = fromWishId, toWishId = newWishId, recordIds = recordIds)
        }
        val remaining = countRecordsForWish(fromWishId)
        val shouldDelete = deleteSourceIfEmpty && remaining == 0
        if (shouldDelete) {
            deleteWishById(fromWishId)
        }
        return newWishId to shouldDelete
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
    suspend fun replaceAllData(wishesWithRecords: List<Pair<WishEntity, List<SavingRecordEntity>>>) {
        deleteAllRecords()
        deleteAllWishes()
        insertWishesWithRecords(wishesWithRecords)
    }

    @Transaction
    suspend fun mergeData(wishesWithRecords: List<Pair<WishEntity, List<SavingRecordEntity>>>) {
        insertWishesWithRecords(wishesWithRecords)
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
