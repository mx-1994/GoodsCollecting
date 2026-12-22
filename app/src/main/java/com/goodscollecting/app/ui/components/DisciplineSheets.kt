package com.goodscollecting.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.goodscollecting.app.model.DateUtils
import com.goodscollecting.app.model.DisciplineHabit
import com.goodscollecting.app.model.DisciplineRules
import com.goodscollecting.app.model.MoneyUtils
import com.goodscollecting.app.ui.theme.CardGameColors

val DisciplineViolet = Color(0xFFB97CFF)
val DisciplineVioletBright = Color(0xFFD8B8FF)
val DisciplineVioletInk = Color(0xFF1E0B38)

/**
 * Bottom sheet for creating or editing a custom discipline behavior
 * (e.g. "健身" -> 10 points/log, "每天学习2小时视频剪辑" -> 10 points/log).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DisciplineHabitEditorSheet(
    editingHabit: DisciplineHabit? = null,
    onDismiss: () -> Unit,
    onSave: (title: String, pointsPerLog: Long) -> Unit
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )

    var titleInput by remember(editingHabit?.id) { mutableStateOf(editingHabit?.title ?: "") }
    var pointsInput by remember(editingHabit?.id) {
        mutableStateOf(editingHabit?.pointsPerLog?.toString() ?: "10")
    }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val parsedPoints = DisciplineRules.parsePositivePoints(pointsInput)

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
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CardGameColors.CardInnerWell,
                border = BorderStroke(1.dp, DisciplineViolet.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = if (editingHabit == null) "新增自定义自律行为" else "编辑自律行为",
                        style = MaterialTheme.typography.titleMedium,
                        color = DisciplineVioletBright
                    )
                    Text(
                        text = "每次完成自律行为打卡即可获得对应自律值，自律值可随时 1:1 兑换为奖池奖金（1 点 = ¥1.00）。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CardGameColors.SlateText
                    )
                }
            }

            OutlinedTextField(
                value = titleInput,
                onValueChange = {
                    titleInput = it.take(40)
                    errorMessage = null
                },
                label = { Text("自律行为名称") },
                placeholder = { Text("例如：健身、每天学习2小时视频剪辑") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                colors = cardGameTextFieldColors(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = pointsInput,
                onValueChange = { raw ->
                    pointsInput = DisciplineRules.sanitizePointsInput(raw)
                    errorMessage = null
                },
                label = { Text("单次打卡奖励自律值（整数）") },
                placeholder = { Text("例如：10") },
                suffix = {
                    Text(
                        text = "点自律值",
                        style = MaterialTheme.typography.labelLarge,
                        color = DisciplineVioletBright
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done
                ),
                colors = cardGameTextFieldColors(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            if (parsedPoints != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = DisciplineViolet.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, DisciplineViolet.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "奖励预览：每打卡 1 次 +$parsedPoints 点自律值 → 可 1:1 兑换 ${MoneyUtils.formatCents(DisciplineRules.pointsToCents(parsedPoints))} 奖池奖金",
                        style = MaterialTheme.typography.labelMedium,
                        color = DisciplineVioletBright,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                    )
                }
            }

            if (errorMessage != null) {
                Text(
                    text = errorMessage!!,
                    style = MaterialTheme.typography.bodyMedium,
                    color = CardGameColors.CrimsonDanger
                )
            }

            Spacer(Modifier.height(2.dp))

            Button(
                onClick = {
                    val trimmedTitle = titleInput.trim()
                    val pts = DisciplineRules.parsePositivePoints(pointsInput)
                    when {
                        trimmedTitle.isEmpty() -> errorMessage = "请输入自律行为名称"
                        pts == null -> errorMessage = "请输入 1 ~ 1,000,000 之间的正整数自律值"
                        else -> onSave(trimmedTitle, pts)
                    }
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = DisciplineViolet,
                    contentColor = DisciplineVioletInk
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text(
                    text = if (editingHabit == null) "创建自律行为" else "保存修改",
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }
}

/**
 * Bottom sheet for logging a check-in for a custom discipline behavior (YYYY-MM-DD date + optional note).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitCheckInSheet(
    habit: DisciplineHabit,
    onDismiss: () -> Unit,
    onConfirm: (note: String?, recordDate: String) -> Unit
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
    val haptic = LocalHapticFeedback.current

    var noteInput by remember(habit.id) { mutableStateOf("") }
    var recordDate by remember(habit.id) { mutableStateOf(DateUtils.todayIso()) }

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
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CardGameColors.CardInnerWell,
                border = BorderStroke(1.dp, DisciplineViolet.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = "自律行为打卡",
                            style = MaterialTheme.typography.labelSmall,
                            color = DisciplineVioletBright
                        )
                        Text(
                            text = habit.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = CardGameColors.IvoryText
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "+${habit.pointsPerLog} 点",
                            style = MaterialTheme.typography.titleLarge,
                            color = DisciplineVioletBright
                        )
                        Text(
                            text = "1:1 等值 ${MoneyUtils.formatCents(DisciplineRules.pointsToCents(habit.pointsPerLog))}",
                            style = MaterialTheme.typography.labelSmall,
                            color = CardGameColors.SovereignGold
                        )
                    }
                }
            }

            DatePickerField(
                label = "打卡日期（年月日）",
                isoDate = recordDate,
                onDateSelected = { recordDate = it }
            )

            OutlinedTextField(
                value = noteInput,
                onValueChange = { noteInput = it.take(40) },
                label = { Text("打卡备注（选填）") },
                placeholder = { Text("例如：力量训练 45 分钟、完成剪辑第 3 课") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                colors = cardGameTextFieldColors(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(2.dp))

            Button(
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onConfirm(noteInput.trim().ifBlank { null }, recordDate)
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = DisciplineViolet,
                    contentColor = DisciplineVioletInk
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text(
                    text = "确认打卡 +${habit.pointsPerLog} 点自律值",
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }
}

/**
 * Bottom sheet for exchanging accumulated Discipline Points 1:1 into Prize Pool cash.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RedeemPointsSheet(
    availablePoints: Long,
    poolBalanceCents: Long,
    onDismiss: () -> Unit,
    onConfirm: (points: Long, recordDate: String) -> Unit
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
    val haptic = LocalHapticFeedback.current

    var pointsInput by remember(availablePoints) {
        mutableStateOf(if (availablePoints > 0L) availablePoints.toString() else "")
    }
    var recordDate by remember { mutableStateOf(DateUtils.todayIso()) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val parsedPoints = DisciplineRules.parsePositivePoints(pointsInput)
    val redeemablePoints = parsedPoints?.takeIf { DisciplineRules.canRedeem(availablePoints, it) }
    val convertedCents = redeemablePoints?.let { DisciplineRules.pointsToCents(it) } ?: 0L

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
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CardGameColors.CardInnerWell,
                border = BorderStroke(1.dp, CardGameColors.SovereignGold.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "自律值 1:1 兑换奖池奖金",
                            style = MaterialTheme.typography.labelSmall,
                            color = CardGameColors.SovereignGold
                        )
                        Text(
                            text = "当前可用 $availablePoints 点自律值",
                            style = MaterialTheme.typography.titleMedium,
                            color = DisciplineVioletBright
                        )
                    }
                    Text(
                        text = "池内 ${MoneyUtils.formatCents(poolBalanceCents)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = CardGameColors.SovereignGoldBright
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = pointsInput,
                    onValueChange = { raw ->
                        pointsInput = DisciplineRules.sanitizePointsInput(raw)
                        errorMessage = null
                    },
                    label = { Text("本次兑换点数（1 点 = ¥1.00）") },
                    placeholder = { Text("最多 $availablePoints") },
                    suffix = {
                        Text(
                            text = "点",
                            style = MaterialTheme.typography.titleMedium,
                            color = DisciplineVioletBright
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done
                    ),
                    colors = cardGameTextFieldColors(),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )

                OutlinedButton(
                    onClick = {
                        pointsInput = availablePoints.toString()
                        errorMessage = null
                    },
                    enabled = availablePoints > 0L,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, CardGameColors.SovereignGold.copy(alpha = 0.6f)),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp)
                ) {
                    Text("全部", color = CardGameColors.SovereignGoldBright, maxLines = 1, softWrap = false)
                }
            }

            if (redeemablePoints != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CardGameColors.SovereignGold.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, CardGameColors.SovereignGold.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "扣除 -$redeemablePoints 点自律值",
                                style = MaterialTheme.typography.labelLarge,
                                color = DisciplineVioletBright
                            )
                            Text(
                                text = "奖池 +${MoneyUtils.formatCents(convertedCents)}",
                                style = MaterialTheme.typography.titleMedium,
                                color = CardGameColors.SovereignGoldBright
                            )
                        }
                        Text(
                            text = "兑换后剩余 ${availablePoints - redeemablePoints} 点 · 奖池新余额 ${MoneyUtils.formatCents(poolBalanceCents + convertedCents)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = CardGameColors.SlateText
                        )
                    }
                }
            }

            DatePickerField(
                label = "兑换日期（年月日）",
                isoDate = recordDate,
                onDateSelected = { recordDate = it }
            )

            if (errorMessage != null) {
                Text(
                    text = errorMessage!!,
                    style = MaterialTheme.typography.bodyMedium,
                    color = CardGameColors.CrimsonDanger
                )
            }

            Spacer(Modifier.height(2.dp))

            Button(
                onClick = {
                    val pts = DisciplineRules.parsePositivePoints(pointsInput)
                    when {
                        pts == null -> errorMessage = "请输入大于 0 的整数自律值"
                        !DisciplineRules.canRedeem(availablePoints, pts) -> {
                            errorMessage = "超出当前可用自律值（最多可兑 $availablePoints 点）"
                        }
                        else -> {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onConfirm(pts, recordDate)
                        }
                    }
                },
                enabled = availablePoints > 0L,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CardGameColors.SovereignGold,
                    contentColor = Color(0xFF1D1302),
                    disabledContainerColor = CardGameColors.CardInnerWell,
                    disabledContentColor = CardGameColors.MutedText
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text(
                    text = if (redeemablePoints != null) {
                        "确认 1:1 兑换 +${MoneyUtils.formatCents(convertedCents)} 入奖池"
                    } else {
                        "确认兑换入奖池"
                    },
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }
}
