package com.goodscollecting.app

import com.goodscollecting.app.model.CardEmblem
import com.goodscollecting.app.model.SavingEntry
import com.goodscollecting.app.model.TransferPlanner
import com.goodscollecting.app.model.WishCard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TransferPlannerTest {

    private val sampleRecords = listOf(
        SavingEntry(id = 1L, wishId = 10L, source = "没喝奶茶", amountCents = 2050L, recordDate = "2026-12-20"),
        SavingEntry(id = 2L, wishId = 10L, source = "改坐地铁", amountCents = 1800L, recordDate = "2026-12-21"),
        SavingEntry(id = 3L, wishId = 10L, source = "自己做晚饭", amountCents = 4150L, recordDate = "2026-12-22")
    )

    private fun wish(
        id: Long,
        targetCents: Long,
        savedCents: Long,
        completed: Boolean = false
    ) = WishCard(
        id = id,
        title = "Card-$id",
        url = null,
        targetCents = targetCents,
        savedCents = savedCents,
        recordCount = 1,
        emblem = CardEmblem.CROWN,
        iconImagePath = null,
        isCompleted = completed,
        createdDate = "2026-12-01",
        completedDate = if (completed) "2026-12-22" else null,
        completedTargetCents = if (completed) targetCents else null,
        completedSavedCents = if (completed) savedCents else null
    )

    @Test
    fun fullTransfer_exceedingTargetRemaining_routesOverflowToPrizePool() {
        // Target needs 7500 cents remaining; selected records total 8000 cents -> 7500 to target, 500 to pool
        val target = wish(id = 20L, targetCents = 10000L, savedCents = 2500L)
        val preview = TransferPlanner.computePreview(
            sourceRecords = sampleRecords,
            selectedRecordIds = setOf(1L, 2L, 3L),
            targetCard = target
        )

        assertEquals(3, preview.selectedCount)
        assertEquals(8000L, preview.selectedAmountCents)
        assertEquals(7500L, preview.toTargetAmountCents)
        assertEquals(500L, preview.overflowToPoolCents)
        assertEquals(0, preview.remainingSourceCount)
        assertEquals(0L, preview.remainingSourceCents)
        assertTrue(preview.canDeleteSourceWish)
        assertEquals(10000L, preview.targetAfterSavedCents)
        assertEquals(100, preview.targetAfterProgressPercent)
        assertTrue(preview.targetBecomesReady)
    }

    @Test
    fun partialTransfer_disallowsDeletingSourceToPreventDataLoss() {
        val target = wish(id = 20L, targetCents = 20000L, savedCents = 1000L)
        val preview = TransferPlanner.computePreview(
            sourceRecords = sampleRecords,
            selectedRecordIds = setOf(1L, 3L),
            targetCard = target
        )

        assertEquals(2, preview.selectedCount)
        assertEquals(6200L, preview.selectedAmountCents)
        assertEquals(6200L, preview.toTargetAmountCents)
        assertEquals(0L, preview.overflowToPoolCents)
        assertEquals(1, preview.remainingSourceCount)
        assertEquals(1800L, preview.remainingSourceCents)
        assertFalse(preview.canDeleteSourceWish)
        assertEquals(7200L, preview.targetAfterSavedCents)
        assertEquals(36, preview.targetAfterProgressPercent)
        assertFalse(preview.targetBecomesReady)
    }

    @Test
    fun planAllocation_splitsBoundaryRecordChronologicallyWithExactCentConservation() {
        // Input passed in reverse order to verify chronological sorting (oldest fills target first)
        val reversed = sampleRecords.reversed()
        val plan = TransferPlanner.planAllocation(
            selectedRecords = reversed,
            targetCapacityCents = 3000L // 2050 whole + 950 of 1800; 850 + 4150 = 5000 overflow to pool
        )

        assertEquals(3000L, plan.totalToTargetCents)
        assertEquals(5000L, plan.totalToPoolCents)
        assertEquals(8000L, plan.totalToTargetCents + plan.totalToPoolCents)

        assertEquals(3, plan.ops.size)
        // Oldest record (#1: 2050) -> all to target
        assertEquals(1L, plan.ops[0].originalId)
        assertEquals(2050L, plan.ops[0].toTargetCents)
        assertEquals(0L, plan.ops[0].toPoolCents)
        // Second record (#2: 1800) -> split 950 to target, 850 to pool
        assertEquals(2L, plan.ops[1].originalId)
        assertEquals(950L, plan.ops[1].toTargetCents)
        assertEquals(850L, plan.ops[1].toPoolCents)
        // Third record (#3: 4150) -> all to pool
        assertEquals(3L, plan.ops[2].originalId)
        assertEquals(0L, plan.ops[2].toTargetCents)
        assertEquals(4150L, plan.ops[2].toPoolCents)
    }

    @Test
    fun planAllocation_zeroCapacity_sendsEverythingToPrizePool() {
        val plan = TransferPlanner.planAllocation(
            selectedRecords = sampleRecords,
            targetCapacityCents = 0L
        )
        assertEquals(0L, plan.totalToTargetCents)
        assertEquals(8000L, plan.totalToPoolCents)
        assertTrue(plan.ops.all { it.toTargetCents == 0L && it.toPoolCents > 0L })
    }

    @Test
    fun planAllocation_singlePoolRecordCustomAmountSplit_preservesExactCents() {
        val poolRecord = listOf(
            SavingEntry(id = 99L, wishId = null, source = "奖池独立记录", amountCents = 10000L, recordDate = "2026-12-22")
        )
        val plan = TransferPlanner.planAllocation(
            selectedRecords = poolRecord,
            targetCapacityCents = 3333L
        )
        assertEquals(3333L, plan.totalToTargetCents)
        assertEquals(6667L, plan.totalToPoolCents)
        assertEquals(3333L, plan.ops[0].toTargetCents)
        assertEquals(6667L, plan.ops[0].toPoolCents)
    }

    @Test
    fun emptySelection_disallowsDeleteAndTransfersZero() {
        val target = wish(id = 20L, targetCents = 5000L, savedCents = 1000L)
        val preview = TransferPlanner.computePreview(
            sourceRecords = sampleRecords,
            selectedRecordIds = emptySet(),
            targetCard = target
        )

        assertEquals(0, preview.selectedCount)
        assertEquals(0L, preview.selectedAmountCents)
        assertEquals(0L, preview.toTargetAmountCents)
        assertEquals(0L, preview.overflowToPoolCents)
        assertEquals(3, preview.remainingSourceCount)
        assertFalse(preview.canDeleteSourceWish)
    }

    @Test
    fun isValidTransferTarget_excludesSelfAndCompletedCards() {
        assertFalse(TransferPlanner.isValidTransferTarget(10L, wish(10L, 1000L, 0L)))
        assertFalse(TransferPlanner.isValidTransferTarget(10L, wish(20L, 1000L, 1000L, completed = true)))
        assertTrue(TransferPlanner.isValidTransferTarget(10L, wish(20L, 1000L, 500L, completed = false)))
        assertTrue(TransferPlanner.isValidTransferTarget(null, wish(20L, 1000L, 500L, completed = false)))
    }
}
