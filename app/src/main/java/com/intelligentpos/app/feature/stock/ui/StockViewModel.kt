package com.intelligentpos.app.feature.stock.ui

import androidx.lifecycle.viewModelScope
import com.intelligentpos.app.core.model.Quantity
import com.intelligentpos.app.core.model.StockUnit
import com.intelligentpos.app.core.ui.EditorViewModel
import com.intelligentpos.app.core.ui.RecipeLineInput
import com.intelligentpos.app.core.ui.toInput
import com.intelligentpos.app.core.ui.toRecipeLines
import com.intelligentpos.app.core.validation.ArchiveResult
import com.intelligentpos.app.core.validation.ValidationError
import com.intelligentpos.app.core.validation.ValidationResult
import com.intelligentpos.app.feature.stock.data.StockRepository
import com.intelligentpos.app.feature.stock.domain.StockItem
import com.intelligentpos.app.feature.stock.domain.StockType
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class StockForm(
    val id: String = "",
    val name: String = "",
    val type: StockType = StockType.RAW,
    val unit: StockUnit = StockUnit.G,
    val batchYield: String = "",
    val recipe: List<RecipeLineInput> = emptyList(),
)

fun StockItem.toForm() = StockForm(id, name, type, unit, batchYield?.format().orEmpty(), recipe.map { it.toInput() })

@HiltViewModel
class StockViewModel @Inject constructor(private val repository: StockRepository) : EditorViewModel<StockForm>() {

    val items = repository.observeActive()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun archive() {
        val id = state.value.form?.id?.takeIf { it.isNotEmpty() } ?: return
        viewModelScope.launch {
            when (val result = repository.archive(id)) {
                ArchiveResult.Archived -> close()
                is ArchiveResult.InUse -> state.update { it.copy(blockedBy = result.usedBy) }
            }
        }
    }

    override suspend fun submit(form: StockForm): ValidationResult {
        val prep = form.type == StockType.PREP
        val batchYield = if (prep) Quantity.parse(form.batchYield) else null
        val recipe = if (prep) form.recipe.toRecipeLines() else emptyList()
        if ((prep && batchYield == null) || recipe == null) {
            return ValidationResult.Invalid(listOf(ValidationError.QTY_FORMAT))
        }
        return repository.save(StockItem(form.id, form.name, form.type, form.unit, batchYield, recipe))
    }
}
