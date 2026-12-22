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
    fun fullTransfer_allowsDeletingSourceAndDetectsTargetReadyToSettle() {
        val target = wish(id = 20L, targetCents = 10000L, savedCents = 2500L)
        val preview = TransferPlanner.computePreview(
            sourceRecords = sampleRecords,
            selectedRecordIds = setOf(1L, 2L, 3L),
            targetCard = target
        )

        assertEquals(3, preview.selectedCount)
        assertEquals(8000L, preview.selectedAmountCents)
        assertEquals(0, preview.remainingSourceCount)
        assertEquals(0L, preview.remainingSourceCents)
        assertTrue(preview.canDeleteSourceWish)
        assertEquals(10500L, preview.targetAfterSavedCents)
        assertEquals(105, preview.targetAfterProgressPercent)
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
        assertEquals(1, preview.remainingSourceCount)
        assertEquals(1800L, preview.remainingSourceCents)
        assertFalse(preview.canDeleteSourceWish)
        assertEquals(7200L, preview.targetAfterSavedCents)
        assertEquals(36, preview.targetAfterProgressPercent)
        assertFalse(preview.targetBecomesReady)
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
        assertEquals(3, preview.remainingSourceCount)
        assertFalse(preview.canDeleteSourceWish)
    }

    @Test
    fun isValidTransferTarget_excludesSelfAndCompletedCards() {
        assertFalse(TransferPlanner.isValidTransferTarget(10L, wish(10L, 1000L, 0L)))
        assertFalse(TransferPlanner.isValidTransferTarget(10L, wish(20L, 1000L, 1000L, completed = true)))
        assertTrue(TransferPlanner.isValidTransferTarget(10L, wish(20L, 1000L, 500L, completed = false)))
    }
}
