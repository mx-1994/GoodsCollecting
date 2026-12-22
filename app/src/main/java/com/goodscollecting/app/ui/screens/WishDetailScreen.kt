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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.goodscollecting.app.model.DateUtils
import com.goodscollecting.app.model.MoneyUtils
import com.goodscollecting.app.model.SavingEntry
import com.goodscollecting.app.model.WishCard
import com.goodscollecting.app.ui.components.CardAvatarMedallion
import com.goodscollecting.app.ui.components.CardChargeGauge
import com.goodscollecting.app.ui.components.CardGameSnackbarHost
import com.goodscollecting.app.ui.components.CostMedallion
import com.goodscollecting.app.ui.components.RarityBadge
import com.goodscollecting.app.ui.theme.CardGameColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WishDetailScreen(
    card: WishCard,
    records: List<SavingEntry>,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onQuickSaveClick: () -> Unit,
    onTransferSavingsClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteWishConfirmed: () -> Unit,
    onDeleteRecord: (SavingEntry) -> Unit,
    onOpenUrl: (String) -> Unit,
    onSettleClick: () -> Unit,
    onReopenClick: () -> Unit
) {
    var showDeleteWishDialog by remember { mutableStateOf(false) }
    var recordToDelete by remember { mutableStateOf<SavingEntry?>(null) }

    Scaffold(
        containerColor = CardGameColors.TabletopBg,
        snackbarHost = { CardGameSnackbarHost(hostState = snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (card.isCompleted) "藏品卡档案" else "心愿卡详情",
                        style = MaterialTheme.typography.titleLarge,
                        color = CardGameColors.IvoryText
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "返回",
                            tint = CardGameColors.IvoryText
                        )
                    }
                },
                actions = {
                    if (!card.isCompleted) {
                        IconButton(onClick = onEditClick) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = "编辑心愿",
                                tint = CardGameColors.SovereignGold
                            )
                        }
                    } else {
                        IconButton(onClick = onReopenClick) {
                            Icon(
                                imageVector = Icons.Default.Refresh,
                                contentDescription = "撤销收编回到牌桌",
                                tint = CardGameColors.SlateText
                            )
                        }
                    }
                    IconButton(onClick = { showDeleteWishDialog = true }) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "删除心愿卡",
                            tint = CardGameColors.CrimsonDanger
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = CardGameColors.TabletopBg
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .widthIn(max = 720.dp)
                    .fillMaxSize()
            ) {
                item {
                    HeroDetailCard(
                        card = card,
                        hasRecords = records.isNotEmpty(),
                        onOpenUrl = onOpenUrl,
                        onQuickSaveClick = onQuickSaveClick,
                        onTransferSavingsClick = onTransferSavingsClick,
                        onSettleClick = onSettleClick
                    )
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "蓄能战报（${records.size} 笔）",
                            style = MaterialTheme.typography.titleMedium,
                            color = CardGameColors.IvoryText
                        )
                        Text(
                            text = "按年月日倒序",
                            style = MaterialTheme.typography.labelSmall,
                            color = CardGameColors.MutedText
                        )
                    }
                }

                if (records.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = CardGameColors.CardSurface,
                            border = BorderStroke(1.dp, CardGameColors.FrameHairline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "还没有蓄能记录。下次忍住冲动消费时，点击上方「记一笔省下」即可入账。",
                                style = MaterialTheme.typography.bodyMedium,
                                color = CardGameColors.SlateText,
                                modifier = Modifier.padding(18.dp)
                            )
                        }
                    }
                } else {
                    items(items = records, key = { it.id }) { entry ->
                        SavingLedgerRow(
                            entry = entry,
                            canDelete = !card.isCompleted,
                            onDeleteClick = { recordToDelete = entry }
                        )
                    }
                }
            }
        }
    }

    if (showDeleteWishDialog) {
        val hasActiveSavings = !card.isCompleted && records.isNotEmpty()
        AlertDialog(
            onDismissRequest = { showDeleteWishDialog = false },
            containerColor = CardGameColors.CardSurface,
            titleContentColor = CardGameColors.IvoryText,
            textContentColor = CardGameColors.SlateText,
            title = { Text(if (card.isCompleted) "删除这张藏品档案？" else "删除这张心愿卡？") },
            text = {
                Text(
                    text = when {
                        hasActiveSavings -> {
                            "「${card.title}」名下有 ${records.size} 条蓄能记录（合计 ${MoneyUtils.formatCents(card.effectiveSavedCents)}）。即使直接删除，已攒蓄能也会自动转入奖池保留供自由分配；你也可以直接转移到其他心愿卡。"
                        }
                        card.isCompleted -> {
                            "「${card.title}」是已收编藏品，删除后将移除该藏品档案及历史记录（如需退回牌桌重新分配蓄能，请先点右上角撤销收编）。"
                        }
                        else -> {
                            "「${card.title}」目前暂无蓄能记录，删除后将从悬赏牌桌移除。"
                        }
                    }
                )
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (hasActiveSavings) {
                        TextButton(
                            onClick = {
                                showDeleteWishDialog = false
                                onTransferSavingsClick()
                            }
                        ) {
                            Text("转到其他卡", color = CardGameColors.SovereignGoldBright)
                        }
                    }
                    TextButton(
                        onClick = {
                            showDeleteWishDialog = false
                            onDeleteWishConfirmed()
                        }
                    ) {
                        Text(if (hasActiveSavings) "删除并入奖池" else "确认删除", color = CardGameColors.CrimsonDanger)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteWishDialog = false }) {
                    Text("取消", color = CardGameColors.SlateText)
                }
            }
        )
    }

    recordToDelete?.let { entry ->
        AlertDialog(
            onDismissRequest = { recordToDelete = null },
            containerColor = CardGameColors.CardSurface,
            titleContentColor = CardGameColors.IvoryText,
            textContentColor = CardGameColors.SlateText,
            title = { Text("撤销这条蓄能记录？") },
            text = {
                Text("将移除 ${entry.recordDate}「${entry.source}」的 ${MoneyUtils.formatCents(entry.amountCents)}，卡牌总进度会实时重新计算。")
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
private fun HeroDetailCard(
    card: WishCard,
    hasRecords: Boolean,
    onOpenUrl: (String) -> Unit,
    onQuickSaveClick: () -> Unit,
    onTransferSavingsClick: () -> Unit,
    onSettleClick: () -> Unit
) {
    val rarity = card.rarity
    val outerShape = RoundedCornerShape(22.dp)
    val innerShape = RoundedCornerShape(19.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(outerShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        rarity.borderHighlight,
                        rarity.borderPrimary,
                        CardGameColors.SovereignGold.copy(alpha = if (card.isCompleted || card.isReadyToSettle) 0.9f else 0.35f)
                    )
                )
            )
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
            .padding(18.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                RarityBadge(rarity = rarity, isReady = card.isReadyToSettle)
                CostMedallion(cents = card.effectiveTargetCents, borderColor = rarity.borderPrimary)
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                CardAvatarMedallion(
                    emblem = card.emblem,
                    iconImagePath = card.iconImagePath,
                    rarity = rarity,
                    size = 62.dp,
                    iconSize = 34.dp
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = card.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = CardGameColors.IvoryText
                    )
                    val dateSummary = if (card.isCompleted && card.completedDate != null) {
                        val days = DateUtils.daysInclusive(card.createdDate, card.completedDate)
                        "建卡 ${card.createdDate} → 收编 ${card.completedDate}（历时 $days 天）"
                    } else {
                        "建卡日期 ${card.createdDate}"
                    }
                    Text(
                        text = dateSummary,
                        style = MaterialTheme.typography.labelMedium,
                        color = CardGameColors.SlateText
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                CardChargeGauge(
                    progress = card.progressFraction,
                    isFull = card.isCompleted || card.isReadyToSettle,
                    rarity = rarity
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "已攒 ${MoneyUtils.formatCents(card.effectiveSavedCents)}",
                        style = MaterialTheme.typography.titleLarge,
                        color = if (card.isCompleted || card.isReadyToSettle) {
                            CardGameColors.SovereignGoldBright
                        } else {
                            CardGameColors.EmeraldEnergy
                        }
                    )
                    Text(
                        text = when {
                            card.surplusCents > 0L -> "超额多省 +${MoneyUtils.formatCents(card.surplusCents)}"
                            card.remainingCents == 0L -> "100% 满额"
                            else -> "还差 ${MoneyUtils.formatCents(card.remainingCents)} (${card.progressPercentInt}%)"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = CardGameColors.SlateText
                    )
                }
            }

            if (!card.url.isNullOrBlank()) {
                OutlinedButton(
                    onClick = { onOpenUrl(card.url) },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, rarity.borderPrimary.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "前往商品原链接",
                        style = MaterialTheme.typography.labelLarge,
                        color = rarity.borderHighlight,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (!card.isCompleted) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onQuickSaveClick,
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
                        Text("记一笔省下", style = MaterialTheme.typography.labelLarge)
                    }

                    if (card.isReadyToSettle) {
                        Button(
                            onClick = onSettleClick,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = CardGameColors.SovereignGold,
                                contentColor = Color(0xFF1D1302)
                            ),
                            modifier = Modifier
                                .weight(1.1f)
                                .height(46.dp)
                        ) {
                            Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("破封结算奖励", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }

                if (hasRecords) {
                    OutlinedButton(
                        onClick = onTransferSavingsClick,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, CardGameColors.SovereignGold.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "换心愿了？转移已攒金额与记录到其他藏品",
                            style = MaterialTheme.typography.labelLarge,
                            color = CardGameColors.SovereignGoldBright,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CardGameColors.SovereignGold.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, CardGameColors.SovereignGold.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "★ 已收编藏品卡（如需继续攒钱或修改，可点右上角撤销收编）",
                        style = MaterialTheme.typography.labelMedium,
                        color = CardGameColors.SovereignGoldBright,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SavingLedgerRow(
    entry: SavingEntry,
    canDelete: Boolean,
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
                    color = CardGameColors.EmeraldEnergy
                )
                if (canDelete) {
                    IconButton(
                        onClick = onDeleteClick,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "撤销此条记录",
                            tint = CardGameColors.MutedText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
