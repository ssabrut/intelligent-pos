package com.intelligentpos.app.feature.menu.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface MenuDao {
    @Transaction
    @Query("SELECT * FROM menu_item WHERE brandId = :brandId AND archived = 0 ORDER BY name")
    fun observeItems(brandId: String): Flow<List<MenuItemAggregate>>

    @Query("SELECT * FROM menu_item WHERE id = :id")
    suspend fun findItem(id: String): MenuItemEntity?

    @Query("SELECT * FROM menu_item WHERE brandId = :brandId AND name = :name")
    suspend fun findItemByName(brandId: String, name: String): MenuItemEntity?

    @Insert
    suspend fun insertItem(item: MenuItemEntity)

    @Update
    suspend fun updateItem(item: MenuItemEntity)

    @Query("DELETE FROM menu_item_price WHERE menuItemId = :menuItemId")
    suspend fun deletePrices(menuItemId: String)

    @Insert
    suspend fun insertPrices(prices: List<MenuItemPriceEntity>)

    @Query("DELETE FROM menu_recipe_line WHERE menuItemId = :menuItemId")
    suspend fun deleteRecipe(menuItemId: String)

    @Insert
    suspend fun insertRecipe(lines: List<MenuRecipeLineEntity>)

    @Query("DELETE FROM menu_item_option_group WHERE menuItemId = :menuItemId")
    suspend fun deleteLinks(menuItemId: String)

    @Insert
    suspend fun insertLinks(links: List<MenuItemOptionGroupEntity>)

    @Transaction
    @Query("SELECT * FROM option_group WHERE brandId = :brandId AND archived = 0 ORDER BY name")
    fun observeGroups(brandId: String): Flow<List<OptionGroupAggregate>>

    @Query("SELECT * FROM option_group WHERE id = :id")
    suspend fun findGroup(id: String): OptionGroupEntity?

    @Insert
    suspend fun insertGroup(group: OptionGroupEntity)

    @Update
    suspend fun updateGroup(group: OptionGroupEntity)

    @Query("SELECT * FROM `option` WHERE groupId = :groupId AND archived = 0")
    suspend fun activeOptions(groupId: String): List<OptionEntity>

    @Insert
    suspend fun insertOption(option: OptionEntity)

    @Update
    suspend fun updateOption(option: OptionEntity)

    @Query("DELETE FROM option_price WHERE optionId = :optionId")
    suspend fun deleteOptionPrices(optionId: String)

    @Insert
    suspend fun insertOptionPrices(prices: List<OptionPriceEntity>)

    @Query("DELETE FROM option_recipe_line WHERE optionId = :optionId")
    suspend fun deleteOptionRecipe(optionId: String)

    @Insert
    suspend fun insertOptionRecipe(lines: List<OptionRecipeLineEntity>)
}
