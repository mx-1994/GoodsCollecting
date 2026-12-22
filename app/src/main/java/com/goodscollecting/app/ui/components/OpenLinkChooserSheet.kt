package com.goodscollecting.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.goodscollecting.app.model.LinkAppOption
import com.goodscollecting.app.model.LinkOptionCategory
import com.goodscollecting.app.model.LinkRouter
import com.goodscollecting.app.ui.theme.CardGameColors

/**
 * Card-game styled local app picker showing ONLY shopping platforms and real browsers.
 * When the product URL matches an installed shopping platform, promotes it into a prominent
 * golden Hero CTA banner so visual contrast against neutral secondary tiles is unmistakable.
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
    val matchedOption = remember(appOptions) { appOptions.firstOrNull { it.isHostMatch } }
    val otherOptions = remember(appOptions, matchedOption) {
        if (matchedOption == null) appOptions else appOptions.filter { it != matchedOption }
    }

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
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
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

            // Tier 1: Prominent Golden Hero Card for the host-matched shopping platform
            if (matchedOption != null) {
                MatchedPlatformHeroCard(
                    option = matchedOption,
                    onClick = { onSelectApp(matchedOption) }
                )
            }

            // Tier 2: Calm neutral tiles for remaining shopping platforms & real browsers
            if (otherOptions.isEmpty() && matchedOption == null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CardGameColors.CardInnerWell,
                    border = BorderStroke(1.dp, CardGameColors.FrameHairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "未检测到已安装的电商平台或浏览器，可尝试下方「更多系统应用」或复制链接后手动打开。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = CardGameColors.SlateText,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else if (otherOptions.isNotEmpty()) {
                Text(
                    text = if (matchedOption != null) "其他电商与浏览器" else "电商平台与浏览器",
                    style = MaterialTheme.typography.labelMedium,
                    color = CardGameColors.SlateText
                )

                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 82.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(vertical = 2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp)
                ) {
                    items(
                        items = otherOptions,
                        key = { "${it.packageName}/${it.activityName.orEmpty()}" }
                    ) { option ->
                        NeutralAppOptionTile(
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
                    border = BorderStroke(1.dp, CardGameColors.FrameHairline),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "更多系统应用",
                        style = MaterialTheme.typography.labelLarge,
                        color = CardGameColors.SlateText
                    )
                }
            }
        }
    }
}

/**
 * Unmistakable full-width golden recommendation card for the platform matching the product URL.
 */
@Composable
private fun MatchedPlatformHeroCard(
    option: LinkAppOption,
    onClick: () -> Unit
) {
    val outerShape = RoundedCornerShape(18.dp)
    val innerShape = RoundedCornerShape(16.dp)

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
                Brush.horizontalGradient(
                    colors = listOf(
                        Color(0xFF47330B),
                        Color(0xFF33250B),
                        Color(0xFF1A2E27)
                    )
                )
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AppIconView(option = option, size = 48.dp)

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = CardGameColors.SovereignGold
                    ) {
                        Text(
                            text = "★ 已匹配当前链接",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF1D1302),
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = "用 ${option.label} 打开",
                    style = MaterialTheme.typography.titleLarge,
                    color = CardGameColors.IvoryText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = CardGameColors.SovereignGold
            ) {
                Text(
                    text = "立即打开",
                    style = MaterialTheme.typography.labelLarge,
                    color = Color(0xFF1D1302),
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                )
            }
        }
    }
}

/**
 * Calm neutral slate tile for non-matched shopping platforms and browsers so they never compete
 * visually with the golden matched-platform hero card.
 */
@Composable
private fun NeutralAppOptionTile(
    option: LinkAppOption,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = CardGameColors.CardInnerWell,
        border = BorderStroke(1.dp, CardGameColors.FrameHairline),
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
            AppIconView(option = option, size = 40.dp)

            Text(
                text = option.label,
                style = MaterialTheme.typography.labelMedium,
                color = CardGameColors.IvoryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )

            Text(
                text = if (option.category == LinkOptionCategory.SHOPPING) "电商" else "浏览器",
                style = MaterialTheme.typography.labelSmall,
                color = CardGameColors.MutedText,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun AppIconView(
    option: LinkAppOption,
    size: Dp
) {
    val iconBitmap = remember(option.packageName, option.icon) {
        option.icon?.let { drawable ->
            runCatching { drawable.toBitmap(width = 96, height = 96).asImageBitmap() }.getOrNull()
        }
    }

    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(11.dp)),
        contentAlignment = Alignment.Center
    ) {
        if (iconBitmap != null) {
            Image(
                bitmap = iconBitmap,
                contentDescription = option.label,
                modifier = Modifier
                    .size(size)
                    .clip(RoundedCornerShape(11.dp))
            )
        } else {
            Surface(
                shape = CircleShape,
                color = CardGameColors.CardSurfaceElevated,
                modifier = Modifier.size(size)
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
}
