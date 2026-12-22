package com.goodscollecting.app.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.goodscollecting.app.data.GoodsRepository
import com.goodscollecting.app.model.BackupImportMode
import com.goodscollecting.app.model.BackupResult
import com.goodscollecting.app.model.CardEmblem
import com.goodscollecting.app.model.DisciplineHabit
import com.goodscollecting.app.model.DisciplineLedgerEntry
import com.goodscollecting.app.model.GlobalSummary
import com.goodscollecting.app.model.MoneyUtils
import com.goodscollecting.app.model.SavingEntry
import com.goodscollecting.app.model.SettlementReward
import com.goodscollecting.app.model.SharedWishDraft
import com.goodscollecting.app.model.ShareParser
import com.goodscollecting.app.model.SourceStat
import com.goodscollecting.app.model.TransferResult
import com.goodscollecting.app.model.WishCard
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class GoodsViewModel(
    private val repository: GoodsRepository
) : ViewModel() {

    val activeWishes: StateFlow<List<WishCard>> = repository.activeWishes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val completedWishes: StateFlow<List<WishCard>> = repository.completedWishes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val poolRecords: StateFlow<List<SavingEntry>> = repository.poolRecords
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val disciplineHabits: StateFlow<List<DisciplineHabit>> = repository.disciplineHabits
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val disciplineLedger: StateFlow<List<DisciplineLedgerEntry>> = repository.disciplineLedger
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val globalSummary: StateFlow<GlobalSummary> = repository.globalSummary
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), GlobalSummary())

    val topSources: StateFlow<List<SourceStat>> = repository.topSources
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _selectedWishId = MutableStateFlow<Long?>(null)
    val selectedWishId: StateFlow<Long?> = _selectedWishId.asStateFlow()

    val selectedWish: StateFlow<WishCard?> = _selectedWishId
        .flatMapLatest { id -> if (id == null) flowOf(null) else repository.observeWish(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val selectedWishRecords: StateFlow<List<SavingEntry>> = _selectedWishId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repository.observeRecordsForWish(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _activeSettlement = MutableStateFlow<SettlementReward?>(null)
    val activeSettlement: StateFlow<SettlementReward?> = _activeSettlement.asStateFlow()

    private val _incomingShareDraft = MutableStateFlow<SharedWishDraft?>(null)
    val incomingShareDraft: StateFlow<SharedWishDraft?> = _incomingShareDraft.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    fun openDetail(wishId: Long) {
        _selectedWishId.value = wishId
    }

    fun closeDetail() {
        _selectedWishId.value = null
    }

    fun dismissSettlement() {
        _activeSettlement.value = null
    }

    fun handleSharedText(text: String) {
        if (text.isNotBlank()) {
            _incomingShareDraft.value = ShareParser.parse(text)
        }
    }

    fun consumeShareDraft() {
        _incomingShareDraft.value = null
    }

    fun createWish(
        title: String,
        url: String?,
        targetCents: Long,
        emblem: CardEmblem,
        iconImagePath: String?,
        createdDate: String
    ) {
        viewModelScope.launch {
            repository.createWish(
                title = title,
                url = url,
                targetCents = targetCents,
                emblem = emblem,
                iconImagePath = iconImagePath,
                createdDate = createdDate
            )
            _messages.tryEmit("心愿卡「$title」已铸造入牌桌")
        }
    }

    fun updateWish(
        wishId: Long,
        title: String,
        url: String?,
        targetCents: Long,
        emblem: CardEmblem,
        iconImagePath: String?
    ) {
        viewModelScope.launch {
            repository.updateWish(
                wishId = wishId,
                title = title,
                url = url,
                targetCents = targetCents,
                emblem = emblem,
                iconImagePath = iconImagePath
            )
            _messages.tryEmit("已更新心愿卡「$title」")
        }
    }

    fun deleteWish(wishId: Long) {
        viewModelScope.launch {
            val outcome = repository.deleteWish(wishId)
            if (_selectedWishId.value == wishId) {
                _selectedWishId.value = null
            }
            if (outcome != null && outcome.preservedRecordCount > 0) {
                _messages.tryEmit(
                    "已移除「${outcome.title}」，${outcome.preservedRecordCount} 笔蓄能（${MoneyUtils.formatCents(outcome.preservedAmountCents)}）已自动转入奖池"
                )
            } else {
                _messages.tryEmit("心愿卡已移除")
            }
        }
    }

    fun addSaving(
        wishId: Long,
        amountCents: Long,
        source: String,
        recordDate: String
    ) {
        viewModelScope.launch {
            repository.addSaving(
                wishId = wishId,
                source = source,
                amountCents = amountCents,
                recordDate = recordDate
            )
            _messages.tryEmit("蓄能成功：+$source")
        }
    }

    fun addPoolSaving(
        amountCents: Long,
        source: String,
        recordDate: String
    ) {
        viewModelScope.launch {
            repository.addPoolSaving(
                source = source,
                amountCents = amountCents,
                recordDate = recordDate
            )
            _messages.tryEmit("已存入奖池：+${MoneyUtils.formatCents(amountCents)}（$source）")
        }
    }

    fun deleteSaving(recordId: Long) {
        viewModelScope.launch {
            repository.deleteSaving(recordId)
            _messages.tryEmit("已撤销该笔蓄能记录")
        }
    }

    fun createDisciplineHabit(title: String, pointsPerLog: Long) {
        viewModelScope.launch {
            repository.createDisciplineHabit(title = title, pointsPerLog = pointsPerLog)
            _messages.tryEmit("已创建自律行为「$title」（每次 +${pointsPerLog} 点）")
        }
    }

    fun updateDisciplineHabit(habitId: Long, title: String, pointsPerLog: Long) {
        viewModelScope.launch {
            repository.updateDisciplineHabit(habitId = habitId, title = title, pointsPerLog = pointsPerLog)
            _messages.tryEmit("已更新自律行为「$title」（每次 +${pointsPerLog} 点）")
        }
    }

    fun deleteDisciplineHabit(habitId: Long, title: String) {
        viewModelScope.launch {
            repository.deleteDisciplineHabit(habitId)
            _messages.tryEmit("已移除自律行为「$title」，历史自律值已保留")
        }
    }

    fun checkInDisciplineHabit(habitId: Long, note: String?, recordDate: String) {
        viewModelScope.launch {
            repository.checkInDisciplineHabit(
                habitId = habitId,
                note = note,
                recordDate = recordDate
            ).fold(
                onSuccess = { (habitTitle, pts) ->
                    _messages.tryEmit("自律打卡成功：$habitTitle +${pts} 点自律值")
                },
                onFailure = { err ->
                    _messages.tryEmit("打卡失败：${err.message ?: "未知错误"}")
                }
            )
        }
    }

    fun deleteDisciplineCheckIn(entryId: Long) {
        viewModelScope.launch {
            repository.deleteDisciplineCheckIn(entryId).fold(
                onSuccess = { _messages.tryEmit("已撤销该笔自律打卡记录") },
                onFailure = { err -> _messages.tryEmit(err.message ?: "无法撤销该笔记录") }
            )
        }
    }

    fun redeemDisciplinePointsToPool(points: Long, recordDate: String) {
        viewModelScope.launch {
            repository.redeemDisciplinePointsToPool(points = points, recordDate = recordDate).fold(
                onSuccess = { amountCents ->
                    _messages.tryEmit("已兑换 $points 点自律值 → 奖池 +${MoneyUtils.formatCents(amountCents)}")
                },
                onFailure = { err ->
                    _messages.tryEmit("兑换失败：${err.message ?: "未知错误"}")
                }
            )
        }
    }

    fun transferSavingsToExistingWish(
        fromWishId: Long,
        toWishId: Long,
        recordIds: List<Long>,
        deleteSourceIfEmpty: Boolean
    ) {
        viewModelScope.launch {
            repository.transferSavingsToExistingWish(
                fromWishId = fromWishId,
                toWishId = toWishId,
                recordIds = recordIds,
                deleteSourceIfEmpty = deleteSourceIfEmpty
            ).fold(
                onSuccess = { res ->
                    _selectedWishId.value = res.toWishId
                    _messages.tryEmit(formatTransferSuccessMessage(res, isFromPool = false))
                },
                onFailure = { err ->
                    _messages.tryEmit("转移失败：${err.message ?: "未知错误"}")
                }
            )
        }
    }

    fun createWishAndTransferSavings(
        fromWishId: Long,
        recordIds: List<Long>,
        deleteSourceIfEmpty: Boolean,
        title: String,
        url: String?,
        targetCents: Long,
        emblem: CardEmblem,
        iconImagePath: String?,
        createdDate: String
    ) {
        viewModelScope.launch {
            repository.createWishAndTransferSavings(
                fromWishId = fromWishId,
                recordIds = recordIds,
                deleteSourceIfEmpty = deleteSourceIfEmpty,
                title = title,
                url = url,
                targetCents = targetCents,
                emblem = emblem,
                iconImagePath = iconImagePath,
                createdDate = createdDate
            ).fold(
                onSuccess = { res ->
                    _selectedWishId.value = res.toWishId
                    _messages.tryEmit(formatTransferSuccessMessage(res, isFromPool = false))
                },
                onFailure = { err ->
                    _messages.tryEmit("转移失败：${err.message ?: "未知错误"}")
                }
            )
        }
    }

    fun transferFromPoolToExistingWish(
        toWishId: Long,
        recordIds: List<Long>?,
        maxAmountCents: Long?
    ) {
        viewModelScope.launch {
            repository.transferFromPoolToExistingWish(
                toWishId = toWishId,
                recordIds = recordIds,
                maxAmountCents = maxAmountCents
            ).fold(
                onSuccess = { res ->
                    _selectedWishId.value = res.toWishId
                    _messages.tryEmit(formatTransferSuccessMessage(res, isFromPool = true))
                },
                onFailure = { err ->
                    _messages.tryEmit("奖池转出失败：${err.message ?: "未知错误"}")
                }
            )
        }
    }

    fun createWishAndTransferFromPool(
        recordIds: List<Long>?,
        maxAmountCents: Long?,
        title: String,
        url: String?,
        targetCents: Long,
        emblem: CardEmblem,
        iconImagePath: String?,
        createdDate: String
    ) {
        viewModelScope.launch {
            repository.createWishAndTransferFromPool(
                recordIds = recordIds,
                maxAmountCents = maxAmountCents,
                title = title,
                url = url,
                targetCents = targetCents,
                emblem = emblem,
                iconImagePath = iconImagePath,
                createdDate = createdDate
            ).fold(
                onSuccess = { res ->
                    _selectedWishId.value = res.toWishId
                    _messages.tryEmit(formatTransferSuccessMessage(res, isFromPool = true))
                },
                onFailure = { err ->
                    _messages.tryEmit("奖池转出失败：${err.message ?: "未知错误"}")
                }
            )
        }
    }

    fun settleWish(wishId: Long) {
        viewModelScope.launch {
            val reward = repository.settleWish(wishId)
            if (reward != null) {
                _selectedWishId.value = null
                _activeSettlement.value = reward
            }
        }
    }

    fun reopenWish(wishId: Long) {
        viewModelScope.launch {
            repository.reopenWish(wishId)
            _messages.tryEmit("已撤销收编，卡牌回到悬赏牌桌")
        }
    }

    suspend fun generateBackupJson(): Pair<String, BackupResult> =
        repository.exportBackupJson()

    fun importBackupJson(jsonText: String, mode: BackupImportMode) {
        viewModelScope.launch {
            val result = repository.importBackupJson(jsonText, mode)
            result.fold(
                onSuccess = { stats ->
                    val modeLabel = if (mode == BackupImportMode.REPLACE) "覆盖恢复" else "合并导入"
                    val habitPart = if (stats.habitCount > 0) "，${stats.habitCount} 项自律行为" else ""
                    _messages.tryEmit("${modeLabel}成功：${stats.wishCount} 张卡片，${stats.recordCount} 条蓄能$habitPart")
                },
                onFailure = { err ->
                    _messages.tryEmit("导入失败：${err.message ?: "JSON 格式错误"}")
                }
            )
        }
    }

    fun postMessage(msg: String) {
        _messages.tryEmit(msg)
    }

    private fun formatTransferSuccessMessage(res: TransferResult, isFromPool: Boolean): String {
        val toAmt = MoneyUtils.formatCents(res.toTargetAmountCents)
        val overflowAmt = MoneyUtils.formatCents(res.overflowToPoolCents)
        return buildString {
            if (res.toTargetAmountCents > 0L) {
                append("已转入 $toAmt 至「${res.toTitle}」")
                if (res.targetReadyToSettle) append("（满额可破封）")
            }
            if (res.overflowToPoolCents > 0L) {
                if (isNotEmpty()) append("，")
                if (isFromPool) {
                    append("超出部分 $overflowAmt 已留存奖池")
                } else {
                    append("多出 $overflowAmt 已放入奖池")
                }
            }
            if (res.sourceDeleted) {
                append("，原心愿卡已移除")
            }
        }
    }

    class Factory(private val repository: GoodsRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return GoodsViewModel(repository) as T
        }
    }
}
