package com.intelligentpos.app.feature.menu.domain

import com.intelligentpos.app.core.validation.ValidationError

object MenuValidator {
    fun validate(item: MenuItem): List<ValidationError> = buildList {
        if (item.name.isBlank()) add(ValidationError.NAME_BLANK)
        if (item.prices.values.any { it.amount < 0 }) add(ValidationError.PRICE_NEGATIVE)
        if (item.recipe.any { it.qty.milli <= 0 }) add(ValidationError.RECIPE_QTY_INVALID)
        if (item.recipe.distinctBy { it.stockItemId }.size != item.recipe.size) {
            add(ValidationError.RECIPE_DUPLICATE)
        }
    }

    fun validate(group: OptionGroup): List<ValidationError> = buildList {
        if (group.name.isBlank()) add(ValidationError.NAME_BLANK)
        if (group.minSelect < 0 || group.maxSelect < 1 || group.minSelect > group.maxSelect) {
            add(ValidationError.SELECT_RANGE_INVALID)
        } else if (group.minSelect > group.options.size) {
            add(ValidationError.MIN_EXCEEDS_OPTIONS)
        }
        val names = group.options.map { it.name.trim().lowercase() }
        if (names.any { it.isEmpty() }) add(ValidationError.OPTION_NAME_BLANK)
        if (names.distinct().size != names.size) add(ValidationError.OPTION_NAME_DUPLICATE)
        if (group.options.any { o -> o.priceDeltas.values.any { it.amount < 0 } }) {
            add(ValidationError.PRICE_NEGATIVE)
        }
        if (group.options.any { o -> o.recipeDeltas.any { it.qty.milli == 0L } }) {
            add(ValidationError.RECIPE_QTY_INVALID)
        }
        if (group.options.any { o -> o.recipeDeltas.distinctBy { it.stockItemId }.size != o.recipeDeltas.size }) {
            add(ValidationError.RECIPE_DUPLICATE)
        }
    }
}
