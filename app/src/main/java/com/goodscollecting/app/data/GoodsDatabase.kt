package com.goodscollecting.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [WishEntity::class, SavingRecordEntity::class],
    version = 2,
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

        fun create(context: Context): GoodsDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                GoodsDatabase::class.java,
                "goods_collecting.db"
            )
                .addMigrations(MIGRATION_1_2)
                .build()
    }
}
