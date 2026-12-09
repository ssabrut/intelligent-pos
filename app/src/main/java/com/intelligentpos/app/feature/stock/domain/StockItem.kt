package com.intelligentpos.app.feature.stock.domain

import com.intelligentpos.app.core.model.Quantity
import com.intelligentpos.app.core.model.RecipeLine
import com.intelligentpos.app.core.model.StockUnit

enum class StockType { RAW, PREP }

/** A raw ingredient or a prep item. [id] is empty until first saved. */
data class StockItem(
    val id: String = "",
    val name: String,
    val type: StockType,
    val unit: StockUnit,
    /** PREP only: how much one batch of [recipe] produces. */
    val batchYield: Quantity? = null,
    val recipe: List<RecipeLine> = emptyList(),
)
