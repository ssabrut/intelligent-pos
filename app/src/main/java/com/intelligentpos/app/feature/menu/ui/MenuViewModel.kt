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
import com.intelligentpos.app.feature.menu.domain.MenuItem
import com.intelligentpos.app.feature.stock.data.StockRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class MenuForm(
    val id: String = "",
    val name: String = "",
    val prices: Map<Platform, String> = emptyMap(),
    val recipe: List<RecipeLineInput> = emptyList(),
    val optionGroupIds: Set<String> = emptySet(),
)

fun MenuItem.toForm() = MenuForm(id, name, prices.toPriceInputs(), recipe.map { it.toInput() }, optionGroupIds)

@HiltViewModel
class MenuViewModel @Inject constructor(
    private val repository: MenuRepository,
    stockRepository: StockRepository,
    savedState: SavedStateHandle,
) : EditorViewModel<MenuForm>() {
    private val brandId: String = checkNotNull(savedState["brandId"])

    val items = repository.observeItems(brandId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val groups = repository.observeGroups(brandId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val stock = stockRepository.observeActive()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun archive() {
        val id = state.value.form?.id?.takeIf { it.isNotEmpty() } ?: return
        viewModelScope.launch {
            repository.archiveItem(id)
            close()
        }
    }

    override suspend fun submit(form: MenuForm): ValidationResult {
        val prices = form.prices.toPrices()
        val recipe = form.recipe.toRecipeLines()
        if (prices == null || recipe == null) {
            return ValidationResult.Invalid(
                listOfNotNull(
                    ValidationError.PRICE_FORMAT.takeIf { prices == null },
                    ValidationError.QTY_FORMAT.takeIf { recipe == null },
                ),
            )
        }
        // A group archived while this form was open is simply dropped.
        val groupIds = repository.activeGroupIds(brandId, form.optionGroupIds)
        return repository.saveItem(MenuItem(form.id, brandId, form.name, prices, recipe, groupIds))
    }
}
