package com.goodscollecting.app.model

data class TransferPreview(
    val selectedRecordIds: List<Long>,
    val selectedCount: Int,
    val selectedAmountCents: Long,
    val remainingSourceCount: Int,
    val remainingSourceCents: Long,
    val canDeleteSourceWish: Boolean,
    val targetAfterSavedCents: Long?,
    val targetAfterProgressPercent: Int?,
    val targetBecomesReady: Boolean
)

data class TransferResult(
    val fromTitle: String,
    val toWishId: Long,
    val toTitle: String,
    val movedRecordCount: Int,
    val movedAmountCents: Long,
    val sourceDeleted: Boolean,
    val targetReadyToSettle: Boolean
)

/**
 * Pure cent-exact transfer math and validation rules (unit-tested on JVM).
 */
object TransferPlanner {

    fun computePreview(
        sourceRecords: List<SavingEntry>,
        selectedRecordIds: Set<Long>,
        targetCard: WishCard?
    ): TransferPreview {
        val selected = sourceRecords.filter { it.id in selectedRecordIds }
        val remaining = sourceRecords.filter { it.id !in selectedRecordIds }

        val selectedCents = selected.sumOf { it.amountCents }
        val remainingCents = remaining.sumOf { it.amountCents }

        val targetAfterSaved = targetCard?.let { it.savedCents + selectedCents }
        val targetAfterPercent = if (targetCard != null && targetCard.targetCents > 0L && targetAfterSaved != null) {
            ((targetAfterSaved * 100L) / targetCard.targetCents).toInt().coerceAtLeast(0)
        } else {
            null
        }
        val becomesReady = targetCard != null &&
            !targetCard.isCompleted &&
            targetCard.targetCents > 0L &&
            targetAfterSaved != null &&
            targetAfterSaved >= targetCard.targetCents

        return TransferPreview(
            selectedRecordIds = selected.map { it.id },
            selectedCount = selected.size,
            selectedAmountCents = selectedCents,
            remainingSourceCount = remaining.size,
            remainingSourceCents = remainingCents,
            canDeleteSourceWish = selected.isNotEmpty() && remaining.isEmpty(),
            targetAfterSavedCents = targetAfterSaved,
            targetAfterProgressPercent = targetAfterPercent,
            targetBecomesReady = becomesReady
        )
    }

    fun isValidTransferTarget(sourceWishId: Long, candidate: WishCard): Boolean {
        return candidate.id != sourceWishId && !candidate.isCompleted
    }
}
