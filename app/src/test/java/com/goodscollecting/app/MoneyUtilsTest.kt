package com.goodscollecting.app

import com.goodscollecting.app.model.MoneyUtils
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MoneyUtilsTest {

    @Test
    fun parsePositiveYuanToCents_exactCentsWithoutFloatDrift() {
        assertEquals(2000L, MoneyUtils.parsePositiveYuanToCents("20"))
        assertEquals(2050L, MoneyUtils.parsePositiveYuanToCents("20.5"))
        assertEquals(1999L, MoneyUtils.parsePositiveYuanToCents("19.99"))
        assertEquals(1L, MoneyUtils.parsePositiveYuanToCents("0.01"))
        assertEquals(50L, MoneyUtils.parsePositiveYuanToCents(".50"))
        assertEquals(123456789L, MoneyUtils.parsePositiveYuanToCents("¥1,234,567.89"))
        assertEquals(1990L, MoneyUtils.parsePositiveYuanToCents("￥19.90"))
    }

    @Test
    fun parsePositiveYuanToCents_rejectsInvalidOrNonPositive() {
        assertNull(MoneyUtils.parsePositiveYuanToCents(""))
        assertNull(MoneyUtils.parsePositiveYuanToCents("0"))
        assertNull(MoneyUtils.parsePositiveYuanToCents("0.00"))
        assertNull(MoneyUtils.parsePositiveYuanToCents("-10.00"))
        assertNull(MoneyUtils.parsePositiveYuanToCents("10.123"))
        assertNull(MoneyUtils.parsePositiveYuanToCents("10.1.2"))
        assertNull(MoneyUtils.parsePositiveYuanToCents("abc"))
    }

    @Test
    fun sanitizeYuanInput_capsToTwoDecimalPlaces() {
        assertEquals("19.99", MoneyUtils.sanitizeYuanInput("19.995"))
        assertEquals("0.5", MoneyUtils.sanitizeYuanInput(".5"))
        assertEquals("123.45", MoneyUtils.sanitizeYuanInput("a1b2c3.4.5x"))
    }

    @Test
    fun formatCents_formatsWithGroupingAndExactTwoDecimals() {
        assertEquals("¥0.00", MoneyUtils.formatCents(0L))
        assertEquals("¥0.05", MoneyUtils.formatCents(5L))
        assertEquals("¥20.00", MoneyUtils.formatCents(2000L))
        assertEquals("¥1,299.95", MoneyUtils.formatCents(129995L))
        assertEquals("20.50", MoneyUtils.centsToEditableString(2050L))
    }
}
