package com.medalarm.app.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.medalarm.app.R

/**
 * Shared Tümü / İlaçlar / Rutinler filter strip used on Home, History, and the
 * Medications & Routines management screen.
 */
@Composable
fun ItemFilterRow(
    selected: ItemFilter,
    onSelect: (ItemFilter) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        FilterChip(
            selected = selected == ItemFilter.ALL,
            onClick = { onSelect(ItemFilter.ALL) },
            label = { Text(stringResource(R.string.filter_all)) }
        )
        FilterChip(
            selected = selected == ItemFilter.MEDICATIONS,
            onClick = { onSelect(ItemFilter.MEDICATIONS) },
            label = { Text(stringResource(R.string.filter_medications)) }
        )
        FilterChip(
            selected = selected == ItemFilter.ROUTINES,
            onClick = { onSelect(ItemFilter.ROUTINES) },
            label = { Text(stringResource(R.string.filter_routines)) }
        )
    }
}
