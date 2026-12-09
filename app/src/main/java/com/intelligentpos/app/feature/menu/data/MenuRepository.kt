package com.intelligentpos.app.feature.menu.data

import androidx.room.withTransaction
import com.intelligentpos.app.core.database.PosDatabase
import com.intelligentpos.app.core.model.Quantity
import com.intelligentpos.app.core.model.RecipeLine
import com.intelligentpos.app.core.model.Rupiah
import com.intelligentpos.app.core.validation.ValidationError
import com.intelligentpos.app.core.validation.ValidationResult
import com.intelligentpos.app.core.validation.archivedName
import com.intelligentpos.app.feature.menu.domain.MenuItem
import com.intelligentpos.app.feature.menu.domain.MenuOption
import com.intelligentpos.app.feature.menu.domain.MenuValidator
import com.intelligentpos.app.feature.menu.domain.OptionGroup
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject

class MenuRepository @Inject constructor(private val db: PosDatabase) {
    private val dao = db.menuDao()

    fun observeItems(brandId: String): Flow<List<MenuItem>> =
        dao.observeItems(brandId).map { list -> list.map { it.toDomain() } }

    fun observeGroups(brandId: String): Flow<List<OptionGroup>> =
        dao.observeGroups(brandId).map { list -> list.map { it.toDomain() } }

    suspend fun saveItem(item: MenuItem): ValidationResult = db.withTransaction {
        val name = item.name.trim()
        val errors = MenuValidator.validate(item).toMutableList()

        if (!isActiveBrand(item.brandId)) errors += ValidationError.ITEM_UNAVAILABLE
        val existing = if (item.id.isEmpty()) null else dao.findItem(item.id)
        if (item.id.isNotEmpty() && (existing?.archived != false || existing.brandId != item.brandId)) {
            errors += ValidationError.ITEM_UNAVAILABLE
        }
        val sameName = dao.findItemByName(item.brandId, name)
        if (sameName != null && sameName.id != item.id) errors += ValidationError.NAME_TAKEN
        if (!allStockActive(item.recipe)) errors += ValidationError.ITEM_UNAVAILABLE
        val groupsOk = item.optionGroupIds.all { groupId ->
            val group = dao.findGroup(groupId)
            group != null && !group.archived && group.brandId == item.brandId
        }
        if (!groupsOk) errors += ValidationError.GROUP_UNAVAILABLE
        if (errors.isNotEmpty()) return@withTransaction ValidationResult.Invalid(errors.distinct())

        val id = item.id.ifEmpty { UUID.randomUUID().toString() }
        val entity = MenuItemEntity(id, item.brandId, name)
        if (existing == null) dao.insertItem(entity) else dao.updateItem(entity)
        dao.deletePrices(id)
        dao.insertPrices(item.prices.map { (platform, price) -> MenuItemPriceEntity(id, platform, price.amount) })
        dao.deleteRecipe(id)
        dao.insertRecipe(item.recipe.map { MenuRecipeLineEntity(id, it.stockItemId, it.qty.milli) })
        dao.deleteLinks(id)
        dao.insertLinks(item.optionGroupIds.map { MenuItemOptionGroupEntity(id, it) })
        ValidationResult.Valid(id)
    }

    suspend fun archiveItem(id: String) = db.withTransaction {
        val item = dao.findItem(id)
        if (item != null && !item.archived) {
            dao.updateItem(item.copy(name = archivedName(item.name, id), archived = true))
        }
    }

    suspend fun saveGroup(group: OptionGroup): ValidationResult = db.withTransaction {
        val errors = MenuValidator.validate(group).toMutableList()

        if (!isActiveBrand(group.brandId)) errors += ValidationError.ITEM_UNAVAILABLE
        val existing = if (group.id.isEmpty()) null else dao.findGroup(group.id)
        if (group.id.isNotEmpty() && (existing?.archived != false || existing.brandId != group.brandId)) {
            errors += ValidationError.ITEM_UNAVAILABLE
        }
        val currentOptions = if (existing == null) emptyList() else dao.activeOptions(group.id)
        val currentIds = currentOptions.map { it.id }.toSet()
        if (group.options.any { it.id.isNotEmpty() && it.id !in currentIds }) {
            errors += ValidationError.ITEM_UNAVAILABLE
        }
        if (!group.options.all { allStockActive(it.recipeDeltas) }) errors += ValidationError.ITEM_UNAVAILABLE
        if (errors.isNotEmpty()) return@withTransaction ValidationResult.Invalid(errors.distinct())

        val id = group.id.ifEmpty { UUID.randomUUID().toString() }
        val entity = OptionGroupEntity(id, group.brandId, group.name.trim(), group.minSelect, group.maxSelect)
        if (existing == null) dao.insertGroup(entity) else dao.updateGroup(entity)

        val keptIds = group.options.map { it.id }.toSet()
        currentOptions.filter { it.id !in keptIds }.forEach { dao.updateOption(it.copy(archived = true)) }
        group.options.forEach { saveOption(id, it) }
        ValidationResult.Valid(id)
    }

    /** Menu items stop offering an archived group; their links are filtered out on read. */
    suspend fun archiveGroup(id: String) = db.withTransaction {
        val group = dao.findGroup(id)
        if (group != null && !group.archived) dao.updateGroup(group.copy(archived = true))
    }

    /** The subset of [ids] that are still active groups of this brand. */
    suspend fun activeGroupIds(brandId: String, ids: Set<String>): Set<String> = ids.filter { id ->
        val group = dao.findGroup(id)
        group != null && !group.archived && group.brandId == brandId
    }.toSet()

    private suspend fun saveOption(groupId: String, option: MenuOption) {
        val id = option.id.ifEmpty { UUID.randomUUID().toString() }
        val entity = OptionEntity(id, groupId, option.name.trim())
        if (option.id.isEmpty()) dao.insertOption(entity) else dao.updateOption(entity)
        dao.deleteOptionPrices(id)
        dao.insertOptionPrices(option.priceDeltas.map { (platform, price) -> OptionPriceEntity(id, platform, price.amount) })
        dao.deleteOptionRecipe(id)
        dao.insertOptionRecipe(option.recipeDeltas.map { OptionRecipeLineEntity(id, it.stockItemId, it.qty.milli) })
    }

    private suspend fun isActiveBrand(id: String) = db.brandDao().findById(id)?.archived == false

    private suspend fun allStockActive(lines: List<RecipeLine>) =
        lines.all { db.stockDao().findById(it.stockItemId)?.archived == false }

    private fun MenuItemAggregate.toDomain() = MenuItem(
        id = item.id,
        brandId = item.brandId,
        name = item.name,
        prices = prices.associate { it.platform to Rupiah(it.price) },
        recipe = recipe.map { RecipeLine(it.stockItemId, Quantity(it.qtyMilli)) },
        optionGroupIds = groups.filterNot { it.archived }.map { it.id }.toSet(),
    )

    private fun OptionGroupAggregate.toDomain() = OptionGroup(
        id = group.id,
        brandId = group.brandId,
        name = group.name,
        minSelect = group.minSelect,
        maxSelect = group.maxSelect,
        options = options.filterNot { it.option.archived }
            .sortedBy { it.option.name.lowercase() }
            .map { aggregate ->
                MenuOption(
                    id = aggregate.option.id,
                    name = aggregate.option.name,
                    priceDeltas = aggregate.prices.associate { it.platform to Rupiah(it.priceDelta) },
                    recipeDeltas = aggregate.recipe.map { RecipeLine(it.stockItemId, Quantity(it.qtyDeltaMilli)) },
                )
            },
    )
}
