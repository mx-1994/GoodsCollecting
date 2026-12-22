package com.goodscollecting.app.model

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Lightweight vector emblems drawn directly on Compose Canvas (zero raster asset bloat).
 */
enum class CardEmblem(val id: String, val labelZh: String) {
    CROWN("crown", "心仪珍品"),
    TECH("tech", "数码装备"),
    GAME("game", "游戏娱乐"),
    AUDIO("audio", "影音外设"),
    FASHION("fashion", "穿搭潮物"),
    TRAVEL("travel", "出行探索"),
    BOOK("book", "知识书卷"),
    GIFT("gift", "惊喜好物");

    companion object {
        fun fromId(id: String?): CardEmblem = entries.firstOrNull { it.id == id } ?: CROWN
    }
}

@Composable
fun CardEmblemIcon(
    emblem: CardEmblem,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 28.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = Stroke(
            width = w * 0.085f,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )

        when (emblem) {
            CardEmblem.CROWN -> {
                val path = Path().apply {
                    moveTo(w * 0.14f, h * 0.74f)
                    lineTo(w * 0.18f, h * 0.30f)
                    lineTo(w * 0.38f, h * 0.50f)
                    lineTo(w * 0.50f, h * 0.22f)
                    lineTo(w * 0.62f, h * 0.50f)
                    lineTo(w * 0.82f, h * 0.30f)
                    lineTo(w * 0.86f, h * 0.74f)
                    close()
                }
                drawPath(path, color = tint.copy(alpha = 0.22f))
                drawPath(path, color = tint, style = stroke)
                drawLine(
                    color = tint,
                    start = Offset(w * 0.16f, h * 0.84f),
                    end = Offset(w * 0.84f, h * 0.84f),
                    strokeWidth = stroke.width,
                    cap = StrokeCap.Round
                )
            }

            CardEmblem.TECH -> {
                drawRoundRect(
                    color = tint.copy(alpha = 0.2f),
                    topLeft = Offset(w * 0.16f, h * 0.18f),
                    size = Size(w * 0.68f, h * 0.48f),
                    cornerRadius = CornerRadius(w * 0.09f, w * 0.09f)
                )
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.16f, h * 0.18f),
                    size = Size(w * 0.68f, h * 0.48f),
                    cornerRadius = CornerRadius(w * 0.09f, w * 0.09f),
                    style = stroke
                )
                drawLine(
                    color = tint,
                    start = Offset(w * 0.36f, h * 0.82f),
                    end = Offset(w * 0.64f, h * 0.82f),
                    strokeWidth = stroke.width,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = tint,
                    start = Offset(w * 0.50f, h * 0.66f),
                    end = Offset(w * 0.50f, h * 0.82f),
                    strokeWidth = stroke.width,
                    cap = StrokeCap.Round
                )
            }

            CardEmblem.GAME -> {
                val pad = Path().apply {
                    moveTo(w * 0.26f, h * 0.30f)
                    lineTo(w * 0.74f, h * 0.30f)
                    lineTo(w * 0.86f, h * 0.68f)
                    lineTo(w * 0.68f, h * 0.74f)
                    lineTo(w * 0.58f, h * 0.58f)
                    lineTo(w * 0.42f, h * 0.58f)
                    lineTo(w * 0.32f, h * 0.74f)
                    lineTo(w * 0.14f, h * 0.68f)
                    close()
                }
                drawPath(pad, color = tint.copy(alpha = 0.2f))
                drawPath(pad, color = tint, style = stroke)
                drawLine(
                    color = tint,
                    start = Offset(w * 0.30f, h * 0.46f),
                    end = Offset(w * 0.42f, h * 0.46f),
                    strokeWidth = stroke.width * 0.9f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = tint,
                    start = Offset(w * 0.36f, h * 0.40f),
                    end = Offset(w * 0.36f, h * 0.52f),
                    strokeWidth = stroke.width * 0.9f,
                    cap = StrokeCap.Round
                )
                drawCircle(color = tint, radius = w * 0.045f, center = Offset(w * 0.66f, h * 0.43f))
                drawCircle(color = tint, radius = w * 0.045f, center = Offset(w * 0.72f, h * 0.51f))
            }

            CardEmblem.AUDIO -> {
                drawArc(
                    color = tint,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(w * 0.18f, h * 0.20f),
                    size = Size(w * 0.64f, h * 0.62f),
                    style = stroke
                )
                drawRoundRect(
                    color = tint.copy(alpha = 0.25f),
                    topLeft = Offset(w * 0.14f, h * 0.52f),
                    size = Size(w * 0.18f, h * 0.30f),
                    cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
                )
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.14f, h * 0.52f),
                    size = Size(w * 0.18f, h * 0.30f),
                    cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
                    style = stroke
                )
                drawRoundRect(
                    color = tint.copy(alpha = 0.25f),
                    topLeft = Offset(w * 0.68f, h * 0.52f),
                    size = Size(w * 0.18f, h * 0.30f),
                    cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
                )
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.68f, h * 0.52f),
                    size = Size(w * 0.18f, h * 0.30f),
                    cornerRadius = CornerRadius(w * 0.08f, w * 0.08f),
                    style = stroke
                )
            }

            CardEmblem.FASHION -> {
                val diamond = Path().apply {
                    moveTo(w * 0.30f, h * 0.20f)
                    lineTo(w * 0.70f, h * 0.20f)
                    lineTo(w * 0.86f, h * 0.42f)
                    lineTo(w * 0.50f, h * 0.84f)
                    lineTo(w * 0.14f, h * 0.42f)
                    close()
                }
                drawPath(diamond, color = tint.copy(alpha = 0.22f))
                drawPath(diamond, color = tint, style = stroke)
                drawLine(
                    color = tint,
                    start = Offset(w * 0.16f, h * 0.42f),
                    end = Offset(w * 0.84f, h * 0.42f),
                    strokeWidth = stroke.width * 0.75f
                )
            }

            CardEmblem.TRAVEL -> {
                drawCircle(
                    color = tint.copy(alpha = 0.18f),
                    radius = w * 0.36f,
                    center = Offset(w * 0.50f, h * 0.50f)
                )
                drawCircle(
                    color = tint,
                    radius = w * 0.36f,
                    center = Offset(w * 0.50f, h * 0.50f),
                    style = stroke
                )
                val needle = Path().apply {
                    moveTo(w * 0.64f, h * 0.36f)
                    lineTo(w * 0.54f, h * 0.54f)
                    lineTo(w * 0.36f, h * 0.64f)
                    lineTo(w * 0.46f, h * 0.46f)
                    close()
                }
                drawPath(needle, color = tint)
            }

            CardEmblem.BOOK -> {
                val leftPage = Path().apply {
                    moveTo(w * 0.50f, h * 0.28f)
                    lineTo(w * 0.16f, h * 0.22f)
                    lineTo(w * 0.16f, h * 0.74f)
                    lineTo(w * 0.50f, h * 0.80f)
                    close()
                }
                val rightPage = Path().apply {
                    moveTo(w * 0.50f, h * 0.28f)
                    lineTo(w * 0.84f, h * 0.22f)
                    lineTo(w * 0.84f, h * 0.74f)
                    lineTo(w * 0.50f, h * 0.80f)
                    close()
                }
                drawPath(leftPage, color = tint.copy(alpha = 0.2f))
                drawPath(rightPage, color = tint.copy(alpha = 0.2f))
                drawPath(leftPage, color = tint, style = stroke)
                drawPath(rightPage, color = tint, style = stroke)
            }

            CardEmblem.GIFT -> {
                drawRoundRect(
                    color = tint.copy(alpha = 0.2f),
                    topLeft = Offset(w * 0.18f, h * 0.38f),
                    size = Size(w * 0.64f, h * 0.46f),
                    cornerRadius = CornerRadius(w * 0.06f, w * 0.06f)
                )
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(w * 0.18f, h * 0.38f),
                    size = Size(w * 0.64f, h * 0.46f),
                    cornerRadius = CornerRadius(w * 0.06f, w * 0.06f),
                    style = stroke
                )
                drawLine(
                    color = tint,
                    start = Offset(w * 0.50f, h * 0.38f),
                    end = Offset(w * 0.50f, h * 0.84f),
                    strokeWidth = stroke.width
                )
                drawLine(
                    color = tint,
                    start = Offset(w * 0.18f, h * 0.54f),
                    end = Offset(w * 0.82f, h * 0.54f),
                    strokeWidth = stroke.width
                )
                drawCircle(
                    color = tint,
                    radius = w * 0.10f,
                    center = Offset(w * 0.39f, h * 0.28f),
                    style = stroke
                )
                drawCircle(
                    color = tint,
                    radius = w * 0.10f,
                    center = Offset(w * 0.61f, h * 0.28f),
                    style = stroke
                )
            }
        }
    }
}
