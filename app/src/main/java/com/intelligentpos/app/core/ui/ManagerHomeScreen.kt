package com.intelligentpos.app.core.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.intelligentpos.app.R

@Composable
fun ManagerHomeScreen(onStock: () -> Unit, onBrands: () -> Unit) {
    ScreenScaffold(title = stringResource(R.string.home_title), onBack = null) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            HomeEntry(stringResource(R.string.home_stock), stringResource(R.string.home_stock_desc), onStock)
            HomeEntry(stringResource(R.string.home_brands), stringResource(R.string.home_brands_desc), onBrands)
        }
    }
}

@Composable
private fun HomeEntry(title: String, description: String, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(24.dp)) {
            Text(title, style = MaterialTheme.typography.headlineSmall)
            Text(description, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
