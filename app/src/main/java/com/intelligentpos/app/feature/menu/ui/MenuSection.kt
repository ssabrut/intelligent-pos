package com.intelligentpos.app.feature.menu.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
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
fun MenuSection(viewModel: MenuViewModel = hiltViewModel()) {
    val items by viewModel.items.collectAsStateWithLifecycle()
    val groups by viewModel.groups.collectAsStateWithLifecycle()
    val stock by viewModel.stock.collectAsStateWithLifecycle()
    val editor by viewModel.editor.collectAsStateWithLifecycle()

    ListDetail(
        showDetail = editor.form != null,
        onCloseDetail = viewModel::close,
        list = {
            ItemList(
                items = items,
                key = { it.id },
                title = { it.name },
                subtitle = { item ->
                    if (item.prices.isEmpty()) {
                        stringResource(R.string.not_sold)
                    } else {
                        item.prices.entries.sortedBy { it.key }
                            .joinToString(" · ") { "${it.key.label} ${it.value.format()}" }
                    }
                },
                selectedKey = editor.form?.id,
                addLabel = stringResource(R.string.menu_add),
                onAdd = { viewModel.open(MenuForm()) },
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
                    archiveName = items.find { it.id == form.id }?.name,
                    onArchive = viewModel::archive,
                ) {
                    TextInput(form.name, { viewModel.change(form.copy(name = it)) }, stringResource(R.string.name))
                    SectionHeader(stringResource(R.string.menu_price_title))
                    PriceFields(form.prices) { viewModel.change(form.copy(prices = it)) }
                    Text(
                        stringResource(R.string.menu_price_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    RecipeEditor(
                        title = stringResource(R.string.recipe),
                        lines = form.recipe,
                        stock = stock,
                        onChange = { viewModel.change(form.copy(recipe = it)) },
                    )
                    SectionHeader(stringResource(R.string.menu_groups))
                    if (groups.isEmpty()) {
                        Text(
                            stringResource(R.string.menu_groups_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    groups.forEach { group ->
                        val linked = group.id in form.optionGroupIds
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(MaterialTheme.shapes.small)
                                .background(
                                    if (linked) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
                                )
                                .toggleable(value = linked, role = Role.Checkbox) { checked ->
                                val ids = if (checked) form.optionGroupIds + group.id else form.optionGroupIds - group.id
                                viewModel.change(form.copy(optionGroupIds = ids))
                            },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Checkbox(checked = linked, onCheckedChange = null)
                            val options = group.options.joinToString { it.name }
                            Text(
                                if (options.isEmpty()) group.name else "${group.name} ($options)",
                                Modifier.padding(start = 8.dp),
                            )
                        }
                    }
                }
            }
        },
    )
}
