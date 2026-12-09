package com.intelligentpos.app.feature.brand.ui

import androidx.lifecycle.viewModelScope
import com.intelligentpos.app.core.ui.EditorViewModel
import com.intelligentpos.app.core.validation.ValidationResult
import com.intelligentpos.app.feature.brand.data.BrandRepository
import com.intelligentpos.app.feature.brand.domain.Brand
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class BrandViewModel @Inject constructor(private val repository: BrandRepository) : EditorViewModel<Brand>() {

    val brands = repository.observeActive()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun archive() {
        val id = state.value.form?.id?.takeIf { it.isNotEmpty() } ?: return
        viewModelScope.launch {
            repository.archive(id)
            close()
        }
    }

    override suspend fun submit(form: Brand): ValidationResult = repository.save(form)
}
