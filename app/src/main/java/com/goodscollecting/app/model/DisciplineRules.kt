package com.goodscollecting.app.model

/**
 * Pure integer rules for Discipline Points & 1:1 Prize Pool exchange (1 point = ¥1.00 = 100 cents).
 * Zero floating-point conversion anywhere.
 */
object DisciplineRules {
    const val CENTS_PER_POINT = 100L
    const val MAX_POINTS_PER_ACTION = 1_000_000L

    fun parsePositivePoints(raw: String): Long? {
        val trimmed = raw.trim()
        if (trimmed.isEmpty() || trimmed.any { !it.isDigit() }) return null
        val parsed = trimmed.toLongOrNull() ?: return null
        return parsed.takeIf { it in 1L..MAX_POINTS_PER_ACTION }
    }

    fun sanitizePointsInput(raw: String): String {
        return raw.filter { it.isDigit() }.take(7)
    }

    fun pointsToCents(points: Long): Long {
        require(points >= 0L) { "自律值不能为负数" }
        return points * CENTS_PER_POINT
    }

    fun canRedeem(availablePoints: Long, requestedPoints: Long): Boolean {
        return requestedPoints > 0L && requestedPoints <= availablePoints
    }

    fun canRevokeCheckIn(availablePoints: Long, checkInPointsDelta: Long): Boolean {
        return checkInPointsDelta > 0L && availablePoints >= checkInPointsDelta
    }
}
