package com.goodscollecting.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        WishEntity::class,
        SavingRecordEntity::class,
        DisciplineHabitEntity::class,
        DisciplineLedgerEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class GoodsDatabase : RoomDatabase() {
    abstract fun goodsDao(): GoodsDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE wish_item ADD COLUMN icon_image_path TEXT DEFAULT NULL")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS saving_record_new (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        wish_id INTEGER,
                        source TEXT NOT NULL,
                        amount_cents INTEGER NOT NULL,
                        record_date TEXT NOT NULL,
                        FOREIGN KEY(wish_id) REFERENCES wish_item(id) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO saving_record_new (id, wish_id, source, amount_cents, record_date)
                    SELECT id, wish_id, source, amount_cents, record_date FROM saving_record
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE saving_record")
                db.execSQL("ALTER TABLE saving_record_new RENAME TO saving_record")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_saving_record_wish_id ON saving_record (wish_id)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_saving_record_record_date ON saving_record (record_date)")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS discipline_habit (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        title TEXT NOT NULL,
                        points_per_log INTEGER NOT NULL,
                        created_date TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS discipline_ledger (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        habit_id INTEGER,
                        title TEXT NOT NULL,
                        points_delta INTEGER NOT NULL,
                        record_date TEXT NOT NULL,
                        FOREIGN KEY(habit_id) REFERENCES discipline_habit(id) ON UPDATE NO ACTION ON DELETE SET NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_discipline_ledger_habit_id ON discipline_ledger (habit_id)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_discipline_ledger_record_date ON discipline_ledger (record_date)")
            }
        }

        fun create(context: Context): GoodsDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                GoodsDatabase::class.java,
                "goods_collecting.db"
            )
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                .build()
    }
}
