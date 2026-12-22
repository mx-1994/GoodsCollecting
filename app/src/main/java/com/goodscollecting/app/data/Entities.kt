package com.goodscollecting.app.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.goodscollecting.app.model.CardEmblem

@Entity(
    tableName = "wish_item",
    indices = [Index(value = ["status"])]
)
data class WishEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val title: String,
    val url: String? = null,
    @ColumnInfo(name = "target_cents")
    val targetCents: Long,
    @ColumnInfo(name = "emblem_id")
    val emblemId: String = CardEmblem.CROWN.id,
    @ColumnInfo(name = "icon_image_path")
    val iconImagePath: String? = null,
    val status: Int = STATUS_ACTIVE,
    @ColumnInfo(name = "created_date")
    val createdDate: String,
    @ColumnInfo(name = "completed_date")
    val completedDate: String? = null,
    @ColumnInfo(name = "completed_target_cents")
    val completedTargetCents: Long? = null,
    @ColumnInfo(name = "completed_saved_cents")
    val completedSavedCents: Long? = null
) {
    companion object {
        const val STATUS_ACTIVE = 0
        const val STATUS_COMPLETED = 1
    }
}

@Entity(
    tableName = "saving_record",
    foreignKeys = [
        ForeignKey(
            entity = WishEntity::class,
            parentColumns = ["id"],
            childColumns = ["wish_id"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["wish_id"]),
        Index(value = ["record_date"])
    ]
)
data class SavingRecordEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    @ColumnInfo(name = "wish_id")
    val wishId: Long?,
    val source: String,
    @ColumnInfo(name = "amount_cents")
    val amountCents: Long,
    @ColumnInfo(name = "record_date")
    val recordDate: String
)

@Entity(tableName = "discipline_habit")
data class DisciplineHabitEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val title: String,
    @ColumnInfo(name = "points_per_log")
    val pointsPerLog: Long,
    @ColumnInfo(name = "created_date")
    val createdDate: String
)

@Entity(
    tableName = "discipline_ledger",
    foreignKeys = [
        ForeignKey(
            entity = DisciplineHabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["habit_id"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index(value = ["habit_id"]),
        Index(value = ["record_date"])
    ]
)
data class DisciplineLedgerEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    @ColumnInfo(name = "habit_id")
    val habitId: Long? = null,
    val title: String,
    @ColumnInfo(name = "points_delta")
    val pointsDelta: Long,
    @ColumnInfo(name = "record_date")
    val recordDate: String
)

data class DisciplineHabitWithStatsRow(
    val id: Long,
    val title: String,
    @ColumnInfo(name = "points_per_log")
    val pointsPerLog: Long,
    @ColumnInfo(name = "created_date")
    val createdDate: String,
    @ColumnInfo(name = "check_in_count")
    val checkInCount: Int,
    @ColumnInfo(name = "total_points_earned")
    val totalPointsEarned: Long
)

data class WishWithStatsRow(
    val id: Long,
    val title: String,
    val url: String?,
    @ColumnInfo(name = "target_cents")
    val targetCents: Long,
    @ColumnInfo(name = "emblem_id")
    val emblemId: String,
    @ColumnInfo(name = "icon_image_path")
    val iconImagePath: String?,
    val status: Int,
    @ColumnInfo(name = "created_date")
    val createdDate: String,
    @ColumnInfo(name = "completed_date")
    val completedDate: String?,
    @ColumnInfo(name = "completed_target_cents")
    val completedTargetCents: Long?,
    @ColumnInfo(name = "completed_saved_cents")
    val completedSavedCents: Long?,
    @ColumnInfo(name = "saved_cents")
    val savedCents: Long,
    @ColumnInfo(name = "record_count")
    val recordCount: Int
)

data class SourceStatRow(
    val source: String,
    @ColumnInfo(name = "total_cents")
    val totalCents: Long,
    val count: Int
)

data class GlobalSummaryRow(
    @ColumnInfo(name = "total_saved_cents")
    val totalSavedCents: Long,
    @ColumnInfo(name = "total_record_count")
    val totalRecordCount: Int,
    @ColumnInfo(name = "active_wish_count")
    val activeWishCount: Int,
    @ColumnInfo(name = "completed_wish_count")
    val completedWishCount: Int,
    @ColumnInfo(name = "pool_saved_cents")
    val poolSavedCents: Long,
    @ColumnInfo(name = "pool_record_count")
    val poolRecordCount: Int,
    @ColumnInfo(name = "discipline_points")
    val disciplinePoints: Long
)
