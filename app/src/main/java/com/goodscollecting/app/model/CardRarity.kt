package com.goodscollecting.app.model

import androidx.compose.ui.graphics.Color

/**
 * Collectible card rarity tier derived deterministically from target price (in cents).
 */
enum class CardRarity(
    val code: String,
    val labelZh: String,
    val borderPrimary: Color,
    val borderHighlight: Color,
    val surfaceTint: Color,
    val glowColor: Color,
    val badgeBg: Color
) {
    COMMON(
        code = "COMMON",
        labelZh = "铜纹 · 普通",
        borderPrimary = Color(0xFFC89666),
        borderHighlight = Color(0xFFF0CCA8),
        surfaceTint = Color(0xFF272122),
        glowColor = Color(0x55C89666),
        badgeBg = Color(0xFF392B20)
    ),
    RARE(
        code = "RARE",
        labelZh = "秘蓝 · 稀有",
        borderPrimary = Color(0xFF4EA8FF),
        borderHighlight = Color(0xFFB2DCFF),
        surfaceTint = Color(0xFF17243A),
        glowColor = Color(0x554EA8FF),
        badgeBg = Color(0xFF173152)
    ),
    EPIC(
        code = "EPIC",
        labelZh = "紫晶 · 史诗",
        borderPrimary = Color(0xFFB97CFF),
        borderHighlight = Color(0xFFE3C8FF),
        surfaceTint = Color(0xFF251A3A),
        glowColor = Color(0x66B97CFF),
        badgeBg = Color(0xFF341E54)
    ),
    LEGENDARY(
        code = "LEGENDARY",
        labelZh = "鎏金 · 传说",
        borderPrimary = Color(0xFFF6C453),
        borderHighlight = Color(0xFFFFF0B8),
        surfaceTint = Color(0xFF2E2617),
        glowColor = Color(0x77F6C453),
        badgeBg = Color(0xFF443310)
    );

    companion object {
        fun fromTargetCents(targetCents: Long): CardRarity = when {
            targetCents >= 200_000L -> LEGENDARY // >= ¥2000.00
            targetCents >= 50_000L -> EPIC       // >= ¥500.00
            targetCents >= 10_000L -> RARE       // >= ¥100.00
            else -> COMMON
        }
    }
}
