package com.goodscollecting.app.data

import com.goodscollecting.app.model.CardEmblem
import com.goodscollecting.app.model.CardRarity
import com.goodscollecting.app.model.DateUtils
import org.json.JSONArray
import org.json.JSONObject
import java.util.Base64

data class ParsedWishBackup(
    val wish: WishEntity,
    val records: List<SavingRecordEntity>,
    val iconImageBase64: String? = null
)

data class ParsedBackup(
    val exportedDate: String,
    val entries: List<ParsedWishBackup>,
    val poolRecords: List<SavingRecordEntity> = emptyList(),
    val disciplineHabits: List<DisciplineHabitEntity> = emptyList(),
    val disciplineLedger: List<DisciplineLedgerEntity> = emptyList()
) {
    val wishCount: Int get() = entries.size
    val recordCount: Int get() = entries.sumOf { it.records.size } + poolRecords.size
}

/**
 * Lightweight, zero-external-dependency JSON serializer/validator for backup & restore.
 * Backward compatible with backups exported prior to Prize Pool / Discipline Points support.
 */
object BackupCodec {
    private const val APP_ID = "GoodsCollecting"
    const val SCHEMA_VERSION = 1

    fun encode(
        wishes: List<WishEntity>,
        records: List<SavingRecordEntity>,
        disciplineHabits: List<DisciplineHabitEntity> = emptyList(),
        disciplineLedger: List<DisciplineLedgerEntity> = emptyList(),
        exportedDate: String = DateUtils.todayIso(),
        readIconBytes: (String?) -> ByteArray? = { null }
    ): String {
        val recordsByWish = records.filter { it.wishId != null }.groupBy { it.wishId!! }
        val poolRecords = records.filter { it.wishId == null }
        val wishesArray = JSONArray()

        for (wish in wishes) {
            val iconBase64 = readIconBytes(wish.iconImagePath)
                ?.takeIf { it.isNotEmpty() }
                ?.let { Base64.getEncoder().encodeToString(it) }

            val wishObj = JSONObject().apply {
                put("title", wish.title)
                put("url", wish.url ?: JSONObject.NULL)
                put("targetCents", wish.targetCents)
                put("emblemId", wish.emblemId)
                if (iconBase64 != null) {
                    put("iconImageBase64", iconBase64)
                }
                put("status", wish.status)
                put("createdDate", wish.createdDate)
                put("completedDate", wish.completedDate ?: JSONObject.NULL)
                put("completedTargetCents", wish.completedTargetCents ?: JSONObject.NULL)
                put("completedSavedCents", wish.completedSavedCents ?: JSONObject.NULL)

                val recArray = JSONArray()
                for (rec in recordsByWish[wish.id].orEmpty()) {
                    recArray.put(rec.toJsonObject())
                }
                put("records", recArray)
            }
            wishesArray.put(wishObj)
        }

        val poolArray = JSONArray()
        for (rec in poolRecords) {
            poolArray.put(rec.toJsonObject())
        }

        val habitsArray = JSONArray()
        for (habit in disciplineHabits) {
            habitsArray.put(
                JSONObject().apply {
                    put("title", habit.title)
                    put("pointsPerLog", habit.pointsPerLog)
                    put("createdDate", habit.createdDate)
                }
            )
        }

        val ledgerArray = JSONArray()
        for (entry in disciplineLedger) {
            ledgerArray.put(
                JSONObject().apply {
                    put("title", entry.title)
                    put("pointsDelta", entry.pointsDelta)
                    put("recordDate", entry.recordDate)
                }
            )
        }

        val root = JSONObject().apply {
            put("app", APP_ID)
            put("schemaVersion", SCHEMA_VERSION)
            put("exportedDate", exportedDate)
            put("wishes", wishesArray)
            if (poolArray.length() > 0) {
                put("poolRecords", poolArray)
            }
            if (habitsArray.length() > 0) {
                put("disciplineHabits", habitsArray)
            }
            if (ledgerArray.length() > 0) {
                put("disciplineLedger", ledgerArray)
            }
        }
        return root.toString(2)
    }

    fun decode(jsonText: String): Result<ParsedBackup> = runCatching {
        val root = JSONObject(jsonText)
        val version = root.optInt("schemaVersion", -1)
        require(version == SCHEMA_VERSION) {
            "不支持的备份版本（schemaVersion=$version），请使用 GoodsCollecting 导出的 JSON 文件"
        }

        val appName = root.optString("app", "")
        require(appName == APP_ID) {
            "文件标识不匹配，非 GoodsCollecting 备份文件"
        }

        val exportedDate = root.optString("exportedDate", DateUtils.todayIso())
        val wishesArray = root.optJSONArray("wishes")
            ?: throw IllegalArgumentException("备份缺少 wishes 数据列表")

        val result = ArrayList<ParsedWishBackup>(wishesArray.length())

        for (i in 0 until wishesArray.length()) {
            val w = wishesArray.optJSONObject(i)
                ?: throw IllegalArgumentException("第 ${i + 1} 条心愿格式错误")

            val title = w.optString("title", "").trim()
            require(title.isNotEmpty()) { "第 ${i + 1} 条心愿名称为空" }

            val targetCents = w.optLong("targetCents", -1L)
            require(targetCents > 0L) { "心愿「$title」目标金额非法" }

            val status = w.optInt("status", WishEntity.STATUS_ACTIVE)
            require(status == WishEntity.STATUS_ACTIVE || status == WishEntity.STATUS_COMPLETED) {
                "心愿「$title」状态值非法"
            }

            val createdDate = w.optString("createdDate", "")
            require(DateUtils.isValidIsoDate(createdDate)) {
                "心愿「$title」创建日期非法（需为 YYYY-MM-DD）"
            }

            val completedDate = if (w.isNull("completedDate")) null else w.optString("completedDate", "").ifBlank { null }
            if (completedDate != null) {
                require(DateUtils.isValidIsoDate(completedDate)) {
                    "心愿「$title」达成日期非法（需为 YYYY-MM-DD）"
                }
            }

            val url = if (w.isNull("url")) null else w.optString("url", "").trim().ifBlank { null }
            val emblemId = CardEmblem.fromId(w.optString("emblemId", CardEmblem.CROWN.id)).id
            val iconImageBase64 = if (w.isNull("iconImageBase64")) null else w.optString("iconImageBase64", "").ifBlank { null }
            val completedTarget = if (w.isNull("completedTargetCents")) null else w.optLong("completedTargetCents")
            val completedSaved = if (w.isNull("completedSavedCents")) null else w.optLong("completedSavedCents")

            val recArray = w.optJSONArray("records") ?: JSONArray()
            val recList = parseRecordArray(recArray, ownerLabel = "心愿「$title」", wishId = 0L)

            val wishEntity = WishEntity(
                title = title,
                url = url,
                targetCents = targetCents,
                emblemId = emblemId,
                iconImagePath = null,
                status = status,
                createdDate = createdDate,
                completedDate = if (status == WishEntity.STATUS_COMPLETED) completedDate ?: DateUtils.todayIso() else null,
                completedTargetCents = if (status == WishEntity.STATUS_COMPLETED) completedTarget ?: targetCents else null,
                completedSavedCents = if (status == WishEntity.STATUS_COMPLETED) {
                    completedSaved ?: recList.sumOf { it.amountCents }
                } else null
            )
            result.add(ParsedWishBackup(wish = wishEntity, records = recList, iconImageBase64 = iconImageBase64))
        }

        val poolArray = root.optJSONArray("poolRecords")
        val poolRecords = if (poolArray != null) {
            parseRecordArray(poolArray, ownerLabel = "奖池", wishId = null)
        } else {
            emptyList()
        }

        val habitsArray = root.optJSONArray("disciplineHabits")
        val disciplineHabits = if (habitsArray != null) {
            parseDisciplineHabits(habitsArray)
        } else {
            emptyList()
        }

        val ledgerArray = root.optJSONArray("disciplineLedger")
        val disciplineLedger = if (ledgerArray != null) {
            parseDisciplineLedger(ledgerArray)
        } else {
            emptyList()
        }
        require(disciplineLedger.sumOf { it.pointsDelta } >= 0L) {
            "自律值流水总余额不能为负数"
        }

        result.forEach { entry -> CardRarity.fromTargetCents(entry.wish.targetCents) }

        ParsedBackup(
            exportedDate = exportedDate,
            entries = result,
            poolRecords = poolRecords,
            disciplineHabits = disciplineHabits,
            disciplineLedger = disciplineLedger
        )
    }

    fun decodeBase64Bytes(base64: String?): ByteArray? {
        if (base64.isNullOrBlank()) return null
        return runCatching { Base64.getDecoder().decode(base64) }.getOrNull()
    }

    private fun SavingRecordEntity.toJsonObject(): JSONObject = JSONObject().apply {
        put("source", source)
        put("amountCents", amountCents)
        put("recordDate", recordDate)
    }

    private fun parseRecordArray(
        recArray: JSONArray,
        ownerLabel: String,
        wishId: Long?
    ): List<SavingRecordEntity> {
        val list = ArrayList<SavingRecordEntity>(recArray.length())
        for (j in 0 until recArray.length()) {
            val r = recArray.optJSONObject(j)
                ?: throw IllegalArgumentException("${ownerLabel}第 ${j + 1} 条流水格式错误")
            val source = r.optString("source", "").trim()
            require(source.isNotEmpty()) { "${ownerLabel}第 ${j + 1} 条流水来源为空" }

            val amountCents = r.optLong("amountCents", -1L)
            require(amountCents > 0L) { "${ownerLabel}第 ${j + 1} 条流水金额非法" }

            val recordDate = r.optString("recordDate", "")
            require(DateUtils.isValidIsoDate(recordDate)) {
                "${ownerLabel}第 ${j + 1} 条流水日期非法（需为 YYYY-MM-DD）"
            }

            list.add(
                SavingRecordEntity(
                    wishId = wishId,
                    source = source,
                    amountCents = amountCents,
                    recordDate = recordDate
                )
            )
        }
        return list
    }

    private fun parseDisciplineHabits(array: JSONArray): List<DisciplineHabitEntity> {
        val list = ArrayList<DisciplineHabitEntity>(array.length())
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i)
                ?: throw IllegalArgumentException("第 ${i + 1} 条自律行为格式错误")
            val title = obj.optString("title", "").trim()
            require(title.isNotEmpty()) { "第 ${i + 1} 条自律行为名称为空" }
            val pts = obj.optLong("pointsPerLog", -1L)
            require(pts > 0L) { "自律行为「$title」单次自律值非法" }
            val createdDate = obj.optString("createdDate", "")
            require(DateUtils.isValidIsoDate(createdDate)) {
                "自律行为「$title」创建日期非法（需为 YYYY-MM-DD）"
            }
            list.add(
                DisciplineHabitEntity(
                    title = title,
                    pointsPerLog = pts,
                    createdDate = createdDate
                )
            )
        }
        return list
    }

    private fun parseDisciplineLedger(array: JSONArray): List<DisciplineLedgerEntity> {
        val list = ArrayList<DisciplineLedgerEntity>(array.length())
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i)
                ?: throw IllegalArgumentException("第 ${i + 1} 条自律值流水格式错误")
            val title = obj.optString("title", "").trim()
            require(title.isNotEmpty()) { "第 ${i + 1} 条自律值流水标题为空" }
            val delta = obj.optLong("pointsDelta", 0L)
            require(delta != 0L) { "自律值流水「$title」分值不能为 0" }
            val recordDate = obj.optString("recordDate", "")
            require(DateUtils.isValidIsoDate(recordDate)) {
                "自律值流水「$title」日期非法（需为 YYYY-MM-DD）"
            }
            list.add(
                DisciplineLedgerEntity(
                    habitId = null,
                    title = title,
                    pointsDelta = delta,
                    recordDate = recordDate
                )
            )
        }
        return list
    }
}
