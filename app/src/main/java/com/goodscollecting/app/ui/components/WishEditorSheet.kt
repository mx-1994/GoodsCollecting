package com.goodscollecting.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.goodscollecting.app.model.CardEmblem
import com.goodscollecting.app.model.CardEmblemIcon
import com.goodscollecting.app.model.CardRarity
import com.goodscollecting.app.model.DateUtils
import com.goodscollecting.app.model.MoneyUtils
import com.goodscollecting.app.model.SharedWishDraft
import com.goodscollecting.app.model.WishCard
import com.goodscollecting.app.ui.theme.CardGameColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WishEditorSheet(
    editingCard: WishCard? = null,
    sharedDraft: SharedWishDraft? = null,
    onDismiss: () -> Unit,
    onSave: (title: String, url: String?, targetCents: Long, emblem: CardEmblem, createdDate: String) -> Unit
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )

    var title by remember(editingCard, sharedDraft) {
        mutableStateOf(editingCard?.title ?: sharedDraft?.title.orEmpty())
    }
    var targetInput by remember(editingCard, sharedDraft) {
        val initialCents = editingCard?.targetCents ?: sharedDraft?.targetCents
        mutableStateOf(initialCents?.let { MoneyUtils.centsToEditableString(it) }.orEmpty())
    }
    var url by remember(editingCard, sharedDraft) {
        mutableStateOf(editingCard?.url ?: sharedDraft?.url.orEmpty())
    }
    var selectedEmblem by remember(editingCard) {
        mutableStateOf(editingCard?.emblem ?: CardEmblem.CROWN)
    }
    var createdDate by remember(editingCard) {
        mutableStateOf(editingCard?.createdDate ?: DateUtils.todayIso())
    }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val previewCents = MoneyUtils.parsePositiveYuanToCents(targetInput) ?: 0L
    val previewRarity = CardRarity.fromTargetCents(previewCents)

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (editingCard == null) "铸造新心愿卡" else "编辑心愿卡",
                    style = MaterialTheme.typography.headlineMedium,
                    color = CardGameColors.IvoryText
                )
                RarityBadge(rarity = previewRarity)
            }

            OutlinedTextField(
                value = title,
                onValueChange = {
                    title = it.take(50)
                    errorMessage = null
                },
                label = { Text("心愿商品名称") },
                placeholder = { Text("例如：机械键盘、降噪耳机") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                colors = cardGameTextFieldColors(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = targetInput,
                onValueChange = { raw ->
                    targetInput = MoneyUtils.sanitizeYuanInput(raw)
                    errorMessage = null
                },
                label = { Text("目标金额（精确到分）") },
                placeholder = { Text("例如 599.00") },
                prefix = {
                    Text(
                        text = "¥ ",
                        style = MaterialTheme.typography.titleMedium,
                        color = CardGameColors.SovereignGold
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

            OutlinedTextField(
                value = url,
                onValueChange = { url = it.take(500) },
                label = { Text("商品链接（选填）") },
                placeholder = { Text("粘贴链接，达成后一键跳转下单") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Done
                ),
                colors = cardGameTextFieldColors(),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // Card Emblem Selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "卡牌纹章",
                    style = MaterialTheme.typography.labelMedium,
                    color = CardGameColors.SlateText
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(horizontal = 2.dp)
                ) {
                    items(CardEmblem.entries) { emblem ->
                        val isSelected = emblem == selectedEmblem
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) previewRarity.badgeBg else CardGameColors.CardInnerWell,
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) previewRarity.borderPrimary else CardGameColors.FrameHairline
                            ),
                            modifier = Modifier.clickable { selectedEmblem = emblem }
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                CardEmblemIcon(
                                    emblem = emblem,
                                    tint = if (isSelected) previewRarity.borderHighlight else CardGameColors.SlateText,
                                    size = 24.dp
                                )
                                Text(
                                    text = emblem.labelZh,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) CardGameColors.IvoryText else CardGameColors.MutedText
                                )
                            }
                        }
                    }
                }
            }

            if (editingCard == null) {
                DatePickerField(
                    label = "建卡日期（年月日）",
                    isoDate = createdDate,
                    onDateSelected = { createdDate = it }
                )
            }

            if (errorMessage != null) {
                Text(
                    text = errorMessage!!,
                    style = MaterialTheme.typography.bodyMedium,
                    color = CardGameColors.CrimsonDanger
                )
            }

            Button(
                onClick = {
                    val trimmedTitle = title.trim()
                    val cents = MoneyUtils.parsePositiveYuanToCents(targetInput)
                    when {
                        trimmedTitle.isEmpty() -> errorMessage = "请输入商品名称"
                        cents == null -> errorMessage = "请输入大于 0 的目标金额（最多两位小数）"
                        else -> onSave(
                            trimmedTitle,
                            url.trim().ifBlank { null },
                            cents,
                            selectedEmblem,
                            createdDate
                        )
                    }
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = CardGameColors.SovereignGold,
                    contentColor = Color(0xFF1D1302)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text(
                    text = if (editingCard == null) "铸造并加入牌桌" else "保存修改",
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }
}
