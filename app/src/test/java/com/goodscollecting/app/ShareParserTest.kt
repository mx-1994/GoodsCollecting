package com.goodscollecting.app

import com.goodscollecting.app.model.ShareParser
import org.junit.Assert.assertEquals
import org.junit.Test

class ShareParserTest {

    @Test
    fun parse_extractsUrlPriceAndTitle() {
        val draft = ShareParser.parse("【极客机械键盘】限时特惠 ¥599.50 https://shop.example.com/p/42 快来抢！")
        assertEquals("https://shop.example.com/p/42", draft.url)
        assertEquals(59950L, draft.targetCents)
        assertEquals("极客机械键盘 限时特惠 ¥599.50 快来抢！", draft.title)
    }
}
