package com.intelligentpos.app.feature

import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import com.intelligentpos.app.core.model.Platform
import com.intelligentpos.app.core.model.Quantity
import com.intelligentpos.app.core.model.RecipeLine
import com.intelligentpos.app.core.model.Rupiah
import com.intelligentpos.app.core.ui.RecipeLineInput
import com.intelligentpos.app.core.validation.ValidationError
import com.intelligentpos.app.feature.brand.data.BrandRepository
import com.intelligentpos.app.feature.brand.domain.Brand
import com.intelligentpos.app.feature.brand.ui.BrandViewModel
import com.intelligentpos.app.feature.menu.data.MenuRepository
import com.intelligentpos.app.feature.menu.domain.MenuItem
import com.intelligentpos.app.feature.menu.ui.GroupForm
import com.intelligentpos.app.feature.menu.ui.MenuForm
import com.intelligentpos.app.feature.menu.ui.MenuViewModel
import com.intelligentpos.app.feature.menu.ui.OptionForm
import com.intelligentpos.app.feature.menu.ui.OptionGroupViewModel
import com.intelligentpos.app.feature.menu.ui.toForm
import com.intelligentpos.app.feature.stock.data.StockRepository
import com.intelligentpos.app.feature.stock.domain.StockType
import com.intelligentpos.app.feature.stock.ui.StockForm
import com.intelligentpos.app.feature.stock.ui.StockViewModel
import com.intelligentpos.app.testDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class ViewModelTest {
    private val db = testDatabase(ApplicationProvider.getApplicationContext())
    private val stockRepo = StockRepository(db)
    private val brandRepo = BrandRepository(db)
    private val menuRepo = MenuRepository(db)

    @Before
    fun setUp() = Dispatchers.setMain(Dispatchers.Unconfined)

    @After
    fun tearDown() {
        db.close()
        Dispatchers.resetMain()
    }

    private suspend fun brandId() =
        (brandRepo.save(Brand(name = "Kopi")) as com.intelligentpos.app.core.validation.ValidationResult.Valid).id

    @Test
    fun savingStockItemClosesEditorAndListsIt() = runBlocking {
        val vm = StockViewModel(stockRepo)
        vm.items.test {
            assertEquals(emptyList<Any>(), awaitItem())
            vm.open(StockForm(name = "Gula"))
            vm.save()
            assertEquals(listOf("Gula"), awaitItem().map { it.name })
        }
        withTimeout(5_000) { vm.editor.first { it.form == null } }
        Unit
    }

    @Test
    fun badQuantityKeepsFormAndShowsError() = runBlocking {
        val vm = StockViewModel(stockRepo)
        val form = StockForm(name = "Sirup", type = StockType.PREP, batchYield = "1.000")
        vm.open(form)

        vm.save()

        val state = withTimeout(5_000) { vm.editor.first { it.errors.isNotEmpty() } }
        assertEquals(listOf(ValidationError.QTY_FORMAT), state.errors)
        assertEquals(form, state.form)
    }

    @Test
    fun blankBrandNameShowsError() = runBlocking {
        val vm = BrandViewModel(brandRepo)
        vm.open(Brand(name = " "))

        vm.save()

        val state = withTimeout(5_000) { vm.editor.first { it.errors.isNotEmpty() } }
        assertEquals(listOf(ValidationError.NAME_BLANK), state.errors)
    }

    @Test
    fun menuFormBlankPriceMeansNotSold() = runBlocking {
        val brand = brandId()
        val vm = MenuViewModel(menuRepo, stockRepo, SavedStateHandle(mapOf("brandId" to brand)))
        vm.open(MenuForm(name = "Es Kopi", prices = mapOf(Platform.GOFOOD to "18.000", Platform.GRABFOOD to " ")))

        vm.save()

        withTimeout(5_000) { vm.editor.first { it.form == null } }
        val saved = menuRepo.observeItems(brand).first().single()
        assertEquals(mapOf(Platform.GOFOOD to Rupiah(18_000)), saved.prices)
    }

    @Test
    fun existingPriceCanBeEditedByTypingAnotherDigit() {
        val item = MenuItem(brandId = "b", name = "Es Kopi", prices = mapOf(Platform.GOFOOD to Rupiah(18_000)))
        val field = item.toForm().prices.getValue(Platform.GOFOOD)

        assertEquals(Rupiah(180_000), Rupiah.parse(field + "0"))
    }

    @Test
    fun optionGroupRejectsBadRangeAndSavesSubtraction() = runBlocking {
        val brand = brandId()
        val stockVm = StockViewModel(stockRepo)
        stockVm.open(StockForm(name = "Gula"))
        stockVm.save()
        val sugar = withTimeout(5_000) { stockRepo.observeActive().first { it.isNotEmpty() } }.single().id
        val vm = OptionGroupViewModel(menuRepo, stockRepo, SavedStateHandle(mapOf("brandId" to brand)))
        val form = GroupForm(
            name = "Gula", minSelect = "2", maxSelect = "1",
            options = listOf(OptionForm(name = "Kurang", recipe = listOf(RecipeLineInput(sugar, "5", subtract = true)))),
        )
        vm.open(form)
        vm.save()
        val rejected = withTimeout(5_000) { vm.editor.first { it.errors.isNotEmpty() } }
        assertEquals(listOf(ValidationError.SELECT_RANGE_INVALID), rejected.errors)

        vm.change(form.copy(minSelect = "0"))
        vm.save()

        withTimeout(5_000) { vm.editor.first { it.form == null } }
        val saved = menuRepo.observeGroups(brand).first().single()
        assertEquals(listOf(RecipeLine(sugar, Quantity(-5_000))), saved.options.single().recipeDeltas)
    }
}
