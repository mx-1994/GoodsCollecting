package com.goodscollecting.app

import com.goodscollecting.app.model.DisciplineRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DisciplineRulesTest {

    @Test
    fun parsePositivePoints_acceptsValidIntegersAndRejectsInvalid() {
        assertEquals(10L, DisciplineRules.parsePositivePoints("10"))
        assertEquals(1L, DisciplineRules.parsePositivePoints(" 1 "))
        assertEquals(1_000_000L, DisciplineRules.parsePositivePoints("1000000"))

        assertNull(DisciplineRules.parsePositivePoints(""))
        assertNull(DisciplineRules.parsePositivePoints("0"))
        assertNull(DisciplineRules.parsePositivePoints("-10"))
        assertNull(DisciplineRules.parsePositivePoints("10.5"))
        assertNull(DisciplineRules.parsePositivePoints("10a"))
        assertNull(DisciplineRules.parsePositivePoints("1000001"))
    }

    @Test
    fun sanitizePointsInput_stripsNonDigitsAndLimitsLength() {
        assertEquals("10", DisciplineRules.sanitizePointsInput("10点"))
        assertEquals("105", DisciplineRules.sanitizePointsInput("10.5点"))
        assertEquals("1234567", DisciplineRules.sanitizePointsInput("123456789"))
        assertEquals("", DisciplineRules.sanitizePointsInput("abc-"))
    }

    @Test
    fun pointsToCents_exchangesOneToOneExactCents() {
        assertEquals(0L, DisciplineRules.pointsToCents(0L))
        assertEquals(100L, DisciplineRules.pointsToCents(1L))
        assertEquals(1000L, DisciplineRules.pointsToCents(10L))
        assertEquals(25000L, DisciplineRules.pointsToCents(250L))
    }

    @Test
    fun canRedeem_enforcesPositiveAndBalanceBounds() {
        assertTrue(DisciplineRules.canRedeem(availablePoints = 20L, requestedPoints = 10L))
        assertTrue(DisciplineRules.canRedeem(availablePoints = 20L, requestedPoints = 20L))

        assertFalse(DisciplineRules.canRedeem(availablePoints = 20L, requestedPoints = 0L))
        assertFalse(DisciplineRules.canRedeem(availablePoints = 20L, requestedPoints = -5L))
        assertFalse(DisciplineRules.canRedeem(availablePoints = 20L, requestedPoints = 21L))
        assertFalse(DisciplineRules.canRedeem(availablePoints = 0L, requestedPoints = 1L))
    }

    @Test
    fun canRevokeCheckIn_preventsNegativeBalanceAfterRedemption() {
        assertTrue(DisciplineRules.canRevokeCheckIn(availablePoints = 10L, checkInPointsDelta = 10L))
        assertTrue(DisciplineRules.canRevokeCheckIn(availablePoints = 25L, checkInPointsDelta = 10L))

        // Already redeemed 15 out of 20 points, leaving 5 -> cannot revoke a +10 check-in
        assertFalse(DisciplineRules.canRevokeCheckIn(availablePoints = 5L, checkInPointsDelta = 10L))
        assertFalse(DisciplineRules.canRevokeCheckIn(availablePoints = 10L, checkInPointsDelta = -10L))
        assertFalse(DisciplineRules.canRevokeCheckIn(availablePoints = 10L, checkInPointsDelta = 0L))
    }
}
