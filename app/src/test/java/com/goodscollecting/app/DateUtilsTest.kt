package com.goodscollecting.app

import com.goodscollecting.app.model.DateUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DateUtilsTest {

    @Test
    fun isoDateValidation_acceptsOnlyYearMonthDay() {
        assertTrue(DateUtils.isValidIsoDate("2026-12-22"))
        assertFalse(DateUtils.isValidIsoDate("2026-12-22 10:30:00"))
        assertFalse(DateUtils.isValidIsoDate("2026-02-30"))
        assertFalse(DateUtils.isValidIsoDate("2026/12/22"))
    }

    @Test
    fun utcMillisRoundTrip_preservesExactCalendarDay() {
        val dates = listOf("2026-01-01", "2026-06-15", "2026-12-31")
        for (iso in dates) {
            val millis = DateUtils.isoDateToUtcMillis(iso)
            assertEquals(iso, DateUtils.utcMillisToIsoDate(millis))
        }
    }

    @Test
    fun daysInclusive_countsStartAndEnd() {
        assertEquals(1L, DateUtils.daysInclusive("2026-12-22", "2026-12-22"))
        assertEquals(10L, DateUtils.daysInclusive("2026-12-01", "2026-12-10"))
        assertEquals(1L, DateUtils.daysInclusive("2026-12-22", "2026-12-10"))
    }
}
