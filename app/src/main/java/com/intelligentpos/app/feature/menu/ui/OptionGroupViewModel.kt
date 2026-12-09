package com.intelligentpos.app.feature.menu.ui

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.intelligentpos.app.core.model.Platform
import com.intelligentpos.app.core.ui.EditorViewModel
import com.intelligentpos.app.core.ui.RecipeLineInput
import com.intelligentpos.app.core.ui.toInput
import com.intelligentpos.app.core.ui.toPriceInputs
import com.intelligentpos.app.core.ui.toPrices
import com.intelligentpos.app.core.ui.toRecipeLines
import com.intelligentpos.app.core.validation.ValidationError
import com.intelligentpos.app.core.validation.ValidationResult
import com.intelligentpos.app.feature.menu.data.MenuRepository
import com.intelligentpos.app.feature.menu.domain.MenuOption
import com.intelligentpos.app.feature.menu.domain.OptionGroup
import com.intelligentpos.app.feature.stock.data.StockRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class OptionForm(
    val id: String = "",
    val name: String = "",
    val prices: Map<Platform, String> = emptyMap(),
    val recipe: List<RecipeLineInput> = emptyList(),
)

data class GroupForm(
    val id: String = "",
    val name: String = "",
    val minSelect: String = "0",
    val maxSelect: String = "1",
    val options: List<OptionForm> = emptyList(),
)

fun OptionGroup.toForm() = GroupForm(
    id, name, minSelect.toString(), maxSelect.toString(),
    options.map { o -> OptionForm(o.id, o.name, o.priceDeltas.toPriceInputs(), o.recipeDeltas.map { it.toInput() }) },
)

@HiltViewModel
class OptionGroupViewModel @Inject constructor(
    private val repository: MenuRepository,
    stockRepository: StockRepository,
    savedState: SavedStateHandle,
) : EditorViewModel<GroupForm>() {
    private val brandId: String = checkNotNull(savedState["brandId"])

    val groups = repository.observeGroups(brandId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val stock = stockRepository.observeActive()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun archive() {
        val id = state.value.form?.id?.takeIf { it.isNotEmpty() } ?: return
        viewModelScope.launch {
            repository.archiveGroup(id)
            close()
        }
    }

    override suspend fun submit(form: GroupForm): ValidationResult {
        val min = form.minSelect.trim().toIntOrNull()
        val max = form.maxSelect.trim().toIntOrNull()
        if (min == null || max == null) return invalid(ValidationError.NUMBER_FORMAT)
        val options = form.options.map { option ->
            MenuOption(
                id = option.id,
                name = option.name,
                priceDeltas = option.prices.toPrices() ?: return invalid(ValidationError.PRICE_FORMAT),
                recipeDeltas = option.recipe.toRecipeLines() ?: return invalid(ValidationError.QTY_FORMAT),
            )
        }
        return repository.saveGroup(OptionGroup(form.id, brandId, form.name, min, max, options))
    }

    private fun invalid(error: ValidationError) = ValidationResult.Invalid(listOf(error))
}
