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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.medalarm.app.R
import com.medalarm.app.domain.model.Medication
import com.medalarm.app.ui.common.localizedLabel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/**
 * Dialog for temporarily overriding a medication's dose for X days
 * (e.g. "0.5 tablet for 5 days, then revert automatically to 1 tablet").
 */
@Composable
fun TempDosageDialog(
    medication: Medication,
    onDismiss: () -> Unit,
    onConfirm: (tempAmount: Float, days: Int) -> Unit
) {
    val unitLabel = medication.unit.localizedLabel()
    val normalLabel = "${formatClean(medication.dosageAmount)} $unitLabel"
    val halfDose = (medication.dosageAmount * 0.5f)
    val doubleDose = (medication.dosageAmount * 2f)

    var amountRaw by remember { mutableStateOf(formatClean(halfDose)) }
    var daysRaw by remember { mutableStateOf("5") }
    val amount = amountRaw.toFloatOrNull()?.takeIf { it > 0f }
    val days = daysRaw.toIntOrNull()?.coerceIn(1, 90)
    val today = remember { LocalDate.now() }
    val dateFmt = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.temp_dosage_dialog_title)) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = stringResource(R.string.temp_dosage_dialog_body, medication.name, normalLabel),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))

                // Quick multiplier chips: 0.5x, 1.5x, 2x
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    listOf(
                        "0.5×" to halfDose,
                        "1.5×" to (medication.dosageAmount * 1.5f),
                        "2×" to doubleDose
                    ).forEach { (label, value) ->
                        FilterChip(
                            selected = amount != null && kotlin.math.abs(amount - value) < 0.001f,
                            onClick = { amountRaw = formatClean(value) },
                            label = { Text("$label (${formatClean(value)})") }
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = amountRaw,
                        onValueChange = { v -> amountRaw = v.filter { it.isDigit() || it == '.' }.take(6) },
                        label = { Text(stringResource(R.string.temp_dosage_amount_label)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.weight(1.2f)
                    )
                    OutlinedTextField(
                        value = daysRaw,
                        onValueChange = { v -> daysRaw = v.filter(Char::isDigit).take(2) },
                        label = { Text(stringResource(R.string.med_pause_days_label)) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }

                if (amount != null && days != null) {
                    Spacer(Modifier.height(12.dp))
                    val untilDate = today.plusDays((days - 1).toLong())
                    val revertDate = untilDate.plusDays(1)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(
                                R.string.temp_dosage_preview,
                                "${formatClean(amount)} $unitLabel",
                                days,
                                untilDate.format(dateFmt),
                                normalLabel,
                                revertDate.format(dateFmt)
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = amount != null && days != null,
                onClick = {
                    if (amount != null && days != null) onConfirm(amount, days)
                }
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.cancel))
            }
        }
    )
}

private fun formatClean(v: Float): String =
    if (v % 1f == 0f) v.toInt().toString() else v.toString()
