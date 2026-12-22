package com.goodscollecting.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.unit.sp
import com.goodscollecting.app.model.DisciplineHabit
import com.goodscollecting.app.model.DisciplineLedgerEntry
import com.goodscollecting.app.model.DisciplineRules
import com.goodscollecting.app.model.MoneyUtils
import com.goodscollecting.app.model.SavingEntry
import com.goodscollecting.app.ui.components.DisciplineViolet
import com.goodscollecting.app.ui.components.DisciplineVioletBright
import com.goodscollecting.app.ui.components.DisciplineVioletInk
import com.goodscollecting.app.ui.theme.CardGameColors

private enum class PoolLedgerTab {
    CASH,
    DISCIPLINE
}

/**
 * Top-level Prize Pool tab (peer to Active Deck & Collection Binder).
 * Organized into three distinct visual sections:
 * 1. 自律奖池 (Hero Vault Card)
 * 2. 自律行为 (Enclosed Discipline Habits Panel)
 * 3. 奖池流水 & 自律值记录 (Separated Ledger Section)
 */
@Composable
fun PrizePoolScreen(
    poolBalanceCents: Long,
    disciplinePoints: Long,
    poolRecords: List<SavingEntry>,
    disciplineHabits: List<DisciplineHabit>,
    disciplineLedger: List<DisciplineLedgerEntry>,
    onAddPoolSavingClick: () -> Unit,
    onTransferToWishClick: () -> Unit,
    onRedeemPointsClick: () -> Unit,
    onCreateHabitClick: () -> Unit,
    onEditHabitClick: (DisciplineHabit) -> Unit,
    onDeleteHabitConfirmed: (DisciplineHabit) -> Unit,
    onCheckInHabitClick: (DisciplineHabit) -> Unit,
    onDeleteRecord: (SavingEntry) -> Unit,
    onDeleteDisciplineCheckIn: (DisciplineLedgerEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    var activeLedgerTab by remember { mutableStateOf(PoolLedgerTab.CASH) }
    var recordToDelete by remember { mutableStateOf<SavingEntry?>(null) }
    var habitToDelete by remember { mutableStateOf<DisciplineHabit?>(null) }
    var checkInToRevoke by remember { mutableStateOf<DisciplineLedgerEntry?>(null) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize()
        ) {
            // Section 1: 自律奖池
            item(key = "section_vault") {
                PrizePoolVaultCard(
                    balanceCents = poolBalanceCents,
                    disciplinePoints = disciplinePoints,
                    onAddClick = onAddPoolSavingClick,
                    onTransferClick = onTransferToWishClick,
                    onRedeemClick = onRedeemPointsClick
                )
            }

            // Section 2: 自律行为 (Dedicated enclosed section card with breathing room above & below)
            item(key = "section_habits") {
                DisciplineHabitsSectionCard(
                    habits = disciplineHabits,
                    onCreateHabitClick = onCreateHabitClick,
                    onCheckInClick = onCheckInHabitClick,
                    onEditClick = onEditHabitClick,
                    onDeleteClick = { habitToDelete = it },
                    modifier = Modifier.padding(top = 12.dp)
                )
            }

            // Section 3: 奖池流水 & 自律值记录 (Distinct visual divider + section header + segmented tabs)
            item(key = "section_ledger_header") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 14.dp, bottom = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HorizontalDivider(
                            modifier = Modifier.weight(1f),
                            color = CardGameColors.FrameHairline.copy(alpha = 0.7f)
                        )
                        Text(
                            text = "收支明细",
                            style = MaterialTheme.typography.labelMedium,
                            color = CardGameColors.MutedText
                        )
                        HorizontalDivider(
                            modifier = Modifier.weight(1f),
                            color = CardGameColors.FrameHairline.copy(alpha = 0.7f)
                        )
                    }

                    PoolLedgerSwitcher(
                        activeTab = activeLedgerTab,
                        cashCount = poolRecords.size,
                        disciplineCount = disciplineLedger.size,
                        onSelectTab = { activeLedgerTab = it }
                    )
                }
            }

            when (activeLedgerTab) {
                PoolLedgerTab.CASH -> {
                    if (poolRecords.isEmpty()) {
                        item(key = "empty_cash") {
                            EmptyPrizePoolCard(onAddClick = onAddPoolSavingClick)
                        }
                    } else {
                        items(items = poolRecords, key = { "pool_${it.id}" }) { entry ->
                            PoolRecordRow(
                                entry = entry,
                                onDeleteClick = { recordToDelete = entry }
                            )
                        }
                    }
                }

                PoolLedgerTab.DISCIPLINE -> {
                    if (disciplineLedger.isEmpty()) {
                        item(key = "empty_discipline") {
                            EmptyDisciplineLedgerCard(
                                hasHabits = disciplineHabits.isNotEmpty(),
                                onCreateHabitClick = onCreateHabitClick
                            )
                        }
                    } else {
                        items(items = disciplineLedger, key = { "ledger_${it.id}" }) { entry ->
                            val canRevoke = entry.isEarn &&
                                DisciplineRules.canRevokeCheckIn(disciplinePoints, entry.pointsDelta)
                            DisciplineLedgerRow(
                                entry = entry,
                                canRevoke = canRevoke,
                                onRevokeClick = { checkInToRevoke = entry }
                            )
                        }
                    }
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

    habitToDelete?.let { habit ->
        AlertDialog(
            onDismissRequest = { habitToDelete = null },
            containerColor = CardGameColors.CardSurface,
            titleContentColor = CardGameColors.IvoryText,
            textContentColor = CardGameColors.SlateText,
            title = { Text("移除自律行为「${habit.title}」？") },
            text = {
                Text("移除后不会再出现在上方自律行为列表中，但此前通过该行为打卡获得的自律值与历史流水会完整保留。")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteHabitConfirmed(habit)
                        habitToDelete = null
                    }
                ) {
                    Text("确认移除", color = CardGameColors.CrimsonDanger)
                }
            },
            dismissButton = {
                TextButton(onClick = { habitToDelete = null }) {
                    Text("保留", color = CardGameColors.SlateText)
                }
            }
        )
    }

    checkInToRevoke?.let { entry ->
        AlertDialog(
            onDismissRequest = { checkInToRevoke = null },
            containerColor = CardGameColors.CardSurface,
            titleContentColor = CardGameColors.IvoryText,
            textContentColor = CardGameColors.SlateText,
            title = { Text("撤销这条自律打卡？") },
            text = {
                Text("将撤销 ${entry.recordDate}「${entry.title}」获得的 +${entry.pointsDelta} 点自律值，当前自律值余额会实时扣减。")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteDisciplineCheckIn(entry)
                        checkInToRevoke = null
                    }
                ) {
                    Text("撤销打卡", color = CardGameColors.CrimsonDanger)
                }
            },
            dismissButton = {
                TextButton(onClick = { checkInToRevoke = null }) {
                    Text("保留", color = CardGameColors.SlateText)
                }
            }
        )
    }
}

@Composable
private fun PrizePoolVaultCard(
    balanceCents: Long,
    disciplinePoints: Long,
    onAddClick: () -> Unit,
    onTransferClick: () -> Unit,
    onRedeemClick: () -> Unit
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
                        DisciplineViolet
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
                        Color(0xFF1F1634)
                    )
                )
            )
            .padding(18.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            // Centered Hero Title ("自律奖池") + Centered Balance
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 2.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PrizePoolVaultIcon(
                        tint = CardGameColors.SovereignGoldBright,
                        size = 20.dp
                    )
                    Text(
                        text = "自律奖池",
                        style = MaterialTheme.typography.titleMedium,
                        color = CardGameColors.SovereignGold
                    )
                }
                Text(
                    text = MoneyUtils.formatCents(balanceCents),
                    style = MaterialTheme.typography.displaySmall.copy(fontSize = 34.sp, lineHeight = 40.sp),
                    color = CardGameColors.IvoryText,
                    textAlign = TextAlign.Center
                )
            }

            // Discipline Points -> 1:1 Cash Redemption Strip
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CardGameColors.CardInnerWell.copy(alpha = 0.9f),
                border = BorderStroke(
                    width = 1.dp,
                    color = if (disciplinePoints > 0L) {
                        DisciplineViolet.copy(alpha = 0.65f)
                    } else {
                        CardGameColors.FrameHairline
                    }
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "当前可用自律值",
                            style = MaterialTheme.typography.labelSmall,
                            color = CardGameColors.SlateText
                        )
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "$disciplinePoints 点",
                                style = MaterialTheme.typography.titleLarge,
                                color = DisciplineVioletBright
                            )
                            Text(
                                text = "1:1 可兑 ${MoneyUtils.formatCents(DisciplineRules.pointsToCents(disciplinePoints))}",
                                style = MaterialTheme.typography.labelSmall,
                                color = CardGameColors.SovereignGold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Button(
                        onClick = onRedeemClick,
                        enabled = disciplinePoints > 0L,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DisciplineViolet,
                            contentColor = DisciplineVioletInk,
                            disabledContainerColor = CardGameColors.CardSurfaceElevated,
                            disabledContentColor = CardGameColors.MutedText
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "1:1 兑换奖金",
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            Text(
                text = "钱可以靠一笔笔克制省出来，也可以通过自律行为奖励；删除心愿卡与转移溢出的蓄能也会自动汇入奖池。",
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
                    Text("克制记一笔", style = MaterialTheme.typography.labelLarge, maxLines = 1, softWrap = false)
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
                        .weight(1.15f)
                        .height(46.dp)
                ) {
                    Text("转入心愿卡", style = MaterialTheme.typography.labelLarge, maxLines = 1, softWrap = false)
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(17.dp))
                }
            }
        }
    }
}

/**
 * Enclosed Section 2 panel clearly isolating 自律行为 from both the top Vault Card and the bottom Ledger.
 */
@Composable
private fun DisciplineHabitsSectionCard(
    habits: List<DisciplineHabit>,
    onCreateHabitClick: () -> Unit,
    onCheckInClick: (DisciplineHabit) -> Unit,
    onEditClick: (DisciplineHabit) -> Unit,
    onDeleteClick: (DisciplineHabit) -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(20.dp)
    Surface(
        shape = shape,
        color = Color.Transparent,
        border = BorderStroke(1.dp, DisciplineViolet.copy(alpha = 0.45f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF1F1A36),
                            CardGameColors.CardSurface
                        )
                    )
                )
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.5.dp)
                                .height(30.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(DisciplineViolet)
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "自律行为",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = CardGameColors.IvoryText
                                )
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = DisciplineViolet.copy(alpha = 0.18f),
                                    border = BorderStroke(0.8.dp, DisciplineViolet.copy(alpha = 0.5f))
                                ) {
                                    Text(
                                        text = "${habits.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = DisciplineVioletBright,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            Text(
                                text = "打卡赢自律值，随时 1:1 兑换奖池奖金",
                                style = MaterialTheme.typography.labelSmall,
                                color = CardGameColors.SlateText
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onCreateHabitClick,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, DisciplineViolet.copy(alpha = 0.7f)),
                        contentPadding = PaddingValues(horizontal = 11.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = null,
                            tint = DisciplineVioletBright,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = "新增行为",
                            style = MaterialTheme.typography.labelLarge,
                            color = DisciplineVioletBright,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                HorizontalDivider(color = DisciplineViolet.copy(alpha = 0.18f))

                if (habits.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(CardGameColors.CardInnerWell.copy(alpha = 0.75f))
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "还没有自律行为",
                            style = MaterialTheme.typography.titleSmall,
                            color = CardGameColors.IvoryText
                        )
                        Text(
                            text = "例如：添加「健身」（每次 +10 点）或「每天学习2小时视频剪辑」（每次 +10 点），坚持打卡即可累积自律值。",
                            style = MaterialTheme.typography.bodyMedium,
                            color = CardGameColors.SlateText
                        )
                        Button(
                            onClick = onCreateHabitClick,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = DisciplineViolet,
                                contentColor = DisciplineVioletInk
                            )
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("创建第一个自律行为", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        habits.forEach { habit ->
                            DisciplineHabitNestedRow(
                                habit = habit,
                                onCheckInClick = { onCheckInClick(habit) },
                                onEditClick = { onEditClick(habit) },
                                onDeleteClick = { onDeleteClick(habit) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DisciplineHabitNestedRow(
    habit: DisciplineHabit,
    onCheckInClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CardGameColors.CardInnerWell,
        border = BorderStroke(0.8.dp, CardGameColors.FrameHairline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = habit.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = CardGameColors.IvoryText,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = DisciplineViolet.copy(alpha = 0.16f),
                        border = BorderStroke(0.8.dp, DisciplineViolet.copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = "+${habit.pointsPerLog} 点/次",
                            style = MaterialTheme.typography.labelSmall,
                            color = DisciplineVioletBright,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = if (habit.checkInCount > 0) {
                        "已打卡 ${habit.checkInCount} 次 · 累计 +${habit.totalPointsEarned} 点"
                    } else {
                        "尚未打卡 · 可兑 ${MoneyUtils.formatCents(DisciplineRules.pointsToCents(habit.pointsPerLog))}"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = CardGameColors.SlateText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                IconButton(
                    onClick = onEditClick,
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "编辑自律行为",
                        tint = CardGameColors.SlateText,
                        modifier = Modifier.size(16.dp)
                    )
                }
                IconButton(
                    onClick = onDeleteClick,
                    modifier = Modifier.size(30.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Delete,
                        contentDescription = "移除自律行为",
                        tint = CardGameColors.MutedText,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(Modifier.width(2.dp))
                Button(
                    onClick = onCheckInClick,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DisciplineViolet,
                        contentColor = DisciplineVioletInk
                    ),
                    contentPadding = PaddingValues(horizontal = 11.dp, vertical = 7.dp)
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(3.dp))
                    Text("打卡", style = MaterialTheme.typography.labelLarge, maxLines = 1, softWrap = false)
                }
            }
        }
    }
}

@Composable
private fun PoolLedgerSwitcher(
    activeTab: PoolLedgerTab,
    cashCount: Int,
    disciplineCount: Int,
    onSelectTab: (PoolLedgerTab) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CardGameColors.CardInnerWell,
        border = BorderStroke(1.dp, CardGameColors.FrameHairline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            LedgerTabPill(
                label = "奖池流水 ($cashCount)",
                selected = activeTab == PoolLedgerTab.CASH,
                accentColor = CardGameColors.SovereignGold,
                onClick = { onSelectTab(PoolLedgerTab.CASH) },
                modifier = Modifier.weight(1f)
            )
            LedgerTabPill(
                label = "自律值记录 ($disciplineCount)",
                selected = activeTab == PoolLedgerTab.DISCIPLINE,
                accentColor = DisciplineViolet,
                onClick = { onSelectTab(PoolLedgerTab.DISCIPLINE) },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun LedgerTabPill(
    label: String,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) accentColor.copy(alpha = 0.18f) else Color.Transparent,
        border = if (selected) BorderStroke(1.dp, accentColor.copy(alpha = 0.7f)) else null,
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) accentColor else CardGameColors.MutedText,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 9.dp)
        )
    }
}

@Composable
private fun EmptyPrizePoolCard(onAddClick: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = CardGameColors.CardSurface,
        border = BorderStroke(1.dp, CardGameColors.FrameHairline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PrizePoolVaultIcon(tint = CardGameColors.SovereignGold, size = 34.dp)
            Text(
                text = "奖池流水目前为空",
                style = MaterialTheme.typography.titleLarge,
                color = CardGameColors.IvoryText
            )
            Text(
                text = "克制省下的钱、自律值 1:1 兑换的奖金、以及删卡或转移溢出的蓄能，都会汇总在这里供你自由分配。",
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
                Text("记下第一笔克制蓄能", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun EmptyDisciplineLedgerCard(
    hasHabits: Boolean,
    onCreateHabitClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = CardGameColors.CardSurface,
        border = BorderStroke(1.dp, CardGameColors.FrameHairline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "暂无自律值打卡与兑换流水",
                style = MaterialTheme.typography.titleMedium,
                color = CardGameColors.IvoryText
            )
            Text(
                text = if (hasHabits) {
                    "点击上方任意自律行为右侧的「打卡」按钮，即可立刻累积自律值。"
                } else {
                    "先在上方创建一个属于你的自律行为，每次完成打卡就能赢取自律值并 1:1 兑换奖金。"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = CardGameColors.SlateText,
                textAlign = TextAlign.Center
            )
            if (!hasHabits) {
                Button(
                    onClick = onCreateHabitClick,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DisciplineViolet,
                        contentColor = DisciplineVioletInk
                    )
                ) {
                    Text("去创建自律行为", style = MaterialTheme.typography.labelLarge)
                }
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

@Composable
private fun DisciplineLedgerRow(
    entry: DisciplineLedgerEntry,
    canRevoke: Boolean,
    onRevokeClick: () -> Unit
) {
    val isEarn = entry.isEarn
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CardGameColors.CardSurface,
        border = BorderStroke(
            width = 1.dp,
            color = if (isEarn) CardGameColors.FrameHairline else CardGameColors.SovereignGold.copy(alpha = 0.35f)
        ),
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
                    text = entry.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = CardGameColors.IvoryText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isEarn) {
                        "${entry.recordDate} · 自律打卡"
                    } else {
                        "${entry.recordDate} · 1:1 兑入奖池 +${MoneyUtils.formatCents(DisciplineRules.pointsToCents(-entry.pointsDelta))}"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = CardGameColors.MutedText
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = if (isEarn) "+${entry.pointsDelta} 点" else "${entry.pointsDelta} 点",
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isEarn) DisciplineVioletBright else CardGameColors.SovereignGold
                )
                when {
                    isEarn && canRevoke -> {
                        IconButton(
                            onClick = onRevokeClick,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "撤销此条打卡记录",
                                tint = CardGameColors.MutedText,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    isEarn -> {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = CardGameColors.CardInnerWell,
                            border = BorderStroke(0.8.dp, CardGameColors.FrameHairline)
                        ) {
                            Text(
                                text = "已兑",
                                style = MaterialTheme.typography.labelSmall,
                                color = CardGameColors.MutedText,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                    }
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
