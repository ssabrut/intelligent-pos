package com.intelligentpos.app.feature.stock.data

import androidx.room.ColumnInfo
import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Transaction
import androidx.room.Update
import com.intelligentpos.app.core.model.StockUnit
import com.intelligentpos.app.feature.stock.domain.StockType
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "stock_item", indices = [Index("name", unique = true)])
data class StockItemEntity(
    @PrimaryKey val id: String,
    @ColumnInfo(collate = ColumnInfo.NOCASE) val name: String,
    val type: StockType,
    val unit: StockUnit,
    val batchYieldMilli: Long?,
    val archived: Boolean = false,
)

@Entity(
    tableName = "prep_recipe_line",
    primaryKeys = ["prepId", "ingredientId"],
    foreignKeys = [
        ForeignKey(entity = StockItemEntity::class, parentColumns = ["id"], childColumns = ["prepId"]),
        ForeignKey(entity = StockItemEntity::class, parentColumns = ["id"], childColumns = ["ingredientId"]),
    ],
    indices = [Index("ingredientId")],
)
data class PrepRecipeLineEntity(val prepId: String, val ingredientId: String, val qtyMilli: Long)

data class StockItemWithRecipe(
    @Embedded val item: StockItemEntity,
    @Relation(parentColumn = "id", entityColumn = "prepId") val recipe: List<PrepRecipeLineEntity>,
)

@Dao
interface StockDao {
    @Transaction
    @Query("SELECT * FROM stock_item WHERE archived = 0 ORDER BY name")
    fun observeActive(): Flow<List<StockItemWithRecipe>>

    @Query("SELECT * FROM stock_item WHERE id = :id")
    suspend fun findById(id: String): StockItemEntity?

    @Query("SELECT * FROM stock_item WHERE name = :name")
    suspend fun findByName(name: String): StockItemEntity?

    @Insert
    suspend fun insert(item: StockItemEntity)

    @Update
    suspend fun update(item: StockItemEntity)

    @Query("DELETE FROM prep_recipe_line WHERE prepId = :prepId")
    suspend fun deleteRecipe(prepId: String)

    @Insert
    suspend fun insertRecipe(lines: List<PrepRecipeLineEntity>)

    /** Names of everything still active that uses this stock item. */
    @Query(
        """
        SELECT p.name FROM prep_recipe_line l
            JOIN stock_item p ON p.id = l.prepId
            WHERE l.ingredientId = :id AND p.archived = 0
        UNION ALL
        SELECT m.name FROM menu_recipe_line l
            JOIN menu_item m ON m.id = l.menuItemId
            JOIN brand b ON b.id = m.brandId
            WHERE l.stockItemId = :id AND m.archived = 0 AND b.archived = 0
        UNION ALL
        SELECT g.name || ': ' || o.name FROM option_recipe_line l
            JOIN `option` o ON o.id = l.optionId
            JOIN option_group g ON g.id = o.groupId
            JOIN brand b ON b.id = g.brandId
            WHERE l.stockItemId = :id AND o.archived = 0 AND g.archived = 0 AND b.archived = 0
        """
    )
    suspend fun usages(id: String): List<String>
}
