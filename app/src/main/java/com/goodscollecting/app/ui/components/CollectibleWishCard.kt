package com.goodscollecting.app.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.goodscollecting.app.data.CardIconStorage
import com.goodscollecting.app.model.CardEmblem
import com.goodscollecting.app.model.CardEmblemIcon
import com.goodscollecting.app.model.CardRarity
import com.goodscollecting.app.model.MoneyUtils
import com.goodscollecting.app.model.WishCard
import com.goodscollecting.app.ui.theme.CardGameColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

val LocalCardIconStorage = staticCompositionLocalOf<CardIconStorage?> { null }

/**
 * Tactile collectible card for active wishes on the tabletop deck.
 */
@Composable
fun ActiveCollectibleCard(
    card: WishCard,
    onCardClick: () -> Unit,
    onQuickSaveClick: () -> Unit,
    onSettleClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val rarity = card.rarity
    val animatedProgress by animateFloatAsState(
        targetValue = card.progressFraction,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "cardChargeProgress"
    )
    val outerShape = RoundedCornerShape(20.dp)
    val innerShape = RoundedCornerShape(17.dp)

    val borderBrush = Brush.linearGradient(
        colors = if (card.isReadyToSettle) {
            listOf(
                CardGameColors.SovereignGoldBright,
                CardGameColors.SovereignGold,
                CardGameColors.EmeraldEnergy,
                CardGameColors.SovereignGold
            )
        } else {
            listOf(
                rarity.borderHighlight,
                rarity.borderPrimary,
                rarity.borderPrimary.copy(alpha = 0.55f),
                rarity.borderHighlight.copy(alpha = 0.85f)
            )
        }
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(outerShape)
            .background(borderBrush)
            .padding(2.dp)
            .clip(innerShape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        rarity.surfaceTint,
                        CardGameColors.CardSurface,
                        CardGameColors.CardInnerWell
                    )
                )
            )
            .clickable(onClick = onCardClick)
            .drawBehind {
                // Ornamental inner bevel frame & corner rivets (zero extra composables)
                val inset = 8.dp.toPx()
                drawRoundRect(
                    color = rarity.borderPrimary.copy(alpha = 0.22f),
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - inset * 2, size.height - inset * 2),
                    cornerRadius = CornerRadius(12.dp.toPx(), 12.dp.toPx()),
                    style = Stroke(width = 1.dp.toPx())
                )
                val dotRadius = 2.2.dp.toPx()
                val corners = listOf(
                    Offset(inset + 6.dp.toPx(), inset + 6.dp.toPx()),
                    Offset(size.width - inset - 6.dp.toPx(), inset + 6.dp.toPx()),
                    Offset(inset + 6.dp.toPx(), size.height - inset - 6.dp.toPx()),
                    Offset(size.width - inset - 6.dp.toPx(), size.height - inset - 6.dp.toPx())
                )
                corners.forEach { center ->
                    drawCircle(color = rarity.borderHighlight.copy(alpha = 0.45f), radius = dotRadius, center = center)
                }
            }
            .padding(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Top bar: Rarity plate + Target Cost Medallion
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.CenterStart
                ) {
                    RarityBadge(rarity = rarity, isReady = card.isReadyToSettle)
                }
                CostMedallion(
                    cents = card.effectiveTargetCents,
                    borderColor = rarity.borderPrimary
                )
            }

            // Center artwork medallion + title & metadata
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                CardAvatarMedallion(
                    emblem = card.emblem,
                    iconImagePath = card.iconImagePath,
                    rarity = rarity,
                    size = 56.dp,
                    iconSize = 30.dp
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = card.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = CardGameColors.IvoryText,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "蓄能 ${card.recordCount} 次",
                            style = MaterialTheme.typography.labelMedium,
                            color = CardGameColors.SlateText
                        )
                        Text(
                            text = "·",
                            style = MaterialTheme.typography.labelMedium,
                            color = CardGameColors.MutedText
                        )
                        Text(
                            text = card.createdDate,
                            style = MaterialTheme.typography.labelMedium,
                            color = CardGameColors.MutedText
                        )
                        if (!card.url.isNullOrBlank()) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = CardGameColors.CardSurfaceElevated,
                                border = BorderStroke(0.8.dp, CardGameColors.FrameHairline)
                            ) {
                                Text(
                                    text = "已绑链接",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CardGameColors.SlateText,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Segmented Energy Charge Gauge
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                CardChargeGauge(
                    progress = animatedProgress,
                    isFull = card.isReadyToSettle,
                    rarity = rarity
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "已攒 ${MoneyUtils.formatCents(card.effectiveSavedCents)}",
                        style = MaterialTheme.typography.titleMedium,
                        color = if (card.isReadyToSettle) CardGameColors.SovereignGoldBright else CardGameColors.EmeraldEnergy
                    )
                    Text(
                        text = if (card.isReadyToSettle) {
                            if (card.surplusCents > 0L) {
                                "满额达成 · 多省 ${MoneyUtils.formatCents(card.surplusCents)}"
                            } else {
                                "能量已满 · 可结算"
                            }
                        } else {
                            "还差 ${MoneyUtils.formatCents(card.remainingCents)} (${card.progressPercentInt}%)"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (card.isReadyToSettle) CardGameColors.SovereignGold else CardGameColors.SlateText
                    )
                }
            }

            // Bottom Action Bar
            if (card.isReadyToSettle) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onQuickSaveClick,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CardGameColors.FrameHairline),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier.weight(0.9f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = CardGameColors.IvoryText
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("继续攒", color = CardGameColors.IvoryText, style = MaterialTheme.typography.labelLarge)
                    }
                    Button(
                        onClick = onSettleClick,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CardGameColors.SovereignGold,
                            contentColor = Color(0xFF1D1302)
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1.4f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("破封结算奖励", style = MaterialTheme.typography.labelLarge)
                    }
                }
            } else {
                Button(
                    onClick = onQuickSaveClick,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CardGameColors.EmeraldEnergy.copy(alpha = 0.16f),
                        contentColor = CardGameColors.EmeraldEnergy
                    ),
                    border = BorderStroke(1.dp, CardGameColors.EmeraldEnergy.copy(alpha = 0.55f)),
                    contentPadding = PaddingValues(vertical = 10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("记一笔省下 · 为此卡蓄能", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

/**
 * Compact vertical collectible card for the Collection Binder grid.
 */
@Composable
fun BinderCollectibleCard(
    card: WishCard,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val rarity = card.rarity
    val outerShape = RoundedCornerShape(18.dp)
    val innerShape = RoundedCornerShape(15.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(outerShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        rarity.borderHighlight,
                        rarity.borderPrimary,
                        CardGameColors.SovereignGold.copy(alpha = 0.7f),
                        rarity.borderHighlight
                    )
                )
            )
            .padding(1.8.dp)
            .clip(innerShape)
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        rarity.surfaceTint,
                        CardGameColors.CardSurface,
                        CardGameColors.CardInnerWell
                    )
                )
            )
            .clickable(onClick = onClick)
            .padding(12.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = rarity.code,
                    style = MaterialTheme.typography.labelSmall,
                    color = rarity.borderHighlight,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = CardGameColors.SovereignGold.copy(alpha = 0.18f),
                    border = BorderStroke(0.8.dp, CardGameColors.SovereignGold.copy(alpha = 0.7f))
                ) {
                    Text(
                        text = "已收编",
                        style = MaterialTheme.typography.labelSmall,
                        color = CardGameColors.SovereignGoldBright,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            CardAvatarMedallion(
                emblem = card.emblem,
                iconImagePath = card.iconImagePath,
                rarity = rarity,
                size = 54.dp,
                iconSize = 28.dp
            )

            Text(
                text = card.title,
                style = MaterialTheme.typography.titleMedium,
                color = CardGameColors.IvoryText,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = CardGameColors.CardInnerWell,
                border = BorderStroke(0.8.dp, rarity.borderPrimary.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 6.dp, horizontal = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = MoneyUtils.formatCents(card.effectiveSavedCents),
                        style = MaterialTheme.typography.titleMedium,
                        color = CardGameColors.SovereignGoldBright
                    )
                    Text(
                        text = "克制 ${card.recordCount} 次 · ${card.completedDate ?: card.createdDate}",
                        style = MaterialTheme.typography.labelSmall,
                        color = CardGameColors.SlateText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun RarityBadge(
    rarity: CardRarity,
    isReady: Boolean = false,
    modifier: Modifier = Modifier
) {
    val bg = if (isReady) Color(0xFF42320E) else rarity.badgeBg
    val border = if (isReady) CardGameColors.SovereignGold else rarity.borderPrimary
    val textColor = if (isReady) CardGameColors.SovereignGoldBright else rarity.borderHighlight

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = bg,
        border = BorderStroke(1.dp, border.copy(alpha = 0.8f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Canvas(modifier = Modifier.size(8.dp)) {
                val p = Path().apply {
                    moveTo(size.width / 2f, 0f)
                    lineTo(size.width, size.height / 2f)
                    lineTo(size.width / 2f, size.height)
                    lineTo(0f, size.height / 2f)
                    close()
                }
                drawPath(p, color = textColor)
            }
            Text(
                text = if (isReady) "可破封 · ${rarity.labelZh}" else rarity.labelZh,
                style = MaterialTheme.typography.labelSmall,
                color = textColor,
                fontWeight = FontWeight.ExtraBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun CostMedallion(
    cents: Long,
    borderColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = CardGameColors.CardInnerWell,
        border = BorderStroke(1.2.dp, borderColor.copy(alpha = 0.85f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "目标",
                style = MaterialTheme.typography.labelSmall,
                color = CardGameColors.MutedText,
                maxLines = 1,
                softWrap = false
            )
            Text(
                text = MoneyUtils.formatCents(cents),
                style = MaterialTheme.typography.labelLarge,
                color = CardGameColors.SovereignGoldBright,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

/**
 * Circular card avatar medallion: displays custom cropped circular image if set,
 * otherwise falls back seamlessly to the default classification vector emblem.
 */
@Composable
fun CardAvatarMedallion(
    emblem: CardEmblem,
    iconImagePath: String?,
    rarity: CardRarity,
    size: Dp,
    iconSize: Dp,
    modifier: Modifier = Modifier
) {
    val storage = LocalCardIconStorage.current
    val customBitmap by produceState<ImageBitmap?>(
        initialValue = storage?.loadImageBitmap(iconImagePath),
        key1 = iconImagePath,
        key2 = storage
    ) {
        value = if (storage == null || iconImagePath.isNullOrBlank()) {
            null
        } else {
            withContext(Dispatchers.IO) {
                storage.loadImageBitmap(iconImagePath)
            }
        }
    }

    EmblemMedallion(rarity = rarity, modifier = modifier.size(size)) {
        val bmp = customBitmap
        if (bmp != null) {
            Image(
                bitmap = bmp,
                contentDescription = "自定义心愿卡图标",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(1.5.dp)
                    .clip(CircleShape)
            )
        } else {
            CardEmblemIcon(
                emblem = emblem,
                tint = rarity.borderHighlight,
                size = iconSize
            )
        }
    }
}

@Composable
fun EmblemMedallion(
    rarity: CardRarity,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .clip(CircleShape)
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        rarity.glowColor,
                        CardGameColors.CardInnerWell
                    )
                )
            )
            .border(1.5.dp, rarity.borderPrimary.copy(alpha = 0.85f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
fun CardChargeGauge(
    progress: Float,
    isFull: Boolean,
    rarity: CardRarity,
    modifier: Modifier = Modifier
) {
    val trackShape = RoundedCornerShape(999.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(12.dp)
            .clip(trackShape)
            .background(CardGameColors.CardInnerWell)
            .border(1.dp, CardGameColors.FrameHairline, trackShape)
    ) {
        if (progress > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(progress.coerceIn(0.02f, 1f))
                    .clip(trackShape)
                    .background(
                        Brush.horizontalGradient(
                            colors = if (isFull) {
                                listOf(
                                    CardGameColors.SovereignGoldDeep,
                                    CardGameColors.SovereignGold,
                                    CardGameColors.SovereignGoldBright
                                )
                            } else {
                                listOf(
                                    CardGameColors.EmeraldEnergyDeep,
                                    CardGameColors.EmeraldEnergy,
                                    rarity.borderHighlight
                                )
                            }
                        )
                    )
            )
        }
        // Subtle card-game energy segment ticks
        Canvas(modifier = Modifier.fillMaxSize()) {
            val segments = 10
            val step = size.width / segments
            for (i in 1 until segments) {
                val x = step * i
                drawLine(
                    color = CardGameColors.TabletopBg.copy(alpha = 0.45f),
                    start = Offset(x, 0f),
                    end = Offset(x, size.height),
                    strokeWidth = 1.dp.toPx()
                )
            }
        }
    }
}
