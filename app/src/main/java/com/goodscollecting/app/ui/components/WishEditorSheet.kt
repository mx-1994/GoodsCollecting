package com.goodscollecting.app.ui.components

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WishEditorSheet(
    editingCard: WishCard? = null,
    sharedDraft: SharedWishDraft? = null,
    transferBannerText: String? = null,
    confirmButtonLabel: String? = null,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        url: String?,
        targetCents: Long,
        emblem: CardEmblem,
        iconImagePath: String?,
        createdDate: String
    ) -> Unit
) {
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )
    val iconStorage = LocalCardIconStorage.current
    val scope = rememberCoroutineScope()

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
    var iconImagePath by remember(editingCard) {
        mutableStateOf(editingCard?.iconImagePath)
    }
    var createdDate by remember(editingCard) {
        mutableStateOf(editingCard?.createdDate ?: DateUtils.todayIso())
    }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    // Pending bitmap awaiting circular crop confirmation
    var pendingCropBitmap by remember { mutableStateOf<Bitmap?>(null) }
    // Track newly-created temp icon files during this edit session so cancelled ones are cleaned up
    val sessionCreatedIcons = remember(editingCard) { mutableStateListOf<String>() }
    var committedIconPath by remember(editingCard) { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            pendingCropBitmap?.recycle()
            pendingCropBitmap = null
            val toDelete = sessionCreatedIcons.filter { it != committedIconPath }
            if (toDelete.isNotEmpty() && iconStorage != null) {
                toDelete.forEach { iconStorage.deleteIcon(it) }
            }
        }
    }

    // Zero-permission Android 17 Photo Picker launcher
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null || iconStorage == null) return@rememberLauncherForActivityResult
        scope.launch {
            val decoded = withContext(Dispatchers.IO) {
                iconStorage.decodeForCropping(uri)
            }
            if (decoded != null) {
                pendingCropBitmap?.recycle()
                pendingCropBitmap = decoded
                errorMessage = null
            } else {
                errorMessage = "图片读取失败，请尝试选择其他图片"
            }
        }
    }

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

            if (!transferBannerText.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CardGameColors.EmeraldEnergy.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, CardGameColors.EmeraldEnergy.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = transferBannerText,
                        style = MaterialTheme.typography.labelLarge,
                        color = CardGameColors.EmeraldEnergy,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    )
                }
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

            // Card Icon section: Custom circular upload + Default classification emblems
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "卡牌图标（上传圆形图片或选默认纹章）",
                    style = MaterialTheme.typography.labelMedium,
                    color = CardGameColors.SlateText
                )

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = CardGameColors.CardInnerWell,
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (iconImagePath != null) previewRarity.borderPrimary.copy(alpha = 0.8f)
                        else CardGameColors.FrameHairline
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        CardAvatarMedallion(
                            emblem = selectedEmblem,
                            iconImagePath = iconImagePath,
                            rarity = previewRarity,
                            size = 56.dp,
                            iconSize = 28.dp
                        )

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = if (iconImagePath != null) "已替换自定义圆形图" else "默认分类：${selectedEmblem.labelZh}",
                                style = MaterialTheme.typography.titleMedium,
                                color = CardGameColors.IvoryText
                            )
                            Text(
                                text = if (iconImagePath != null) "可重新裁切，或点下方纹章恢复默认" else "支持从相册裁切圆形图标替换纹章",
                                style = MaterialTheme.typography.labelSmall,
                                color = CardGameColors.MutedText
                            )
                        }

                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, previewRarity.borderPrimary.copy(alpha = 0.8f)),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = if (iconImagePath != null) "更换图片" else "上传图片",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = previewRarity.borderHighlight
                                )
                            }
                            if (iconImagePath != null) {
                                TextButton(
                                    onClick = { iconImagePath = null },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                                ) {
                                    Text(
                                        text = "恢复默认",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CardGameColors.SlateText
                                    )
                                }
                            }
                        }
                    }
                }

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(horizontal = 2.dp)
                ) {
                    items(CardEmblem.entries) { emblem ->
                        val isSelected = iconImagePath == null && emblem == selectedEmblem
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) previewRarity.badgeBg else CardGameColors.CardInnerWell,
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) previewRarity.borderPrimary else CardGameColors.FrameHairline
                            ),
                            modifier = Modifier.clickable {
                                selectedEmblem = emblem
                                iconImagePath = null
                            }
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
                        else -> {
                            committedIconPath = iconImagePath
                            onSave(
                                trimmedTitle,
                                url.trim().ifBlank { null },
                                cents,
                                selectedEmblem,
                                iconImagePath,
                                createdDate
                            )
                        }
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
                    text = confirmButtonLabel ?: if (editingCard == null) "铸造并加入牌桌" else "保存修改",
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }

    pendingCropBitmap?.let { srcBitmap ->
        CircularImageCropDialog(
            sourceBitmap = srcBitmap,
            rarity = previewRarity,
            onDismiss = {
                srcBitmap.recycle()
                pendingCropBitmap = null
            },
            onConfirm = { cropRect ->
                if (iconStorage != null) {
                    scope.launch {
                        val savedResult = runCatching {
                            withContext(Dispatchers.IO) {
                                iconStorage.saveCroppedIcon(srcBitmap, cropRect)
                            }
                        }
                        srcBitmap.recycle()
                        pendingCropBitmap = null
                        savedResult.fold(
                            onSuccess = { newFileName ->
                                sessionCreatedIcons.add(newFileName)
                                iconImagePath = newFileName
                                errorMessage = null
                            },
                            onFailure = {
                                errorMessage = "裁切保存失败，请重试"
                            }
                        )
                    }
                } else {
                    srcBitmap.recycle()
                    pendingCropBitmap = null
                }
            }
        )
    }
}
