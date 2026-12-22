package com.goodscollecting.app.model

import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class CropRectPx(
    val left: Int,
    val top: Int,
    val right: Int,
    val bottom: Int
) {
    val width: Int get() = right - left
    val height: Int get() = bottom - top
}

/**
 * Pure math for circular avatar cropping inside a square viewport.
 * Ensures the source image always covers the circular selection with zero blank margins.
 */
object CropMath {
    const val CIRCLE_DIAMETER_RATIO = 0.80f
    const val MIN_ZOOM = 1f
    const val MAX_ZOOM = 4f

    fun computeBaseScale(bitmapWidth: Int, bitmapHeight: Int, viewportPx: Float): Float {
        if (bitmapWidth <= 0 || bitmapHeight <= 0 || viewportPx <= 0f) return 1f
        val circleDiameter = viewportPx * CIRCLE_DIAMETER_RATIO
        return circleDiameter / min(bitmapWidth, bitmapHeight).toFloat()
    }

    fun maxOffsetX(bitmapWidth: Int, bitmapHeight: Int, viewportPx: Float, zoom: Float): Float {
        if (bitmapWidth <= 0 || bitmapHeight <= 0 || viewportPx <= 0f) return 0f
        val circleDiameter = viewportPx * CIRCLE_DIAMETER_RATIO
        val scale = computeBaseScale(bitmapWidth, bitmapHeight, viewportPx) * zoom.coerceIn(MIN_ZOOM, MAX_ZOOM)
        return max(0f, (bitmapWidth * scale - circleDiameter) / 2f)
    }

    fun maxOffsetY(bitmapWidth: Int, bitmapHeight: Int, viewportPx: Float, zoom: Float): Float {
        if (bitmapWidth <= 0 || bitmapHeight <= 0 || viewportPx <= 0f) return 0f
        val circleDiameter = viewportPx * CIRCLE_DIAMETER_RATIO
        val scale = computeBaseScale(bitmapWidth, bitmapHeight, viewportPx) * zoom.coerceIn(MIN_ZOOM, MAX_ZOOM)
        return max(0f, (bitmapHeight * scale - circleDiameter) / 2f)
    }

    /**
     * Maps the circular selection area in the viewport back to exact source-bitmap pixel bounds.
     */
    fun computeSourceCropRect(
        bitmapWidth: Int,
        bitmapHeight: Int,
        viewportPx: Float,
        zoom: Float,
        offsetX: Float,
        offsetY: Float
    ): CropRectPx {
        require(bitmapWidth > 0 && bitmapHeight > 0 && viewportPx > 0f)
        val clampedZoom = zoom.coerceIn(MIN_ZOOM, MAX_ZOOM)
        val circleDiameter = viewportPx * CIRCLE_DIAMETER_RATIO
        val radius = circleDiameter / 2f
        val scale = computeBaseScale(bitmapWidth, bitmapHeight, viewportPx) * clampedZoom

        val maxX = maxOffsetX(bitmapWidth, bitmapHeight, viewportPx, clampedZoom)
        val maxY = maxOffsetY(bitmapWidth, bitmapHeight, viewportPx, clampedZoom)
        val clampedX = offsetX.coerceIn(-maxX, maxX)
        val clampedY = offsetY.coerceIn(-maxY, maxY)

        val srcSideF = (circleDiameter / scale).coerceAtLeast(1f)
        val srcLeftF = bitmapWidth / 2f - (radius + clampedX) / scale
        val srcTopF = bitmapHeight / 2f - (radius + clampedY) / scale

        val side = srcSideF.roundToInt().coerceIn(1, min(bitmapWidth, bitmapHeight))
        val left = srcLeftF.roundToInt().coerceIn(0, (bitmapWidth - side).coerceAtLeast(0))
        val top = srcTopF.roundToInt().coerceIn(0, (bitmapHeight - side).coerceAtLeast(0))

        return CropRectPx(
            left = left,
            top = top,
            right = left + side,
            bottom = top + side
        )
    }
}
