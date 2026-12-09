package com.intelligentpos.app.core.ui

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.intelligentpos.app.R
import com.intelligentpos.app.core.model.Platform
import com.intelligentpos.app.core.validation.ValidationError

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScreenScaffold(
    title: String,
    onBack: (() -> Unit)?,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable () -> Unit,
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    if (onBack != null) {
                        TextButton(onClick = onBack, modifier = Modifier.padding(start = 4.dp)) {
                            Text("‹ " + stringResource(R.string.back), style = MaterialTheme.typography.labelLarge)
                        }
                    }
                },
                actions = actions,
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            )
        },
    ) { padding ->
        Column(Modifier.padding(padding).consumeWindowInsets(padding).imePadding().fillMaxSize()) {
            content()
        }
    }
}

/** Tabs for switching between sections of one screen. */
@Composable
fun <T> SectionTabs(
    choices: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
) {
    PrimaryTabRow(selectedTabIndex = choices.indexOf(selected), containerColor = containerColor) {
        choices.forEach { choice ->
            Tab(
                selected = choice == selected,
                onClick = { onSelect(choice) },
                text = { Text(label(choice), style = MaterialTheme.typography.titleSmall) },
            )
        }
    }
}

@Composable
fun SectionHeader(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 8.dp),
    )
}

/** Side by side on a tablet, one pane at a time on a narrow screen. */
@Composable
fun ListDetail(
    showDetail: Boolean,
    onCloseDetail: () -> Unit,
    list: @Composable () -> Unit,
    detail: @Composable () -> Unit,
) {
    BackHandler(enabled = showDetail, onBack = onCloseDetail)
    BoxWithConstraints(Modifier.fillMaxSize()) {
        if (maxWidth >= 600.dp) {
            Row {
                Surface(Modifier.weight(0.38f).fillMaxSize(), color = MaterialTheme.colorScheme.surfaceContainerLow) {
                    list()
                }
                VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Box(Modifier.weight(0.62f).fillMaxSize()) {
                    if (showDetail) {
                        detail()
                    } else {
                        Text(
                            stringResource(R.string.pick_hint),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.align(Alignment.Center).padding(32.dp),
                        )
                    }
                }
            }
        } else if (showDetail) {
            detail()
        } else {
            list()
        }
    }
}

@Composable
fun <T> ItemList(
    items: List<T>,
    key: (T) -> String,
    title: (T) -> String,
    subtitle: @Composable (T) -> String?,
    selectedKey: String?,
    addLabel: String,
    onAdd: () -> Unit,
    onClick: (T) -> Unit,
    trailing: (@Composable (T) -> Unit)? = null,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val shown = items.filter { title(it).contains(query.trim(), ignoreCase = true) }
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(stringResource(R.string.search)) },
                singleLine = true,
                shape = MaterialTheme.shapes.extraLarge,
                colors = OutlinedTextFieldDefaults.colors(
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                ),
                modifier = Modifier.weight(1f),
            )
            Button(onClick = onAdd, modifier = Modifier.heightIn(min = 48.dp)) { Text(addLabel) }
        }
        if (shown.isEmpty()) {
            Text(
                stringResource(R.string.empty_list),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(32.dp),
            )
        }
        LazyColumn(
            contentPadding = PaddingValues(start = 8.dp, end = 8.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            items(shown, key = key) { item ->
                val text = subtitle(item)
                val selected = key(item) == selectedKey
                ListItem(
                    supportingContent = text?.let { { Text(it) } },
                    trailingContent = trailing?.let { { it(item) } },
                    colors = ListItemDefaults.colors(
                        containerColor = if (selected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent,
                    ),
                    modifier = Modifier.clip(MaterialTheme.shapes.medium).clickable { onClick(item) },
                ) { Text(title(item), style = MaterialTheme.typography.titleMedium) }
            }
        }
    }
}

/** Scrollable form with errors and actions pinned at the bottom. */
@Composable
fun EditorColumn(
    errors: List<ValidationError>,
    onSave: () -> Unit,
    onCancel: () -> Unit,
    /** Null while the record is new, which hides the archive button. */
    archiveName: String?,
    onArchive: () -> Unit,
    blockedBy: List<String> = emptyList(),
    onDismissBlocked: () -> Unit = {},
    content: @Composable ColumnScope.() -> Unit,
) {
    var confirming by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = content,
        )
        Surface(color = MaterialTheme.colorScheme.surfaceContainer) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                if (errors.isNotEmpty()) {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            errors.forEach { Text("• " + stringResource(it.message()), style = MaterialTheme.typography.bodyMedium) }
                        }
                    }
                }
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (archiveName != null) {
                        TextButton(
                            onClick = { confirming = true },
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        ) { Text(stringResource(R.string.archive)) }
                    }
                    Box(Modifier.weight(1f))
                    OutlinedButton(onClick = onCancel, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.cancel))
                    }
                    Button(onClick = onSave, modifier = Modifier.heightIn(min = 48.dp)) {
                        Text(stringResource(R.string.save))
                    }
                }
            }
        }
    }

    if (confirming && archiveName != null) {
        AlertDialog(
            onDismissRequest = { confirming = false },
            title = { Text(stringResource(R.string.archive_confirm_title, archiveName)) },
            text = { Text(stringResource(R.string.archive_confirm_body)) },
            confirmButton = {
                TextButton(
                    onClick = { confirming = false; onArchive() },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) { Text(stringResource(R.string.archive)) }
            },
            dismissButton = {
                TextButton(onClick = { confirming = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
    if (blockedBy.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = onDismissBlocked,
            title = { Text(stringResource(R.string.in_use_title)) },
            text = {
                Text(stringResource(R.string.in_use_body) + "\n" + blockedBy.joinToString("\n") { "• $it" })
            },
            confirmButton = { TextButton(onClick = onDismissBlocked) { Text(stringResource(R.string.ok)) } },
        )
    }
}

@Composable
fun TextInput(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier.fillMaxWidth(),
    keyboardType: KeyboardType = KeyboardType.Text,
    suffix: String? = null,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
        suffix = suffix?.let { { Text(it) } },
        modifier = modifier,
    )
}

@Composable
fun <T> ChoiceChips(choices: List<T>, selected: T, label: @Composable (T) -> String, onSelect: (T) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        choices.forEach { choice ->
            FilterChip(selected = choice == selected, onClick = { onSelect(choice) }, label = { Text(label(choice)) })
        }
    }
}

@Composable
fun PriceFields(values: Map<Platform, String>, onChange: (Map<Platform, String>) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Platform.entries.forEach { platform ->
            TextInput(
                value = values[platform].orEmpty(),
                onValueChange = { onChange(values + (platform to it)) },
                label = platform.label,
                keyboardType = KeyboardType.Number,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@StringRes
private fun ValidationError.message(): Int = when (this) {
    ValidationError.NAME_BLANK -> R.string.err_name_blank
    ValidationError.NAME_TAKEN -> R.string.err_name_taken
    ValidationError.QTY_FORMAT -> R.string.err_qty_format
    ValidationError.PRICE_FORMAT -> R.string.err_price_format
    ValidationError.NUMBER_FORMAT -> R.string.err_number_format
    ValidationError.PRICE_NEGATIVE -> R.string.err_price_negative
    ValidationError.YIELD_INVALID -> R.string.err_yield_invalid
    ValidationError.RECIPE_QTY_INVALID -> R.string.err_recipe_qty
    ValidationError.RECIPE_DUPLICATE -> R.string.err_recipe_duplicate
    ValidationError.RAW_HAS_RECIPE -> R.string.err_raw_has_recipe
    ValidationError.INGREDIENT_NOT_RAW -> R.string.err_ingredient_not_raw
    ValidationError.ITEM_UNAVAILABLE -> R.string.err_item_unavailable
    ValidationError.TYPE_LOCKED -> R.string.err_type_locked
    ValidationError.UNIT_LOCKED -> R.string.err_unit_locked
    ValidationError.SELECT_RANGE_INVALID -> R.string.err_select_range
    ValidationError.MIN_EXCEEDS_OPTIONS -> R.string.err_min_exceeds
    ValidationError.OPTION_NAME_BLANK -> R.string.err_option_name_blank
    ValidationError.OPTION_NAME_DUPLICATE -> R.string.err_option_name_duplicate
    ValidationError.GROUP_UNAVAILABLE -> R.string.err_group_unavailable
}
