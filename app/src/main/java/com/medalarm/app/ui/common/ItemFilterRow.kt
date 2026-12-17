package com.medalarm.app.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.medalarm.app.R

/**
 * Shared Tümü / İlaçlar / Rutinler rounded pill filter strip used on Home, History,
 * and the Medications & Routines management screen.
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
        FilterPill(
            label = stringResource(R.string.filter_all),
            selected = selected == ItemFilter.ALL,
            onClick = { onSelect(ItemFilter.ALL) }
        )
        FilterPill(
            label = stringResource(R.string.filter_medications),
            selected = selected == ItemFilter.MEDICATIONS,
            onClick = { onSelect(ItemFilter.MEDICATIONS) }
        )
        FilterPill(
            label = stringResource(R.string.filter_routines),
            selected = selected == ItemFilter.ROUTINES,
            onClick = { onSelect(ItemFilter.ROUTINES) }
        )
    }
}

@Composable
private fun FilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = if (selected) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.surfaceVariant,
        contentColor = if (selected) MaterialTheme.colorScheme.onPrimary
        else MaterialTheme.colorScheme.onSurfaceVariant
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )
    }
}
