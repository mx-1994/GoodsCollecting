package com.goodscollecting.app

import android.app.Application
import com.goodscollecting.app.data.CardIconStorage
import com.goodscollecting.app.data.GoodsDatabase
import com.goodscollecting.app.data.GoodsRepository

class GoodsCollectingApp : Application() {
    val database: GoodsDatabase by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        GoodsDatabase.create(this)
    }

    val iconStorage: CardIconStorage by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        CardIconStorage(this)
    }

    val repository: GoodsRepository by lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
        GoodsRepository(database.goodsDao(), iconStorage)
    }
}
