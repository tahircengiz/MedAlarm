@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.medalarm.app.ui.medication

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.LocalFireDepartment
import com.medalarm.app.domain.usecase.DayCompletion
import com.medalarm.app.domain.usecase.StreakSummary
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.hilt.navigation.compose.hiltViewModel
import com.medalarm.app.R
import com.medalarm.app.domain.model.MealRelation
import com.medalarm.app.domain.model.Medication
import com.medalarm.app.domain.model.Schedule
import com.medalarm.app.ui.common.MedicationPhotoBox
import com.medalarm.app.ui.common.RoutineCatalog
import com.medalarm.app.ui.common.RoutineGoalCounterRow
import com.medalarm.app.ui.common.localizedLabel
import com.medalarm.app.ui.common.rememberMedicationPhoto
import com.medalarm.app.ui.common.resolveMedicationColor
import com.medalarm.app.ui.common.subtitleText
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
fun MedicationDetailScreen(
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDeleted: () -> Unit,
    viewModel: MedicationDetailViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    var confirmDelete by remember { mutableStateOf(false) }
    var showAddStock by remember { mutableStateOf(false) }
    var showEditStock by remember { mutableStateOf(false) }
    var showPhotoViewer by remember { mutableStateOf(false) }
    var confirmPhotoDelete by remember { mutableStateOf(false) }
    var showPauseChooser by remember { mutableStateOf(false) }
    var showTempDosageDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = {
                    val isRoutine = state.medication?.isRoutine == true
                    Text(
                        stringResource(
                            if (isRoutine) R.string.routine_detail_title else R.string.med_detail_title
                        )
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = null)
                    }
                },
                actions = {
                    IconButton(onClick = onEdit, enabled = state.medication != null) {
                        Icon(Icons.Outlined.Edit, contentDescription = stringResource(R.string.edit))
                    }
                    IconButton(onClick = { confirmDelete = true }, enabled = state.medication != null) {
                        Icon(Icons.Outlined.Delete, contentDescription = stringResource(R.string.delete))
                    }
                }
            )
        }
    ) { padding ->
        val med = state.medication ?: return@Scaffold
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            HeaderCard(med)
            Spacer(Modifier.height(16.dp))

            if (med.hasDailyGoal) {
                RoutineGoalDetailCard(
                    medication = med,
                    currentCount = state.todayTakenCount + state.todayExtraCount,
                    canDecrement = state.todayExtraCount > 0,
                    onIncrement = { viewModel.adjustTodayGoal(+1) },
                    onDecrement = { viewModel.adjustTodayGoal(-1) }
                )
                Spacer(Modifier.height(16.dp))
            }

            state.streak?.let { streak ->
                RoutineStreakCard(streak)
                Spacer(Modifier.height(16.dp))
            }

            if (!med.isRoutine) {
                // Box photo: proportional preview, tap to enlarge, explicit delete.
                SectionLabel(stringResource(R.string.add_med_section_photo))
                Spacer(Modifier.height(8.dp))
                if (med.photoPath != null) {
                    MedicationPhotoBox(
                        path = med.photoPath,
                        maxHeight = 220.dp,
                        onClick = { showPhotoViewer = true }
                    )
                    Row {
                        TextButton(onClick = { showPhotoViewer = true }) {
                            Text(stringResource(R.string.med_photo_view))
                        }
                        TextButton(onClick = { confirmPhotoDelete = true }) {
                            Icon(
                                Icons.Outlined.Delete,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.add_med_photo_remove))
                        }
                    }
                } else {
                    OutlinedButton(onClick = onEdit) {
                        Icon(
                            Icons.Outlined.PhotoCamera,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.med_photo_add))
                    }
                }
                Spacer(Modifier.height(16.dp))
            }

            SectionLabel(stringResource(R.string.med_detail_schedule))
            Spacer(Modifier.height(8.dp))
            state.schedules.forEach { ScheduleCard(it, showMealRelation = !med.isRoutine) }

            if (!med.isRoutine) {
                Spacer(Modifier.height(16.dp))
                SectionLabel(stringResource(R.string.med_detail_treatment))
                Spacer(Modifier.height(8.dp))
                Text(
                    if (med.endDate == null) {
                        "${med.startDate.format(DATE_FMT)} — ${stringResource(R.string.med_detail_open_ended)}"
                    } else {
                        "${med.startDate.format(DATE_FMT)} — ${med.endDate.format(DATE_FMT)}"
                    },
                    style = MaterialTheme.typography.bodyLarge
                )
            }

            if (!med.isRoutine && med.stockAmount != null) {
                Spacer(Modifier.height(16.dp))
                SectionLabel(stringResource(R.string.med_detail_stock))
                Spacer(Modifier.height(8.dp))
                val amount = if (med.stockAmount % 1f == 0f) med.stockAmount.toInt().toString()
                else med.stockAmount.toString()
                val threshold = med.stockThreshold?.let { t ->
                    if (t % 1f == 0f) t.toInt().toString() else t.toString()
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "$amount ${med.unit.localizedLabel()}" +
                                if (threshold != null) " (≤ $threshold)" else "",
                            style = MaterialTheme.typography.bodyLarge
                        )
                        state.stockEstimate?.let { est ->
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = if (est.daysRemaining <= 0) {
                                    stringResource(R.string.stock_out_today)
                                } else {
                                    stringResource(
                                        R.string.stock_days_left,
                                        est.daysRemaining,
                                        est.estimatedDepletionDate.format(DATE_FMT)
                                    )
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    TextButton(onClick = { showEditStock = true }) {
                        Text(stringResource(R.string.med_edit_stock))
                    }
                    TextButton(onClick = { showAddStock = true }) {
                        Text(stringResource(R.string.med_add_stock))
                    }
                }
            }

            if (!med.notes.isNullOrBlank()) {
                Spacer(Modifier.height(16.dp))
                SectionLabel(
                    stringResource(
                        if (med.isRoutine) R.string.add_routine_section_goal
                        else R.string.med_detail_notes
                    )
                )
                Spacer(Modifier.height(8.dp))
                Text(med.notes, style = MaterialTheme.typography.bodyMedium)
            }

            Spacer(Modifier.height(24.dp))
            val today = LocalDate.now()

            // Temporary dosage override (medications only)
            if (!med.isRoutine && !med.isAsNeeded) {
                val hasTempDose = med.hasActiveTempDosageOn(today)
                if (hasTempDose && med.tempDosageAmount != null && med.tempDosageUntil != null) {
                    val tempAmtStr = if (med.tempDosageAmount % 1f == 0f) {
                        med.tempDosageAmount.toInt().toString()
                    } else med.tempDosageAmount.toString()
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp)
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.temp_dosage_active_badge,
                                    "$tempAmtStr ${med.unit.localizedLabel()}",
                                    med.tempDosageUntil.format(DATE_FMT)
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { viewModel.clearTempDosage() }) {
                                Text(stringResource(R.string.temp_dosage_revert_btn))
                            }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                } else {
                    OutlinedButton(
                        onClick = { showTempDosageDialog = true },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.temp_dosage_btn))
                    }
                    Spacer(Modifier.height(10.dp))
                }
            }

            val isTempPaused = med.isTemporarilyPausedOn(today)
            if (isTempPaused && med.pausedUntil != null) {
                val daysLeft = (med.pausedUntil.toEpochDay() - today.toEpochDay() + 1).toInt().coerceAtLeast(1)
                val resumeDate = med.pausedUntil.plusDays(1)
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(
                            R.string.med_paused_remaining,
                            daysLeft,
                            med.pausedUntil.format(DATE_FMT),
                            resumeDate.format(DATE_FMT)
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                    )
                }
                Spacer(Modifier.height(10.dp))
            }
            OutlinedButton(
                onClick = {
                    if (!med.isActive || isTempPaused) {
                        viewModel.resume()
                    } else {
                        showPauseChooser = true
                    }
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    if (!med.isActive || isTempPaused) stringResource(R.string.med_resume)
                    else stringResource(R.string.med_pause_temp_button)
                )
            }
        }
    }

    if (showTempDosageDialog) {
        state.medication?.let { med ->
            TempDosageDialog(
                medication = med,
                onDismiss = { showTempDosageDialog = false },
                onConfirm = { tempAmount, days ->
                    showTempDosageDialog = false
                    viewModel.setTempDosage(tempAmount, days)
                }
            )
        }
    }

    if (showPauseChooser) {
        val med = state.medication
        PauseMedicationDialog(
            medicationName = med?.name.orEmpty(),
            onDismiss = { showPauseChooser = false },
            onPauseDays = { days ->
                showPauseChooser = false
                viewModel.pauseForDays(days)
            },
            onPauseIndefinitely = {
                showPauseChooser = false
                viewModel.pauseIndefinitely()
            }
        )
    }

    if (confirmDelete) {
        val med = state.medication
        val isRoutine = med?.isRoutine == true
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = {
                Text(
                    stringResource(
                        if (isRoutine) R.string.routine_delete_confirm_title
                        else R.string.med_delete_confirm_title
                    )
                )
            },
            text = {
                Text(
                    stringResource(
                        if (isRoutine) R.string.routine_delete_confirm_body
                        else R.string.med_delete_confirm_body,
                        med?.name.orEmpty()
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    viewModel.delete(onDeleted)
                }) {
                    Text(stringResource(R.string.delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    // Enlarged photo viewer — proportional, framed dialog; never a full-screen takeover.
    if (showPhotoViewer) {
        val photoPath = state.medication?.photoPath
        if (photoPath != null) {
            Dialog(onDismissRequest = { showPhotoViewer = false }) {
                Card {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        MedicationPhotoBox(path = photoPath, maxHeight = 460.dp)
                        Spacer(Modifier.height(8.dp))
                        TextButton(onClick = { showPhotoViewer = false }) {
                            Text(stringResource(R.string.close))
                        }
                    }
                }
            }
        }
    }

    if (confirmPhotoDelete) {
        val med = state.medication
        AlertDialog(
            onDismissRequest = { confirmPhotoDelete = false },
            title = { Text(stringResource(R.string.med_photo_delete_confirm_title)) },
            text = {
                Text(stringResource(R.string.med_photo_delete_confirm_body, med?.name.orEmpty()))
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmPhotoDelete = false
                    viewModel.deletePhoto()
                }) {
                    Text(stringResource(R.string.delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmPhotoDelete = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    if (showEditStock) {
        val med = state.medication
        val current = med?.stockAmount?.let {
            if (it % 1f == 0f) it.toInt().toString() else it.toString()
        } ?: ""
        var amountRaw by remember { mutableStateOf(current) }
        val amount = amountRaw.toFloatOrNull()
        AlertDialog(
            onDismissRequest = { showEditStock = false },
            title = { Text(stringResource(R.string.med_edit_stock_title)) },
            text = {
                androidx.compose.material3.OutlinedTextField(
                    value = amountRaw,
                    onValueChange = { v -> amountRaw = v.filter { it.isDigit() || it == '.' } },
                    label = { Text(stringResource(R.string.med_edit_stock_amount)) },
                    singleLine = true,
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal
                    )
                )
            },
            confirmButton = {
                TextButton(
                    enabled = amount != null && amount >= 0f,
                    onClick = {
                        amount?.let { viewModel.setStock(it) }
                        showEditStock = false
                    }
                ) {
                    Text(stringResource(R.string.save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditStock = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    if (showAddStock) {
        var amountRaw by remember { mutableStateOf("") }
        val amount = amountRaw.toFloatOrNull()
        AlertDialog(
            onDismissRequest = { showAddStock = false },
            title = { Text(stringResource(R.string.med_add_stock_title)) },
            text = {
                androidx.compose.material3.OutlinedTextField(
                    value = amountRaw,
                    onValueChange = { v -> amountRaw = v.filter { it.isDigit() || it == '.' } },
                    label = { Text(stringResource(R.string.med_add_stock_amount)) },
                    singleLine = true,
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        keyboardType = androidx.compose.ui.text.input.KeyboardType.Decimal
                    )
                )
            },
            confirmButton = {
                TextButton(
                    enabled = amount != null && amount > 0f,
                    onClick = {
                        amount?.let { viewModel.addStock(it) }
                        showAddStock = false
                    }
                ) {
                    Text(stringResource(R.string.med_add_stock_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddStock = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}

@Composable
private fun RoutineGoalDetailCard(
    medication: Medication,
    currentCount: Int,
    canDecrement: Boolean,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit
) {
    val target = medication.dailyGoalTarget ?: return
    val accent = resolveMedicationColor(medication.colorHex)
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.12f))
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            SectionLabel(stringResource(R.string.routine_goal_today_title))
            Spacer(Modifier.height(10.dp))
            RoutineGoalCounterRow(
                currentCount = currentCount,
                targetCount = target,
                unit = medication.dailyGoalUnit,
                canDecrement = canDecrement,
                accent = accent,
                onIncrement = onIncrement,
                onDecrement = onDecrement
            )
        }
    }
}

@Composable
private fun HeaderCard(med: Medication) {
    val accent = resolveMedicationColor(med.colorHex)
    // Quiet neutral card + hairline. The medication's own color lives only in the
    // small avatar, not as a full-bleed wash — the box photo carries the richness.
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.12f))
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val photo = rememberMedicationPhoto(med.photoPath, displaySize = 72.dp)
            if (photo != null) {
                Image(
                    bitmap = photo,
                    contentDescription = stringResource(R.string.med_photo_content_desc),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(72.dp)
                        .clip(MaterialTheme.shapes.medium)
                )
            } else {
                Surface(
                    color = accent,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.size(72.dp)
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(72.dp)) {
                        if (med.isRoutine) {
                            Icon(
                                RoutineCatalog.iconFor(med),
                                contentDescription = null,
                                tint = androidx.compose.ui.graphics.Color.White,
                                modifier = Modifier.size(36.dp)
                            )
                        } else {
                            Text(
                                med.name.firstOrNull()?.uppercase().orEmpty(),
                                style = MaterialTheme.typography.headlineSmall,
                                color = androidx.compose.ui.graphics.Color.White
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.width(16.dp))
            Column {
                Text(
                    med.name,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    med.subtitleText(),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ScheduleCard(schedule: Schedule, showMealRelation: Boolean = true) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.12f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            if (schedule.type == com.medalarm.app.domain.model.ScheduleType.INTERVAL_HOURS) {
                val hours = schedule.intervalHours ?: 0
                val start = schedule.intervalStartTime
                val end = schedule.intervalEndTime
                Text(
                    stringResource(R.string.med_detail_interval_every, hours),
                    style = MaterialTheme.typography.titleMedium
                )
                if (start != null) {
                    Spacer(Modifier.height(4.dp))
                    val windowLabel = if (end != null) {
                        "${start.format(TIME_FMT)} – ${end.format(TIME_FMT)}"
                    } else {
                        stringResource(R.string.med_detail_interval_24h, start.format(TIME_FMT))
                    }
                    Text(
                        windowLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val preview = Schedule.boundedIntervalTimes(hours, start, end)
                    if (preview.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            preview.joinToString(" · ") { it.format(TIME_FMT) },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                Text(
                    schedule.times.joinToString(" · ") { it.format(TIME_FMT) },
                    style = MaterialTheme.typography.titleMedium
                )
                if (schedule.type == com.medalarm.app.domain.model.ScheduleType.WEEKLY_DAYS &&
                    schedule.daysOfWeek.isNotEmpty()
                ) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        schedule.daysOfWeek
                            .sortedBy { it.value }
                            .joinToString(", ") {
                                it.getDisplayName(
                                    java.time.format.TextStyle.SHORT,
                                    java.util.Locale.getDefault()
                                )
                            },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (showMealRelation && schedule.mealRelation != MealRelation.NONE) {
                Spacer(Modifier.height(4.dp))
                Text(
                    schedule.mealRelation.localizedLabel(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun RoutineStreakCard(streak: StreakSummary) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.12f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Outlined.LocalFireDepartment,
                    contentDescription = null,
                    tint = if (streak.currentStreak > 0) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (streak.currentStreak > 0) {
                        stringResource(R.string.routine_streak_current, streak.currentStreak)
                    } else {
                        stringResource(R.string.routine_streak_none)
                    },
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
                if (streak.bestStreak > 0) {
                    Text(
                        text = stringResource(R.string.routine_streak_best, streak.bestStreak),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                streak.last7Days.forEach { dot ->
                    val dayLabel = dot.date.dayOfWeek.getDisplayName(
                        java.time.format.TextStyle.SHORT,
                        java.util.Locale.getDefault()
                    )
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .then(
                                    when (dot.completion) {
                                        DayCompletion.COMPLETE -> Modifier.background(MaterialTheme.colorScheme.primary)
                                        DayCompletion.PARTIAL -> Modifier.background(
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
                                        )
                                        DayCompletion.MISSED -> Modifier.background(
                                            MaterialTheme.colorScheme.error.copy(alpha = 0.16f)
                                        )
                                        DayCompletion.PENDING -> Modifier.border(
                                            1.5.dp,
                                            MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                                            CircleShape
                                        )
                                        DayCompletion.NONE -> Modifier.border(
                                            1.dp,
                                            MaterialTheme.colorScheme.outline.copy(alpha = 0.30f),
                                            CircleShape
                                        )
                                    }
                                )
                        ) {
                            if (dot.completion == DayCompletion.COMPLETE) {
                                Icon(
                                    Icons.Outlined.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = dayLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

private val TIME_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
private val DATE_FMT: DateTimeFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
