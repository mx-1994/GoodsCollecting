package com.goodscollecting.app

import com.goodscollecting.app.model.LinkOptionCategory
import com.goodscollecting.app.model.LinkRouter
import com.goodscollecting.app.model.PriorityShoppingPlatform
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LinkRouterTest {

    @Test
    fun normalizeUrl_extractsEmbeddedUrlOrPrependsHttps() {
        assertEquals(
            "https://item.jd.com/100012043978.html",
            LinkRouter.normalizeUrl("京东好物 https://item.jd.com/100012043978.html，快来看看！")
        )
        assertEquals(
            "https://item.taobao.com/item.htm?id=12345",
            LinkRouter.normalizeUrl("item.taobao.com/item.htm?id=12345")
        )
        assertEquals(
            "taobao://item.taobao.com/item.htm?id=12345",
            LinkRouter.normalizeUrl("taobao://item.taobao.com/item.htm?id=12345")
        )
    }

    @Test
    fun detectMatchingPlatform_matchesAllFourDomesticEcommercePlatforms() {
        assertEquals(
            PriorityShoppingPlatform.TAOBAO,
            LinkRouter.detectMatchingPlatform("https://detail.tmall.com/item.htm?id=999")
        )
        assertEquals(
            PriorityShoppingPlatform.TAOBAO,
            LinkRouter.detectMatchingPlatform("https://e.tb.cn/h.abc123")
        )
        assertEquals(
            PriorityShoppingPlatform.JD,
            LinkRouter.detectMatchingPlatform("https://item.m.jd.com/product/100012043978.html")
        )
        assertEquals(
            PriorityShoppingPlatform.JD,
            LinkRouter.detectMatchingPlatform("https://3.cn/2-xyz")
        )
        assertEquals(
            PriorityShoppingPlatform.PDD,
            LinkRouter.detectMatchingPlatform("https://mobile.yangkeduo.com/goods.html?goods_id=88776655")
        )
        assertEquals(
            PriorityShoppingPlatform.DOUYIN,
            LinkRouter.detectMatchingPlatform("https://v.douyin.com/iRNBxyz/")
        )
        assertNull(LinkRouter.detectMatchingPlatform("https://example.com/product/1"))
    }

    @Test
    fun buildPlatformDeepLink_rewritesSupportedShoppingUrls() {
        assertEquals(
            "taobao://item.taobao.com/item.htm?id=12345",
            LinkRouter.buildPlatformDeepLink(
                PriorityShoppingPlatform.TAOBAO,
                "https://item.taobao.com/item.htm?id=12345"
            )
        )

        val jdDeep = LinkRouter.buildPlatformDeepLink(
            PriorityShoppingPlatform.JD,
            "https://item.jd.com/100012043978.html"
        )
        assertTrue(jdDeep != null && jdDeep.startsWith("openapp.jdmobile://virtual?params="))
        assertTrue(jdDeep!!.contains("\"skuId\":\"100012043978\""))

        assertEquals(
            "pinduoduo://com.xunmeng.pinduoduo/goods.html?goods_id=88776655",
            LinkRouter.buildPlatformDeepLink(
                PriorityShoppingPlatform.PDD,
                "https://mobile.yangkeduo.com/goods.html?goods_id=88776655"
            )
        )

        // Cross-platform mismatch returns null so caller falls back cleanly
        assertNull(
            LinkRouter.buildPlatformDeepLink(
                PriorityShoppingPlatform.TAOBAO,
                "https://item.jd.com/100012043978.html"
            )
        )
    }

    @Test
    fun priorityPlatformOrder_isTaobaoJdPddDouyin() {
        assertEquals(
            listOf(
                PriorityShoppingPlatform.TAOBAO,
                PriorityShoppingPlatform.JD,
                PriorityShoppingPlatform.PDD,
                PriorityShoppingPlatform.DOUYIN
            ),
            PriorityShoppingPlatform.entries
        )
    }

    @Test
    fun classifyResolvedPackage_keepsOnlyShoppingAndRealBrowsers() {
        val officialBrowsers = setOf("com.android.chrome", "com.heytap.browser")

        // Real browsers -> BROWSER
        assertEquals(
            LinkOptionCategory.BROWSER,
            LinkRouter.classifyResolvedPackage("com.android.chrome", officialBrowsers)
        )
        assertEquals(
            LinkOptionCategory.BROWSER,
            LinkRouter.classifyResolvedPackage("com.heytap.browser", officialBrowsers)
        )
        assertEquals(
            LinkOptionCategory.BROWSER,
            LinkRouter.classifyResolvedPackage("mark.via", emptySet())
        )
        assertEquals(
            LinkOptionCategory.BROWSER,
            LinkRouter.classifyResolvedPackage("com.quark.browser", emptySet())
        )

        // Secondary shopping apps -> SHOPPING
        assertEquals(
            LinkOptionCategory.SHOPPING,
            LinkRouter.classifyResolvedPackage("com.alibaba.wireless", officialBrowsers)
        )
        assertEquals(
            LinkOptionCategory.SHOPPING,
            LinkRouter.classifyResolvedPackage("com.taobao.idlefish", officialBrowsers)
        )

        // Non-shopping / non-browser apps (WPS, Toutiao, Weibo, NetEase Music, etc.) -> filtered out (null)
        assertNull(LinkRouter.classifyResolvedPackage("cn.wps.moffice_eng", officialBrowsers))
        assertNull(LinkRouter.classifyResolvedPackage("com.ss.android.article.news", officialBrowsers))
        assertNull(LinkRouter.classifyResolvedPackage("com.sina.weibo", officialBrowsers))
        assertNull(LinkRouter.classifyResolvedPackage("com.netease.cloudmusic", officialBrowsers))
        assertNull(LinkRouter.classifyResolvedPackage("com.random.unrelated.app", officialBrowsers))
    }
}
