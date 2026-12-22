package com.goodscollecting.app.ui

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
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
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
import com.goodscollecting.app.GoodsCollectingApp
import com.goodscollecting.app.model.BackupImportMode
import com.goodscollecting.app.model.DateUtils
import com.goodscollecting.app.model.DisciplineHabit
import com.goodscollecting.app.model.LinkOpenOutcome
import com.goodscollecting.app.model.LinkRouter
import com.goodscollecting.app.model.MoneyUtils
import com.goodscollecting.app.model.TransferPlanner
import com.goodscollecting.app.model.WishCard
import com.goodscollecting.app.ui.components.BackupDialog
import com.goodscollecting.app.ui.components.CardGameSnackbarHost
import com.goodscollecting.app.ui.components.DisciplineHabitEditorSheet
import com.goodscollecting.app.ui.components.HabitCheckInSheet
import com.goodscollecting.app.ui.components.LocalCardIconStorage
import com.goodscollecting.app.ui.components.OpenLinkChooserSheet
import com.goodscollecting.app.ui.components.PoolTransferSheet
import com.goodscollecting.app.ui.components.QuickSaveSheet
import com.goodscollecting.app.ui.components.RedeemPointsSheet
import com.goodscollecting.app.ui.components.TransferSavingsSheet
import com.goodscollecting.app.ui.components.WishEditorSheet
import com.goodscollecting.app.ui.screens.CollectionBinderScreen
import com.goodscollecting.app.ui.screens.DeckHomeScreen
import com.goodscollecting.app.ui.screens.PrizePoolScreen
import com.goodscollecting.app.ui.screens.PrizePoolVaultIcon
import com.goodscollecting.app.ui.screens.SettlementScreen
import com.goodscollecting.app.ui.screens.WishDetailScreen
import com.goodscollecting.app.ui.theme.CardGameColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class MainDeckTab {
    DECK,
    POOL,
    BINDER
}

private data class PendingCreateWithTransfer(
    val fromWishId: Long,
    val fromWishTitle: String,
    val recordIds: List<Long>,
    val movedAmountCents: Long,
    val deleteSourceIfEmpty: Boolean
)

private data class PendingCreateFromPool(
    val recordIds: List<Long>?,
    val maxAmountCents: Long?,
    val displayAmountCents: Long
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoodsCollectingNavApp(viewModel: GoodsViewModel) {
    val context = LocalContext.current
    val iconStorage = remember(context) {
        (context.applicationContext as? GoodsCollectingApp)?.iconStorage
    }
    CompositionLocalProvider(LocalCardIconStorage provides iconStorage) {
        GoodsCollectingNavAppContent(viewModel = viewModel)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GoodsCollectingNavAppContent(viewModel: GoodsViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val activeWishes by viewModel.activeWishes.collectAsStateWithLifecycle()
    val completedWishes by viewModel.completedWishes.collectAsStateWithLifecycle()
    val poolRecords by viewModel.poolRecords.collectAsStateWithLifecycle()
    val disciplineHabits by viewModel.disciplineHabits.collectAsStateWithLifecycle()
    val disciplineLedger by viewModel.disciplineLedger.collectAsStateWithLifecycle()
    val summary by viewModel.globalSummary.collectAsStateWithLifecycle()
    val topSources by viewModel.topSources.collectAsStateWithLifecycle()
    val selectedWishId by viewModel.selectedWishId.collectAsStateWithLifecycle()
    val selectedWish by viewModel.selectedWish.collectAsStateWithLifecycle()
    val selectedRecords by viewModel.selectedWishRecords.collectAsStateWithLifecycle()
    val activeSettlement by viewModel.activeSettlement.collectAsStateWithLifecycle()
    val incomingShareDraft by viewModel.incomingShareDraft.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(MainDeckTab.DECK) }
    var quickSaveTarget by remember { mutableStateOf<WishCard?>(null) }
    var showPoolSaveSheet by remember { mutableStateOf(false) }
    var showPoolTransferSheet by remember { mutableStateOf(false) }
    var showCreateHabitSheet by remember { mutableStateOf(false) }
    var editingHabit by remember { mutableStateOf<DisciplineHabit?>(null) }
    var checkInTargetHabit by remember { mutableStateOf<DisciplineHabit?>(null) }
    var showRedeemPointsSheet by remember { mutableStateOf(false) }
    var showCreateWishSheet by remember { mutableStateOf(false) }
    var editingWish by remember { mutableStateOf<WishCard?>(null) }
    var transferSourceWish by remember { mutableStateOf<WishCard?>(null) }
    var pendingCreateTransfer by remember { mutableStateOf<PendingCreateWithTransfer?>(null) }
    var pendingCreateFromPool by remember { mutableStateOf<PendingCreateFromPool?>(null) }
    var showBackupDialog by remember { mutableStateOf(false) }
    var pendingImportMode by remember { mutableStateOf(BackupImportMode.MERGE) }
    var linkToOpen by remember { mutableStateOf<String?>(null) }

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
                    val habitPart = if (stats.habitCount > 0) "，${stats.habitCount} 项自律行为" else ""
                    viewModel.postMessage("备份导出成功：${stats.wishCount} 张卡片，${stats.recordCount} 条蓄能$habitPart")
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
        if (rawUrl.isBlank()) {
            viewModel.postMessage("商品链接为空")
        } else {
            linkToOpen = rawUrl
        }
    }

    val handleLinkOutcome: (LinkOpenOutcome) -> Unit = { outcome ->
        when (outcome) {
            LinkOpenOutcome.OpenedDirectly -> Unit
            is LinkOpenOutcome.CopiedAndLaunched -> {
                viewModel.postMessage("已复制链接并打开「${outcome.appLabel}」，App 内可直接识别")
            }
            is LinkOpenOutcome.Failed -> viewModel.postMessage(outcome.message)
        }
    }

    // Screen-level routing: Settlement Celebration -> Wish Detail -> Main Deck/Binder
    val settlement = activeSettlement
    if (settlement != null) {
        BackHandler {
            viewModel.dismissSettlement()
            currentTab = MainDeckTab.BINDER
        }
        Box(modifier = Modifier.fillMaxSize()) {
            SettlementScreen(
                reward = settlement,
                onOpenUrl = openExternalUrl,
                onFinishToBinder = {
                    viewModel.dismissSettlement()
                    currentTab = MainDeckTab.BINDER
                }
            )
            CardGameSnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
            )
        }
        linkToOpen?.let { url ->
            OpenLinkChooserSheet(
                rawUrl = url,
                onDismiss = { linkToOpen = null },
                onSelectApp = { option ->
                    linkToOpen = null
                    handleLinkOutcome(LinkRouter.openWithOption(context, url, option))
                },
                onSystemChooser = {
                    linkToOpen = null
                    handleLinkOutcome(LinkRouter.openWithSystemChooser(context, url))
                },
                onCopyLink = {
                    linkToOpen = null
                    LinkRouter.copyToClipboard(context, LinkRouter.normalizeUrl(url).ifBlank { url.trim() })
                    viewModel.postMessage("已复制商品链接")
                }
            )
        }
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
            onTransferSavingsClick = { transferSourceWish = detailCard },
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
                                    text = when (currentTab) {
                                        MainDeckTab.DECK -> "牌桌"
                                        MainDeckTab.POOL -> "奖池"
                                        MainDeckTab.BINDER -> "卡册"
                                    },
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
                when (currentTab) {
                    MainDeckTab.DECK -> ExtendedFloatingActionButton(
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

                    MainDeckTab.POOL -> ExtendedFloatingActionButton(
                        onClick = { showPoolSaveSheet = true },
                        containerColor = CardGameColors.EmeraldEnergy,
                        contentColor = Color(0xFF042216),
                        shape = RoundedCornerShape(16.dp),
                        icon = {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                        },
                        text = {
                            Text("记一笔", style = MaterialTheme.typography.labelLarge)
                        }
                    )

                    MainDeckTab.BINDER -> Unit
                }
            },
            bottomBar = {
                NavigationBar(
                    containerColor = CardGameColors.TabletopFelt,
                    tonalElevation = 0.dp
                ) {
                    val navItemColors = NavigationBarItemDefaults.colors(
                        selectedIconColor = CardGameColors.SovereignGoldBright,
                        selectedTextColor = CardGameColors.SovereignGoldBright,
                        indicatorColor = CardGameColors.SovereignGold.copy(alpha = 0.16f),
                        unselectedIconColor = CardGameColors.MutedText,
                        unselectedTextColor = CardGameColors.MutedText
                    )
                    NavigationBarItem(
                        selected = currentTab == MainDeckTab.DECK,
                        onClick = { currentTab = MainDeckTab.DECK },
                        icon = { Icon(Icons.Default.Home, contentDescription = null) },
                        label = { Text("悬赏牌桌 (${summary.activeWishCount})") },
                        colors = navItemColors
                    )
                    NavigationBarItem(
                        selected = currentTab == MainDeckTab.POOL,
                        onClick = { currentTab = MainDeckTab.POOL },
                        icon = {
                            PrizePoolVaultIcon(
                                tint = if (currentTab == MainDeckTab.POOL) {
                                    CardGameColors.SovereignGoldBright
                                } else {
                                    CardGameColors.MutedText
                                },
                                size = 22.dp
                            )
                        },
                        label = {
                            Text(
                                if (summary.poolRecordCount > 0) "奖池 (${summary.poolRecordCount})" else "奖池"
                            )
                        },
                        colors = navItemColors
                    )
                    NavigationBarItem(
                        selected = currentTab == MainDeckTab.BINDER,
                        onClick = { currentTab = MainDeckTab.BINDER },
                        icon = { Icon(Icons.Default.Star, contentDescription = null) },
                        label = { Text("藏品卡册 (${summary.completedWishCount})") },
                        colors = navItemColors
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
                        onCreateWishClick = { showCreateWishSheet = true },
                        modifier = Modifier.fillMaxWidth()
                    )

                    MainDeckTab.POOL -> PrizePoolScreen(
                        poolBalanceCents = summary.poolSavedCents,
                        disciplinePoints = summary.disciplinePoints,
                        poolRecords = poolRecords,
                        disciplineHabits = disciplineHabits,
                        disciplineLedger = disciplineLedger,
                        onAddPoolSavingClick = { showPoolSaveSheet = true },
                        onTransferToWishClick = { showPoolTransferSheet = true },
                        onRedeemPointsClick = { showRedeemPointsSheet = true },
                        onCreateHabitClick = { showCreateHabitSheet = true },
                        onEditHabitClick = { habit -> editingHabit = habit },
                        onDeleteHabitConfirmed = { habit ->
                            viewModel.deleteDisciplineHabit(habit.id, habit.title)
                        },
                        onCheckInHabitClick = { habit -> checkInTargetHabit = habit },
                        onDeleteRecord = { entry -> viewModel.deleteSaving(entry.id) },
                        onDeleteDisciplineCheckIn = { entry -> viewModel.deleteDisciplineCheckIn(entry.id) },
                        modifier = Modifier.fillMaxWidth()
                    )

                    MainDeckTab.BINDER -> CollectionBinderScreen(
                        summary = summary,
                        completedWishes = completedWishes,
                        topSources = topSources,
                        onCardClick = { viewModel.openDetail(it) },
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
            onSave = { title, url, targetCents, emblem, iconImagePath, createdDate ->
                viewModel.createWish(
                    title = title,
                    url = url,
                    targetCents = targetCents,
                    emblem = emblem,
                    iconImagePath = iconImagePath,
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
            onSave = { title, url, targetCents, emblem, iconImagePath, _ ->
                viewModel.updateWish(
                    wishId = cardToEdit.id,
                    title = title,
                    url = url,
                    targetCents = targetCents,
                    emblem = emblem,
                    iconImagePath = iconImagePath
                )
                editingWish = null
            }
        )
    }

    transferSourceWish?.let { source ->
        val candidates = remember(activeWishes, source.id) {
            activeWishes.filter { TransferPlanner.isValidTransferTarget(source.id, it) }
        }
        TransferSavingsSheet(
            sourceCard = source,
            sourceRecords = selectedRecords,
            candidateTargets = candidates,
            onDismiss = { transferSourceWish = null },
            onTransferToExisting = { toWishId, recordIds, deleteSourceIfEmpty ->
                transferSourceWish = null
                viewModel.transferSavingsToExistingWish(
                    fromWishId = source.id,
                    toWishId = toWishId,
                    recordIds = recordIds,
                    deleteSourceIfEmpty = deleteSourceIfEmpty
                )
            },
            onProceedToCreateNew = { recordIds, movedAmountCents, deleteSourceIfEmpty ->
                transferSourceWish = null
                pendingCreateTransfer = PendingCreateWithTransfer(
                    fromWishId = source.id,
                    fromWishTitle = source.title,
                    recordIds = recordIds,
                    movedAmountCents = movedAmountCents,
                    deleteSourceIfEmpty = deleteSourceIfEmpty
                )
            }
        )
    }

    if (showPoolSaveSheet) {
        QuickSaveSheet(
            targetCard = null,
            poolBalanceCents = summary.poolSavedCents,
            onDismiss = { showPoolSaveSheet = false },
            onSubmit = { amountCents, source, recordDate ->
                viewModel.addPoolSaving(
                    amountCents = amountCents,
                    source = source,
                    recordDate = recordDate
                )
                showPoolSaveSheet = false
            }
        )
    }

    if (showCreateHabitSheet) {
        DisciplineHabitEditorSheet(
            editingHabit = null,
            onDismiss = { showCreateHabitSheet = false },
            onSave = { title, pointsPerLog ->
                viewModel.createDisciplineHabit(title = title, pointsPerLog = pointsPerLog)
                showCreateHabitSheet = false
            }
        )
    }

    editingHabit?.let { habitToEdit ->
        DisciplineHabitEditorSheet(
            editingHabit = habitToEdit,
            onDismiss = { editingHabit = null },
            onSave = { title, pointsPerLog ->
                viewModel.updateDisciplineHabit(
                    habitId = habitToEdit.id,
                    title = title,
                    pointsPerLog = pointsPerLog
                )
                editingHabit = null
            }
        )
    }

    checkInTargetHabit?.let { habit ->
        HabitCheckInSheet(
            habit = habit,
            onDismiss = { checkInTargetHabit = null },
            onConfirm = { note, recordDate ->
                viewModel.checkInDisciplineHabit(
                    habitId = habit.id,
                    note = note,
                    recordDate = recordDate
                )
                checkInTargetHabit = null
            }
        )
    }

    if (showRedeemPointsSheet) {
        RedeemPointsSheet(
            availablePoints = summary.disciplinePoints,
            poolBalanceCents = summary.poolSavedCents,
            onDismiss = { showRedeemPointsSheet = false },
            onConfirm = { points, recordDate ->
                viewModel.redeemDisciplinePointsToPool(
                    points = points,
                    recordDate = recordDate
                )
                showRedeemPointsSheet = false
            }
        )
    }

    if (showPoolTransferSheet) {
        PoolTransferSheet(
            poolRecords = poolRecords,
            activeWishes = activeWishes,
            onDismiss = { showPoolTransferSheet = false },
            onTransferToExisting = { toWishId, recordIds, maxAmountCents ->
                showPoolTransferSheet = false
                viewModel.transferFromPoolToExistingWish(
                    toWishId = toWishId,
                    recordIds = recordIds,
                    maxAmountCents = maxAmountCents
                )
            },
            onProceedToCreateNew = { recordIds, maxAmountCents, displayAmountCents ->
                showPoolTransferSheet = false
                pendingCreateFromPool = PendingCreateFromPool(
                    recordIds = recordIds,
                    maxAmountCents = maxAmountCents,
                    displayAmountCents = displayAmountCents
                )
            }
        )
    }

    pendingCreateFromPool?.let { pending ->
        WishEditorSheet(
            editingCard = null,
            transferBannerText = "铸造完成后将从奖池自动注入 ${MoneyUtils.formatCents(pending.displayAmountCents)}（若超出新卡目标，多余部分保留在奖池）",
            confirmButtonLabel = "铸造并注入 ${MoneyUtils.formatCents(pending.displayAmountCents)}",
            onDismiss = { pendingCreateFromPool = null },
            onSave = { title, url, targetCents, emblem, iconImagePath, createdDate ->
                pendingCreateFromPool = null
                viewModel.createWishAndTransferFromPool(
                    recordIds = pending.recordIds,
                    maxAmountCents = pending.maxAmountCents,
                    title = title,
                    url = url,
                    targetCents = targetCents,
                    emblem = emblem,
                    iconImagePath = iconImagePath,
                    createdDate = createdDate
                )
            }
        )
    }

    pendingCreateTransfer?.let { pending ->
        WishEditorSheet(
            editingCard = null,
            transferBannerText = "铸造完成后将自动承接「${pending.fromWishTitle}」的 ${pending.recordIds.size} 笔记录（${MoneyUtils.formatCents(pending.movedAmountCents)}，超出目标部分自动入奖池）",
            confirmButtonLabel = "铸造并承接 ${MoneyUtils.formatCents(pending.movedAmountCents)}",
            onDismiss = { pendingCreateTransfer = null },
            onSave = { title, url, targetCents, emblem, iconImagePath, createdDate ->
                pendingCreateTransfer = null
                viewModel.createWishAndTransferSavings(
                    fromWishId = pending.fromWishId,
                    recordIds = pending.recordIds,
                    deleteSourceIfEmpty = pending.deleteSourceIfEmpty,
                    title = title,
                    url = url,
                    targetCents = targetCents,
                    emblem = emblem,
                    iconImagePath = iconImagePath,
                    createdDate = createdDate
                )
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

    linkToOpen?.let { url ->
        OpenLinkChooserSheet(
            rawUrl = url,
            onDismiss = { linkToOpen = null },
            onSelectApp = { option ->
                linkToOpen = null
                handleLinkOutcome(LinkRouter.openWithOption(context, url, option))
            },
            onSystemChooser = {
                linkToOpen = null
                handleLinkOutcome(LinkRouter.openWithSystemChooser(context, url))
            },
            onCopyLink = {
                linkToOpen = null
                LinkRouter.copyToClipboard(context, LinkRouter.normalizeUrl(url).ifBlank { url.trim() })
                viewModel.postMessage("已复制商品链接")
            }
        )
    }
}
