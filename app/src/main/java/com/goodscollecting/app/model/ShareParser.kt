package com.goodscollecting.app.model

data class SharedWishDraft(
    val title: String,
    val url: String,
    val targetCents: Long?
)

/**
 * Local-only regex extractor for shared shopping text/links (no network requests).
 */
object ShareParser {
    private val URL_REGEX = Regex("""https?://[^\s\u3000"'<>（）【】]+""")
    private val PRICE_REGEX = Regex("""(?:¥|￥|RMB|元\s*)(\d+(?:\.\d{1,2})?)|(\d+(?:\.\d{1,2})?)\s*元""")

    fun parse(sharedText: String): SharedWishDraft {
        val trimmed = sharedText.trim()
        val urlMatch = URL_REGEX.find(trimmed)
        val url = urlMatch?.value?.trimEnd('.', ',', ';', '!', '?', ')', ']', '}', '。', '，', '！') ?: ""

        val priceMatch = PRICE_REGEX.find(trimmed)
        val rawPrice = priceMatch?.groupValues?.getOrNull(1)?.ifEmpty {
            priceMatch.groupValues.getOrNull(2).orEmpty()
        }
        val targetCents = rawPrice?.let { MoneyUtils.parsePositiveYuanToCents(it) }

        val titleCandidate = trimmed
            .replace(url, "")
            .replace(Regex("""[【\[]([^】\]]+)[】\]]"""), "$1 ")
            .replace(Regex("""\s+"""), " ")
            .trim()
            .take(40)

        return SharedWishDraft(
            title = titleCandidate,
            url = url,
            targetCents = targetCents
        )
    }
}
