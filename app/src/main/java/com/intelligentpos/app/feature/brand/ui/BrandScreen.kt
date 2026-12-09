package com.intelligentpos.app.feature.brand.ui

import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.intelligentpos.app.R
import com.intelligentpos.app.core.ui.EditorColumn
import com.intelligentpos.app.core.ui.ItemList
import com.intelligentpos.app.core.ui.ListDetail
import com.intelligentpos.app.core.ui.ScreenScaffold
import com.intelligentpos.app.core.ui.TextInput
import com.intelligentpos.app.feature.brand.domain.Brand

@Composable
fun BrandScreen(onBack: () -> Unit, onOpen: (Brand) -> Unit, viewModel: BrandViewModel = hiltViewModel()) {
    val brands by viewModel.brands.collectAsStateWithLifecycle()
    val editor by viewModel.editor.collectAsStateWithLifecycle()

    ScreenScaffold(stringResource(R.string.home_brands), onBack) {
        ListDetail(
            showDetail = editor.form != null,
            onCloseDetail = viewModel::close,
            list = {
                ItemList(
                    items = brands,
                    key = { it.id },
                    title = { it.name },
                    subtitle = { null },
                    selectedKey = editor.form?.id,
                    addLabel = stringResource(R.string.brand_add),
                    onAdd = { viewModel.open(Brand(name = "")) },
                    onClick = onOpen,
                    trailing = { brand ->
                        TextButton(onClick = { viewModel.open(brand) }) { Text(stringResource(R.string.brand_edit)) }
                    },
                )
            },
            detail = {
                val form = editor.form ?: return@ListDetail
                key(form.id) {
                    EditorColumn(
                        errors = editor.errors,
                        onSave = viewModel::save,
                        onCancel = viewModel::close,
                        archiveName = brands.find { it.id == form.id }?.name,
                        onArchive = viewModel::archive,
                    ) {
                        TextInput(form.name, { viewModel.change(form.copy(name = it)) }, stringResource(R.string.name))
                    }
                }
            },
        )
    }
}
