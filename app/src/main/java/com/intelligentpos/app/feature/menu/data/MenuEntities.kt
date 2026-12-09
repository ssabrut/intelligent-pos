package com.intelligentpos.app.feature.menu.data

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Junction
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.intelligentpos.app.core.model.Platform
import com.intelligentpos.app.feature.brand.data.BrandEntity
import com.intelligentpos.app.feature.stock.data.StockItemEntity

@Entity(
    tableName = "menu_item",
    foreignKeys = [ForeignKey(entity = BrandEntity::class, parentColumns = ["id"], childColumns = ["brandId"])],
    indices = [Index("brandId", "name", unique = true)],
)
data class MenuItemEntity(
    @PrimaryKey val id: String,
    val brandId: String,
    @ColumnInfo(collate = ColumnInfo.NOCASE) val name: String,
    val archived: Boolean = false,
)

@Entity(
    tableName = "menu_item_price",
    primaryKeys = ["menuItemId", "platform"],
    foreignKeys = [ForeignKey(entity = MenuItemEntity::class, parentColumns = ["id"], childColumns = ["menuItemId"])],
)
data class MenuItemPriceEntity(val menuItemId: String, val platform: Platform, val price: Long)

@Entity(
    tableName = "menu_recipe_line",
    primaryKeys = ["menuItemId", "stockItemId"],
    foreignKeys = [
        ForeignKey(entity = MenuItemEntity::class, parentColumns = ["id"], childColumns = ["menuItemId"]),
        ForeignKey(entity = StockItemEntity::class, parentColumns = ["id"], childColumns = ["stockItemId"]),
    ],
    indices = [Index("stockItemId")],
)
data class MenuRecipeLineEntity(val menuItemId: String, val stockItemId: String, val qtyMilli: Long)

@Entity(
    tableName = "option_group",
    foreignKeys = [ForeignKey(entity = BrandEntity::class, parentColumns = ["id"], childColumns = ["brandId"])],
    indices = [Index("brandId")],
)
data class OptionGroupEntity(
    @PrimaryKey val id: String,
    val brandId: String,
    val name: String,
    val minSelect: Int,
    val maxSelect: Int,
    val archived: Boolean = false,
)

@Entity(
    tableName = "menu_item_option_group",
    primaryKeys = ["menuItemId", "optionGroupId"],
    foreignKeys = [
        ForeignKey(entity = MenuItemEntity::class, parentColumns = ["id"], childColumns = ["menuItemId"]),
        ForeignKey(entity = OptionGroupEntity::class, parentColumns = ["id"], childColumns = ["optionGroupId"]),
    ],
    indices = [Index("optionGroupId")],
)
data class MenuItemOptionGroupEntity(val menuItemId: String, val optionGroupId: String)

@Entity(
    tableName = "option",
    foreignKeys = [ForeignKey(entity = OptionGroupEntity::class, parentColumns = ["id"], childColumns = ["groupId"])],
    indices = [Index("groupId")],
)
data class OptionEntity(
    @PrimaryKey val id: String,
    val groupId: String,
    val name: String,
    val archived: Boolean = false,
)

@Entity(
    tableName = "option_price",
    primaryKeys = ["optionId", "platform"],
    foreignKeys = [ForeignKey(entity = OptionEntity::class, parentColumns = ["id"], childColumns = ["optionId"])],
)
data class OptionPriceEntity(val optionId: String, val platform: Platform, val priceDelta: Long)

@Entity(
    tableName = "option_recipe_line",
    primaryKeys = ["optionId", "stockItemId"],
    foreignKeys = [
        ForeignKey(entity = OptionEntity::class, parentColumns = ["id"], childColumns = ["optionId"]),
        ForeignKey(entity = StockItemEntity::class, parentColumns = ["id"], childColumns = ["stockItemId"]),
    ],
    indices = [Index("stockItemId")],
)
data class OptionRecipeLineEntity(val optionId: String, val stockItemId: String, val qtyDeltaMilli: Long)

data class MenuItemAggregate(
    @Embedded val item: MenuItemEntity,
    @Relation(parentColumn = "id", entityColumn = "menuItemId") val prices: List<MenuItemPriceEntity>,
    @Relation(parentColumn = "id", entityColumn = "menuItemId") val recipe: List<MenuRecipeLineEntity>,
    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            MenuItemOptionGroupEntity::class,
            parentColumn = "menuItemId",
            entityColumn = "optionGroupId",
        ),
    )
    val groups: List<OptionGroupEntity>,
)

data class OptionAggregate(
    @Embedded val option: OptionEntity,
    @Relation(parentColumn = "id", entityColumn = "optionId") val prices: List<OptionPriceEntity>,
    @Relation(parentColumn = "id", entityColumn = "optionId") val recipe: List<OptionRecipeLineEntity>,
)

data class OptionGroupAggregate(
    @Embedded val group: OptionGroupEntity,
    @Relation(entity = OptionEntity::class, parentColumn = "id", entityColumn = "groupId")
    val options: List<OptionAggregate>,
)
