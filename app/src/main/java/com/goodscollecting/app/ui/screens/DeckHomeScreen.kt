package com.goodscollecting.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.goodscollecting.app.model.CardEmblem
import com.goodscollecting.app.model.CardEmblemIcon
import com.goodscollecting.app.model.GlobalSummary
import com.goodscollecting.app.model.MoneyUtils
import com.goodscollecting.app.model.WishCard
import com.goodscollecting.app.ui.components.ActiveCollectibleCard
import com.goodscollecting.app.ui.theme.CardGameColors

/**
 * Adaptive tabletop deck screen (single column on phones, multi-column on Android 17 large screens).
 */
@Composable
fun DeckHomeScreen(
    summary: GlobalSummary,
    activeWishes: List<WishCard>,
    onCardClick: (Long) -> Unit,
    onQuickSaveClick: (WishCard) -> Unit,
    onSettleClick: (WishCard) -> Unit,
    onCreateWishClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 320.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 104.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier.fillMaxSize()
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            PlayerVaultHud(summary = summary)
        }

        if (activeWishes.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                EmptyDeckTabletop(onCreateWishClick = onCreateWishClick)
            }
        } else {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "当前悬赏牌桌 (${activeWishes.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = CardGameColors.IvoryText
                    )
                    val readyCount = activeWishes.count { it.isReadyToSettle }
                    if (readyCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = CardGameColors.SovereignGold.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, CardGameColors.SovereignGold.copy(alpha = 0.7f))
                        ) {
                            Text(
                                text = "$readyCount 张可破封结算",
                                style = MaterialTheme.typography.labelSmall,
                                color = CardGameColors.SovereignGoldBright,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            items(items = activeWishes, key = { it.id }) { card ->
                ActiveCollectibleCard(
                    card = card,
                    onCardClick = { onCardClick(card.id) },
                    onQuickSaveClick = { onQuickSaveClick(card) },
                    onSettleClick = { onSettleClick(card) }
                )
            }
        }
    }
}

@Composable
private fun PlayerVaultHud(summary: GlobalSummary) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, CardGameColors.SovereignGold.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF231F19),
                            CardGameColors.CardSurface,
                            Color(0xFF152424)
                        )
                    )
                )
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column {
                        Text(
                            text = "自律金库 · 累计蓄能",
                            style = MaterialTheme.typography.labelMedium,
                            color = CardGameColors.SovereignGold
                        )
                        Text(
                            text = MoneyUtils.formatCents(summary.totalSavedCents),
                            style = MaterialTheme.typography.displaySmall,
                            color = CardGameColors.IvoryText
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = CardGameColors.CardInnerWell,
                        border = BorderStroke(1.dp, CardGameColors.FrameHairline)
                    ) {
                        Text(
                            text = "蓄能 ${summary.totalRecordCount} 笔",
                            style = MaterialTheme.typography.labelLarge,
                            color = CardGameColors.EmeraldEnergy,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HudMiniSlot(
                        label = "蓄能中",
                        value = "${summary.activeWishCount} 张",
                        valueColor = CardGameColors.IvoryText,
                        modifier = Modifier.weight(1f)
                    )
                    HudMiniSlot(
                        label = if (summary.disciplinePoints > 0L) "奖池 · ${summary.disciplinePoints}点" else "奖池",
                        value = MoneyUtils.formatCents(summary.poolSavedCents),
                        valueColor = CardGameColors.EmeraldEnergy,
                        modifier = Modifier.weight(1.25f)
                    )
                    HudMiniSlot(
                        label = "已收编",
                        value = "${summary.completedWishCount} 张",
                        valueColor = CardGameColors.SovereignGoldBright,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun HudMiniSlot(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = CardGameColors.CardInnerWell.copy(alpha = 0.85f),
        border = BorderStroke(0.8.dp, CardGameColors.FrameHairline),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = CardGameColors.MutedText)
            Text(text = value, style = MaterialTheme.typography.titleMedium, color = valueColor, maxLines = 1)
        }
    }
}

@Composable
private fun EmptyDeckTabletop(onCreateWishClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = CardGameColors.CardSurface,
            border = BorderStroke(1.dp, CardGameColors.FrameHairline),
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CardEmblemIcon(
                    emblem = CardEmblem.CROWN,
                    tint = CardGameColors.SovereignGold,
                    size = 44.dp
                )
                Text(
                    text = "牌桌还是空的",
                    style = MaterialTheme.typography.titleLarge,
                    color = CardGameColors.IvoryText
                )
                Text(
                    text = "铸造第一张心愿卡，设定目标金额。\n钱可以靠一笔笔克制省出来，也可以在奖池通过自律行为奖励获得；攒满即可破封结算。",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CardGameColors.SlateText,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = onCreateWishClick,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CardGameColors.SovereignGold,
                        contentColor = Color(0xFF1D1302)
                    )
                ) {
                    Text("铸造第一张心愿卡", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
