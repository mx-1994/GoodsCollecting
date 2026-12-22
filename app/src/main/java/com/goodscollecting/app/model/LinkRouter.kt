package com.goodscollecting.app.model

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.drawable.Drawable
import android.net.Uri
import java.net.URI

/**
 * Priority domestic e-commerce platforms placed at the top of the local app chooser.
 */
enum class PriorityShoppingPlatform(
    val displayName: String,
    val packageNames: List<String>,
    val hostSuffixes: List<String>
) {
    TAOBAO(
        displayName = "淘宝",
        packageNames = listOf("com.taobao.taobao"),
        hostSuffixes = listOf("taobao.com", "tmall.com", "tmall.hk", "tb.cn")
    ),
    JD(
        displayName = "京东",
        packageNames = listOf("com.jingdong.app.mall"),
        hostSuffixes = listOf("jd.com", "3.cn", "jd.hk", "jingxi.com")
    ),
    PDD(
        displayName = "拼多多",
        packageNames = listOf("com.xunmeng.pinduoduo"),
        hostSuffixes = listOf("pinduoduo.com", "yangkeduo.com", "pddpic.com")
    ),
    DOUYIN(
        displayName = "抖音",
        packageNames = listOf("com.ss.android.ugc.aweme", "com.ss.android.ugc.aweme.lite"),
        hostSuffixes = listOf("douyin.com", "iesdouyin.com", "jinritemai.com")
    );

    fun matchesHost(host: String?): Boolean {
        val h = host?.lowercase()?.trim()?.removePrefix("www.") ?: return false
        return hostSuffixes.any { suffix -> h == suffix || h.endsWith(".$suffix") }
    }
}

enum class LinkOptionCategory {
    SHOPPING,
    BROWSER
}

data class LinkAppOption(
    val label: String,
    val packageName: String,
    val activityName: String?,
    val icon: Drawable?,
    val category: LinkOptionCategory = LinkOptionCategory.BROWSER,
    val priorityPlatform: PriorityShoppingPlatform? = null,
    val isHostMatch: Boolean = false
)

sealed interface LinkOpenOutcome {
    data object OpenedDirectly : LinkOpenOutcome
    data class CopiedAndLaunched(val appLabel: String) : LinkOpenOutcome
    data class Failed(val message: String) : LinkOpenOutcome
}

/**
 * Pure URL normalization, platform matching, deep-link rewriting, and strict shopping/browser filtering.
 */
object LinkRouter {
    private val URL_EXTRACT_REGEX = Regex("""[a-zA-Z][a-zA-Z0-9+.-]*://[A-Za-z0-9._~:/?#\[\]@!$&'()*+,;=%-]+""")
    private val JD_SKU_PATH_REGEX = Regex("""/(?:product/)?(\d{5,})\.html""", RegexOption.IGNORE_CASE)
    private val JD_SKU_QUERY_REGEX = Regex("""[?&]skuId=(\d{5,})""", RegexOption.IGNORE_CASE)
    private val PDD_GOODS_ID_REGEX = Regex("""[?&]goods_id=(\d{5,})""", RegexOption.IGNORE_CASE)

    /**
     * Secondary e-commerce apps allowed to appear when they can handle the URL.
     */
    private val SECONDARY_SHOPPING_PACKAGES = setOf(
        "com.tmall.wireless",              // 天猫
        "com.alibaba.wireless",            // 阿里巴巴 1688
        "com.taobao.idlefish",             // 闲鱼
        "com.taobao.litetao",              // 淘特
        "com.jd.jdlite",                   // 京东极速版
        "com.shizhuang.duapp",             // 得物
        "com.xingin.xhs",                  // 小红书
        "com.achievo.vipshop",             // 唯品会
        "com.suning.mobile.ebuy",          // 苏宁易购
        "com.smzdm.client.android",        // 什么值得买
        "com.amazon.mShop.android.shopping", // 亚马逊
        "com.dangdang.buy2",               // 当当
        "com.kaola",                       // 考拉海购
        "com.xiaomi.shop",                 // 小米商城
        "com.vmall.client"                 // 华为商城
    )

    /**
     * Curated well-known Android web browsers (supplementing Android's CATEGORY_APP_BROWSER).
     */
    private val KNOWN_BROWSER_PACKAGES = setOf(
        "com.android.chrome",
        "com.chrome.beta",
        "com.chrome.dev",
        "com.chrome.canary",
        "com.microsoft.emmx",
        "org.mozilla.firefox",
        "org.mozilla.firefox_beta",
        "org.mozilla.fenix",
        "com.brave.browser",
        "com.opera.browser",
        "com.opera.mini.native",
        "com.vivaldi.browser",
        "com.sec.android.app.sbrowser",
        "com.android.browser",
        "com.mi.globalbrowser",
        "com.heytap.browser",
        "com.coloros.browser",
        "com.oplus.browser",
        "com.vivo.browser",
        "com.huawei.browser",
        "com.hihonor.browser",
        "com.meizu.mzbrowsers",
        "com.quark.browser",
        "com.UCMobile",
        "com.UCMobile.intl",
        "com.tencent.mtt",
        "mark.via",
        "mark.via.gp",
        "com.xbrowser.play",
        "alook.browser",
        "com.kiwibrowser.browser",
        "org.cromite.cromite",
        "org.bromite.bromite",
        "com.duckduckgo.mobile.android",
        "com.yandex.browser",
        "com.qihoo.browser",
        "com.baidu.browser.apps",
        "sogou.mobile.explorer"
    )

    /**
     * Explicit non-browser apps that commonly declare generic https:// VIEW filters in China.
     */
    private val NON_BROWSER_EXCLUDED_PACKAGES = setOf(
        "cn.wps.moffice_eng",
        "cn.wps.moffice_i18n",
        "com.ss.android.article.news",     // 今日头条
        "com.ss.android.article.lite",     // 今日头条极速版
        "com.sina.weibo",                  // 微博
        "com.weico.international",         // 微博轻享版
        "com.netease.cloudmusic",          // 网易云音乐
        "com.tencent.qqmusic",             // QQ音乐
        "com.kugou.android",               // 酷狗音乐
        "com.tencent.mm",                  // 微信
        "com.tencent.mobileqq",            // QQ
        "com.baidu.tieba",                 // 贴吧
        "com.zhihu.android",               // 知乎
        "tv.danmaku.bili"                  // B站
    )

    /**
     * Extracts and normalizes a launchable URL from user input (handles pasted share snippets or schemeless domains).
     */
    fun normalizeUrl(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        val extracted = URL_EXTRACT_REGEX.find(trimmed)?.value
            ?.trimEnd('.', ',', ';', '!', '?', ')', ']', '}', '。', '，', '！')
        if (extracted != null) return extracted
        return if (trimmed.contains("://")) trimmed else "https://$trimmed"
    }

    fun extractHost(normalizedUrl: String): String? = runCatching {
        URI(normalizedUrl).host?.lowercase()
    }.getOrNull()

    fun detectMatchingPlatform(normalizedUrl: String): PriorityShoppingPlatform? {
        val lower = normalizedUrl.lowercase()
        when {
            lower.startsWith("taobao://") || lower.startsWith("tbopen://") -> return PriorityShoppingPlatform.TAOBAO
            lower.startsWith("openapp.jdmobile://") -> return PriorityShoppingPlatform.JD
            lower.startsWith("pinduoduo://") -> return PriorityShoppingPlatform.PDD
            lower.startsWith("snssdk1128://") -> return PriorityShoppingPlatform.DOUYIN
        }
        val host = extractHost(normalizedUrl) ?: return null
        return PriorityShoppingPlatform.entries.firstOrNull { it.matchesHost(host) }
    }

    /**
     * Pure classification rule used to filter out non-shopping, non-browser apps (WPS, Toutiao, Weibo, music apps, etc.).
     */
    fun classifyResolvedPackage(
        packageName: String,
        appBrowserPackages: Set<String>
    ): LinkOptionCategory? {
        if (packageName in NON_BROWSER_EXCLUDED_PACKAGES) return null
        if (packageName in SECONDARY_SHOPPING_PACKAGES) return LinkOptionCategory.SHOPPING

        val pkgLower = packageName.lowercase()
        val isBrowser = packageName in appBrowserPackages ||
            packageName in KNOWN_BROWSER_PACKAGES ||
            pkgLower.contains("browser") ||
            pkgLower.endsWith(".chrome")
        return if (isBrowser) LinkOptionCategory.BROWSER else null
    }

    /**
     * Builds a platform-native deep-link URI when the URL matches that shopping platform,
     * allowing direct opening inside the app instead of falling back to a browser.
     */
    fun buildPlatformDeepLink(platform: PriorityShoppingPlatform, normalizedUrl: String): String? {
        val host = extractHost(normalizedUrl)
        val isHttp = normalizedUrl.startsWith("http://", ignoreCase = true) ||
            normalizedUrl.startsWith("https://", ignoreCase = true)
        if (!isHttp) return normalizedUrl

        return when (platform) {
            PriorityShoppingPlatform.TAOBAO -> {
                if (platform.matchesHost(host)) {
                    normalizedUrl.replaceFirst(Regex("^https?://", RegexOption.IGNORE_CASE), "taobao://")
                } else {
                    null
                }
            }

            PriorityShoppingPlatform.JD -> {
                if (!platform.matchesHost(host)) return null
                val skuId = JD_SKU_PATH_REGEX.find(normalizedUrl)?.groupValues?.getOrNull(1)
                    ?: JD_SKU_QUERY_REGEX.find(normalizedUrl)?.groupValues?.getOrNull(1)
                if (skuId != null) {
                    """openapp.jdmobile://virtual?params={"category":"jump","des":"productDetail","skuId":"$skuId","sourceType":"JING_DONG"}"""
                } else {
                    null
                }
            }

            PriorityShoppingPlatform.PDD -> {
                if (!platform.matchesHost(host)) return null
                val goodsId = PDD_GOODS_ID_REGEX.find(normalizedUrl)?.groupValues?.getOrNull(1)
                if (goodsId != null) {
                    "pinduoduo://com.xunmeng.pinduoduo/goods.html?goods_id=$goodsId"
                } else {
                    null
                }
            }

            PriorityShoppingPlatform.DOUYIN -> null
        }
    }

    /**
     * Resolves ONLY shopping platforms and real web browsers installed on the device:
     * 1) Installed priority shopping platforms (matching host first, then Taobao -> JD -> PDD -> Douyin)
     * 2) Secondary e-commerce platforms that can handle this URL (e.g. 1688, Tmall, Xianyu)
     * 3) Real installed web browsers (verified via CATEGORY_APP_BROWSER / browser allowlist)
     */
    fun queryAppOptions(context: Context, rawUrl: String): List<LinkAppOption> {
        val normalized = normalizeUrl(rawUrl)
        if (normalized.isBlank()) return emptyList()

        val pm = context.packageManager
        val matchedPlatform = detectMatchingPlatform(normalized)
        val selfPkg = context.packageName

        val priorityOptions = mutableListOf<LinkAppOption>()
        val includedPackages = mutableSetOf(selfPkg)

        // 1. Discover installed priority shopping platforms in fixed order (host match promoted to #1)
        val orderedPlatforms = PriorityShoppingPlatform.entries.sortedBy { platform ->
            if (platform == matchedPlatform) -1 else platform.ordinal
        }

        for (platform in orderedPlatforms) {
            val installedPkg = platform.packageNames.firstOrNull { pkg -> isPackageInstalled(pm, pkg) }
                ?: continue
            val appInfo = runCatching {
                pm.getApplicationInfo(installedPkg, PackageManager.ApplicationInfoFlags.of(0L))
            }.getOrNull() ?: continue

            val label = runCatching { pm.getApplicationLabel(appInfo).toString() }
                .getOrDefault(platform.displayName)
            val icon = runCatching { pm.getApplicationIcon(appInfo) }.getOrNull()

            priorityOptions.add(
                LinkAppOption(
                    label = label,
                    packageName = installedPkg,
                    activityName = null,
                    icon = icon,
                    category = LinkOptionCategory.SHOPPING,
                    priorityPlatform = platform,
                    isHostMatch = platform == matchedPlatform
                )
            )
            includedPackages.add(installedPkg)
        }

        // 2. Discover genuine browsers via Android's official CATEGORY_APP_BROWSER + URL handlers
        val appBrowserPackages = queryOfficialAppBrowserPackages(pm)
        val viewIntent = Intent(Intent.ACTION_VIEW, Uri.parse(normalized)).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
        }
        val resolvedHandlers = runCatching {
            pm.queryIntentActivities(
                viewIntent,
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_ALL.toLong())
            )
        }.getOrDefault(emptyList())

        val secondaryShopping = mutableListOf<LinkAppOption>()
        val browserHandlers = mutableListOf<LinkAppOption>()

        for (info in resolvedHandlers) {
            val act = info.activityInfo ?: continue
            if (!act.exported) continue
            val pkg = act.packageName ?: continue
            if (!includedPackages.add(pkg)) continue

            val category = classifyResolvedPackage(pkg, appBrowserPackages) ?: continue
            val option = info.toLinkAppOption(pm, category)
            when (category) {
                LinkOptionCategory.SHOPPING -> secondaryShopping.add(option)
                LinkOptionCategory.BROWSER -> browserHandlers.add(option)
            }
        }

        secondaryShopping.sortBy { it.label.lowercase() }
        browserHandlers.sortBy { it.label.lowercase() }

        return priorityOptions + secondaryShopping + browserHandlers
    }

    fun openWithOption(context: Context, rawUrl: String, option: LinkAppOption): LinkOpenOutcome {
        val normalized = normalizeUrl(rawUrl)
        if (normalized.isBlank()) return LinkOpenOutcome.Failed("链接为空，无法打开")

        val pm = context.packageManager

        val platform = option.priorityPlatform
        if (platform != null) {
            val deepLink = buildPlatformDeepLink(platform, normalized)
            if (deepLink != null) {
                val deepIntent = Intent(Intent.ACTION_VIEW, Uri.parse(deepLink)).apply {
                    setPackage(option.packageName)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                if (canResolve(pm, deepIntent) && launchSafely(context, deepIntent)) {
                    return LinkOpenOutcome.OpenedDirectly
                }
            }

            val targetedView = Intent(Intent.ACTION_VIEW, Uri.parse(normalized)).apply {
                setPackage(option.packageName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (canResolve(pm, targetedView) && launchSafely(context, targetedView)) {
                return LinkOpenOutcome.OpenedDirectly
            }

            val launchIntent = pm.getLaunchIntentForPackage(option.packageName)?.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (launchIntent != null) {
                copyToClipboard(context, rawUrl.trim().ifBlank { normalized })
                if (launchSafely(context, launchIntent)) {
                    return LinkOpenOutcome.CopiedAndLaunched(option.label)
                }
            }
            return LinkOpenOutcome.Failed("无法唤起「${option.label}」，请检查应用状态")
        }

        val directIntent = Intent(Intent.ACTION_VIEW, Uri.parse(normalized)).apply {
            if (!option.activityName.isNullOrBlank()) {
                setClassName(option.packageName, option.activityName)
            } else {
                setPackage(option.packageName)
            }
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return if (launchSafely(context, directIntent)) {
            LinkOpenOutcome.OpenedDirectly
        } else {
            LinkOpenOutcome.Failed("无法通过「${option.label}」打开此链接")
        }
    }

    fun openWithSystemChooser(context: Context, rawUrl: String): LinkOpenOutcome {
        val normalized = normalizeUrl(rawUrl)
        if (normalized.isBlank()) return LinkOpenOutcome.Failed("链接为空，无法打开")

        val viewIntent = Intent(Intent.ACTION_VIEW, Uri.parse(normalized))
        val chooser = Intent.createChooser(viewIntent, "选择本机应用打开商品链接").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return if (launchSafely(context, chooser)) {
            LinkOpenOutcome.OpenedDirectly
        } else {
            LinkOpenOutcome.Failed("未找到可打开此链接的本机应用")
        }
    }

    fun copyToClipboard(context: Context, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("GoodsCollecting Link", text))
    }

    private fun isPackageInstalled(pm: PackageManager, packageName: String): Boolean = runCatching {
        pm.getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(0L))
        true
    }.getOrDefault(false)

    private fun queryOfficialAppBrowserPackages(pm: PackageManager): Set<String> {
        val browserIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_APP_BROWSER)
        }
        return runCatching {
            pm.queryIntentActivities(
                browserIntent,
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_ALL.toLong())
            ).mapNotNull { it.activityInfo?.packageName }.toSet()
        }.getOrDefault(emptySet())
    }

    private fun canResolve(pm: PackageManager, intent: Intent): Boolean = runCatching {
        pm.resolveActivity(intent, PackageManager.ResolveInfoFlags.of(0L)) != null
    }.getOrDefault(false)

    private fun launchSafely(context: Context, intent: Intent): Boolean = runCatching {
        context.startActivity(intent)
        true
    }.getOrDefault(false)

    private fun ResolveInfo.toLinkAppOption(
        pm: PackageManager,
        category: LinkOptionCategory
    ): LinkAppOption = LinkAppOption(
        label = runCatching { loadLabel(pm).toString() }.getOrDefault(activityInfo.packageName),
        packageName = activityInfo.packageName,
        activityName = activityInfo.name,
        icon = runCatching { loadIcon(pm) }.getOrNull(),
        category = category,
        priorityPlatform = null,
        isHostMatch = false
    )
}
