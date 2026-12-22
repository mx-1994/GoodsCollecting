package com.goodscollecting.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.goodscollecting.app.model.LinkAppOption
import com.goodscollecting.app.model.LinkRouter
import com.goodscollecting.app.ui.theme.CardGameColors

/**
 * Card-game styled local app picker for opening product URLs.
 * Places installed domestic shopping platforms (Taobao, JD, PDD, Douyin) at the front,
 * followed by other native handlers and installed browsers.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OpenLinkChooserSheet(
    rawUrl: String,
    onDismiss: () -> Unit,
    onSelectApp: (LinkAppOption) -> Unit,
    onSystemChooser: () -> Unit,
    onCopyLink: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded)
    )

    val normalizedUrl = remember(rawUrl) { LinkRouter.normalizeUrl(rawUrl) }
    val appOptions = remember(rawUrl) { LinkRouter.queryAppOptions(context, rawUrl) }
    val hasPriorityApps = remember(appOptions) { appOptions.any { it.priorityPlatform != null } }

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
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "选择本机应用打开",
                    style = MaterialTheme.typography.headlineMedium,
                    color = CardGameColors.IvoryText
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = CardGameColors.CardInnerWell,
                    border = BorderStroke(0.8.dp, CardGameColors.FrameHairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = normalizedUrl.ifBlank { rawUrl },
                        style = MaterialTheme.typography.bodyMedium,
                        color = CardGameColors.SlateText,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            if (appOptions.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CardGameColors.CardInnerWell,
                    border = BorderStroke(1.dp, CardGameColors.FrameHairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "未直接检测到可打开此链接的应用，可尝试下方「系统选择框」或复制链接后手动粘贴。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CardGameColors.SlateText,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                if (hasPriorityApps) {
                    Text(
                        text = "电商平台已置顶优先展示（淘宝 / 京东 / 拼多多 / 抖音）",
                        style = MaterialTheme.typography.labelSmall,
                        color = CardGameColors.SovereignGold
                    )
                }

                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 82.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(vertical = 2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 300.dp)
                ) {
                    items(
                        items = appOptions,
                        key = { "${it.packageName}/${it.activityName.orEmpty()}" }
                    ) { option ->
                        AppOptionTile(
                            option = option,
                            onClick = { onSelectApp(option) }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onCopyLink,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, CardGameColors.FrameHairline),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "复制原链接",
                        style = MaterialTheme.typography.labelLarge,
                        color = CardGameColors.IvoryText
                    )
                }
                OutlinedButton(
                    onClick = onSystemChooser,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, CardGameColors.SovereignGold.copy(alpha = 0.65f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "更多系统应用",
                        style = MaterialTheme.typography.labelLarge,
                        color = CardGameColors.SovereignGoldBright
                    )
                }
            }
        }
    }
}

@Composable
private fun AppOptionTile(
    option: LinkAppOption,
    onClick: () -> Unit
) {
    val iconBitmap = remember(option.packageName, option.icon) {
        option.icon?.let { drawable ->
            runCatching { drawable.toBitmap(width = 96, height = 96).asImageBitmap() }.getOrNull()
        }
    }

    val isPriority = option.priorityPlatform != null
    val borderColor = when {
        option.isHostMatch -> CardGameColors.SovereignGold
        isPriority -> CardGameColors.SovereignGold.copy(alpha = 0.45f)
        else -> CardGameColors.FrameHairline
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CardGameColors.CardInnerWell,
        border = BorderStroke(if (option.isHostMatch) 1.4.dp else 1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                if (iconBitmap != null) {
                    Image(
                        bitmap = iconBitmap,
                        contentDescription = option.label,
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                } else {
                    Surface(
                        shape = CircleShape,
                        color = CardGameColors.CardSurfaceElevated,
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = option.label.take(1),
                                style = MaterialTheme.typography.titleMedium,
                                color = CardGameColors.SovereignGoldBright
                            )
                        }
                    }
                }
            }

            Text(
                text = option.label,
                style = MaterialTheme.typography.labelMedium,
                color = CardGameColors.IvoryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )

            if (option.isHostMatch) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = CardGameColors.SovereignGold.copy(alpha = 0.2f)
                ) {
                    Text(
                        text = "匹配平台",
                        style = MaterialTheme.typography.labelSmall,
                        color = CardGameColors.SovereignGoldBright,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                    )
                }
            } else if (isPriority) {
                Text(
                    text = "优先电商",
                    style = MaterialTheme.typography.labelSmall,
                    color = CardGameColors.MutedText,
                    maxLines = 1
                )
            }
        }
    }
}
