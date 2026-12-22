package com.goodscollecting.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [WishEntity::class, SavingRecordEntity::class],
    version = 1,
    exportSchema = false
)
abstract class GoodsDatabase : RoomDatabase() {
    abstract fun goodsDao(): GoodsDao

    companion object {
        fun create(context: Context): GoodsDatabase =
            Room.databaseBuilder(
                context.applicationContext,
                GoodsDatabase::class.java,
                "goods_collecting.db"
            ).build()
    }
}
