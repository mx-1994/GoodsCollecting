package com.goodscollecting.app.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.goodscollecting.app.model.CardEmblemIcon
import com.goodscollecting.app.model.MoneyUtils
import com.goodscollecting.app.model.SettlementReward
import com.goodscollecting.app.ui.components.EmblemMedallion
import com.goodscollecting.app.ui.components.RarityBadge
import com.goodscollecting.app.ui.theme.CardGameColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class SparkSeed(
    val angleRad: Float,
    val distanceFactor: Float,
    val radiusDp: Float,
    val phaseOffset: Float,
    val isGold: Boolean
)

/**
 * Full-screen collectible card unlock & settlement celebration.
 * Pure Jetpack Compose graphicsLayer 3D flip + lightweight Canvas rays/particles (0 external libs).
 */
@Composable
fun SettlementScreen(
    reward: SettlementReward,
    onOpenUrl: (String) -> Unit,
    onFinishToBinder: () -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    // 3D card flip reveal (180 -> 0 deg) + scale bounce
    val flipRotation = remember { Animatable(180f) }
    val cardScale = remember { Animatable(0.78f) }
    val burstProgress = remember { Animatable(0f) }

    LaunchedEffect(reward.wishId) {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        flipRotation.animateTo(
            targetValue = 0f,
            animationSpec = tween(durationMillis = 680, easing = FastOutSlowInEasing)
        )
    }
    LaunchedEffect(reward.wishId) {
        cardScale.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 680, easing = FastOutSlowInEasing)
        )
    }
    LaunchedEffect(reward.wishId) {
        burstProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 1200, easing = FastOutSlowInEasing)
        )
    }

    val infiniteTransition = rememberInfiniteTransition(label = "foilAndRays")
    val rayAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rayRotation"
    )
    val shimmerShift by infiniteTransition.animateFloat(
        initialValue = -0.5f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "foilShimmer"
    )

    val sparks = remember {
        List(28) { idx ->
            val angle = (idx * 137.5f) * (PI.toFloat() / 180f)
            SparkSeed(
                angleRad = angle,
                distanceFactor = 0.28f + (idx % 7) * 0.11f,
                radiusDp = 2.2f + (idx % 4) * 1.1f,
                phaseOffset = (idx % 5) * 0.12f,
                isGold = idx % 3 != 0
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        reward.rarity.surfaceTint,
                        CardGameColors.TabletopFelt,
                        CardGameColors.TabletopBg
                    )
                )
            )
    ) {
        // Lightweight Canvas celebration rays & floating sparks
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height * 0.36f)
            val maxRadius = size.minDimension * 0.85f

            // Soft rotating radial rays
            val rayCount = 12
            val baseRad = rayAngle * (PI.toFloat() / 180f)
            for (i in 0 until rayCount) {
                val a1 = baseRad + (i * 2f * PI.toFloat() / rayCount)
                val a2 = a1 + (PI.toFloat() / (rayCount * 2.2f))
                val rayPath = Path().apply {
                    moveTo(center.x, center.y)
                    lineTo(center.x + cos(a1) * maxRadius, center.y + sin(a1) * maxRadius)
                    lineTo(center.x + cos(a2) * maxRadius, center.y + sin(a2) * maxRadius)
                    close()
                }
                drawPath(
                    path = rayPath,
                    color = reward.rarity.borderPrimary.copy(alpha = 0.06f * burstProgress.value)
                )
            }

            // Particle sparks radiating outward
            val bp = burstProgress.value
            sparks.forEach { spark ->
                val dist = maxRadius * spark.distanceFactor * (0.25f + 0.75f * bp)
                val pos = Offset(
                    x = center.x + cos(spark.angleRad + spark.phaseOffset) * dist,
                    y = center.y + sin(spark.angleRad + spark.phaseOffset) * dist
                )
                val color = if (spark.isGold) CardGameColors.SovereignGoldBright else CardGameColors.EmeraldEnergy
                drawCircle(
                    color = color.copy(alpha = (0.85f - 0.35f * bp).coerceIn(0.15f, 0.85f)),
                    radius = spark.radiusDp.dp.toPx(),
                    center = pos
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "★ CARD UNLOCKED ★",
                    style = MaterialTheme.typography.labelLarge,
                    color = CardGameColors.SovereignGold
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "心愿破封 · 奖励结算",
                    style = MaterialTheme.typography.headlineMedium,
                    color = CardGameColors.IvoryText
                )
            }

            // 3D Flipping Collectible Hero Card
            val cameraDist = with(density) { 14.dp.toPx() }
            val isFront = flipRotation.value <= 90f

            Box(
                modifier = Modifier
                    .widthIn(max = 360.dp)
                    .fillMaxWidth()
                    .graphicsLayer {
                        rotationY = flipRotation.value
                        scaleX = cardScale.value
                        scaleY = cardScale.value
                        cameraDistance = cameraDist * density.density
                    }
            ) {
                if (isFront) {
                    UnlockedCardFront(reward = reward, shimmerShift = shimmerShift)
                } else {
                    CardBackSleeve(rarityColor = reward.rarity.borderPrimary)
                }
            }

            // 2x2 Quest Relic Stats
            Column(
                modifier = Modifier
                    .widthIn(max = 380.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    RelicStatTile(
                        label = "实际省下",
                        value = MoneyUtils.formatCents(reward.savedCents),
                        accent = CardGameColors.EmeraldEnergy,
                        modifier = Modifier.weight(1f)
                    )
                    RelicStatTile(
                        label = "克制冲动",
                        value = "${reward.recordCount} 次",
                        accent = CardGameColors.SovereignGoldBright,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    RelicStatTile(
                        label = "蓄能历时",
                        value = "${reward.durationDays} 天",
                        accent = CardGameColors.IvoryText,
                        modifier = Modifier.weight(1f)
                    )
                    RelicStatTile(
                        label = "收编日期",
                        value = reward.completedDate,
                        accent = CardGameColors.IvoryText,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Action Buttons
            Column(
                modifier = Modifier
                    .widthIn(max = 380.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (!reward.url.isNullOrBlank()) {
                    Button(
                        onClick = { onOpenUrl(reward.url) },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CardGameColors.SovereignGold,
                            contentColor = Color(0xFF1D1302)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Text("传送原链接去下单", style = MaterialTheme.typography.titleMedium)
                    }
                }

                if (reward.url.isNullOrBlank()) {
                    Button(
                        onClick = onFinishToBinder,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CardGameColors.SovereignGold,
                            contentColor = Color(0xFF1D1302)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Text("收入藏品卡册", style = MaterialTheme.typography.titleMedium)
                    }
                } else {
                    OutlinedButton(
                        onClick = onFinishToBinder,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.2.dp, CardGameColors.SovereignGold.copy(alpha = 0.7f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Text(
                            text = "收入藏品卡册",
                            style = MaterialTheme.typography.titleMedium,
                            color = CardGameColors.SovereignGoldBright
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UnlockedCardFront(
    reward: SettlementReward,
    shimmerShift: Float
) {
    val rarity = reward.rarity
    val outerShape = RoundedCornerShape(24.dp)
    val innerShape = RoundedCornerShape(20.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(outerShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        CardGameColors.SovereignGoldBright,
                        rarity.borderPrimary,
                        CardGameColors.SovereignGold,
                        rarity.borderHighlight
                    )
                )
            )
            .padding(3.dp)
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
    ) {
        // Holographic diagonal sheen sweep
        Canvas(modifier = Modifier.matchParentSize()) {
            val bandStart = size.width * shimmerShift
            drawRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = 0.13f),
                        CardGameColors.SovereignGoldBright.copy(alpha = 0.16f),
                        Color.Transparent
                    ),
                    start = Offset(bandStart - size.width * 0.35f, 0f),
                    end = Offset(bandStart + size.width * 0.35f, size.height)
                )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                RarityBadge(rarity = rarity, isReady = false)
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = CardGameColors.SovereignGold.copy(alpha = 0.22f),
                    border = BorderStroke(1.dp, CardGameColors.SovereignGold)
                ) {
                    Text(
                        text = "COLLECTED",
                        style = MaterialTheme.typography.labelSmall,
                        color = CardGameColors.SovereignGoldBright,
                        fontWeight = FontWeight.Black,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            EmblemMedallion(rarity = rarity, modifier = Modifier.size(84.dp)) {
                CardEmblemIcon(emblem = reward.emblem, tint = rarity.borderHighlight, size = 46.dp)
            }

            Text(
                text = reward.title,
                style = MaterialTheme.typography.headlineMedium,
                color = CardGameColors.IvoryText,
                textAlign = TextAlign.Center
            )

            Text(
                text = "目标金额 ${MoneyUtils.formatCents(reward.targetCents)}",
                style = MaterialTheme.typography.bodyMedium,
                color = CardGameColors.SlateText
            )

            if (reward.surplusCents > 0L) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = CardGameColors.EmeraldEnergy.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, CardGameColors.EmeraldEnergy.copy(alpha = 0.6f))
                ) {
                    Text(
                        text = "额外战利品 +${MoneyUtils.formatCents(reward.surplusCents)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = CardGameColors.EmeraldEnergy,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }

            Text(
                text = "克制了 ${reward.recordCount} 次冲动，凭自律将它收入囊中",
                style = MaterialTheme.typography.labelMedium,
                color = CardGameColors.SovereignGoldBright,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun CardBackSleeve(rarityColor: Color) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = CardGameColors.CardSurfaceElevated,
        border = BorderStroke(3.dp, rarityColor),
        modifier = Modifier
            .fillMaxWidth()
            .height(260.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = "GOODS COLLECTING",
                style = MaterialTheme.typography.titleLarge,
                color = CardGameColors.SovereignGold
            )
        }
    }
}

@Composable
private fun RelicStatTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CardGameColors.CardSurface.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, CardGameColors.FrameHairline),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = CardGameColors.MutedText)
            Text(text = value, style = MaterialTheme.typography.titleMedium, color = accent)
        }
    }
}
