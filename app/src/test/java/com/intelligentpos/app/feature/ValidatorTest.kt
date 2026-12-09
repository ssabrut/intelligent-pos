package com.intelligentpos.app.feature

import com.intelligentpos.app.core.model.Platform
import com.intelligentpos.app.core.model.Quantity
import com.intelligentpos.app.core.model.RecipeLine
import com.intelligentpos.app.core.model.Rupiah
import com.intelligentpos.app.core.model.StockUnit
import com.intelligentpos.app.core.validation.ValidationError
import com.intelligentpos.app.feature.menu.domain.MenuItem
import com.intelligentpos.app.feature.menu.domain.MenuOption
import com.intelligentpos.app.feature.menu.domain.MenuValidator
import com.intelligentpos.app.feature.menu.domain.OptionGroup
import com.intelligentpos.app.feature.stock.domain.StockItem
import com.intelligentpos.app.feature.stock.domain.StockType
import com.intelligentpos.app.feature.stock.domain.StockValidator
import org.junit.Assert.assertEquals
import org.junit.Test

class ValidatorTest {
    private val line = RecipeLine("sugar", Quantity(1_000))
    private val raw = StockItem(name = "Gula", type = StockType.RAW, unit = StockUnit.G)
    private val prep = StockItem(
        name = "Sirup", type = StockType.PREP, unit = StockUnit.ML,
        batchYield = Quantity(1_000_000), recipe = listOf(line),
    )

    @Test
    fun validStockItemsHaveNoErrors() {
        assertEquals(emptyList<ValidationError>(), StockValidator.validate(raw))
        assertEquals(emptyList<ValidationError>(), StockValidator.validate(prep))
    }

    @Test
    fun stockItemRules() {
        assertEquals(listOf(ValidationError.NAME_BLANK), StockValidator.validate(raw.copy(name = "  ")))
        assertEquals(listOf(ValidationError.YIELD_INVALID), StockValidator.validate(prep.copy(batchYield = null)))
        assertEquals(listOf(ValidationError.YIELD_INVALID), StockValidator.validate(prep.copy(batchYield = Quantity(0))))
        assertEquals(listOf(ValidationError.RAW_HAS_RECIPE), StockValidator.validate(raw.copy(recipe = listOf(line))))
        assertEquals(
            listOf(ValidationError.RECIPE_QTY_INVALID),
            StockValidator.validate(prep.copy(recipe = listOf(line.copy(qty = Quantity(0))))),
        )
        assertEquals(
            listOf(ValidationError.RECIPE_DUPLICATE),
            StockValidator.validate(prep.copy(recipe = listOf(line, line))),
        )
    }

    @Test
    fun menuItemRules() {
        val item = MenuItem(brandId = "b", name = "Es Kopi", prices = mapOf(Platform.GOFOOD to Rupiah(18_000)))
        assertEquals(emptyList<ValidationError>(), MenuValidator.validate(item))
        assertEquals(listOf(ValidationError.NAME_BLANK), MenuValidator.validate(item.copy(name = "")))
        assertEquals(
            listOf(ValidationError.PRICE_NEGATIVE),
            MenuValidator.validate(item.copy(prices = mapOf(Platform.GOFOOD to Rupiah(-1)))),
        )
        assertEquals(
            listOf(ValidationError.RECIPE_QTY_INVALID),
            MenuValidator.validate(item.copy(recipe = listOf(line.copy(qty = Quantity(-1))))),
        )
    }

    @Test
    fun optionGroupRules() {
        val option = MenuOption(name = "Less sugar", recipeDeltas = listOf(line.copy(qty = Quantity(-5_000))))
        val group = OptionGroup(brandId = "b", name = "Gula", minSelect = 0, maxSelect = 1, options = listOf(option))
        assertEquals(emptyList<ValidationError>(), MenuValidator.validate(group))
        assertEquals(
            listOf(ValidationError.SELECT_RANGE_INVALID),
            MenuValidator.validate(group.copy(minSelect = 2, maxSelect = 1)),
        )
        assertEquals(
            listOf(ValidationError.SELECT_RANGE_INVALID),
            MenuValidator.validate(group.copy(maxSelect = 0)),
        )
        assertEquals(
            listOf(ValidationError.MIN_EXCEEDS_OPTIONS),
            MenuValidator.validate(group.copy(minSelect = 2, maxSelect = 2)),
        )
        assertEquals(
            listOf(ValidationError.RECIPE_QTY_INVALID),
            MenuValidator.validate(group.copy(options = listOf(option.copy(recipeDeltas = listOf(line.copy(qty = Quantity(0))))))),
        )
        assertEquals(
            listOf(ValidationError.OPTION_NAME_DUPLICATE),
            MenuValidator.validate(group.copy(options = listOf(option, option.copy(name = "less SUGAR ")))),
        )
        assertEquals(
            listOf(ValidationError.OPTION_NAME_BLANK),
            MenuValidator.validate(group.copy(options = listOf(option.copy(name = " ")))),
        )
    }
}
