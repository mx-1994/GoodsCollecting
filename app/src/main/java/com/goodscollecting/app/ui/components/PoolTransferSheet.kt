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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.goodscollecting.app.model.MoneyUtils
import com.goodscollecting.app.model.SavingEntry
import com.goodscollecting.app.model.WishCard
import com.goodscollecting.app.ui.theme.CardGameColors

private enum class PoolTransferMode {
    BY_RECORDS,
    BY_AMOUNT
}

private sealed interface PoolDestination {
    data class Existing(val card: WishCard) : PoolDestination
    data object CreateNew : PoolDestination
}

/**
 * Sheet for transferring accumulated Prize Pool funds into an existing wish card or a newly forged card.
 * Supports both per-record selection and exact-cent custom amount (FIFO consumption).
 * Any amount exceeding target's remaining needed amount stays cleanly in the Prize Pool.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PoolTransferSheet(
    poolRecords: List<SavingEntry>,
    activeWishes: List<WishCard>,
    onDismiss: () -> Unit,
    onTransferToExisting: (toWishId: Long, recordIds: List<Long>?, maxAmountCents: Long?) -> Unit,
    onProceedToCreateNew: (recordIds: List<Long>?, maxAmountCents: Long?, displayAmountCents: Long) -> Unit
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )

    val poolTotalCents = remember(poolRecords) { poolRecords.sumOf { it.amountCents } }
    val eligibleWishes = remember(activeWishes) { activeWishes.filter { !it.isCompleted && it.remainingCents > 0L } }

    var mode by remember { mutableStateOf(PoolTransferMode.BY_RECORDS) }
    var selectedRecordIds by remember(poolRecords) {
        mutableStateOf(poolRecords.map { it.id }.toSet())
    }
    var expandRecords by remember { mutableStateOf(false) }
    var customAmountInput by remember(poolTotalCents) {
        mutableStateOf(MoneyUtils.centsToEditableString(poolTotalCents))
    }
    var destination by remember(eligibleWishes) {
        val initial: PoolDestination = eligibleWishes.firstOrNull()
            ?.let { PoolDestination.Existing(it) }
            ?: PoolDestination.CreateNew
        mutableStateOf(initial)
    }

    val selectedRecordsCents = remember(poolRecords, selectedRecordIds) {
        poolRecords.filter { it.id in selectedRecordIds }.sumOf { it.amountCents }
    }
    val parsedCustomCents = MoneyUtils.parsePositiveYuanToCents(customAmountInput)
    val customAmountValid = parsedCustomCents != null && parsedCustomCents <= poolTotalCents

    val requestedAmountCents: Long = when (mode) {
        PoolTransferMode.BY_RECORDS -> selectedRecordsCents
        PoolTransferMode.BY_AMOUNT -> if (customAmountValid) parsedCustomCents!! else 0L
    }

    val selectedExisting = (destination as? PoolDestination.Existing)?.card
    val effectiveToTargetCents = if (selectedExisting != null) {
        minOf(requestedAmountCents, selectedExisting.remainingCents)
    } else {
        requestedAmountCents
    }
    val stayInPoolCents = (requestedAmountCents - effectiveToTargetCents).coerceAtLeast(0L)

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
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "从奖池转入心愿卡",
                    style = MaterialTheme.typography.headlineMedium,
                    color = CardGameColors.IvoryText
                )
                Text(
                    text = "当前奖池余额 ${MoneyUtils.formatCents(poolTotalCents)}（${poolRecords.size} 笔记录），超出目标所需的部分会自动留存奖池",
                    style = MaterialTheme.typography.bodyMedium,
                    color = CardGameColors.SlateText
                )
            }

            // Mode switch: By Records vs By Custom Amount
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ModePill(
                    label = "按记录转出",
                    selected = mode == PoolTransferMode.BY_RECORDS,
                    onClick = { mode = PoolTransferMode.BY_RECORDS },
                    modifier = Modifier.weight(1f)
                )
                ModePill(
                    label = "指定金额转出",
                    selected = mode == PoolTransferMode.BY_AMOUNT,
                    onClick = { mode = PoolTransferMode.BY_AMOUNT },
                    modifier = Modifier.weight(1f)
                )
            }

            if (mode == PoolTransferMode.BY_RECORDS) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = CardGameColors.CardInnerWell,
                    border = BorderStroke(1.dp, CardGameColors.SovereignGold.copy(alpha = 0.45f)),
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
                                    text = "已选奖池记录",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CardGameColors.SlateText
                                )
                                Text(
                                    text = "${MoneyUtils.formatCents(selectedRecordsCents)}（${selectedRecordIds.size} / ${poolRecords.size} 笔）",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = CardGameColors.SovereignGoldBright
                                )
                            }
                            if (poolRecords.size > 1) {
                                TextButton(onClick = { expandRecords = !expandRecords }) {
                                    Text(
                                        text = if (expandRecords) "收起勾选" else "按条筛选",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = CardGameColors.SovereignGold
                                    )
                                }
                            }
                        }

                        if (expandRecords) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "勾选要调拨的奖池记录",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CardGameColors.MutedText
                                )
                                TextButton(
                                    onClick = {
                                        selectedRecordIds = if (selectedRecordIds.size == poolRecords.size) {
                                            emptySet()
                                        } else {
                                            poolRecords.map { it.id }.toSet()
                                        }
                                    }
                                ) {
                                    Text(
                                        text = if (selectedRecordIds.size == poolRecords.size) "取消全选" else "全选全部",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CardGameColors.SovereignGoldBright
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 180.dp)
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                poolRecords.forEach { entry ->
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
                                                checkedColor = CardGameColors.SovereignGold,
                                                uncheckedColor = CardGameColors.MutedText,
                                                checkmarkColor = Color(0xFF1D1302)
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
                                            color = if (checked) CardGameColors.SovereignGoldBright else CardGameColors.MutedText
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = customAmountInput,
                        onValueChange = { raw -> customAmountInput = MoneyUtils.sanitizeYuanInput(raw) },
                        label = { Text("指定转出金额（精确到分）") },
                        placeholder = { Text("最多可转 ${MoneyUtils.centsToEditableString(poolTotalCents)}") },
                        prefix = {
                            Text(
                                text = "¥ ",
                                style = MaterialTheme.typography.titleMedium,
                                color = CardGameColors.SovereignGold
                            )
                        },
                        trailingIcon = {
                            TextButton(
                                onClick = {
                                    val targetCap = selectedExisting?.remainingCents?.let { minOf(it, poolTotalCents) }
                                        ?: poolTotalCents
                                    customAmountInput = MoneyUtils.centsToEditableString(targetCap)
                                }
                            ) {
                                Text(
                                    text = if (selectedExisting != null) "补满目标" else "全部",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = CardGameColors.SovereignGoldBright
                                )
                            }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = KeyboardType.Decimal,
                            imeAction = ImeAction.Done
                        ),
                        colors = cardGameTextFieldColors(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (!customAmountValid) {
                        Text(
                            text = "请输入大于 0 且不超过奖池余额（${MoneyUtils.formatCents(poolTotalCents)}）的金额",
                            style = MaterialTheme.typography.labelSmall,
                            color = CardGameColors.CrimsonDanger
                        )
                    }
                }
            }

            Text(
                text = "选择承接的心愿卡",
                style = MaterialTheme.typography.labelMedium,
                color = CardGameColors.SlateText
            )

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                eligibleWishes.forEach { target ->
                    val isSelected = (destination as? PoolDestination.Existing)?.card?.id == target.id
                    val toCard = minOf(requestedAmountCents, target.remainingCents)
                    val leftover = (requestedAmountCents - toCard).coerceAtLeast(0L)
                    val afterSaved = target.savedCents + toCard
                    val afterPct = if (target.targetCents > 0L) ((afterSaved * 100L) / target.targetCents).toInt() else 0
                    val ready = target.targetCents > 0L && afterSaved >= target.targetCents

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSelected) Color(0xFF2B2416) else CardGameColors.CardInnerWell,
                        border = BorderStroke(
                            width = if (isSelected) 1.6.dp else 1.dp,
                            color = if (isSelected) CardGameColors.SovereignGold else CardGameColors.FrameHairline
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { destination = PoolDestination.Existing(target) }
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
                                        leftover > 0L -> "★ 转入 ${MoneyUtils.formatCents(toCard)} 满额 · 多出 ${MoneyUtils.formatCents(leftover)} 留存奖池"
                                        ready -> "★ 转入后 ${MoneyUtils.formatCents(afterSaved)} · 满额可破封结算"
                                        else -> "转入后 ${MoneyUtils.formatCents(afterSaved)} ($afterPct%)"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (ready) CardGameColors.SovereignGoldBright else CardGameColors.EmeraldEnergy
                                )
                            }
                            if (isSelected) {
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

                // Forge a new wish card directly funded by Prize Pool
                val isCreateSelected = destination is PoolDestination.CreateNew
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (isCreateSelected) Color(0xFF33260C) else CardGameColors.CardInnerWell,
                    border = BorderStroke(
                        width = if (isCreateSelected) 1.6.dp else 1.dp,
                        color = if (isCreateSelected) CardGameColors.SovereignGold else CardGameColors.FrameHairline
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { destination = PoolDestination.CreateNew }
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
                                text = "铸造新心愿卡并注入奖池金额",
                                style = MaterialTheme.typography.titleMedium,
                                color = CardGameColors.SovereignGoldBright
                            )
                            Text(
                                text = "新建心愿后立即把奖池金额注入新卡，多余部分留存奖池",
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

            if (stayInPoolCents > 0L && selectedExisting != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CardGameColors.SovereignGold.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, CardGameColors.SovereignGold.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "提示：目标卡仅需 ${MoneyUtils.formatCents(effectiveToTargetCents)} 即满额，超出部分 ${MoneyUtils.formatCents(stayInPoolCents)} 将保留在奖池中。",
                        style = MaterialTheme.typography.labelMedium,
                        color = CardGameColors.SovereignGoldBright,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
            }

            Spacer(Modifier.height(2.dp))

            val canConfirm = requestedAmountCents > 0L &&
                (mode == PoolTransferMode.BY_RECORDS || customAmountValid)
            Button(
                onClick = {
                    if (!canConfirm) return@Button
                    val recIds = if (mode == PoolTransferMode.BY_RECORDS) selectedRecordIds.toList() else null
                    val maxAmt = if (mode == PoolTransferMode.BY_AMOUNT) parsedCustomCents else null
                    when (val dest = destination) {
                        is PoolDestination.Existing -> onTransferToExisting(dest.card.id, recIds, maxAmt)
                        PoolDestination.CreateNew -> onProceedToCreateNew(recIds, maxAmt, requestedAmountCents)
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
                val label = when (val dest = destination) {
                    is PoolDestination.Existing -> if (canConfirm) {
                        "转入「${dest.card.title}」+${MoneyUtils.formatCents(effectiveToTargetCents)}"
                    } else {
                        "请选择有效记录或金额"
                    }
                    PoolDestination.CreateNew -> if (canConfirm) {
                        "下一步：铸造新卡并注入 ${MoneyUtils.formatCents(requestedAmountCents)}"
                    } else {
                        "请选择有效记录或金额"
                    }
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun ModePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) CardGameColors.SovereignGold.copy(alpha = 0.2f) else CardGameColors.CardInnerWell,
        border = BorderStroke(
            width = if (selected) 1.4.dp else 1.dp,
            color = if (selected) CardGameColors.SovereignGold else CardGameColors.FrameHairline
        ),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) CardGameColors.SovereignGoldBright else CardGameColors.SlateText,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}
