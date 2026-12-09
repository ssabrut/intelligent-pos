package com.intelligentpos.app.feature.menu.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.intelligentpos.app.R
import com.intelligentpos.app.core.ui.EditorColumn
import com.intelligentpos.app.core.ui.ItemList
import com.intelligentpos.app.core.ui.ListDetail
import com.intelligentpos.app.core.ui.PriceFields
import com.intelligentpos.app.core.ui.SectionHeader
import com.intelligentpos.app.core.ui.TextInput
import com.intelligentpos.app.feature.stock.ui.RecipeEditor

@Composable
fun OptionGroupSection(viewModel: OptionGroupViewModel = hiltViewModel()) {
    val groups by viewModel.groups.collectAsStateWithLifecycle()
    val stock by viewModel.stock.collectAsStateWithLifecycle()
    val editor by viewModel.editor.collectAsStateWithLifecycle()

    ListDetail(
        showDetail = editor.form != null,
        onCloseDetail = viewModel::close,
        list = {
            ItemList(
                items = groups,
                key = { it.id },
                title = { it.name },
                subtitle = { stringResource(R.string.group_summary, it.options.size) },
                selectedKey = editor.form?.id,
                addLabel = stringResource(R.string.group_add),
                onAdd = { viewModel.open(GroupForm()) },
                onClick = { viewModel.open(it.toForm()) },
            )
        },
        detail = {
            val form = editor.form ?: return@ListDetail
            key(form.id) {
                EditorColumn(
                    errors = editor.errors,
                    onSave = viewModel::save,
                    onCancel = viewModel::close,
                    archiveName = groups.find { it.id == form.id }?.name,
                    onArchive = viewModel::archive,
                ) {
                    TextInput(form.name, { viewModel.change(form.copy(name = it)) }, stringResource(R.string.name))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextInput(
                            value = form.minSelect,
                            onValueChange = { viewModel.change(form.copy(minSelect = it)) },
                            label = stringResource(R.string.group_min),
                            keyboardType = KeyboardType.Number,
                            modifier = Modifier.weight(1f),
                        )
                        TextInput(
                            value = form.maxSelect,
                            onValueChange = { viewModel.change(form.copy(maxSelect = it)) },
                            label = stringResource(R.string.group_max),
                            keyboardType = KeyboardType.Number,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    SectionHeader(stringResource(R.string.group_options))
                    form.options.forEachIndexed { index, option ->
                        fun replace(new: OptionForm) =
                            viewModel.change(form.copy(options = form.options.toMutableList().also { it[index] = new }))
                        key(index) {
                            OutlinedCard(
                                modifier = Modifier.fillMaxWidth(),
                                colors = CardDefaults.outlinedCardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                                ),
                            ) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        TextInput(
                                            value = option.name,
                                            onValueChange = { replace(option.copy(name = it)) },
                                            label = stringResource(R.string.option_name),
                                            modifier = Modifier.weight(1f),
                                        )
                                        TextButton(
                                            onClick = {
                                                viewModel.change(
                                                    form.copy(options = form.options.filterIndexed { i, _ -> i != index }),
                                                )
                                            },
                                            colors = ButtonDefaults.textButtonColors(
                                                contentColor = MaterialTheme.colorScheme.error,
                                            ),
                                        ) { Text(stringResource(R.string.option_remove)) }
                                    }
                                    Text(
                                        stringResource(R.string.option_price_title),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    PriceFields(option.prices) { replace(option.copy(prices = it)) }
                                    RecipeEditor(
                                        title = stringResource(R.string.option_recipe),
                                        lines = option.recipe,
                                        stock = stock,
                                        onChange = { replace(option.copy(recipe = it)) },
                                        signed = true,
                                    )
                                }
                            }
                        }
                    }
                    OutlinedButton(
                        onClick = { viewModel.change(form.copy(options = form.options + OptionForm())) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                    ) {
                        Text(stringResource(R.string.option_add))
                    }
                }
            }
        },
    )
}
