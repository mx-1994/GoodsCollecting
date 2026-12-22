package com.goodscollecting.app.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.goodscollecting.app.model.BackupImportMode
import com.goodscollecting.app.model.DateUtils
import com.goodscollecting.app.model.WishCard
import com.goodscollecting.app.ui.components.BackupDialog
import com.goodscollecting.app.ui.components.CardGameSnackbarHost
import com.goodscollecting.app.ui.components.QuickSaveSheet
import com.goodscollecting.app.ui.components.WishEditorSheet
import com.goodscollecting.app.ui.screens.CollectionBinderScreen
import com.goodscollecting.app.ui.screens.DeckHomeScreen
import com.goodscollecting.app.ui.screens.SettlementScreen
import com.goodscollecting.app.ui.screens.WishDetailScreen
import com.goodscollecting.app.ui.theme.CardGameColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class MainDeckTab {
    DECK,
    BINDER
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoodsCollectingNavApp(viewModel: GoodsViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val activeWishes by viewModel.activeWishes.collectAsStateWithLifecycle()
    val completedWishes by viewModel.completedWishes.collectAsStateWithLifecycle()
    val summary by viewModel.globalSummary.collectAsStateWithLifecycle()
    val topSources by viewModel.topSources.collectAsStateWithLifecycle()
    val selectedWishId by viewModel.selectedWishId.collectAsStateWithLifecycle()
    val selectedWish by viewModel.selectedWish.collectAsStateWithLifecycle()
    val selectedRecords by viewModel.selectedWishRecords.collectAsStateWithLifecycle()
    val activeSettlement by viewModel.activeSettlement.collectAsStateWithLifecycle()
    val incomingShareDraft by viewModel.incomingShareDraft.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(MainDeckTab.DECK) }
    var quickSaveTarget by remember { mutableStateOf<WishCard?>(null) }
    var showCreateWishSheet by remember { mutableStateOf(false) }
    var editingWish by remember { mutableStateOf<WishCard?>(null) }
    var deletingWish by remember { mutableStateOf<WishCard?>(null) }
    var showBackupDialog by remember { mutableStateOf(false) }
    var pendingImportMode by remember { mutableStateOf(BackupImportMode.MERGE) }

    // SAF JSON Backup Export Launcher (zero storage permission)
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            runCatching {
                val (json, stats) = viewModel.generateBackupJson()
                withContext(Dispatchers.IO) {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    } ?: error("无法写入目标文件")
                }
                stats
            }.fold(
                onSuccess = { stats ->
                    viewModel.postMessage("备份导出成功：${stats.wishCount} 张卡片，${stats.recordCount} 条记录")
                },
                onFailure = { err ->
                    viewModel.postMessage("备份导出失败：${err.message ?: "未知错误"}")
                }
            )
        }
    }

    // SAF JSON Backup Import Launcher (zero storage permission)
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        val mode = pendingImportMode
        scope.launch {
            val readResult = runCatching {
                withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        input.bufferedReader(Charsets.UTF_8).readText()
                    } ?: error("无法读取备份文件")
                }
            }
            readResult.fold(
                onSuccess = { jsonText -> viewModel.importBackupJson(jsonText, mode) },
                onFailure = { err -> viewModel.postMessage("读取文件失败：${err.message ?: "未知错误"}") }
            )
        }
    }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    // Open Create Sheet automatically if user shared a link/text into the app
    LaunchedEffect(incomingShareDraft) {
        if (incomingShareDraft != null) {
            showCreateWishSheet = true
        }
    }

    val openExternalUrl: (String) -> Unit = { rawUrl ->
        openUrlSafely(context, rawUrl) { errMsg ->
            viewModel.postMessage(errMsg)
        }
    }

    // Screen-level routing: Settlement Celebration -> Wish Detail -> Main Deck/Binder
    val settlement = activeSettlement
    if (settlement != null) {
        BackHandler {
            viewModel.dismissSettlement()
            currentTab = MainDeckTab.BINDER
        }
        SettlementScreen(
            reward = settlement,
            onOpenUrl = openExternalUrl,
            onFinishToBinder = {
                viewModel.dismissSettlement()
                currentTab = MainDeckTab.BINDER
            }
        )
        return
    }

    if (selectedWishId != null && selectedWish != null) {
        val detailCard = selectedWish!!
        BackHandler { viewModel.closeDetail() }
        WishDetailScreen(
            card = detailCard,
            records = selectedRecords,
            snackbarHostState = snackbarHostState,
            onBack = { viewModel.closeDetail() },
            onQuickSaveClick = { quickSaveTarget = detailCard },
            onEditClick = { editingWish = detailCard },
            onDeleteWishConfirmed = { viewModel.deleteWish(detailCard.id) },
            onDeleteRecord = { entry -> viewModel.deleteSaving(entry.id) },
            onOpenUrl = openExternalUrl,
            onSettleClick = { viewModel.settleWish(detailCard.id) },
            onReopenClick = { viewModel.reopenWish(detailCard.id) }
        )
    } else {
        Scaffold(
            containerColor = CardGameColors.TabletopBg,
            snackbarHost = { CardGameSnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "GOODS COLLECTING",
                                style = MaterialTheme.typography.titleLarge,
                                color = CardGameColors.SovereignGoldBright
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = CardGameColors.CardSurfaceElevated,
                                border = BorderStroke(0.8.dp, CardGameColors.FrameHairline)
                            ) {
                                Text(
                                    text = if (currentTab == MainDeckTab.DECK) "牌桌" else "卡册",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CardGameColors.SlateText,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    },
                    actions = {
                        IconButton(onClick = { showBackupDialog = true }) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "导出或导入备份",
                                tint = CardGameColors.SovereignGold
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = CardGameColors.TabletopBg
                    )
                )
            },
            floatingActionButton = {
                if (currentTab == MainDeckTab.DECK) {
                    ExtendedFloatingActionButton(
                        onClick = { showCreateWishSheet = true },
                        containerColor = CardGameColors.SovereignGold,
                        contentColor = Color(0xFF1D1302),
                        shape = RoundedCornerShape(16.dp),
                        icon = {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        text = {
                            Text("铸造心愿卡", style = MaterialTheme.typography.labelLarge)
                        }
                    )
                }
            },
            bottomBar = {
                NavigationBar(
                    containerColor = CardGameColors.TabletopFelt,
                    tonalElevation = 0.dp
                ) {
                    NavigationBarItem(
                        selected = currentTab == MainDeckTab.DECK,
                        onClick = { currentTab = MainDeckTab.DECK },
                        icon = { Icon(Icons.Default.Home, contentDescription = null) },
                        label = { Text("悬赏牌桌 (${summary.activeWishCount})") },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = CardGameColors.SovereignGoldBright,
                            selectedTextColor = CardGameColors.SovereignGoldBright,
                            indicatorColor = CardGameColors.SovereignGold.copy(alpha = 0.16f),
                            unselectedIconColor = CardGameColors.MutedText,
                            unselectedTextColor = CardGameColors.MutedText
                        )
                    )
                    NavigationBarItem(
                        selected = currentTab == MainDeckTab.BINDER,
                        onClick = { currentTab = MainDeckTab.BINDER },
                        icon = { Icon(Icons.Default.Star, contentDescription = null) },
                        label = { Text("藏品卡册 (${summary.completedWishCount})") },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = CardGameColors.SovereignGoldBright,
                            selectedTextColor = CardGameColors.SovereignGoldBright,
                            indicatorColor = CardGameColors.SovereignGold.copy(alpha = 0.16f),
                            unselectedIconColor = CardGameColors.MutedText,
                            unselectedTextColor = CardGameColors.MutedText
                        )
                    )
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                when (currentTab) {
                    MainDeckTab.DECK -> DeckHomeScreen(
                        summary = summary,
                        activeWishes = activeWishes,
                        onCardClick = { viewModel.openDetail(it) },
                        onQuickSaveClick = { quickSaveTarget = it },
                        onSettleClick = { viewModel.settleWish(it.id) },
                        onDeleteWishClick = { deletingWish = it },
                        onCreateWishClick = { showCreateWishSheet = true },
                        modifier = Modifier.fillMaxWidth()
                    )

                    MainDeckTab.BINDER -> CollectionBinderScreen(
                        summary = summary,
                        completedWishes = completedWishes,
                        topSources = topSources,
                        onCardClick = { viewModel.openDetail(it) },
                        onDeleteWishClick = { deletingWish = it },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }

    // Sheets & Dialogs (accessible from both Home Deck and Detail)
    quickSaveTarget?.let { target ->
        QuickSaveSheet(
            targetCard = target,
            onDismiss = { quickSaveTarget = null },
            onSubmit = { amountCents, source, recordDate ->
                viewModel.addSaving(
                    wishId = target.id,
                    amountCents = amountCents,
                    source = source,
                    recordDate = recordDate
                )
                quickSaveTarget = null
            }
        )
    }

    if (showCreateWishSheet) {
        WishEditorSheet(
            editingCard = null,
            sharedDraft = incomingShareDraft,
            onDismiss = {
                showCreateWishSheet = false
                viewModel.consumeShareDraft()
            },
            onSave = { title, url, targetCents, emblem, createdDate ->
                viewModel.createWish(
                    title = title,
                    url = url,
                    targetCents = targetCents,
                    emblem = emblem,
                    createdDate = createdDate
                )
                showCreateWishSheet = false
                viewModel.consumeShareDraft()
            }
        )
    }

    editingWish?.let { cardToEdit ->
        WishEditorSheet(
            editingCard = cardToEdit,
            onDismiss = { editingWish = null },
            onSave = { title, url, targetCents, emblem, _ ->
                viewModel.updateWish(
                    wishId = cardToEdit.id,
                    title = title,
                    url = url,
                    targetCents = targetCents,
                    emblem = emblem
                )
                editingWish = null
            }
        )
    }

    deletingWish?.let { cardToDelete ->
        AlertDialog(
            onDismissRequest = { deletingWish = null },
            containerColor = CardGameColors.CardSurface,
            titleContentColor = CardGameColors.IvoryText,
            textContentColor = CardGameColors.SlateText,
            shape = RoundedCornerShape(20.dp),
            title = {
                Text(
                    text = if (cardToDelete.isCompleted) "删除这张藏品卡？" else "删除这张心愿卡？",
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Text(
                    text = "「${cardToDelete.title}」及其名下 ${cardToDelete.recordCount} 条蓄能记录将一并移除且不可恢复。",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteWish(cardToDelete.id)
                        deletingWish = null
                    }
                ) {
                    Text("确认删除", color = CardGameColors.CrimsonDanger)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingWish = null }) {
                    Text("取消", color = CardGameColors.SlateText)
                }
            }
        )
    }

    if (showBackupDialog) {
        BackupDialog(
            onDismiss = { showBackupDialog = false },
            onExportClick = {
                showBackupDialog = false
                exportLauncher.launch("GoodsCollecting_${DateUtils.todayIso()}.json")
            },
            onImportClick = { mode ->
                showBackupDialog = false
                pendingImportMode = mode
                importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
            }
        )
    }
}

private fun openUrlSafely(context: Context, rawUrl: String, onError: (String) -> Unit) {
    val trimmed = rawUrl.trim()
    val normalized = if (trimmed.startsWith("http://", ignoreCase = true) ||
        trimmed.startsWith("https://", ignoreCase = true)
    ) {
        trimmed
    } else {
        "https://$trimmed"
    }
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(normalized)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }.onFailure {
        onError("无法打开链接，请检查链接格式或本机浏览器")
    }
}
