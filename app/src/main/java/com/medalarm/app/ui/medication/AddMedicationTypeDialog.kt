package com.medalarm.app.ui.medication

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.EventRepeat
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.medalarm.app.R

/**
 * First step of adding a reminder: pick between a regular medication, a one-time
 * medication, or a daily wellness routine (water, exercise, walk, etc.).
 */
@Composable
fun AddMedicationTypeDialog(
    onDismiss: () -> Unit,
    onPickRegular: () -> Unit,
    onPickOneTime: () -> Unit,
    onPickRoutine: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.add_type_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(R.string.add_type_subtitle))

                ChooserOptionButton(
                    icon = Icons.Outlined.EventRepeat,
                    title = stringResource(R.string.add_type_regular),
                    subtitle = stringResource(R.string.add_type_regular_hint),
                    onClick = onPickRegular
                )

                ChooserOptionButton(
                    icon = Icons.Outlined.Event,
                    title = stringResource(R.string.add_type_one_time),
                    subtitle = stringResource(R.string.add_type_one_time_hint),
                    onClick = onPickOneTime
                )

                ChooserOptionButton(
                    icon = Icons.Outlined.Spa,
                    title = stringResource(R.string.add_type_routine),
                    subtitle = stringResource(R.string.add_type_routine_hint),
                    onClick = onPickRoutine
                )
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}

@Composable
private fun ChooserOptionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(68.dp)
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(24.dp))
        Spacer(Modifier.width(12.dp))
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                textAlign = TextAlign.Start
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Start
            )
        }
    }
}
