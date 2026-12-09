package com.intelligentpos.app.core.model

/** How much of one stock item is used. Negative only inside an option ("less sugar"). */
data class RecipeLine(val stockItemId: String, val qty: Quantity)
