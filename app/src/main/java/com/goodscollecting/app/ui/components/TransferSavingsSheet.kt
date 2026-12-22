package com.goodscollecting.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.goodscollecting.app.model.MoneyUtils
import com.goodscollecting.app.model.SavingEntry
import com.goodscollecting.app.model.TransferPlanner
import com.goodscollecting.app.model.WishCard
import com.goodscollecting.app.ui.theme.CardGameColors

private sealed interface TransferDestination {
    data class Existing(val card: WishCard) : TransferDestination
    data object CreateNew : TransferDestination
}

/**
 * Sheet for migrating saved money & records from an abandoned wish card into another existing wish
 * or directly into a newly forged wish card.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransferSavingsSheet(
    sourceCard: WishCard,
    sourceRecords: List<SavingEntry>,
    candidateTargets: List<WishCard>,
    onDismiss: () -> Unit,
    onTransferToExisting: (toWishId: Long, recordIds: List<Long>, deleteSourceIfEmpty: Boolean) -> Unit,
    onProceedToCreateNew: (recordIds: List<Long>, movedAmountCents: Long, deleteSourceIfEmpty: Boolean) -> Unit
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )

    var selectedRecordIds by remember(sourceCard.id, sourceRecords) {
        mutableStateOf(sourceRecords.map { it.id }.toSet())
    }
    var expandRecordPicker by remember { mutableStateOf(false) }
    var destination by remember(sourceCard.id, candidateTargets) {
        val initial: TransferDestination = candidateTargets.firstOrNull()
            ?.let { TransferDestination.Existing(it) }
            ?: TransferDestination.CreateNew
        mutableStateOf(initial)
    }
    var deleteSourceAfterTransfer by remember(sourceCard.id) { mutableStateOf(true) }

    val selectedTargetCard = (destination as? TransferDestination.Existing)?.card
    val preview = remember(sourceRecords, selectedRecordIds, selectedTargetCard) {
        TransferPlanner.computePreview(
            sourceRecords = sourceRecords,
            selectedRecordIds = selectedRecordIds,
            targetCard = selectedTargetCard
        )
    }
    val effectiveDeleteSource = deleteSourceAfterTransfer && preview.canDeleteSourceWish

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CardGameColors.CardSurface,
        contentColor = CardGameColors.IvoryText,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "转移已攒金额与记录",
                    style = MaterialTheme.typography.headlineMedium,
                    color = CardGameColors.IvoryText
                )
                Text(
                    text = "换了新心愿也不浪费之前的克制成果，金额与流水日期将原样迁入目标藏品",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CardGameColors.SlateText
                )
            }

            // Source card summary + optional per-record picker
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CardGameColors.CardInnerWell,
                border = BorderStroke(1.dp, CardGameColors.EmeraldEnergy.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "转出心愿：${sourceCard.title}",
                                style = MaterialTheme.typography.labelMedium,
                                color = CardGameColors.SlateText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${MoneyUtils.formatCents(preview.selectedAmountCents)}（已选 ${preview.selectedCount} / ${sourceRecords.size} 笔）",
                                style = MaterialTheme.typography.titleMedium,
                                color = CardGameColors.EmeraldEnergy
                            )
                        }
                        if (sourceRecords.size > 1) {
                            TextButton(onClick = { expandRecordPicker = !expandRecordPicker }) {
                                Text(
                                    text = if (expandRecordPicker) "收起勾选" else "按条筛选",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CardGameColors.SovereignGold
                                )
                            }
                        }
                    }

                    if (expandRecordPicker) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "勾选需要转出的克制记录",
                                style = MaterialTheme.typography.labelSmall,
                                color = CardGameColors.MutedText
                            )
                            TextButton(
                                onClick = {
                                    selectedRecordIds = if (selectedRecordIds.size == sourceRecords.size) {
                                        emptySet()
                                    } else {
                                        sourceRecords.map { it.id }.toSet()
                                    }
                                }
                            ) {
                                Text(
                                    text = if (selectedRecordIds.size == sourceRecords.size) "取消全选" else "全选全部",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CardGameColors.SovereignGoldBright
                                )
                            }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 200.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            sourceRecords.forEach { entry ->
                                val checked = entry.id in selectedRecordIds
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            selectedRecordIds = if (checked) {
                                                selectedRecordIds - entry.id
                                            } else {
                                                selectedRecordIds + entry.id
                                            }
                                        }
                                        .padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = { isChecked ->
                                            selectedRecordIds = if (isChecked) {
                                                selectedRecordIds + entry.id
                                            } else {
                                                selectedRecordIds - entry.id
                                            }
                                        },
                                        colors = CheckboxDefaults.colors(
                                            checkedColor = CardGameColors.EmeraldEnergy,
                                            uncheckedColor = CardGameColors.MutedText,
                                            checkmarkColor = Color(0xFF042216)
                                        )
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = entry.source,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = CardGameColors.IvoryText,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = entry.recordDate,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = CardGameColors.MutedText
                                        )
                                    }
                                    Text(
                                        text = "+${MoneyUtils.formatCents(entry.amountCents)}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (checked) CardGameColors.EmeraldEnergy else CardGameColors.MutedText
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Target selection section
            Text(
                text = "选择承接蓄能的目标心愿卡",
                style = MaterialTheme.typography.labelMedium,
                color = CardGameColors.SlateText
            )

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                candidateTargets.forEach { target ->
                    val isSelected = (destination as? TransferDestination.Existing)?.card?.id == target.id
                    val cardPreview = remember(sourceRecords, selectedRecordIds, target) {
                        TransferPlanner.computePreview(sourceRecords, selectedRecordIds, target)
                    }
                    TransferTargetCardRow(
                        target = target,
                        toTargetCents = cardPreview.toTargetAmountCents,
                        overflowToPoolCents = cardPreview.overflowToPoolCents,
                        afterSavedCents = cardPreview.targetAfterSavedCents ?: target.savedCents,
                        afterPercent = cardPreview.targetAfterProgressPercent ?: target.progressPercentInt,
                        becomesReady = cardPreview.targetBecomesReady,
                        selected = isSelected,
                        onClick = { destination = TransferDestination.Existing(target) }
                    )
                }

                // Option: Forge a brand-new wish card and transfer immediately
                val isCreateSelected = destination is TransferDestination.CreateNew
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isCreateSelected) Color(0xFF33260C) else CardGameColors.CardInnerWell,
                    border = BorderStroke(
                        width = if (isCreateSelected) 1.6.dp else 1.dp,
                        color = if (isCreateSelected) CardGameColors.SovereignGold else CardGameColors.FrameHairline
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { destination = TransferDestination.CreateNew }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = CardGameColors.SovereignGold.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, CardGameColors.SovereignGold.copy(alpha = 0.6f)),
                            modifier = Modifier.size(42.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                tint = CardGameColors.SovereignGoldBright,
                                modifier = Modifier.padding(9.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = "铸造新心愿卡并直接承接",
                                style = MaterialTheme.typography.titleMedium,
                                color = CardGameColors.SovereignGoldBright
                            )
                            Text(
                                text = "还没有建新目标？直接创建新藏品卡并把已攒记录转过去",
                                style = MaterialTheme.typography.labelSmall,
                                color = CardGameColors.SlateText
                            )
                        }
                        if (isCreateSelected) {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = "已选中",
                                tint = CardGameColors.SovereignGoldBright,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            if (preview.overflowToPoolCents > 0L && selectedTargetCard != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CardGameColors.SovereignGold.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, CardGameColors.SovereignGold.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (preview.toTargetAmountCents > 0L) {
                            "溢出自动入奖池：「${selectedTargetCard.title}」只需 ${MoneyUtils.formatCents(preview.toTargetAmountCents)} 即满额，多出的 ${MoneyUtils.formatCents(preview.overflowToPoolCents)} 将自动放入奖池。"
                        } else {
                            "「${selectedTargetCard.title}」已满额，所选 ${MoneyUtils.formatCents(preview.overflowToPoolCents)} 将全部放入奖池。"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = CardGameColors.SovereignGoldBright,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            }

            // Toggle: Delete abandoned source card after full transfer
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CardGameColors.CardInnerWell,
                border = BorderStroke(1.dp, CardGameColors.FrameHairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "转出后移除原心愿卡",
                            style = MaterialTheme.typography.titleMedium,
                            color = if (preview.canDeleteSourceWish) CardGameColors.IvoryText else CardGameColors.MutedText
                        )
                        Text(
                            text = if (preview.canDeleteSourceWish) {
                                "原卡「${sourceCard.title}」将不再占牌桌位置"
                            } else {
                                "还有 ${preview.remainingSourceCount} 笔记录未转出，原心愿卡将保留"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = CardGameColors.MutedText
                        )
                    }
                    Switch(
                        checked = effectiveDeleteSource,
                        onCheckedChange = { deleteSourceAfterTransfer = it },
                        enabled = preview.canDeleteSourceWish,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color(0xFF1D1302),
                            checkedTrackColor = CardGameColors.SovereignGold,
                            uncheckedThumbColor = CardGameColors.SlateText,
                            uncheckedTrackColor = CardGameColors.CardSurfaceElevated
                        )
                    )
                }
            }

            Spacer(Modifier.height(2.dp))

            val canConfirm = preview.selectedCount > 0
            Button(
                onClick = {
                    if (!canConfirm) return@Button
                    when (val dest = destination) {
                        is TransferDestination.Existing -> onTransferToExisting(
                            dest.card.id,
                            preview.selectedRecordIds,
                            effectiveDeleteSource
                        )
                        TransferDestination.CreateNew -> onProceedToCreateNew(
                            preview.selectedRecordIds,
                            preview.selectedAmountCents,
                            effectiveDeleteSource
                        )
                    }
                },
                enabled = canConfirm,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CardGameColors.SovereignGold,
                    contentColor = Color(0xFF1D1302),
                    disabledContainerColor = CardGameColors.FrameHairline,
                    disabledContentColor = CardGameColors.MutedText
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                val buttonText = when (val dest = destination) {
                    is TransferDestination.Existing -> {
                        if (!canConfirm) {
                            "请至少勾选 1 条记录"
                        } else if (preview.overflowToPoolCents > 0L) {
                            if (preview.toTargetAmountCents > 0L) {
                                "转入 ${MoneyUtils.formatCents(preview.toTargetAmountCents)} · 多出 ${MoneyUtils.formatCents(preview.overflowToPoolCents)} 入奖池"
                            } else {
                                "全部 ${MoneyUtils.formatCents(preview.overflowToPoolCents)} 放入奖池"
                            }
                        } else {
                            "确认转入「${dest.card.title}」+${MoneyUtils.formatCents(preview.toTargetAmountCents)}"
                        }
                    }
                    TransferDestination.CreateNew -> {
                        if (canConfirm) {
                            "下一步：铸造新卡并承接 ${MoneyUtils.formatCents(preview.selectedAmountCents)}"
                        } else {
                            "请至少勾选 1 条记录"
                        }
                    }
                }
                Text(
                    text = buttonText,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun TransferTargetCardRow(
    target: WishCard,
    toTargetCents: Long,
    overflowToPoolCents: Long,
    afterSavedCents: Long,
    afterPercent: Int,
    becomesReady: Boolean,
    selected: Boolean,
    onClick: () -> Unit
) {
    val borderColor = when {
        selected -> CardGameColors.SovereignGold
        else -> CardGameColors.FrameHairline
    }
    val bgColor = if (selected) Color(0xFF2B2416) else CardGameColors.CardInnerWell

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        border = BorderStroke(if (selected) 1.6.dp else 1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CardAvatarMedallion(
                emblem = target.emblem,
                iconImagePath = target.iconImagePath,
                rarity = target.rarity,
                size = 44.dp,
                iconSize = 22.dp
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = target.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = CardGameColors.IvoryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "当前 ${MoneyUtils.formatCents(target.savedCents)} / ${MoneyUtils.formatCents(target.targetCents)} · 还差 ${MoneyUtils.formatCents(target.remainingCents)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = CardGameColors.MutedText
                )
                Text(
                    text = when {
                        overflowToPoolCents > 0L && toTargetCents > 0L ->
                            "★ 转入 ${MoneyUtils.formatCents(toTargetCents)} 满额 · 多出 ${MoneyUtils.formatCents(overflowToPoolCents)} 入奖池"
                        overflowToPoolCents > 0L ->
                            "目标已满额 · 全部 ${MoneyUtils.formatCents(overflowToPoolCents)} 入奖池"
                        becomesReady ->
                            "★ 转入后 ${MoneyUtils.formatCents(afterSavedCents)} · 满额可破封结算"
                        else ->
                            "转入后 ${MoneyUtils.formatCents(afterSavedCents)} ($afterPercent%)"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (becomesReady || overflowToPoolCents > 0L) CardGameColors.SovereignGoldBright else CardGameColors.EmeraldEnergy
                )
            }

            if (selected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "已选中",
                    tint = CardGameColors.SovereignGoldBright,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
