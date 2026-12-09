package com.intelligentpos.app.feature

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.intelligentpos.app.core.model.Platform
import com.intelligentpos.app.core.model.Quantity
import com.intelligentpos.app.core.model.RecipeLine
import com.intelligentpos.app.core.model.Rupiah
import com.intelligentpos.app.core.model.StockUnit
import com.intelligentpos.app.core.validation.ArchiveResult
import com.intelligentpos.app.core.validation.ValidationError
import com.intelligentpos.app.core.validation.ValidationResult
import com.intelligentpos.app.feature.brand.data.BrandRepository
import com.intelligentpos.app.feature.brand.domain.Brand
import com.intelligentpos.app.feature.menu.data.MenuRepository
import com.intelligentpos.app.feature.menu.domain.MenuItem
import com.intelligentpos.app.feature.menu.domain.MenuOption
import com.intelligentpos.app.feature.menu.domain.OptionGroup
import com.intelligentpos.app.feature.stock.data.StockRepository
import com.intelligentpos.app.feature.stock.domain.StockItem
import com.intelligentpos.app.feature.stock.domain.StockType
import com.intelligentpos.app.testDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class RepositoryTest {
    private val db = testDatabase(ApplicationProvider.getApplicationContext())
    private val brands = BrandRepository(db)
    private val stock = StockRepository(db)
    private val menu = MenuRepository(db)

    @After
    fun close() = db.close()

    private fun ValidationResult.id() = (this as ValidationResult.Valid).id
    private fun invalid(vararg errors: ValidationError) = ValidationResult.Invalid(errors.toList())
    private fun raw(name: String, unit: StockUnit = StockUnit.G) =
        StockItem(name = name, type = StockType.RAW, unit = unit)
    private fun use(id: String, milli: Long = 1_000) = RecipeLine(id, Quantity(milli))

    @Test
    fun duplicateNameIsRejectedNotThrown() = runBlocking {
        stock.save(raw("Gula")).id()
        assertEquals(invalid(ValidationError.NAME_TAKEN), stock.save(raw(" gula ")))

        brands.save(Brand(name = "Kopi")).id()
        assertEquals(invalid(ValidationError.NAME_TAKEN), brands.save(Brand(name = "KOPI")))
    }

    @Test
    fun menuItemRoundTripsAndMissingPriceMeansNotSold() = runBlocking {
        val sugar = stock.save(raw("Gula")).id()
        val brand = brands.save(Brand(name = "Kopi")).id()
        val group = menu.saveGroup(
            OptionGroup(brandId = brand, name = "Ukuran", minSelect = 0, maxSelect = 1,
                options = listOf(MenuOption(name = "Besar", priceDeltas = mapOf(Platform.GOFOOD to Rupiah(3_000))))),
        ).id()
        val item = MenuItem(
            brandId = brand, name = "Es Kopi", prices = mapOf(Platform.GOFOOD to Rupiah(18_000)),
            recipe = listOf(use(sugar, 15_000)), optionGroupIds = setOf(group),
        )

        val id = menu.saveItem(item).id()

        assertEquals(listOf(item.copy(id = id)), menu.observeItems(brand).first())
    }

    @Test
    fun saveIsAllOrNothing() = runBlocking {
        val sugar = stock.save(raw("Gula")).id()
        val brand = brands.save(Brand(name = "Kopi")).id()
        db.openHelper.writableDatabase.execSQL(
            "CREATE TRIGGER boom BEFORE INSERT ON menu_recipe_line BEGIN SELECT RAISE(ABORT, 'boom'); END"
        )

        assertThrows(Exception::class.java) {
            runBlocking {
                menu.saveItem(
                    MenuItem(brandId = brand, name = "Es Kopi",
                        prices = mapOf(Platform.GOFOOD to Rupiah(1)), recipe = listOf(use(sugar))),
                )
            }
        }
        assertEquals(emptyList<MenuItem>(), menu.observeItems(brand).first())
    }

    @Test
    fun prepIngredientsMustBeRaw() = runBlocking {
        val sugar = stock.save(raw("Gula")).id()
        val syrup = StockItem(name = "Sirup", type = StockType.PREP, unit = StockUnit.ML,
            batchYield = Quantity(1_000_000), recipe = listOf(use(sugar)))
        val syrupId = stock.save(syrup).id()

        assertEquals(
            invalid(ValidationError.INGREDIENT_NOT_RAW),
            stock.save(syrup.copy(name = "Sirup 2", recipe = listOf(use(syrupId)))),
        )
    }

    @Test
    fun usedStockItemCannotBeArchivedOrChangeUnit() = runBlocking {
        val sugar = stock.save(raw("Gula")).id()
        val prep = stock.save(StockItem(name = "Sirup", type = StockType.PREP, unit = StockUnit.ML,
            batchYield = Quantity(1_000), recipe = listOf(use(sugar)))).id()

        assertEquals(ArchiveResult.InUse(listOf("Sirup")), stock.archive(sugar))
        assertEquals(
            invalid(ValidationError.UNIT_LOCKED),
            stock.save(raw("Gula", StockUnit.PCS).copy(id = sugar)),
        )

        assertEquals(ArchiveResult.Archived, stock.archive(prep))
        assertEquals(ArchiveResult.Archived, stock.archive(sugar))
        assertEquals(emptyList<StockItem>(), stock.observeActive().first())
        // The name is free again.
        stock.save(raw("Gula")).id()
        Unit
    }

    @Test
    fun removedOptionIsArchivedAndFreesItsIngredient() = runBlocking {
        val sugar = stock.save(raw("Gula")).id()
        val brand = brands.save(Brand(name = "Kopi")).id()
        val group = OptionGroup(brandId = brand, name = "Tambahan", minSelect = 0, maxSelect = 2,
            options = listOf(MenuOption(name = "Manis", recipeDeltas = listOf(use(sugar, 5_000))),
                MenuOption(name = "Kurang manis", recipeDeltas = listOf(use(sugar, -5_000)))))
        val id = menu.saveGroup(group).id()
        assertEquals(
            ArchiveResult.InUse(listOf("Tambahan: Kurang manis", "Tambahan: Manis")),
            stock.archive(sugar).let { (it as ArchiveResult.InUse).copy(usedBy = it.usedBy.sorted()) },
        )

        val saved = menu.observeGroups(brand).first().single()
        menu.saveGroup(saved.copy(options = emptyList())).id()

        assertEquals(emptyList<MenuOption>(), menu.observeGroups(brand).first().single().options)
        assertEquals(id, saved.id)
        assertEquals(ArchiveResult.Archived, stock.archive(sugar))
    }

    @Test
    fun menuItemCannotUseAnotherBrandsGroup() = runBlocking {
        val kopi = brands.save(Brand(name = "Kopi")).id()
        val ayam = brands.save(Brand(name = "Ayam")).id()
        val group = menu.saveGroup(OptionGroup(brandId = ayam, name = "Sambal", minSelect = 0, maxSelect = 1)).id()

        assertEquals(
            invalid(ValidationError.GROUP_UNAVAILABLE),
            menu.saveItem(MenuItem(brandId = kopi, name = "Es Kopi", optionGroupIds = setOf(group))),
        )
    }

    @Test
    fun archivedGroupDisappearsFromMenuItems() = runBlocking {
        val brand = brands.save(Brand(name = "Kopi")).id()
        val group = menu.saveGroup(OptionGroup(brandId = brand, name = "Es", minSelect = 0, maxSelect = 1)).id()
        menu.saveItem(MenuItem(brandId = brand, name = "Es Kopi", optionGroupIds = setOf(group))).id()

        menu.archiveGroup(group)

        assertEquals(emptySet<String>(), menu.observeItems(brand).first().single().optionGroupIds)
    }
}
