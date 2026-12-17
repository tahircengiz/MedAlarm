@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)

package com.medalarm.app.ui.medication

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.medalarm.app.R
import com.medalarm.app.domain.usecase.PauseMedicationUseCase
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/**
 * Shared dialog for pausing a medication or routine for an arbitrary number of days
 * ("I won't take Forziga for X days") with quick presets, +/- stepper, numeric input,
 * live automatic-resume date preview, and an optional indefinite pause action.
 */
@Composable
fun PauseMedicationDialog(
    medicationName: String,
    onDismiss: () -> Unit,
    onPauseDays: (days: Int) -> Unit,
    onPauseIndefinitely: (() -> Unit)? = null
) {
    var daysRaw by remember { mutableStateOf("3") }
    val parsedDays = daysRaw.toIntOrNull()?.coerceIn(1, PauseMedicationUseCase.MAX_PAUSE_DAYS)
    val today = remember { LocalDate.now() }
    val dateFmt = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.med_pause_dialog_title)) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.med_pause_dialog_body, medicationName),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))

                // Quick duration chips: 1, 3, 5, 7, 14 days
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    PRESET_DAYS.forEach { preset ->
                        FilterChip(
                            selected = parsedDays == preset,
                            onClick = { daysRaw = preset.toString() },
                            label = {
                                Text(
                                    if (preset == 1) stringResource(R.string.med_pause_today)
                                    else stringResource(R.string.med_pause_day_chip, preset)
                                )
                            }
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                // Custom X-day stepper + numeric input
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Surface(
                        onClick = {
                            val next = ((parsedDays ?: 1) - 1).coerceAtLeast(1)
                            daysRaw = next.toString()
                        },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.size(44.dp)
                    ) {
                        androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Outlined.Remove,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    OutlinedTextField(
                        value = daysRaw,
                        onValueChange = { v -> daysRaw = v.filter(Char::isDigit).take(2) },
                        label = { Text(stringResource(R.string.med_pause_days_label)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )

                    Surface(
                        onClick = {
                            val next = ((parsedDays ?: 0) + 1)
                                .coerceAtMost(PauseMedicationUseCase.MAX_PAUSE_DAYS)
                            daysRaw = next.toString()
                        },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(44.dp)
                    ) {
                        androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Outlined.Add,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }

                if (parsedDays != null) {
                    Spacer(Modifier.height(12.dp))
                    val untilDate = today.plusDays((parsedDays - 1).toLong())
                    val resumeDate = untilDate.plusDays(1)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (parsedDays == 1) {
                                stringResource(
                                    R.string.med_pause_preview_one_day,
                                    resumeDate.format(dateFmt)
                                )
                            } else {
                                stringResource(
                                    R.string.med_pause_preview,
                                    parsedDays,
                                    untilDate.format(dateFmt),
                                    resumeDate.format(dateFmt)
                                )
                            },
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }

                if (onPauseIndefinitely != null) {
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onPauseIndefinitely,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.med_pause_indefinite_btn))
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = parsedDays != null,
                onClick = { parsedDays?.let(onPauseDays) }
            ) {
                Text(stringResource(R.string.med_pause_confirm_btn))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

private val PRESET_DAYS = listOf(1, 3, 5, 7, 14)
