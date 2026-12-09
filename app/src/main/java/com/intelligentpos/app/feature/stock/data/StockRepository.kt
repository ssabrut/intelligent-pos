package com.intelligentpos.app.feature.stock.data

import androidx.room.withTransaction
import com.intelligentpos.app.core.database.PosDatabase
import com.intelligentpos.app.core.model.Quantity
import com.intelligentpos.app.core.model.RecipeLine
import com.intelligentpos.app.core.validation.ArchiveResult
import com.intelligentpos.app.core.validation.ValidationError
import com.intelligentpos.app.core.validation.ValidationResult
import com.intelligentpos.app.core.validation.archivedName
import com.intelligentpos.app.feature.stock.domain.StockItem
import com.intelligentpos.app.feature.stock.domain.StockType
import com.intelligentpos.app.feature.stock.domain.StockValidator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject

class StockRepository @Inject constructor(private val db: PosDatabase) {
    private val dao = db.stockDao()

    fun observeActive(): Flow<List<StockItem>> =
        dao.observeActive().map { list -> list.map { it.toDomain() } }

    suspend fun save(item: StockItem): ValidationResult = db.withTransaction {
        val name = item.name.trim()
        val errors = StockValidator.validate(item).toMutableList()

        val existing = if (item.id.isEmpty()) null else dao.findById(item.id)
        if (item.id.isNotEmpty() && existing?.archived != false) errors += ValidationError.ITEM_UNAVAILABLE
        val sameName = dao.findByName(name)
        if (sameName != null && sameName.id != item.id) errors += ValidationError.NAME_TAKEN
        if (existing != null) {
            if (existing.type != item.type) errors += ValidationError.TYPE_LOCKED
            // Changing the unit would silently change what every recipe amount means.
            if (existing.unit != item.unit && dao.usages(item.id).isNotEmpty()) {
                errors += ValidationError.UNIT_LOCKED
            }
        }
        item.recipe.forEach { line ->
            val ingredient = dao.findById(line.stockItemId)
            if (ingredient == null || ingredient.archived) {
                errors += ValidationError.ITEM_UNAVAILABLE
            } else if (ingredient.type != StockType.RAW) {
                errors += ValidationError.INGREDIENT_NOT_RAW
            }
        }
        if (errors.isNotEmpty()) return@withTransaction ValidationResult.Invalid(errors.distinct())

        val id = item.id.ifEmpty { UUID.randomUUID().toString() }
        val entity = StockItemEntity(id, name, item.type, item.unit, item.batchYield?.milli)
        if (existing == null) dao.insert(entity) else dao.update(entity)
        dao.deleteRecipe(id)
        dao.insertRecipe(item.recipe.map { PrepRecipeLineEntity(id, it.stockItemId, it.qty.milli) })
        ValidationResult.Valid(id)
    }

    suspend fun archive(id: String): ArchiveResult = db.withTransaction {
        val item = dao.findById(id)
        if (item == null || item.archived) return@withTransaction ArchiveResult.Archived
        val usedBy = dao.usages(id)
        if (usedBy.isNotEmpty()) return@withTransaction ArchiveResult.InUse(usedBy.distinct())
        dao.update(item.copy(name = archivedName(item.name, id), archived = true))
        ArchiveResult.Archived
    }

    private fun StockItemWithRecipe.toDomain() = StockItem(
        id = item.id,
        name = item.name,
        type = item.type,
        unit = item.unit,
        batchYield = item.batchYieldMilli?.let(::Quantity),
        recipe = recipe.map { RecipeLine(it.ingredientId, Quantity(it.qtyMilli)) },
    )
}
