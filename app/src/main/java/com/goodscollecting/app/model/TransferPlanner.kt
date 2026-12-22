package com.goodscollecting.app.model

/**
 * Exact per-record mutation produced by an allocation with target capacity limit.
 * Guarantees 100% cent conservation across target wish and Prize Pool.
 */
data class RecordAllocationOp(
    val originalId: Long,
    val source: String,
    val recordDate: String,
    val toTargetCents: Long,
    val toPoolCents: Long
)

data class AllocationPlan(
    val ops: List<RecordAllocationOp>,
    val totalToTargetCents: Long,
    val totalToPoolCents: Long
)

data class TransferPreview(
    val selectedRecordIds: List<Long>,
    val selectedCount: Int,
    val selectedAmountCents: Long,
    val remainingSourceCount: Int,
    val remainingSourceCents: Long,
    val canDeleteSourceWish: Boolean,
    val toTargetAmountCents: Long,
    val overflowToPoolCents: Long,
    val targetAfterSavedCents: Long?,
    val targetAfterProgressPercent: Int?,
    val targetBecomesReady: Boolean
)

data class TransferResult(
    val fromTitle: String,
    val toWishId: Long,
    val toTitle: String,
    val movedRecordCount: Int,
    val toTargetAmountCents: Long,
    val overflowToPoolCents: Long,
    val sourceDeleted: Boolean,
    val targetReadyToSettle: Boolean
)

/**
 * Pure cent-exact transfer & Prize Pool overflow allocation math (unit-tested on JVM).
 */
object TransferPlanner {

    /**
     * Computes preview metrics including automatic overflow into the Prize Pool
     * whenever transferred amount exceeds the target card's remaining needed amount.
     */
    fun computePreview(
        sourceRecords: List<SavingEntry>,
        selectedRecordIds: Set<Long>,
        targetCard: WishCard?
    ): TransferPreview {
        val selected = sourceRecords.filter { it.id in selectedRecordIds }
        val remaining = sourceRecords.filter { it.id !in selectedRecordIds }

        val selectedCents = selected.sumOf { it.amountCents }
        val remainingCents = remaining.sumOf { it.amountCents }

        val toTargetCents: Long
        val overflowCents: Long
        if (targetCard != null) {
            val capacity = targetCard.remainingCents
            toTargetCents = minOf(selectedCents, capacity)
            overflowCents = (selectedCents - toTargetCents).coerceAtLeast(0L)
        } else {
            toTargetCents = selectedCents
            overflowCents = 0L
        }

        val targetAfterSaved = targetCard?.let { it.savedCents + toTargetCents }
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
            toTargetAmountCents = toTargetCents,
            overflowToPoolCents = overflowCents,
            targetAfterSavedCents = targetAfterSaved,
            targetAfterProgressPercent = targetAfterPercent,
            targetBecomesReady = becomesReady
        )
    }

    /**
     * Deterministically allocates selected records chronologically (oldest first) up to targetCapacityCents.
     * Any amount exceeding targetCapacityCents is cleanly split/routed to the Prize Pool (wish_id = NULL)
     * with exact integer cent conservation.
     */
    fun planAllocation(
        selectedRecords: List<SavingEntry>,
        targetCapacityCents: Long
    ): AllocationPlan {
        var remainingCap = targetCapacityCents.coerceAtLeast(0L)
        val sorted = selectedRecords.sortedWith(compareBy<SavingEntry> { it.recordDate }.thenBy { it.id })

        val ops = ArrayList<RecordAllocationOp>(sorted.size)
        var totalTarget = 0L
        var totalPool = 0L

        for (rec in sorted) {
            val amt = rec.amountCents
            val toTarget = minOf(amt, remainingCap)
            val toPool = amt - toTarget
            remainingCap -= toTarget
            totalTarget += toTarget
            totalPool += toPool

            ops.add(
                RecordAllocationOp(
                    originalId = rec.id,
                    source = rec.source,
                    recordDate = rec.recordDate,
                    toTargetCents = toTarget,
                    toPoolCents = toPool
                )
            )
        }

        return AllocationPlan(
            ops = ops,
            totalToTargetCents = totalTarget,
            totalToPoolCents = totalPool
        )
    }

    fun isValidTransferTarget(sourceWishId: Long?, candidate: WishCard): Boolean {
        return candidate.id != sourceWishId && !candidate.isCompleted
    }
}
