package com.intelligentpos.app.feature.menu.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.intelligentpos.app.R
import com.intelligentpos.app.core.ui.ScreenScaffold
import com.intelligentpos.app.core.ui.SectionTabs

@Composable
fun BrandDetailScreen(brandName: String, onBack: () -> Unit) {
    var showOptions by rememberSaveable { mutableStateOf(false) }
    ScreenScaffold(title = brandName, onBack = onBack) {
        SectionTabs(
            choices = listOf(false, true),
            selected = showOptions,
            label = { stringResource(if (it) R.string.section_options else R.string.section_menu) },
            onSelect = { showOptions = it },
        )
        if (showOptions) OptionGroupSection() else MenuSection()
    }
}
