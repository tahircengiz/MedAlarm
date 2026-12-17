@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.medalarm.app.ui.history

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.medalarm.app.R
import com.medalarm.app.domain.model.DoseLog
import com.medalarm.app.domain.model.DoseStatus
import com.medalarm.app.domain.model.Medication
import com.medalarm.app.ui.common.AuraCard
import com.medalarm.app.ui.common.ItemFilterRow
import com.medalarm.app.ui.common.ProgressRing
import com.medalarm.app.ui.common.RoutineCatalog
import com.medalarm.app.ui.common.resolveMedicationColor
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
fun HistoryScreen(
    onBack: () -> Unit,
    viewModel: HistoryViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.history_title)) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = null)
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "controls") {
                Column {
                    RangeChips(selected = state.range, onSelect = viewModel::setRange)
                    Spacer(Modifier.height(4.dp))
                    ItemFilterRow(selected = state.filter, onSelect = viewModel::setFilter)
                }
            }

            item(key = "summary") {
                AdherenceSummary(taken = state.takenCount, total = state.totalCount)
            }

            if (state.insights.heatmap30Days.isNotEmpty()) {
                item(key = "heatmap30") {
                    Heatmap30Card(insights = state.insights)
                }
            }

            val showInsights = state.insights.medicationAdherence.total > 0 ||
                state.insights.routineAdherence.total > 0 ||
                state.insights.weakestSlot != null
            if (showInsights) {
                item(key = "insights") {
                    InsightsCard(insights = state.insights)
                }
            }

            if (state.buckets.isEmpty()) {
                item(key = "empty") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 40.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            stringResource(R.string.history_empty),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                state.buckets.forEach { bucket ->
                    item(key = "header-${bucket.date}") {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            bucket.date.format(DATE_FMT),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    items(bucket.doses, key = { it.id }) { dose ->
                        val med = state.medications[dose.medicationId] ?: return@items
                        DoseRow(dose, med)
                    }
                }
            }
        }
    }
}

@Composable
private fun Heatmap30Card(insights: HistoryInsights) {
    val today = LocalDate.now()
    AuraCard {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.history_heatmap_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(
                        R.string.history_heatmap_subtitle,
                        insights.perfectDaysCount,
                        insights.bestStreakDays
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(Modifier.height(12.dp))

            // 3 rows × 10 days = crisp 30-day grid (oldest → today)
            insights.heatmap30Days.chunked(10).forEach { weekChunk ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 3.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    weekChunk.forEach { day ->
                        val ratio = day.ratio
                        val tileColor = when {
                            ratio == null -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                            ratio >= 0.99f -> MaterialTheme.colorScheme.primary
                            ratio >= 0.5f -> MaterialTheme.colorScheme.primary.copy(alpha = 0.50f)
                            ratio > 0f -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.50f)
                            else -> MaterialTheme.colorScheme.error.copy(alpha = 0.30f)
                        }
                        val labelColor = if (ratio != null && ratio >= 0.99f) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        val isToday = day.date == today
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(tileColor)
                                .then(
                                    if (isToday) Modifier.border(
                                        1.5.dp,
                                        MaterialTheme.colorScheme.onSurface,
                                        RoundedCornerShape(8.dp)
                                    ) else Modifier
                                )
                        ) {
                            Text(
                                text = day.date.dayOfMonth.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                                color = labelColor
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HeatmapLegendDot(
                    color = MaterialTheme.colorScheme.primary,
                    label = stringResource(R.string.history_heatmap_legend_full)
                )
                HeatmapLegendDot(
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.50f),
                    label = stringResource(R.string.history_heatmap_legend_partial)
                )
                HeatmapLegendDot(
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.30f),
                    label = stringResource(R.string.history_heatmap_legend_missed)
                )
                HeatmapLegendDot(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    label = stringResource(R.string.history_heatmap_legend_none)
                )
            }
        }
    }
}

@Composable
private fun HeatmapLegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(color)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun InsightsCard(insights: HistoryInsights) {
    AuraCard {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Outlined.Insights,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.history_insights_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (insights.medicationAdherence.total > 0) {
                Spacer(Modifier.height(12.dp))
                AdherenceBarRow(
                    label = stringResource(R.string.history_insights_meds),
                    fraction = insights.medicationAdherence,
                    barColor = MaterialTheme.colorScheme.primary
                )
            }

            if (insights.routineAdherence.total > 0) {
                Spacer(Modifier.height(10.dp))
                AdherenceBarRow(
                    label = stringResource(R.string.history_insights_routines),
                    fraction = insights.routineAdherence,
                    barColor = MaterialTheme.colorScheme.secondary
                )
            }

            insights.weakestSlot?.let { slot ->
                Spacer(Modifier.height(12.dp))
                val slotLabel = when (slot) {
                    TimeOfDaySlot.MORNING -> stringResource(R.string.history_slot_morning)
                    TimeOfDaySlot.AFTERNOON -> stringResource(R.string.history_slot_afternoon)
                    TimeOfDaySlot.EVENING -> stringResource(R.string.history_slot_evening)
                    TimeOfDaySlot.NIGHT -> stringResource(R.string.history_slot_night)
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(
                            R.string.history_insights_weakest,
                            slotLabel,
                            insights.weakestSlotMissedPct
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AdherenceBarRow(
    label: String,
    fraction: AdherenceFraction,
    barColor: Color
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${fraction.percent}% (${fraction.taken}/${fraction.total})",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = barColor
            )
        }
        Spacer(Modifier.height(5.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(7.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(barColor.copy(alpha = 0.15f))
        ) {
            if (fraction.ratio > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(fraction.ratio.coerceIn(0f, 1f))
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(4.dp))
                        .background(barColor)
                )
            }
        }
    }
}

@Composable
private fun RangeChips(selected: HistoryRange, onSelect: (HistoryRange) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        FilterChip(
            selected = selected == HistoryRange.SEVEN,
            onClick = { onSelect(HistoryRange.SEVEN) },
            label = { Text(stringResource(R.string.history_range_7_days)) }
        )
        FilterChip(
            selected = selected == HistoryRange.THIRTY,
            onClick = { onSelect(HistoryRange.THIRTY) },
            label = { Text(stringResource(R.string.history_range_30_days)) }
        )
        FilterChip(
            selected = selected == HistoryRange.NINETY,
            onClick = { onSelect(HistoryRange.NINETY) },
            label = { Text(stringResource(R.string.history_range_90_days)) }
        )
    }
}

@Composable
private fun AdherenceSummary(taken: Int, total: Int) {
    val ratio = if (total > 0) taken.toFloat() / total else 0f
    val pct = (ratio * 100).toInt()
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.12f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ProgressRing(
                progress = ratio,
                size = 54.dp,
                strokeWidth = 5.dp,
                activeColor = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            ) {
                Text(
                    "$pct%",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.history_adherence, taken, total),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun DoseRow(dose: DoseLog, medication: Medication) {
    val accent = resolveMedicationColor(medication.colorHex)
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f))
            ) {
                Icon(
                    RoutineCatalog.iconFor(medication),
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(21.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(medication.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(2.dp))
                val timeStr = dose.scheduledAt.atZone(ZoneId.systemDefault()).toLocalTime().format(TIME_FMT)
                val subtitle = if (medication.isRoutine) {
                    medication.notes?.takeIf { it.isNotBlank() }?.let { "$timeStr · $it" } ?: timeStr
                } else {
                    "$timeStr · ${formatDosage(dose.dosageAmountSnapshot)}"
                }
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!dose.note.isNullOrBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = dose.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            StatusPill(dose.status, isRoutine = medication.isRoutine)
        }
    }
}

@Composable
private fun StatusPill(status: DoseStatus, isRoutine: Boolean = false) {
    val (label, color) = when (status) {
        DoseStatus.TAKEN -> stringResource(
            if (isRoutine) R.string.history_status_done else R.string.history_status_taken
        ) to MaterialTheme.colorScheme.primary
        DoseStatus.SKIPPED -> stringResource(R.string.history_status_skipped) to MaterialTheme.colorScheme.onSurfaceVariant
        DoseStatus.MISSED -> stringResource(R.string.history_status_missed) to MaterialTheme.colorScheme.error
        DoseStatus.SNOOZED -> stringResource(R.string.history_status_snoozed) to MaterialTheme.colorScheme.tertiary
        DoseStatus.PENDING -> stringResource(R.string.history_status_pending) to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        color = color.copy(alpha = 0.14f),
        shape = RoundedCornerShape(50)
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = color,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

private val TIME_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
private val DATE_FMT: DateTimeFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)

private fun formatDosage(amount: Float): String =
    if (amount % 1f == 0f) amount.toInt().toString() else amount.toString()
