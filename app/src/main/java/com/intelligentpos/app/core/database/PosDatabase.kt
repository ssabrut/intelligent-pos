package com.intelligentpos.app.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.intelligentpos.app.feature.brand.data.BrandDao
import com.intelligentpos.app.feature.brand.data.BrandEntity
import com.intelligentpos.app.feature.menu.data.MenuDao
import com.intelligentpos.app.feature.menu.data.MenuItemEntity
import com.intelligentpos.app.feature.menu.data.MenuItemOptionGroupEntity
import com.intelligentpos.app.feature.menu.data.MenuItemPriceEntity
import com.intelligentpos.app.feature.menu.data.MenuRecipeLineEntity
import com.intelligentpos.app.feature.menu.data.OptionEntity
import com.intelligentpos.app.feature.menu.data.OptionGroupEntity
import com.intelligentpos.app.feature.menu.data.OptionPriceEntity
import com.intelligentpos.app.feature.menu.data.OptionRecipeLineEntity
import com.intelligentpos.app.feature.stock.data.PrepRecipeLineEntity
import com.intelligentpos.app.feature.stock.data.StockDao
import com.intelligentpos.app.feature.stock.data.StockItemEntity

/** Schema changes need a real Migration. Never fall back to destructive migration: it wipes the shop's data. */
@Database(
    version = 1,
    exportSchema = true,
    entities = [
        BrandEntity::class,
        StockItemEntity::class,
        PrepRecipeLineEntity::class,
        MenuItemEntity::class,
        MenuItemPriceEntity::class,
        MenuRecipeLineEntity::class,
        OptionGroupEntity::class,
        MenuItemOptionGroupEntity::class,
        OptionEntity::class,
        OptionPriceEntity::class,
        OptionRecipeLineEntity::class,
    ],
)
abstract class PosDatabase : RoomDatabase() {
    abstract fun brandDao(): BrandDao
    abstract fun stockDao(): StockDao
    abstract fun menuDao(): MenuDao
}
