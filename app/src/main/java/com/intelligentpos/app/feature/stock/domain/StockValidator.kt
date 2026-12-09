package com.intelligentpos.app.feature.stock.domain

import com.intelligentpos.app.core.validation.ValidationError

object StockValidator {
    fun validate(item: StockItem): List<ValidationError> = buildList {
        if (item.name.isBlank()) add(ValidationError.NAME_BLANK)
        when (item.type) {
            StockType.RAW ->
                if (item.recipe.isNotEmpty() || item.batchYield != null) add(ValidationError.RAW_HAS_RECIPE)
            StockType.PREP -> {
                if (item.batchYield == null || item.batchYield.milli <= 0) add(ValidationError.YIELD_INVALID)
                if (item.recipe.any { it.qty.milli <= 0 }) add(ValidationError.RECIPE_QTY_INVALID)
                if (item.recipe.distinctBy { it.stockItemId }.size != item.recipe.size) {
                    add(ValidationError.RECIPE_DUPLICATE)
                }
            }
        }
    }
}
