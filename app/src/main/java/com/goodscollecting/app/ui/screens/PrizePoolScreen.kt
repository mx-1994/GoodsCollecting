package com.goodscollecting.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.goodscollecting.app.model.MoneyUtils
import com.goodscollecting.app.model.SavingEntry
import com.goodscollecting.app.ui.theme.CardGameColors

/**
 * Top-level Prize Pool tab (peer to Active Deck & Collection Binder).
 * Holds standalone restraint records and transfer overflow funds ready to inject into any wish card.
 */
@Composable
fun PrizePoolScreen(
    poolBalanceCents: Long,
    poolRecords: List<SavingEntry>,
    onAddPoolSavingClick: () -> Unit,
    onTransferToWishClick: () -> Unit,
    onDeleteRecord: (SavingEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    var recordToDelete by remember { mutableStateOf<SavingEntry?>(null) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
        ) {
            item {
                PrizePoolVaultCard(
                    balanceCents = poolBalanceCents,
                    recordCount = poolRecords.size,
                    onAddClick = onAddPoolSavingClick,
                    onTransferClick = onTransferToWishClick
                )
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "奖池独立流水（${poolRecords.size} 笔）",
                        style = MaterialTheme.typography.titleMedium,
                        color = CardGameColors.IvoryText
                    )
                    Text(
                        text = "随时可转入心愿卡",
                        style = MaterialTheme.typography.labelSmall,
                        color = CardGameColors.MutedText
                    )
                }
            }

            if (poolRecords.isEmpty()) {
                item {
                    EmptyPrizePoolCard(onAddClick = onAddPoolSavingClick)
                }
            } else {
                items(items = poolRecords, key = { it.id }) { entry ->
                    PoolRecordRow(
                        entry = entry,
                        onDeleteClick = { recordToDelete = entry }
                    )
                }
            }
        }
    }

    recordToDelete?.let { entry ->
        AlertDialog(
            onDismissRequest = { recordToDelete = null },
            containerColor = CardGameColors.CardSurface,
            titleContentColor = CardGameColors.IvoryText,
            textContentColor = CardGameColors.SlateText,
            title = { Text("撤销这条奖池记录？") },
            text = {
                Text("将移除 ${entry.recordDate}「${entry.source}」的 ${MoneyUtils.formatCents(entry.amountCents)}，奖池余额会实时重新计算。")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteRecord(entry)
                        recordToDelete = null
                    }
                ) {
                    Text("撤销删除", color = CardGameColors.CrimsonDanger)
                }
            },
            dismissButton = {
                TextButton(onClick = { recordToDelete = null }) {
                    Text("保留", color = CardGameColors.SlateText)
                }
            }
        )
    }
}

@Composable
private fun PrizePoolVaultCard(
    balanceCents: Long,
    recordCount: Int,
    onAddClick: () -> Unit,
    onTransferClick: () -> Unit
) {
    val outerShape = RoundedCornerShape(22.dp)
    val innerShape = RoundedCornerShape(20.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(outerShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        CardGameColors.SovereignGoldBright,
                        CardGameColors.SovereignGold,
                        CardGameColors.EmeraldEnergy
                    )
                )
            )
            .padding(2.dp)
            .clip(innerShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF2B2212),
                        CardGameColors.CardSurface,
                        Color(0xFF122825)
                    )
                )
            )
            .padding(18.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CardGameColors.SovereignGold.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, CardGameColors.SovereignGold.copy(alpha = 0.7f)),
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            PrizePoolVaultIcon(
                                tint = CardGameColors.SovereignGoldBright,
                                size = 24.dp
                            )
                        }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "自律奖池 · 可随时调拨",
                            style = MaterialTheme.typography.labelMedium,
                            color = CardGameColors.SovereignGold
                        )
                        Text(
                            text = MoneyUtils.formatCents(balanceCents),
                            style = MaterialTheme.typography.displaySmall,
                            color = CardGameColors.IvoryText
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = CardGameColors.CardInnerWell,
                    border = BorderStroke(1.dp, CardGameColors.FrameHairline)
                ) {
                    Text(
                        text = "$recordCount 笔存量",
                        style = MaterialTheme.typography.labelLarge,
                        color = CardGameColors.EmeraldEnergy,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            Text(
                text = "暂无心仪藏品时，克制省下的钱先存入奖池；换心愿转移时超出目标的部分也会自动落入这里。",
                style = MaterialTheme.typography.bodyMedium,
                color = CardGameColors.SlateText
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onAddClick,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CardGameColors.EmeraldEnergy,
                        contentColor = Color(0xFF042216)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("记一笔", style = MaterialTheme.typography.labelLarge)
                }

                Button(
                    onClick = onTransferClick,
                    enabled = balanceCents > 0L,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CardGameColors.SovereignGold,
                        contentColor = Color(0xFF1D1302),
                        disabledContainerColor = CardGameColors.CardInnerWell,
                        disabledContentColor = CardGameColors.MutedText
                    ),
                    modifier = Modifier
                        .weight(1.25f)
                        .height(46.dp)
                ) {
                    Text("转入心愿卡", style = MaterialTheme.typography.labelLarge)
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(17.dp))
                }
            }
        }
    }
}

@Composable
private fun EmptyPrizePoolCard(onAddClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = CardGameColors.CardSurface,
        border = BorderStroke(1.dp, CardGameColors.FrameHairline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PrizePoolVaultIcon(tint = CardGameColors.SovereignGold, size = 38.dp)
            Text(
                text = "奖池目前空空如也",
                style = MaterialTheme.typography.titleLarge,
                color = CardGameColors.IvoryText
            )
            Text(
                text = "今天忍住没买的东西，哪怕还没想好换什么藏品，也可以先点「记一笔」存进奖池积少成多。",
                style = MaterialTheme.typography.bodyMedium,
                color = CardGameColors.SlateText,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(2.dp))
            Button(
                onClick = onAddClick,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CardGameColors.EmeraldEnergy,
                    contentColor = Color(0xFF042216)
                )
            ) {
                Text("记下第一笔奖池蓄能", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun PoolRecordRow(
    entry: SavingEntry,
    onDeleteClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CardGameColors.CardSurface,
        border = BorderStroke(1.dp, CardGameColors.FrameHairline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = entry.source,
                    style = MaterialTheme.typography.titleMedium,
                    color = CardGameColors.IvoryText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = entry.recordDate,
                    style = MaterialTheme.typography.labelMedium,
                    color = CardGameColors.MutedText
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "+${MoneyUtils.formatCents(entry.amountCents)}",
                    style = MaterialTheme.typography.titleMedium,
                    color = CardGameColors.SovereignGoldBright
                )
                IconButton(
                    onClick = onDeleteClick,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "撤销此条奖池记录",
                        tint = CardGameColors.MutedText,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

/**
 * Custom Canvas vector treasure-chest / prize-vault emblem (zero external icon pack bloat).
 */
@Composable
fun PrizePoolVaultIcon(
    tint: Color,
    size: Dp = 24.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = Stroke(
            width = w * 0.085f,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )

        // Vault / Treasure Chest Body
        drawRoundRect(
            color = tint.copy(alpha = 0.18f),
            topLeft = Offset(w * 0.14f, h * 0.30f),
            size = Size(w * 0.72f, h * 0.54f),
            cornerRadius = CornerRadius(w * 0.12f, w * 0.12f)
        )
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.14f, h * 0.30f),
            size = Size(w * 0.72f, h * 0.54f),
            cornerRadius = CornerRadius(w * 0.12f, w * 0.12f),
            style = stroke
        )
        // Top arched lid line
        val lid = Path().apply {
            moveTo(w * 0.18f, h * 0.30f)
            lineTo(w * 0.28f, h * 0.16f)
            lineTo(w * 0.72f, h * 0.16f)
            lineTo(w * 0.82f, h * 0.30f)
        }
        drawPath(lid, color = tint, style = stroke)
        // Center belt & clasp gem
        drawLine(
            color = tint,
            start = Offset(w * 0.14f, h * 0.54f),
            end = Offset(w * 0.86f, h * 0.54f),
            strokeWidth = stroke.width * 0.85f
        )
        val gem = Path().apply {
            moveTo(w * 0.50f, h * 0.43f)
            lineTo(w * 0.59f, h * 0.54f)
            lineTo(w * 0.50f, h * 0.65f)
            lineTo(w * 0.41f, h * 0.54f)
            close()
        }
        drawPath(gem, color = tint)
    }
}
