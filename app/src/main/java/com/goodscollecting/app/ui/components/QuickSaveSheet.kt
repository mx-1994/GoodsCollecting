package com.goodscollecting.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import com.goodscollecting.app.model.MoneyUtils
import com.goodscollecting.app.model.WishCard
import com.goodscollecting.app.ui.theme.CardGameColors

/**
 * Focused, zero-preset saving entry sheet:
 * User inputs amount saved (exact to cents), source, and date (YYYY-MM-DD only).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickSaveSheet(
    targetCard: WishCard? = null,
    poolBalanceCents: Long = 0L,
    onDismiss: () -> Unit,
    onSubmit: (amountCents: Long, source: String, recordDate: String) -> Unit
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
    val haptic = LocalHapticFeedback.current

    var amountInput by remember { mutableStateOf("") }
    var sourceInput by remember { mutableStateOf("") }
    var recordDate by remember { mutableStateOf(DateUtils.todayIso()) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val parsedCents = MoneyUtils.parsePositiveYuanToCents(amountInput)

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
            // Header banner showing target card or Prize Pool context
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CardGameColors.CardInnerWell,
                border = BorderStroke(
                    width = 1.dp,
                    color = targetCard?.rarity?.borderPrimary?.copy(alpha = 0.55f)
                        ?: CardGameColors.SovereignGold.copy(alpha = 0.65f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (targetCard != null) "为心愿卡蓄能" else "存入自律奖池（独立记录）",
                            style = MaterialTheme.typography.labelSmall,
                            color = targetCard?.rarity?.borderHighlight ?: CardGameColors.SovereignGold
                        )
                        Text(
                            text = targetCard?.title ?: "暂存克制金额，随时转入心愿卡",
                            style = MaterialTheme.typography.titleMedium,
                            color = CardGameColors.IvoryText
                        )
                    }
                    Text(
                        text = when {
                            targetCard == null -> "池内 ${MoneyUtils.formatCents(poolBalanceCents)}"
                            targetCard.remainingCents > 0L -> "还差 ${MoneyUtils.formatCents(targetCard.remainingCents)}"
                            else -> "已达目标"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = CardGameColors.SovereignGold
                    )
                }
            }

            // Amount input (exact to cents)
            OutlinedTextField(
                value = amountInput,
                onValueChange = { raw ->
                    amountInput = MoneyUtils.sanitizeYuanInput(raw)
                    errorMessage = null
                },
                label = { Text("省下金额（精确到分）") },
                placeholder = { Text("例如 20.00 或 18.50") },
                prefix = {
                    Text(
                        text = "¥ ",
                        style = MaterialTheme.typography.titleMedium,
                        color = CardGameColors.EmeraldEnergy
                    )
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Next
                ),
                colors = cardGameTextFieldColors(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // Source input
            OutlinedTextField(
                value = sourceInput,
                onValueChange = {
                    sourceInput = it.take(40)
                    errorMessage = null
                },
                label = { Text("省钱来源") },
                placeholder = { Text("例如：忍住没喝奶茶、改坐地铁") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                colors = cardGameTextFieldColors(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // Date-only picker (YYYY-MM-DD)
            DatePickerField(
                label = "记录日期（年月日）",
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
                    val cents = MoneyUtils.parsePositiveYuanToCents(amountInput)
                    val src = sourceInput.trim()
                    when {
                        cents == null -> errorMessage = "请输入大于 0 的有效金额（最多两位小数）"
                        src.isEmpty() -> errorMessage = "请输入这笔省钱的来源"
                        else -> {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onSubmit(cents, src, recordDate)
                        }
                    }
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CardGameColors.EmeraldEnergy,
                    contentColor = Color(0xFF042216)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text(
                    text = if (parsedCents != null) {
                        if (targetCard != null) {
                            "确认蓄能 +${MoneyUtils.formatCents(parsedCents)}"
                        } else {
                            "确认存入奖池 +${MoneyUtils.formatCents(parsedCents)}"
                        }
                    } else {
                        if (targetCard != null) "确认蓄能入账" else "确认存入奖池"
                    },
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }
}

@Composable
fun cardGameTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = CardGameColors.IvoryText,
    unfocusedTextColor = CardGameColors.IvoryText,
    focusedContainerColor = CardGameColors.CardInnerWell,
    unfocusedContainerColor = CardGameColors.CardInnerWell,
    focusedBorderColor = CardGameColors.SovereignGold,
    unfocusedBorderColor = CardGameColors.FrameHairline,
    focusedLabelColor = CardGameColors.SovereignGold,
    unfocusedLabelColor = CardGameColors.SlateText,
    focusedPlaceholderColor = CardGameColors.MutedText,
    unfocusedPlaceholderColor = CardGameColors.MutedText,
    cursorColor = CardGameColors.SovereignGold
)
