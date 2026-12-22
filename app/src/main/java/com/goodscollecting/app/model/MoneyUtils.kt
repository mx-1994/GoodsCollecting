package com.goodscollecting.app.model

import kotlin.math.abs

/**
 * Exact integer-cent monetary utilities. Zero floating-point conversion anywhere.
 */
object MoneyUtils {
    private const val MAX_YUAN_DIGITS = 9 // Up to ¥999,999,999.99

    /**
     * Parses a user-entered yuan string (accurate to cents, e.g. "20", "19.9", "19.95")
     * into positive integer cents, or returns null if invalid or <= 0.
     */
    fun parsePositiveYuanToCents(raw: String): Long? {
        val cleaned = raw.trim()
            .removePrefix("¥")
            .removePrefix("￥")
            .replace(",", "")
            .trim()
        if (cleaned.isEmpty()) return null

        val parts = cleaned.split('.')
        if (parts.size > 2) return null

        val yuanPartRaw = parts[0]
        val centPartRaw = if (parts.size == 2) parts[1] else ""

        if (yuanPartRaw.isEmpty() && centPartRaw.isEmpty()) return null
        if (yuanPartRaw.any { !it.isDigit() } || centPartRaw.any { !it.isDigit() }) return null
        if (centPartRaw.length > 2) return null

        val normalizedYuan = yuanPartRaw.trimStart('0')
        if (normalizedYuan.length > MAX_YUAN_DIGITS) return null

        val yuan = if (normalizedYuan.isEmpty()) 0L else normalizedYuan.toLongOrNull() ?: return null
        val cents = when (centPartRaw.length) {
            0 -> 0L
            1 -> (centPartRaw[0] - '0') * 10L
            2 -> (centPartRaw[0] - '0') * 10L + (centPartRaw[1] - '0')
            else -> return null
        }

        val totalCents = yuan * 100L + cents
        return if (totalCents > 0L) totalCents else null
    }

    /**
     * Sanitizes live text input so user can only enter digits and at most 2 decimal places.
     */
    fun sanitizeYuanInput(raw: String): String {
        val sb = StringBuilder(raw.length)
        var dotSeen = false
        var intDigits = 0
        var fracDigits = 0

        for (ch in raw) {
            when {
                ch.isDigit() -> {
                    if (!dotSeen) {
                        if (intDigits < MAX_YUAN_DIGITS) {
                            sb.append(ch)
                            intDigits++
                        }
                    } else if (fracDigits < 2) {
                        sb.append(ch)
                        fracDigits++
                    }
                }
                ch == '.' && !dotSeen -> {
                    if (sb.isEmpty()) {
                        sb.append('0')
                        intDigits = 1
                    }
                    sb.append('.')
                    dotSeen = true
                }
            }
        }
        return sb.toString()
    }

    /**
     * Formats integer cents with thousand separators and exact 2 decimal places, e.g. "¥1,299.50".
     */
    fun formatCents(cents: Long, includeSymbol: Boolean = true): String {
        val negative = cents < 0L
        val absCents = abs(cents)
        val yuan = absCents / 100L
        val fen = absCents % 100L

        val yuanStr = yuan.toString()
        val grouped = buildString(yuanStr.length + yuanStr.length / 3) {
            val firstGroup = yuanStr.length % 3
            for (i in yuanStr.indices) {
                if (i > 0 && (i - firstGroup) % 3 == 0) append(',')
                append(yuanStr[i])
            }
        }
        val fenStr = if (fen < 10L) "0$fen" else fen.toString()
        val sign = if (negative) "-" else ""
        val symbol = if (includeSymbol) "¥" else ""
        return "$sign$symbol$grouped.$fenStr"
    }

    /**
     * Formats cents for pre-filling an editable input field without commas or symbol.
     */
    fun centsToEditableString(cents: Long): String {
        val absCents = abs(cents)
        val yuan = absCents / 100L
        val fen = absCents % 100L
        val fenStr = if (fen < 10L) "0$fen" else fen.toString()
        return "$yuan.$fenStr"
    }
}
