package com.intelligentpos.app.feature.menu.domain

import com.intelligentpos.app.core.model.Platform
import com.intelligentpos.app.core.model.RecipeLine
import com.intelligentpos.app.core.model.Rupiah

data class MenuItem(
    val id: String = "",
    val brandId: String,
    val name: String,
    /** A platform with no entry does not sell this item. */
    val prices: Map<Platform, Rupiah> = emptyMap(),
    val recipe: List<RecipeLine> = emptyList(),
    val optionGroupIds: Set<String> = emptySet(),
)

data class MenuOption(
    val id: String = "",
    val name: String,
    /** Surcharge per platform; no entry means free. */
    val priceDeltas: Map<Platform, Rupiah> = emptyMap(),
    val recipeDeltas: List<RecipeLine> = emptyList(),
)

data class OptionGroup(
    val id: String = "",
    val brandId: String,
    val name: String,
    val minSelect: Int,
    val maxSelect: Int,
    val options: List<MenuOption> = emptyList(),
)
