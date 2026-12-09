package com.intelligentpos.app.core.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.intelligentpos.app.core.validation.ValidationError
import com.intelligentpos.app.core.validation.ValidationResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EditorState<F>(
    /** Null when no editor is open. */
    val form: F? = null,
    val errors: List<ValidationError> = emptyList(),
    /** Names that block archiving. */
    val blockedBy: List<String> = emptyList(),
)

/** Open / edit / save behaviour shared by every setup screen. */
abstract class EditorViewModel<F : Any> : ViewModel() {
    protected val state = MutableStateFlow(EditorState<F>())
    val editor = state.asStateFlow()
    private var saving = false

    fun open(form: F) {
        state.value = EditorState(form)
    }

    fun change(form: F) = state.update { it.copy(form = form, errors = emptyList()) }

    fun close() {
        state.value = EditorState()
    }

    fun dismissBlocked() = state.update { it.copy(blockedBy = emptyList()) }

    fun save() {
        val form = state.value.form ?: return
        // A double tap must not create the record twice.
        if (saving) return
        saving = true
        viewModelScope.launch {
            try {
                val result = submit(form)
                // Ignore the answer if the user has moved on to another form meanwhile.
                if (state.value.form != form) return@launch
                when (result) {
                    is ValidationResult.Valid -> close()
                    is ValidationResult.Invalid -> state.update { it.copy(errors = result.errors) }
                }
            } finally {
                saving = false
            }
        }
    }

    protected abstract suspend fun submit(form: F): ValidationResult
}
