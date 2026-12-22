package com.goodscollecting.app.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.goodscollecting.app.model.CardRarity
import com.goodscollecting.app.model.CropMath
import com.goodscollecting.app.model.CropRectPx
import com.goodscollecting.app.ui.theme.CardGameColors
import java.util.Locale

/**
 * Interactive circular crop modal matching the default card emblem circle.
 * Supports drag panning, pinch-to-zoom, and single-hand slider zoom.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CircularImageCropDialog(
    sourceBitmap: Bitmap,
    rarity: CardRarity,
    onDismiss: () -> Unit,
    onConfirm: (CropRectPx) -> Unit
) {
    val imageBitmap = remember(sourceBitmap) { sourceBitmap.asImageBitmap() }
    var viewportSize by remember { mutableStateOf(IntSize.Zero) }
    val sliderState = rememberSliderState(
        value = CropMath.MIN_ZOOM,
        trackRange = CropMath.MIN_ZOOM..CropMath.MAX_ZOOM
    )
    var zoom by remember { mutableFloatStateOf(CropMath.MIN_ZOOM) }
    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    val bw = sourceBitmap.width
    val bh = sourceBitmap.height

    fun applyTransform(newZoom: Float, newX: Float, newY: Float) {
        val clampedZoom = newZoom.coerceIn(CropMath.MIN_ZOOM, CropMath.MAX_ZOOM)
        val vp = viewportSize.width.toFloat()
        val maxX = CropMath.maxOffsetX(bw, bh, vp, clampedZoom)
        val maxY = CropMath.maxOffsetY(bw, bh, vp, clampedZoom)
        zoom = clampedZoom
        sliderState.value = clampedZoom
        offsetX = newX.coerceIn(-maxX, maxX)
        offsetY = newY.coerceIn(-maxY, maxY)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = CardGameColors.CardSurface,
            border = BorderStroke(1.2.dp, rarity.borderPrimary.copy(alpha = 0.7f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "裁切圆形卡牌图标",
                            style = MaterialTheme.typography.titleLarge,
                            color = CardGameColors.IvoryText
                        )
                        Text(
                            text = "拖动或缩放调整圆形选区，确认后替换默认分类图标",
                            style = MaterialTheme.typography.bodyMedium,
                            color = CardGameColors.SlateText
                        )
                    }
                    TextButton(
                        onClick = { applyTransform(CropMath.MIN_ZOOM, 0f, 0f) }
                    ) {
                        Text(
                            text = "重置",
                            color = CardGameColors.SovereignGold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                // Square crop canvas with circular selection cutout
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(CardGameColors.TabletopBg)
                        .clipToBounds()
                        .onSizeChanged { size ->
                            viewportSize = size
                            applyTransform(zoom, offsetX, offsetY)
                        }
                        .pointerInput(bw, bh, viewportSize) {
                            detectTransformGestures { _, pan, gestureZoom, _ ->
                                val nextZoom = (zoom * gestureZoom).coerceIn(CropMath.MIN_ZOOM, CropMath.MAX_ZOOM)
                                applyTransform(
                                    newZoom = nextZoom,
                                    newX = offsetX + pan.x,
                                    newY = offsetY + pan.y
                                )
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    val vp = viewportSize.width.toFloat()
                    if (vp > 0f && bw > 0 && bh > 0) {
                        // Scale relative to Compose's ContentScale.Fit size inside the square box
                        val fitScale = vp / maxOf(bw, bh).toFloat()
                        val targetScale = CropMath.computeBaseScale(bw, bh, vp) * zoom
                        val graphicsScale = (targetScale / fitScale).coerceAtLeast(0.01f)

                        Image(
                            bitmap = imageBitmap,
                            contentDescription = "待裁切图片",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = graphicsScale
                                    scaleY = graphicsScale
                                    translationX = offsetX
                                    translationY = offsetY
                                }
                        )
                    }

                    // Circular selection overlay (EvenOdd cutout + metallic rarity ring)
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val diameter = size.minDimension * CropMath.CIRCLE_DIAMETER_RATIO
                        val radius = diameter / 2f
                        val center = Offset(size.width / 2f, size.height / 2f)

                        val scrimPath = Path().apply {
                            fillType = PathFillType.EvenOdd
                            addRect(Rect(0f, 0f, size.width, size.height))
                            addOval(
                                Rect(
                                    left = center.x - radius,
                                    top = center.y - radius,
                                    right = center.x + radius,
                                    bottom = center.y + radius
                                )
                            )
                        }
                        drawPath(
                            path = scrimPath,
                            color = CardGameColors.TabletopBg.copy(alpha = 0.72f)
                        )

                        // Outer rarity glow ring matching EmblemMedallion
                        drawCircle(
                            color = rarity.borderPrimary,
                            radius = radius,
                            center = center,
                            style = Stroke(width = 2.5.dp.toPx())
                        )
                        drawCircle(
                            color = rarity.borderHighlight.copy(alpha = 0.65f),
                            radius = radius - 3.dp.toPx(),
                            center = center,
                            style = Stroke(width = 1.dp.toPx())
                        )
                    }
                }

                // Precision zoom slider for one-handed framing
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "缩放",
                        style = MaterialTheme.typography.labelMedium,
                        color = CardGameColors.SlateText
                    )
                    Slider(
                        state = sliderState,
                        onValueChange = { applyTransform(it, offsetX, offsetY) },
                        colors = SliderDefaults.colors(
                            thumbColor = CardGameColors.SovereignGold,
                            activeTrackColor = CardGameColors.SovereignGold,
                            inactiveTrackColor = CardGameColors.FrameHairline
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = String.format(Locale.US, "%.1fx", zoom),
                        style = MaterialTheme.typography.labelMedium,
                        color = CardGameColors.SovereignGoldBright
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CardGameColors.FrameHairline),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                    ) {
                        Text("取消", color = CardGameColors.SlateText, style = MaterialTheme.typography.labelLarge)
                    }
                    Button(
                        onClick = {
                            val vp = viewportSize.width.toFloat().coerceAtLeast(1f)
                            val rect = CropMath.computeSourceCropRect(
                                bitmapWidth = bw,
                                bitmapHeight = bh,
                                viewportPx = vp,
                                zoom = zoom,
                                offsetX = offsetX,
                                offsetY = offsetY
                            )
                            onConfirm(rect)
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CardGameColors.SovereignGold,
                            contentColor = Color(0xFF1D1302)
                        ),
                        modifier = Modifier
                            .weight(1.3f)
                            .height(46.dp)
                    ) {
                        Text("确认裁切上传", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}
