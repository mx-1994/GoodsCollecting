package com.goodscollecting.app

import com.goodscollecting.app.model.CropMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CropMathTest {

    @Test
    fun landscapeImageAtDefaultZoom_cropsExactCenterSquare() {
        val rect = CropMath.computeSourceCropRect(
            bitmapWidth = 1000,
            bitmapHeight = 500,
            viewportPx = 500f,
            zoom = 1f,
            offsetX = 0f,
            offsetY = 0f
        )
        assertEquals(250, rect.left)
        assertEquals(0, rect.top)
        assertEquals(750, rect.right)
        assertEquals(500, rect.bottom)
        assertEquals(500, rect.width)
        assertEquals(500, rect.height)
    }

    @Test
    fun draggingRightAndDown_shiftsCropToTopLeftWithinBounds() {
        // Dragging image right/down moves the left/top part of the image into the center circle
        val rect = CropMath.computeSourceCropRect(
            bitmapWidth = 1000,
            bitmapHeight = 1000,
            viewportPx = 500f,
            zoom = 2f,
            offsetX = 10_000f, // Intentionally huge to verify clamping
            offsetY = 10_000f
        )
        assertEquals(0, rect.left)
        assertEquals(0, rect.top)
        assertEquals(500, rect.width)
        assertEquals(500, rect.height)
    }

    @Test
    fun draggingLeftAndUp_shiftsCropToBottomRightWithinBounds() {
        val rect = CropMath.computeSourceCropRect(
            bitmapWidth = 1000,
            bitmapHeight = 1000,
            viewportPx = 500f,
            zoom = 2f,
            offsetX = -10_000f,
            offsetY = -10_000f
        )
        assertEquals(500, rect.left)
        assertEquals(500, rect.top)
        assertEquals(1000, rect.right)
        assertEquals(1000, rect.bottom)
    }

    @Test
    fun portraitZoomedCrop_staysStrictlyInsideBitmapBounds() {
        val rect = CropMath.computeSourceCropRect(
            bitmapWidth = 600,
            bitmapHeight = 1200,
            viewportPx = 800f,
            zoom = 3f,
            offsetX = -120f,
            offsetY = 180f
        )
        assertTrue(rect.left >= 0)
        assertTrue(rect.top >= 0)
        assertTrue(rect.right <= 600)
        assertTrue(rect.bottom <= 1200)
        assertEquals(rect.width, rect.height)
    }
}
