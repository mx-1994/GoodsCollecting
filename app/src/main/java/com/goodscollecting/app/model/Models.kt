package com.goodscollecting.app.model

data class WishCard(
    val id: Long,
    val title: String,
    val url: String?,
    val targetCents: Long,
    val savedCents: Long,
    val recordCount: Int,
    val emblem: CardEmblem,
    val iconImagePath: String? = null,
    val isCompleted: Boolean,
    val createdDate: String,
    val completedDate: String?,
    val completedTargetCents: Long?,
    val completedSavedCents: Long?
) {
    val effectiveTargetCents: Long
        get() = if (isCompleted && completedTargetCents != null) completedTargetCents else targetCents

    val effectiveSavedCents: Long
        get() = if (isCompleted && completedSavedCents != null) completedSavedCents else savedCents

    val rarity: CardRarity
        get() = CardRarity.fromTargetCents(effectiveTargetCents)

    val progressFraction: Float
        get() = if (effectiveTargetCents <= 0L) 0f
        else (effectiveSavedCents.toDouble() / effectiveTargetCents.toDouble()).toFloat().coerceIn(0f, 1f)

    val progressPercentInt: Int
        get() = if (effectiveTargetCents <= 0L) 0
        else ((effectiveSavedCents * 100L) / effectiveTargetCents).toInt().coerceAtLeast(0)

    val remainingCents: Long
        get() = (effectiveTargetCents - effectiveSavedCents).coerceAtLeast(0L)

    val surplusCents: Long
        get() = (effectiveSavedCents - effectiveTargetCents).coerceAtLeast(0L)

    val isReadyToSettle: Boolean
        get() = !isCompleted && effectiveTargetCents > 0L && savedCents >= effectiveTargetCents
}

data class SavingEntry(
    val id: Long,
    val wishId: Long?,
    val source: String,
    val amountCents: Long,
    val recordDate: String
)

data class SourceStat(
    val source: String,
    val totalCents: Long,
    val count: Int
)

data class GlobalSummary(
    val totalSavedCents: Long = 0L,
    val totalRecordCount: Int = 0,
    val activeWishCount: Int = 0,
    val completedWishCount: Int = 0,
    val poolSavedCents: Long = 0L,
    val poolRecordCount: Int = 0,
    val disciplinePoints: Long = 0L
)

data class DisciplineHabit(
    val id: Long,
    val title: String,
    val pointsPerLog: Long,
    val createdDate: String,
    val checkInCount: Int,
    val totalPointsEarned: Long
)

data class DisciplineLedgerEntry(
    val id: Long,
    val habitId: Long?,
    val title: String,
    val pointsDelta: Long,
    val recordDate: String
) {
    val isEarn: Boolean get() = pointsDelta > 0L
}

data class DeleteWishOutcome(
    val title: String,
    val preservedRecordCount: Int,
    val preservedAmountCents: Long
)

data class SettlementReward(
    val wishId: Long,
    val title: String,
    val url: String?,
    val emblem: CardEmblem,
    val iconImagePath: String? = null,
    val rarity: CardRarity,
    val targetCents: Long,
    val savedCents: Long,
    val surplusCents: Long,
    val recordCount: Int,
    val durationDays: Long,
    val createdDate: String,
    val completedDate: String
)

enum class BackupImportMode {
    MERGE,
    REPLACE
}

data class BackupResult(
    val wishCount: Int,
    val recordCount: Int,
    val habitCount: Int = 0
)
