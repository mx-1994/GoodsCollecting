package com.goodscollecting.app

import com.goodscollecting.app.data.BackupCodec
import com.goodscollecting.app.data.DisciplineHabitEntity
import com.goodscollecting.app.data.DisciplineLedgerEntity
import com.goodscollecting.app.data.SavingRecordEntity
import com.goodscollecting.app.data.WishEntity
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupCodecTest {

    @Test
    fun encodeAndDecode_roundTripPreservesWishesCustomIconsAndPoolRecords() {
        val fakeIconBytes = byteArrayOf(0x52, 0x49, 0x46, 0x46, 0x12, 0x34, 0x56)
        val wishes = listOf(
            WishEntity(
                id = 1L,
                title = "客制化机械键盘",
                url = "https://example.com/item/123",
                targetCents = 59999L,
                emblemId = "tech",
                iconImagePath = "icon_demo.webp",
                status = WishEntity.STATUS_ACTIVE,
                createdDate = "2026-12-01"
            ),
            WishEntity(
                id = 2L,
                title = "降噪耳机",
                url = null,
                targetCents = 129900L,
                emblemId = "audio",
                iconImagePath = null,
                status = WishEntity.STATUS_COMPLETED,
                createdDate = "2026-11-01",
                completedDate = "2026-12-20",
                completedTargetCents = 129900L,
                completedSavedCents = 132050L
            )
        )
        val records = listOf(
            SavingRecordEntity(id = 10L, wishId = 1L, source = "没喝奶茶", amountCents = 2000L, recordDate = "2026-12-02"),
            SavingRecordEntity(id = 11L, wishId = 1L, source = "改坐地铁", amountCents = 1850L, recordDate = "2026-12-05"),
            SavingRecordEntity(id = 12L, wishId = 2L, source = "自己做晚饭", amountCents = 132050L, recordDate = "2026-12-20"),
            SavingRecordEntity(id = 13L, wishId = null, source = "忍住没买盲盒", amountCents = 6900L, recordDate = "2026-12-22")
        )
        val habits = listOf(
            DisciplineHabitEntity(id = 1L, title = "健身", pointsPerLog = 10L, createdDate = "2026-12-20"),
            DisciplineHabitEntity(id = 2L, title = "每天学习2小时视频剪辑", pointsPerLog = 10L, createdDate = "2026-12-21")
        )
        val ledger = listOf(
            DisciplineLedgerEntity(id = 1L, habitId = 1L, title = "健身", pointsDelta = 10L, recordDate = "2026-12-21"),
            DisciplineLedgerEntity(id = 2L, habitId = 2L, title = "每天学习2小时视频剪辑 · 完成剪辑第1节", pointsDelta = 10L, recordDate = "2026-12-22"),
            DisciplineLedgerEntity(id = 3L, habitId = null, title = "1:1 兑换奖池奖金", pointsDelta = -10L, recordDate = "2026-12-22")
        )

        val json = BackupCodec.encode(
            wishes = wishes,
            records = records,
            disciplineHabits = habits,
            disciplineLedger = ledger,
            exportedDate = "2026-12-22",
            readIconBytes = { path -> if (path == "icon_demo.webp") fakeIconBytes else null }
        )
        val decoded = BackupCodec.decode(json).getOrThrow()

        assertEquals("2026-12-22", decoded.exportedDate)
        assertEquals(2, decoded.wishCount)
        assertEquals(4, decoded.recordCount)

        val first = decoded.entries[0]
        assertEquals("客制化机械键盘", first.wish.title)
        assertEquals(59999L, first.wish.targetCents)
        assertEquals(2, first.records.size)
        assertEquals(1850L, first.records[1].amountCents)
        assertEquals("2026-12-05", first.records[1].recordDate)
        assertArrayEquals(fakeIconBytes, BackupCodec.decodeBase64Bytes(first.iconImageBase64))

        val second = decoded.entries[1]
        assertEquals(WishEntity.STATUS_COMPLETED, second.wish.status)
        assertEquals("2026-12-20", second.wish.completedDate)
        assertEquals(132050L, second.wish.completedSavedCents)
        assertNull(second.iconImageBase64)

        assertEquals(1, decoded.poolRecords.size)
        assertNull(decoded.poolRecords[0].wishId)
        assertEquals("忍住没买盲盒", decoded.poolRecords[0].source)
        assertEquals(6900L, decoded.poolRecords[0].amountCents)
        assertEquals("2026-12-22", decoded.poolRecords[0].recordDate)

        assertEquals(2, decoded.disciplineHabits.size)
        assertEquals("健身", decoded.disciplineHabits[0].title)
        assertEquals(10L, decoded.disciplineHabits[0].pointsPerLog)
        assertEquals("每天学习2小时视频剪辑", decoded.disciplineHabits[1].title)

        assertEquals(3, decoded.disciplineLedger.size)
        assertEquals(10L, decoded.disciplineLedger[0].pointsDelta)
        assertEquals(-10L, decoded.disciplineLedger[2].pointsDelta)
        assertEquals(10L, decoded.disciplineLedger.sumOf { it.pointsDelta })
    }

    @Test
    fun decode_legacyBackupWithoutPoolRecords_succeedsCleanly() {
        val legacyJson = """
            {
              "app": "GoodsCollecting",
              "schemaVersion": 1,
              "exportedDate": "2026-12-21",
              "wishes": [
                {
                  "title": "旧版心愿",
                  "targetCents": 10000,
                  "emblemId": "crown",
                  "status": 0,
                  "createdDate": "2026-12-21",
                  "records": [
                    {"source": "没喝咖啡", "amountCents": 1500, "recordDate": "2026-12-21"}
                  ]
                }
              ]
            }
        """.trimIndent()
        val decoded = BackupCodec.decode(legacyJson).getOrThrow()
        assertEquals(1, decoded.wishCount)
        assertEquals(1, decoded.recordCount)
        assertTrue(decoded.poolRecords.isEmpty())
        assertTrue(decoded.disciplineHabits.isEmpty())
        assertTrue(decoded.disciplineLedger.isEmpty())
    }

    @Test
    fun decode_rejectsNegativeDisciplineBalance() {
        val badJson = """
            {
              "app": "GoodsCollecting",
              "schemaVersion": 1,
              "exportedDate": "2026-12-22",
              "wishes": [],
              "disciplineLedger": [
                {"title": "1:1 兑换奖池奖金", "pointsDelta": -10, "recordDate": "2026-12-22"}
              ]
            }
        """.trimIndent()
        assertTrue(BackupCodec.decode(badJson).isFailure)
    }

    @Test
    fun decode_rejectsMalformedOrTamperedBackup() {
        assertTrue(BackupCodec.decode("{}").isFailure)
        assertTrue(
            BackupCodec.decode(
                """{"app":"GoodsCollecting","schemaVersion":99,"wishes":[]}"""
            ).isFailure
        )
        assertTrue(
            BackupCodec.decode(
                """
                {
                  "app":"GoodsCollecting",
                  "schemaVersion":1,
                  "wishes":[
                    {"title":"Bad","targetCents":-100,"status":0,"createdDate":"2026-12-22","records":[]}
                  ]
                }
                """.trimIndent()
            ).isFailure
        )
        assertTrue(
            BackupCodec.decode(
                """
                {
                  "app":"GoodsCollecting",
                  "schemaVersion":1,
                  "wishes":[
                    {"title":"BadDate","targetCents":1000,"status":0,"createdDate":"2026-12-22 12:00:00","records":[]}
                  ]
                }
                """.trimIndent()
            ).isFailure
        )
    }
}
