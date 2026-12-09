package com.intelligentpos.app.core.ui

import com.intelligentpos.app.core.model.Platform
import com.intelligentpos.app.core.model.Quantity
import com.intelligentpos.app.core.model.RecipeLine
import com.intelligentpos.app.core.model.Rupiah
import kotlin.math.abs

/** A recipe row as typed. [subtract] is used by options, since number keyboards have no minus key. */
data class RecipeLineInput(val stockItemId: String, val qty: String = "", val subtract: Boolean = false)

/** Null if any amount cannot be read. */
fun List<RecipeLineInput>.toRecipeLines(): List<RecipeLine>? = map { input ->
    val qty = Quantity.parse(input.qty) ?: return null
    RecipeLine(input.stockItemId, if (input.subtract) Quantity(-qty.milli) else qty)
}

fun RecipeLine.toInput() = RecipeLineInput(stockItemId, Quantity(abs(qty.milli)).format(), qty.milli < 0)

/** Blank fields are left out. Null if any filled field cannot be read. */
fun Map<Platform, String>.toPrices(): Map<Platform, Rupiah>? =
    filterValues { it.isNotBlank() }.mapValues { (_, text) -> Rupiah.parse(text) ?: return null }

/** Plain digits: with thousands dots, typing one more digit would make the field unreadable. */
fun Map<Platform, Rupiah>.toPriceInputs(): Map<Platform, String> = mapValues { it.value.amount.toString() }
