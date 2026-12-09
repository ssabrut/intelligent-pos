package com.intelligentpos.app.feature.stock.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.intelligentpos.app.R
import com.intelligentpos.app.core.ui.RecipeLineInput
import com.intelligentpos.app.core.ui.SectionHeader
import com.intelligentpos.app.core.ui.TextInput
import com.intelligentpos.app.feature.stock.domain.StockItem

/**
 * Rows of "ingredient + amount". [signed] adds an add/subtract toggle for option changes.
 */
@Composable
fun RecipeEditor(
    title: String,
    lines: List<RecipeLineInput>,
    stock: List<StockItem>,
    onChange: (List<RecipeLineInput>) -> Unit,
    signed: Boolean = false,
) {
    var picking by rememberSaveable { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeader(title)
        lines.forEachIndexed { index, line ->
            val item = stock.find { it.id == line.stockItemId }
            fun replace(new: RecipeLineInput) = onChange(lines.toMutableList().also { it[index] = new })
            Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh, shape = MaterialTheme.shapes.small) {
                Row(
                    Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(item?.name ?: "?", Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    if (signed) {
                        FilterChip(
                            selected = line.subtract,
                            onClick = { replace(line.copy(subtract = !line.subtract)) },
                            label = {
                                Text(stringResource(if (line.subtract) R.string.delta_subtract else R.string.delta_add))
                            },
                        )
                    }
                    TextInput(
                        value = line.qty,
                        onValueChange = { replace(line.copy(qty = it)) },
                        label = stringResource(R.string.qty),
                        keyboardType = KeyboardType.Decimal,
                        suffix = item?.unit?.label,
                        modifier = Modifier.width(150.dp),
                    )
                    TextButton(
                        onClick = { onChange(lines.filterIndexed { i, _ -> i != index }) },
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    ) {
                        Text(stringResource(R.string.remove))
                    }
                }
            }
        }
        TextButton(onClick = { picking = true }) { Text(stringResource(R.string.recipe_add)) }
    }

    if (picking) {
        StockPicker(
            choices = stock.filter { item -> lines.none { it.stockItemId == item.id } },
            onDismiss = { picking = false },
            onPick = { picking = false; onChange(lines + RecipeLineInput(it.id)) },
        )
    }
}

@Composable
private fun StockPicker(choices: List<StockItem>, onDismiss: () -> Unit, onPick: (StockItem) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.recipe_pick)) },
        text = {
            Column {
                TextInput(query, { query = it }, stringResource(R.string.search))
                if (choices.isEmpty()) Text(stringResource(R.string.recipe_no_stock))
                LazyColumn(Modifier.heightIn(max = 360.dp)) {
                    items(choices.filter { it.name.contains(query.trim(), ignoreCase = true) }, key = { it.id }) {
                        ListItem(
                            trailingContent = { Text(it.unit.label) },
                            modifier = Modifier.clickable { onPick(it) },
                        ) { Text(it.name) }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
