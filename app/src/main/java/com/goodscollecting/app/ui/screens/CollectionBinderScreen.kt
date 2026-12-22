package com.goodscollecting.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.goodscollecting.app.model.GlobalSummary
import com.goodscollecting.app.model.MoneyUtils
import com.goodscollecting.app.model.SourceStat
import com.goodscollecting.app.model.WishCard
import com.goodscollecting.app.ui.components.BinderCollectibleCard
import com.goodscollecting.app.ui.theme.CardGameColors

/**
 * Collection Binder (Archive): Adaptive gallery of collected cards + Top saving sources ranking.
 */
@Composable
fun CollectionBinderScreen(
    summary: GlobalSummary,
    completedWishes: List<WishCard>,
    topSources: List<SourceStat>,
    onCardClick: (Long) -> Unit,
    onDeleteWishClick: (WishCard) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 164.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 104.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxSize()
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            BinderOverviewBanner(
                summary = summary,
                completedTotalCents = completedWishes.sumOf { it.effectiveSavedCents }
            )
        }

        if (topSources.isNotEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                TopSourcesCard(topSources = topSources)
            }
        }

        item(span = { GridItemSpan(maxLineSpan) }) {
            Text(
                text = "已收编藏品卡 (${completedWishes.size})",
                style = MaterialTheme.typography.titleMedium,
                color = CardGameColors.IvoryText,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        if (completedWishes.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = CardGameColors.CardSurface,
                    border = BorderStroke(1.dp, CardGameColors.FrameHairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "卡册里还没有已达成的藏品。\n在牌桌上攒满任意一张心愿卡并完成结算，它就会永久陈列在这里。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CardGameColors.SlateText,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 28.dp)
                    )
                }
            }
        } else {
            items(items = completedWishes, key = { it.id }) { card ->
                BinderCollectibleCard(
                    card = card,
                    onClick = { onCardClick(card.id) },
                    onDeleteClick = { onDeleteWishClick(card) }
                )
            }
        }
    }
}

@Composable
private fun BinderOverviewBanner(
    summary: GlobalSummary,
    completedTotalCents: Long
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, CardGameColors.SovereignGold.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF2B2214),
                            CardGameColors.CardSurface,
                            Color(0xFF211A36)
                        )
                    )
                )
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = "藏品总价值（已达成）",
                        style = MaterialTheme.typography.labelMedium,
                        color = CardGameColors.SovereignGold
                    )
                    Text(
                        text = MoneyUtils.formatCents(completedTotalCents),
                        style = MaterialTheme.typography.headlineMedium,
                        color = CardGameColors.IvoryText
                    )
                }
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = "已收编 ${summary.completedWishCount} 张",
                        style = MaterialTheme.typography.titleMedium,
                        color = CardGameColors.SovereignGoldBright
                    )
                    Text(
                        text = "累计克制 ${summary.totalRecordCount} 次",
                        style = MaterialTheme.typography.labelMedium,
                        color = CardGameColors.SlateText
                    )
                }
            }
        }
    }
}

@Composable
private fun TopSourcesCard(topSources: List<SourceStat>) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = CardGameColors.CardSurface,
        border = BorderStroke(1.dp, CardGameColors.FrameHairline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "自律战绩榜 · Top 省钱来源",
                style = MaterialTheme.typography.titleMedium,
                color = CardGameColors.IvoryText
            )
            topSources.forEachIndexed { index, stat ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "#${index + 1}",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (index == 0) CardGameColors.SovereignGold else CardGameColors.MutedText
                        )
                        Text(
                            text = stat.source,
                            style = MaterialTheme.typography.bodyLarge,
                            color = CardGameColors.IvoryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${stat.count}次",
                            style = MaterialTheme.typography.labelSmall,
                            color = CardGameColors.MutedText
                        )
                    }
                    Text(
                        text = MoneyUtils.formatCents(stat.totalCents),
                        style = MaterialTheme.typography.labelLarge,
                        color = CardGameColors.EmeraldEnergy
                    )
                }
            }
        }
    }
}
