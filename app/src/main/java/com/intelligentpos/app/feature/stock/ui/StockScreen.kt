package com.intelligentpos.app.feature.stock.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.intelligentpos.app.R
import com.intelligentpos.app.core.model.StockUnit
import com.intelligentpos.app.core.ui.ChoiceChips
import com.intelligentpos.app.core.ui.EditorColumn
import com.intelligentpos.app.core.ui.ItemList
import com.intelligentpos.app.core.ui.ListDetail
import com.intelligentpos.app.core.ui.ScreenScaffold
import com.intelligentpos.app.core.ui.SectionHeader
import com.intelligentpos.app.core.ui.SectionTabs
import com.intelligentpos.app.core.ui.TextInput
import com.intelligentpos.app.feature.stock.domain.StockType

@Composable
fun StockScreen(onBack: () -> Unit, viewModel: StockViewModel = hiltViewModel()) {
    val items by viewModel.items.collectAsStateWithLifecycle()
    val editor by viewModel.editor.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableStateOf(StockType.RAW) }

    ScreenScaffold(stringResource(R.string.home_stock), onBack) {
        ListDetail(
            showDetail = editor.form != null,
            onCloseDetail = viewModel::close,
            list = {
                Column {
                    SectionTabs(
                        choices = StockType.entries,
                        selected = tab,
                        label = {
                            stringResource(if (it == StockType.RAW) R.string.stock_raw else R.string.stock_prep)
                        },
                        onSelect = { tab = it },
                        containerColor = Color.Transparent,
                    )
                    ItemList(
                        items = items.filter { it.type == tab },
                        key = { it.id },
                        title = { it.name },
                        subtitle = { item ->
                            item.batchYield
                                ?.let { stringResource(R.string.yield_summary, it.format(), item.unit.label) }
                                ?: item.unit.label
                        },
                        selectedKey = editor.form?.id,
                        addLabel = stringResource(
                            if (tab == StockType.RAW) R.string.stock_add_raw else R.string.stock_add_prep,
                        ),
                        onAdd = { viewModel.open(StockForm(type = tab)) },
                        onClick = { viewModel.open(it.toForm()) },
                    )
                }
            },
            detail = {
                val form = editor.form ?: return@ListDetail
                key(form.id, form.type) {
                    EditorColumn(
                        errors = editor.errors,
                        onSave = viewModel::save,
                        onCancel = viewModel::close,
                        archiveName = items.find { it.id == form.id }?.name,
                        onArchive = viewModel::archive,
                        blockedBy = editor.blockedBy,
                        onDismissBlocked = viewModel::dismissBlocked,
                    ) {
                        Text(
                            stringResource(if (form.type == StockType.RAW) R.string.stock_raw else R.string.stock_prep),
                            style = MaterialTheme.typography.headlineSmall,
                        )
                        TextInput(form.name, { viewModel.change(form.copy(name = it)) }, stringResource(R.string.name))
                        SectionHeader(stringResource(R.string.unit))
                        ChoiceChips(
                            choices = StockUnit.entries,
                            selected = form.unit,
                            label = { it.label },
                            onSelect = { viewModel.change(form.copy(unit = it)) },
                        )
                        if (form.type == StockType.PREP) {
                            TextInput(
                                value = form.batchYield,
                                onValueChange = { viewModel.change(form.copy(batchYield = it)) },
                                label = stringResource(R.string.batch_yield),
                                keyboardType = KeyboardType.Decimal,
                                suffix = form.unit.label,
                            )
                            RecipeEditor(
                                title = stringResource(R.string.prep_recipe),
                                lines = form.recipe,
                                stock = items.filter { it.type == StockType.RAW },
                                onChange = { viewModel.change(form.copy(recipe = it)) },
                            )
                        }
                    }
                }
            },
        )
    }
}
