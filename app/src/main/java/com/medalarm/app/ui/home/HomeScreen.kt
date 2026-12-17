@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.foundation.ExperimentalFoundationApi::class,
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class
)

package com.medalarm.app.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.HourglassEmpty
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.LocalHospital
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.RemoveCircle
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Snooze
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.ui.window.Dialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.medalarm.app.R
import com.medalarm.app.domain.model.DoseLog
import com.medalarm.app.domain.model.DoseStatus
import com.medalarm.app.domain.model.Medication
import com.medalarm.app.domain.model.SwipeAction
import com.medalarm.app.domain.usecase.SpacingChecker
import com.medalarm.app.domain.usecase.SpacingConflict
import com.medalarm.app.ui.common.ItemFilter
import com.medalarm.app.ui.common.ItemFilterRow
import com.medalarm.app.ui.common.MedicationPhotoBox
import com.medalarm.app.ui.common.ProgressRing
import com.medalarm.app.ui.common.RoutineCatalog
import com.medalarm.app.ui.common.RoutineGoalCounterRow
import com.medalarm.app.ui.common.auraHeroBrush
import com.medalarm.app.ui.common.rememberMedicationPhoto
import com.medalarm.app.ui.common.resolveMedicationColor
import com.medalarm.app.ui.common.subtitleText
import com.medalarm.app.ui.medication.AddMedicationTypeDialog
import com.medalarm.app.ui.medication.PauseMedicationDialog
import com.medalarm.app.ui.medication.RoutineTemplateDialog
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onAddMedication: (oneTime: Boolean) -> Unit,
    onAddRoutine: (templateKey: String?) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenStock: () -> Unit,
    onOpenMedications: () -> Unit,
    onOpenMedication: (Long) -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    var actionDose by remember { mutableStateOf<DoseLog?>(null) }
    var pauseTarget by remember { mutableStateOf<Pair<Medication, Long?>?>(null) }
    var rescheduleTarget by remember { mutableStateOf<Pair<DoseLog, Medication>?>(null) }
    var spacingWarning by remember { mutableStateOf<Triple<SpacingConflict, Medication, () -> Unit>?>(null) }
    var prnEarlyWarning by remember { mutableStateOf<Pair<Medication, Long>?>(null) }
    var showDailyNoteDialog by remember { mutableStateOf(false) }
    var showAddTypeChooser by remember { mutableStateOf(false) }
    var showRoutineTemplates by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val undoLabel = stringResource(R.string.dose_action_undo)

    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            viewModel.refreshHealth()
        }
    }

    // Quick action (1-tap pill or swipe) → dose action + undo snackbar.
    // Mistake forgiveness matters for elderly users, so every quick action can be undone in one tap.
    val executeQuickAction: (DoseLog, Medication, SwipeAction) -> Unit = { dose, med, action ->
        viewModel.performSwipeAction(dose.id, action)
        val message = when (action) {
            SwipeAction.TAKEN -> context.getString(
                if (med.isRoutine) R.string.home_swipe_done_msg else R.string.home_swipe_taken_msg,
                med.name
            )
            SwipeAction.SNOOZE -> context.getString(R.string.home_swipe_snoozed_msg, med.name)
            SwipeAction.SKIP -> context.getString(R.string.home_swipe_skipped_msg, med.name)
            SwipeAction.NONE -> null
        }
        if (message != null) {
            scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                val result = snackbarHostState.showSnackbar(
                    message = message,
                    actionLabel = undoLabel,
                    duration = SnackbarDuration.Short
                )
                if (result == SnackbarResult.ActionPerformed) {
                    viewModel.revert(dose.id)
                }
            }
        }
    }

    val performQuickAction: (DoseLog, Medication, SwipeAction) -> Unit = { dose, med, action ->
        if (action == SwipeAction.TAKEN && med.isMedication) {
            val conflict = viewModel.checkSpacingConflict(med)
            if (conflict != null) {
                spacingWarning = Triple(conflict, med) { executeQuickAction(dose, med, action) }
            } else {
                executeQuickAction(dose, med, action)
            }
        } else {
            executeQuickAction(dose, med, action)
        }
    }

    val performPrnLog: (Medication) -> Unit = { med ->
        val doLog = {
            viewModel.logAsNeededDose(med.id)
            val msg = context.getString(R.string.prn_logged_snackbar, med.name)
            scope.launch {
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
            }
            Unit
        }
        val conflict = viewModel.checkSpacingConflict(med)
        if (conflict != null) {
            spacingWarning = Triple(conflict, med, doLog)
        } else {
            doLog()
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState)
        },
        bottomBar = {
            HomeBottomBar(
                onOpenMedications = onOpenMedications,
                onOpenHistory = onOpenHistory,
                onOpenStock = onOpenStock
            )
        },
        floatingActionButton = {
            if (state.medications.isNotEmpty()) {
                ExtendedFloatingActionButton(
                    onClick = { showAddTypeChooser = true },
                    shape = RoundedCornerShape(50),
                    icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                    text = { Text(stringResource(R.string.home_add_new), fontWeight = FontWeight.SemiBold) },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Crisp MediCare-style light header + inset deep forest-emerald progress banner.
            AuraHeroHeader(
                selectedDate = state.selectedDate,
                doses = state.doses,
                filter = state.filter,
                hasRoutines = state.hasRoutines,
                hasItems = state.medications.isNotEmpty(),
                last7DaysRatio = state.last7DaysRatio,
                onPrev = { viewModel.shiftDay(-1) },
                onNext = { viewModel.shiftDay(1) },
                onJumpToday = { viewModel.jumpToToday() },
                onOpenSettings = onOpenSettings
            )

            state.healthReport?.takeIf { it.hasCriticalIssue }?.let {
                CriticalBanner(onClick = onOpenSettings)
            }

            if (state.vacationModeActive && state.hasRoutines) {
                VacationModeBanner(
                    untilDate = state.vacationUntilDate,
                    onTurnOff = viewModel::disableVacationMode
                )
            }

            if (state.medications.isEmpty()) {
                EmptyState(onAdd = { showAddTypeChooser = true })
            } else {
                // Swiping left/right on free space (gaps, below the list) changes the day.
                // Dose cards consume their own horizontal drags, so card swipes never change the day.
                val swipeThresholdPx = with(LocalDensity.current) { DAY_SWIPE_THRESHOLD.toPx() }
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(swipeThresholdPx) {
                            var totalDx = 0f
                            detectHorizontalDragGestures(
                                onDragStart = { totalDx = 0f },
                                onDragEnd = {
                                    val delta = swipeDayDelta(totalDx, swipeThresholdPx)
                                    if (delta != 0) viewModel.shiftDay(delta)
                                },
                                onHorizontalDrag = { change, dragAmount ->
                                    change.consume()
                                    totalDx += dragAmount
                                }
                            )
                        }
                ) {
                    ItemFilterRow(
                        selected = state.filter,
                        onSelect = viewModel::setFilter,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 6.dp)
                    )
                    if (state.pausedMedicationsOnSelectedDate.isNotEmpty()) {
                        PausedMedicationsStrip(
                            paused = state.pausedMedicationsOnSelectedDate,
                            onOpen = onOpenMedication,
                            onResume = viewModel::resumeMedication
                        )
                    }
                    DailyHealthNoteStrip(
                        note = state.dailyHealthNote?.content,
                        onClick = { showDailyNoteDialog = true }
                    )
                    DoseList(
                        medications = state.medications,
                        doses = state.doses,
                        asNeededMedications = state.asNeededMedications,
                        recentTakenLogs = state.recentTakenLogs,
                        routineExtraCounts = state.routineExtraCounts,
                        routineStreaks = state.routineStreaks,
                        filter = state.filter,
                        hasRoutines = state.hasRoutines,
                        hasMedications = state.hasMedications,
                        swipeRightAction = state.swipeRightAction,
                        swipeLeftAction = state.swipeLeftAction,
                        onSwipeAction = performQuickAction,
                        onQuickDone = { dose, med ->
                            performQuickAction(dose, med, SwipeAction.TAKEN)
                        },
                        onLogPrn = { med ->
                            val waitMin = SpacingChecker.checkPrnWaitRemainingMinutes(
                                target = med,
                                recentTakenLogs = state.recentTakenLogs
                            )
                            if (waitMin != null) {
                                prnEarlyWarning = med to waitMin
                            } else {
                                performPrnLog(med)
                            }
                        },
                        onAdjustRoutineGoal = viewModel::adjustRoutineGoal,
                        onDoseClick = { actionDose = it },
                        onOpenMedication = onOpenMedication,
                        onQuickAddRoutine = { showRoutineTemplates = true },
                        onQuickAddMedication = { onAddMedication(false) }
                    )
                }
            }
        }
    }

    // Ask medication (regular/one-time) vs daily routine before opening the add form.
    if (showAddTypeChooser) {
        AddMedicationTypeDialog(
            onDismiss = { showAddTypeChooser = false },
            onPickRegular = {
                showAddTypeChooser = false
                onAddMedication(false)
            },
            onPickOneTime = {
                showAddTypeChooser = false
                onAddMedication(true)
            },
            onPickRoutine = {
                showAddTypeChooser = false
                showRoutineTemplates = true
            }
        )
    }

    if (showRoutineTemplates) {
        RoutineTemplateDialog(
            onDismiss = { showRoutineTemplates = false },
            onPickTemplate = { templateKey ->
                showRoutineTemplates = false
                onAddRoutine(templateKey)
            }
        )
    }

    // Manual action sheet — tap a dose card for Snooze, Skip, Undo, or full box photo.
    actionDose?.let { dose ->
        val med = state.medications.firstOrNull { it.id == dose.medicationId }
        if (med != null) {
            DoseActionDialog(
                dose = dose,
                medication = med,
                onDismiss = { actionDose = null },
                onTaken = {
                    actionDose = null
                    performQuickAction(dose, med, SwipeAction.TAKEN)
                },
                onSkip = { viewModel.skip(dose.id); actionDose = null },
                onSnooze = { viewModel.snooze(dose.id); actionDose = null },
                onReschedule = {
                    actionDose = null
                    rescheduleTarget = dose to med
                },
                onSaveNote = { note -> viewModel.saveDoseNote(dose.id, note) },
                onUndo = { viewModel.revert(dose.id); actionDose = null },
                onPauseTemporarily = {
                    actionDose = null
                    pauseTarget = med to dose.id
                },
                onOpenMedication = { actionDose = null; onOpenMedication(med.id) }
            )
        }
    }

    rescheduleTarget?.let { (dose, med) ->
        val currentLocalTime = dose.scheduledAt.atZone(ZoneId.systemDefault()).toLocalTime()
        RescheduleTimePickerDialog(
            initialTime = currentLocalTime,
            onDismiss = { rescheduleTarget = null },
            onPick = { newTime ->
                rescheduleTarget = null
                viewModel.rescheduleDose(dose.id, newTime)
                val msg = context.getString(
                    R.string.dose_rescheduled_snackbar,
                    med.name,
                    newTime.format(TIME_FMT)
                )
                scope.launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
                }
            }
        )
    }

    spacingWarning?.let { (conflict, med, proceed) ->
        AlertDialog(
            onDismissRequest = { spacingWarning = null },
            title = { Text(stringResource(R.string.spacing_conflict_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.spacing_conflict_body,
                        conflict.otherMedication.name,
                        formatDurationShort(conflict.takenMinutesAgo),
                        formatDurationShort(conflict.waitRemainingMinutes),
                        conflict.requiredHours,
                        med.name
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    spacingWarning = null
                    proceed()
                }) {
                    Text(stringResource(R.string.spacing_conflict_take_anyway))
                }
            },
            dismissButton = {
                Button(onClick = { spacingWarning = null }) {
                    Text(stringResource(R.string.spacing_conflict_wait))
                }
            }
        )
    }

    prnEarlyWarning?.let { (med, waitMin) ->
        AlertDialog(
            onDismissRequest = { prnEarlyWarning = null },
            title = { Text(stringResource(R.string.prn_confirm_early_title)) },
            text = {
                Text(
                    stringResource(
                        R.string.prn_confirm_early_body,
                        med.name,
                        formatDurationShort(waitMin),
                        med.minIntervalHours ?: 0
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    prnEarlyWarning = null
                    performPrnLog(med)
                }) {
                    Text(stringResource(R.string.prn_confirm_anyway))
                }
            },
            dismissButton = {
                Button(onClick = { prnEarlyWarning = null }) {
                    Text(stringResource(R.string.spacing_conflict_wait))
                }
            }
        )
    }

    if (showDailyNoteDialog) {
        DailyHealthNoteDialog(
            date = state.selectedDate,
            initialText = state.dailyHealthNote?.content.orEmpty(),
            onDismiss = { showDailyNoteDialog = false },
            onSave = { content ->
                showDailyNoteDialog = false
                viewModel.saveDailyHealthNote(content)
            }
        )
    }

    pauseTarget?.let { (med, activeDoseId) ->
        PauseMedicationDialog(
            medicationName = med.name,
            onDismiss = { pauseTarget = null },
            onPauseDays = { days ->
                pauseTarget = null
                viewModel.pauseMedicationForDays(med.id, days, activeDoseId)
                val msg = context.getString(R.string.home_paused_snackbar, med.name, days)
                scope.launch {
                    snackbarHostState.currentSnackbarData?.dismiss()
                    snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
                }
            },
            onPauseIndefinitely = {
                pauseTarget = null
                viewModel.pauseMedicationIndefinitely(med.id, activeDoseId)
            }
        )
    }
}

/**
 * Clean MediCare-inspired light header + inset deep forest-emerald feature banner:
 * - Bright top bar with emerald medical cross logo, time-of-day greeting, and settings button
 * - Inset rounded dark-emerald hero card with day switcher, white "Today" pill, progress ring,
 *   and 7-day consistency bars
 */
@Composable
private fun AuraHeroHeader(
    selectedDate: LocalDate,
    doses: List<DoseLog>,
    filter: ItemFilter,
    hasRoutines: Boolean,
    hasItems: Boolean,
    last7DaysRatio: List<Float>,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onJumpToday: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val today = LocalDate.now()
    val isToday = selectedDate == today
    val dayTitle = when (selectedDate) {
        today -> stringResource(R.string.home_today)
        today.plusDays(1) -> stringResource(R.string.home_tomorrow)
        today.minusDays(1) -> stringResource(R.string.home_yesterday)
        else -> selectedDate.format(DATE_FMT_LONG)
    }
    val subtitleDate = dayHeaderSubtitleDate(selectedDate, today)
    val takenCount = doses.count { it.status == DoseStatus.TAKEN }
    val totalCount = doses.size
    val ratio = if (totalCount == 0) 0f else takenCount.toFloat() / totalCount
    val pct = (ratio * 100).toInt()
    val hourNow = remember { LocalTime.now().hour }
    val greeting = when (hourNow) {
        in 5..11 -> stringResource(R.string.home_greeting_morning)
        in 12..17 -> stringResource(R.string.home_greeting_afternoon)
        else -> stringResource(R.string.home_greeting_evening)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 4.dp)
    ) {
        // Brand bar: green medical cross + MedAlarm on left, clean settings circle on right
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Outlined.LocalHospital,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    text = "$greeting · ${today.format(DATE_FMT_LONG)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Surface(
                onClick = onOpenSettings,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Outlined.Settings,
                        contentDescription = stringResource(R.string.home_action_settings),
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        if (hasItems) {
            Spacer(Modifier.height(12.dp))
            // Inset deep forest-emerald feature card (echoing MediCare's dark green hero banner)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(auraHeroBrush())
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Compact day switcher row inside the emerald banner
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AuraSmallNavButton(
                            icon = Icons.Outlined.ChevronLeft,
                            contentDescription = stringResource(R.string.home_prev_day),
                            onClick = onPrev
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = dayTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                if (!isToday) {
                                    Surface(
                                        onClick = onJumpToday,
                                        shape = RoundedCornerShape(50),
                                        color = Color.White
                                    ) {
                                        Text(
                                            text = stringResource(R.string.home_jump_today),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                            if (subtitleDate != null) {
                                Text(
                                    text = subtitleDate.format(DATE_FMT_LONG),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.80f)
                                )
                            }
                        }
                        AuraSmallNavButton(
                            icon = Icons.Outlined.ChevronRight,
                            contentDescription = stringResource(R.string.home_next_day),
                            onClick = onNext
                        )
                    }

                    if (totalCount > 0 || last7DaysRatio.any { it > 0f }) {
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                val progressText = when {
                                    totalCount == 0 -> stringResource(R.string.home_no_doses_day)
                                    takenCount == totalCount -> when {
                                        filter == ItemFilter.ROUTINES -> stringResource(R.string.home_progress_done_routines)
                                        filter == ItemFilter.ALL && hasRoutines -> stringResource(R.string.home_progress_done_all)
                                        else -> stringResource(R.string.home_progress_done)
                                    }
                                    else -> when {
                                        filter == ItemFilter.ROUTINES -> stringResource(R.string.home_progress_routines, takenCount, totalCount)
                                        filter == ItemFilter.ALL && hasRoutines -> stringResource(R.string.home_progress_all, takenCount, totalCount)
                                        else -> stringResource(R.string.home_progress, takenCount, totalCount)
                                    }
                                }
                                Text(
                                    text = progressText,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White
                                )
                                if (last7DaysRatio.isNotEmpty()) {
                                    Spacer(Modifier.height(8.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        last7DaysRatio.forEach { dayRatio ->
                                            val alpha = when {
                                                dayRatio >= 0.99f -> 1f
                                                dayRatio > 0f -> 0.58f
                                                else -> 0.24f
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(6.dp)
                                                    .clip(RoundedCornerShape(3.dp))
                                                    .background(Color.White.copy(alpha = alpha))
                                            )
                                        }
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = stringResource(R.string.home_aura_seven_days),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.84f)
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.width(14.dp))
                            ProgressRing(
                                progress = ratio,
                                size = 54.dp,
                                strokeWidth = 5.5.dp,
                                activeColor = Color.White,
                                trackColor = Color.White.copy(alpha = 0.24f)
                            ) {
                                Text(
                                    text = "$pct%",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeBottomBar(
    onOpenMedications: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenStock: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
        shadowElevation = 6.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth().navigationBarsPadding()) {
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceAround,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BottomNavItem(
                    icon = Icons.Outlined.Home,
                    label = stringResource(R.string.nav_home),
                    selected = true,
                    onClick = {}
                )
                BottomNavItem(
                    icon = Icons.Outlined.Medication,
                    label = stringResource(R.string.nav_medications),
                    selected = false,
                    onClick = onOpenMedications
                )
                BottomNavItem(
                    icon = Icons.Outlined.History,
                    label = stringResource(R.string.nav_history),
                    selected = false,
                    onClick = onOpenHistory
                )
                BottomNavItem(
                    icon = Icons.Outlined.Inventory2,
                    label = stringResource(R.string.nav_stock),
                    selected = false,
                    onClick = onOpenStock
                )
            }
        }
    }
}

@Composable
private fun BottomNavItem(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val tint = if (selected) MaterialTheme.colorScheme.primary
    else MaterialTheme.colorScheme.onSurfaceVariant
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        else Color.Transparent
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = tint
            )
        }
    }
}

@Composable
private fun AuraSmallNavButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    IconButton(
        onClick = onClick,
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.14f))
    ) {
        Icon(
            icon,
            contentDescription = contentDescription,
            tint = Color.White
        )
    }
}

@Composable
private fun DailyHealthNoteStrip(
    note: String?,
    onClick: () -> Unit
) {
    val hasNote = !note.isNullOrBlank()
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = if (hasNote) MaterialTheme.colorScheme.primaryContainer
        else MaterialTheme.colorScheme.surface,
        border = if (hasNote) null
        else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Outlined.EditNote,
                contentDescription = null,
                tint = if (hasNote) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(19.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = note?.takeIf { it.isNotBlank() } ?: stringResource(R.string.daily_note_add),
                style = MaterialTheme.typography.bodySmall,
                fontWeight = if (hasNote) FontWeight.Medium else FontWeight.Normal,
                color = if (hasNote) MaterialTheme.colorScheme.onPrimaryContainer
                else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun DailyHealthNoteDialog(
    date: LocalDate,
    initialText: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var text by remember(initialText) { mutableStateOf(initialText) }
    val bpPrefix = stringResource(R.string.daily_note_chip_bp)
    val glucosePrefix = stringResource(R.string.daily_note_chip_glucose)
    val symptomPrefix = stringResource(R.string.daily_note_chip_symptom)

    fun appendPrefix(prefix: String) {
        text = if (text.isBlank()) prefix else "$text\n$prefix"
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.daily_note_title, date.format(DATE_FMT_LONG))) },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AssistChip(onClick = { appendPrefix(bpPrefix) }, label = { Text(bpPrefix.trim()) })
                    AssistChip(onClick = { appendPrefix(glucosePrefix) }, label = { Text(glucosePrefix.trim()) })
                    AssistChip(onClick = { appendPrefix(symptomPrefix) }, label = { Text(symptomPrefix.trim()) })
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it.take(300) },
                    placeholder = { Text(stringResource(R.string.daily_note_placeholder)) },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(text) }) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}

@Composable
private fun RescheduleTimePickerDialog(
    initialTime: LocalTime,
    onDismiss: () -> Unit,
    onPick: (LocalTime) -> Unit
) {
    val pickerState = rememberTimePickerState(
        initialHour = initialTime.hour,
        initialMinute = initialTime.minute,
        is24Hour = true
    )
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                TimePicker(state = pickerState)
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
                    TextButton(onClick = { onPick(LocalTime.of(pickerState.hour, pickerState.minute)) }) {
                        Text(stringResource(R.string.save))
                    }
                }
            }
        }
    }
}

@Composable
private fun PausedMedicationsStrip(
    paused: List<Medication>,
    onOpen: (Long) -> Unit,
    onResume: (Long) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        paused.forEach { med ->
            val until = med.pausedUntil ?: return@forEach
            Surface(
                onClick = { onOpen(med.id) },
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Outlined.Snooze,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(
                            R.string.home_paused_banner_item,
                            med.name,
                            until.format(DATE_FMT_LONG)
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { onResume(med.id) }) {
                        Text(
                            stringResource(R.string.med_resume_now),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VacationModeBanner(
    untilDate: LocalDate?,
    onTurnOff: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Outlined.Snooze,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = if (untilDate != null) {
                    stringResource(R.string.home_vacation_banner_until, untilDate.format(DATE_FMT_LONG))
                } else {
                    stringResource(R.string.home_vacation_banner)
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onTurnOff) {
                Text(stringResource(R.string.home_vacation_turn_off))
            }
        }
    }
}

@Composable
private fun CriticalBanner(onClick: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Outlined.Warning,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onErrorContainer
            )
            Spacer(Modifier.width(12.dp))
            Text(
                text = stringResource(R.string.home_critical_banner),
                modifier = Modifier.weight(1f),
                color = MaterialTheme.colorScheme.onErrorContainer,
                style = MaterialTheme.typography.bodyMedium
            )
            Button(onClick = onClick) {
                Text(stringResource(R.string.home_action_settings))
            }
        }
    }
}

@Composable
private fun EmptyState(onAdd: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(32.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(112.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f))
            ) {
                Icon(
                    Icons.Outlined.Medication,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(54.dp)
                )
            }
            Spacer(Modifier.height(24.dp))
            Text(
                stringResource(R.string.home_empty_title),
                style = MaterialTheme.typography.headlineSmall
            )
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.home_empty_body),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(24.dp))
            Button(
                onClick = onAdd,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.height(54.dp),
                contentPadding = PaddingValues(horizontal = 24.dp)
            ) {
                Icon(Icons.Outlined.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.home_add_new), style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
private fun DoseList(
    medications: List<Medication>,
    doses: List<DoseLog>,
    asNeededMedications: List<Medication>,
    recentTakenLogs: List<DoseLog>,
    routineExtraCounts: Map<Long, Int>,
    routineStreaks: Map<Long, Int>,
    filter: ItemFilter,
    hasRoutines: Boolean,
    hasMedications: Boolean,
    swipeRightAction: SwipeAction,
    swipeLeftAction: SwipeAction,
    onSwipeAction: (DoseLog, Medication, SwipeAction) -> Unit,
    onQuickDone: (DoseLog, Medication) -> Unit,
    onLogPrn: (Medication) -> Unit,
    onAdjustRoutineGoal: (Long, Int) -> Unit,
    onDoseClick: (DoseLog) -> Unit,
    onOpenMedication: (Long) -> Unit,
    onQuickAddRoutine: () -> Unit,
    onQuickAddMedication: () -> Unit
) {
    val byId = remember(medications) { medications.associateBy { it.id } }
    val now = remember(doses, recentTakenLogs) { Instant.now() }
    val goalRoutines = remember(medications, filter) {
        medications.filter { it.hasDailyGoal && filter.matches(it.itemKind) }
    }
    val entries = remember(doses, byId, now, goalRoutines) {
        buildHomeTimelineEntries(doses, byId, now = now, extraGoalRoutines = goalRoutines)
    }
    // The next dose still awaiting action — highlighted with the warm coral Soft Aura spotlight.
    val nextDueId = remember(doses, now) {
        doses.firstOrNull {
            (it.status == DoseStatus.PENDING || it.status == DoseStatus.SNOOZED) &&
                !it.scheduledAt.isBefore(now)
        }?.id ?: doses.firstOrNull {
            it.status == DoseStatus.PENDING || it.status == DoseStatus.SNOOZED
        }?.id
    }

    if (entries.isEmpty() && asNeededMedications.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                val emptyMessage = when {
                    filter == ItemFilter.ROUTINES && !hasRoutines -> stringResource(R.string.home_no_routines_yet)
                    filter == ItemFilter.ROUTINES -> stringResource(R.string.home_no_routines_day)
                    filter == ItemFilter.MEDICATIONS && !hasMedications -> stringResource(R.string.home_no_meds_yet)
                    else -> stringResource(R.string.home_no_doses_day)
                }
                Text(
                    emptyMessage,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (filter == ItemFilter.ROUTINES && !hasRoutines) {
                    Spacer(Modifier.height(16.dp))
                    FilledTonalButton(onClick = onQuickAddRoutine) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.add_routine_title))
                    }
                } else if (filter == ItemFilter.MEDICATIONS && !hasMedications) {
                    Spacer(Modifier.height(16.dp))
                    FilledTonalButton(onClick = onQuickAddMedication) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.home_add_first))
                    }
                }
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(entries, key = { it.key }) { entry ->
                when (entry) {
                    is HomeTimelineEntry.SingleDose -> {
                        SwipeableDoseCard(
                            dose = entry.dose,
                            medication = entry.medication,
                            routineStreak = routineStreaks[entry.medication.id] ?: 0,
                            isNextDue = entry.dose.id == nextDueId,
                            swipeRightAction = swipeRightAction,
                            swipeLeftAction = swipeLeftAction,
                            onSwipeAction = onSwipeAction,
                            onQuickDone = { onQuickDone(entry.dose, entry.medication) },
                            onClick = { onDoseClick(entry.dose) },
                            onLongClick = { onOpenMedication(entry.medication.id) }
                        )
                    }
                    is HomeTimelineEntry.GroupedRoutine -> {
                        GroupedRoutineCard(
                            entry = entry,
                            now = now,
                            extraCount = routineExtraCounts[entry.medication.id] ?: 0,
                            routineStreak = routineStreaks[entry.medication.id] ?: 0,
                            isNextDue = entry.doses.any { it.id == nextDueId },
                            onQuickDone = { targetDose -> onQuickDone(targetDose, entry.medication) },
                            onIncrementGoal = { onAdjustRoutineGoal(entry.medication.id, +1) },
                            onDecrementGoal = { onAdjustRoutineGoal(entry.medication.id, -1) },
                            onSlotClick = onDoseClick,
                            onOpenRoutine = { onOpenMedication(entry.medication.id) }
                        )
                    }
                }
            }

            if (asNeededMedications.isNotEmpty()) {
                item(key = "prn-header") {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.prn_section_title),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                items(asNeededMedications, key = { "prn-${it.id}" }) { med ->
                    PrnMedicationCard(
                        medication = med,
                        recentTakenLogs = recentTakenLogs,
                        now = now,
                        onLogDose = { onLogPrn(med) },
                        onOpen = { onOpenMedication(med.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun PrnMedicationCard(
    medication: Medication,
    recentTakenLogs: List<DoseLog>,
    now: Instant,
    onLogDose: () -> Unit,
    onOpen: () -> Unit
) {
    val accent = resolveMedicationColor(medication.colorHex)
    val lastTaken = remember(recentTakenLogs, medication.id) {
        recentTakenLogs
            .filter { it.medicationId == medication.id && it.status == DoseStatus.TAKEN }
            .maxByOrNull { it.actionAt ?: it.scheduledAt }
    }
    val waitRemainingMin = remember(recentTakenLogs, medication.id, now) {
        SpacingChecker.checkPrnWaitRemainingMinutes(medication, recentTakenLogs, now)
    }

    Card(
        onClick = onOpen,
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = BorderStroke(
            width = if (waitRemainingMin != null) 1.5.dp else 1.dp,
            color = if (waitRemainingMin != null) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.65f)
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.14f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Icon(
                    Icons.Outlined.Medication,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(26.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = medication.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                val lastTakenLabel = if (lastTaken != null) {
                    val mins = Duration.between(lastTaken.actionAt ?: lastTaken.scheduledAt, now)
                        .toMinutes().coerceAtLeast(0)
                    stringResource(R.string.prn_last_taken, formatDurationShort(mins))
                } else {
                    stringResource(R.string.prn_not_taken_recently)
                }
                Text(
                    text = "${medication.subtitleText()} · $lastTakenLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (waitRemainingMin != null && medication.minIntervalHours != null) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(
                            R.string.prn_wait_warning,
                            formatDurationShort(waitRemainingMin),
                            medication.minIntervalHours
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            Surface(
                onClick = onLogDose,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Outlined.Add,
                        contentDescription = stringResource(R.string.prn_log_btn),
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

/**
 * Single consolidated Soft Aura card for a routine that repeats multiple times on the
 * same day (e.g. water every 2h). All of the day's clock times appear as tappable chips
 * inside the card: completed and past times are greyed out, upcoming times are colored.
 */
@Composable
private fun GroupedRoutineCard(
    entry: HomeTimelineEntry.GroupedRoutine,
    now: Instant,
    extraCount: Int,
    routineStreak: Int,
    isNextDue: Boolean,
    onQuickDone: (DoseLog) -> Unit,
    onIncrementGoal: () -> Unit,
    onDecrementGoal: () -> Unit,
    onSlotClick: (DoseLog) -> Unit,
    onOpenRoutine: () -> Unit
) {
    val med = entry.medication
    val accent = resolveMedicationColor(med.colorHex)
    val coral = MaterialTheme.colorScheme.tertiary
    val nextUpcoming = entry.nextUpcomingDose(now)
    val targetDose = nextUpcoming ?: entry.primaryActionableDose
    val goalTarget = med.dailyGoalTarget?.takeIf { med.hasDailyGoal }
    val totalGoalCount = entry.completedCount + extraCount
    val allDone = if (goalTarget != null) {
        totalGoalCount >= goalTarget
    } else {
        entry.doses.isNotEmpty() && entry.completedCount == entry.doses.size
    }

    // Swallow horizontal drags on the card so interacting with it never shifts the day.
    Box(Modifier.pointerInput(Unit) { detectHorizontalDragGestures { change, _ -> change.consume() } }) {
        Card(
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
                .fillMaxWidth()
                .combinedClickable(
                    onClick = {
                        if (targetDose != null) onSlotClick(targetDose) else onOpenRoutine()
                    },
                    onLongClick = onOpenRoutine
                ),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = if (isNextDue) 3.dp else 1.dp),
            border = if (isNextDue) {
                BorderStroke(1.5.dp, coral.copy(alpha = 0.78f))
            } else {
                BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.12f))
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(54.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (allDone) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                                else MaterialTheme.colorScheme.surfaceVariant
                            )
                    ) {
                        Icon(
                            RoutineCatalog.iconFor(med),
                            contentDescription = null,
                            tint = if (allDone) accent.copy(alpha = 0.55f) else accent,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    Spacer(Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = med.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textDecoration = if (allDone) TextDecoration.LineThrough else TextDecoration.None,
                            color = if (allDone) MaterialTheme.colorScheme.onSurfaceVariant
                            else MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(3.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val subtitle = if (goalTarget != null) {
                                med.subtitleText()
                            } else {
                                "${med.subtitleText()} · ${entry.completedCount}/${entry.doses.size}"
                            }
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (routineStreak >= 2) {
                                Spacer(Modifier.width(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    ) {
                                        Icon(
                                            Icons.Outlined.LocalFireDepartment,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Spacer(Modifier.width(2.dp))
                                        Text(
                                            text = stringResource(R.string.routine_streak_short, routineStreak),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.width(10.dp))

                    Column(horizontalAlignment = Alignment.End) {
                        if (targetDose != null) {
                            val btnColor = if (isNextDue) coral else MaterialTheme.colorScheme.primary
                            Text(
                                text = formatTime(targetDose),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (isNextDue) coral else MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(6.dp))
                            Surface(
                                onClick = { onQuickDone(targetDose) },
                                shape = CircleShape,
                                color = btnColor,
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Outlined.Check,
                                        contentDescription = stringResource(R.string.action_done),
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        } else if (entry.doses.isNotEmpty() || allDone) {
                            StatusChip(
                                status = if (allDone) DoseStatus.TAKEN else DoseStatus.SKIPPED,
                                isRoutine = true
                            )
                        }
                    }
                }

                if (goalTarget != null) {
                    Spacer(Modifier.height(12.dp))
                    RoutineGoalCounterRow(
                        currentCount = totalGoalCount,
                        targetCount = goalTarget,
                        unit = med.dailyGoalUnit,
                        canDecrement = extraCount > 0,
                        accent = accent,
                        onIncrement = onIncrementGoal,
                        onDecrement = onDecrementGoal
                    )
                }

                if (entry.doses.isNotEmpty()) {
                    Spacer(Modifier.height(12.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.12f))
                    Spacer(Modifier.height(10.dp))

                    // All scheduled times for today: past/done greyed out, upcoming colored.
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        val nextUpId = nextUpcoming?.id
                        entry.doses.forEach { slotDose ->
                            val visual = classifyTimeSlot(slotDose, nextUpId, now)
                            RoutineTimeChip(
                                dose = slotDose,
                                visual = visual,
                                accent = accent,
                                highlightColor = if (isNextDue) coral else accent,
                                onClick = { onSlotClick(slotDose) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RoutineTimeChip(
    dose: DoseLog,
    visual: TimeSlotVisual,
    accent: Color,
    highlightColor: Color,
    onClick: () -> Unit
) {
    val bgColor: Color
    val textColor: Color
    val border: BorderStroke?
    val bold: Boolean

    when (visual) {
        TimeSlotVisual.DONE -> {
            bgColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
            textColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
            border = null
            bold = false
        }
        TimeSlotVisual.PAST_OR_SKIPPED -> {
            bgColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f)
            textColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.52f)
            border = null
            bold = false
        }
        TimeSlotVisual.NEXT_UPCOMING -> {
            bgColor = highlightColor.copy(alpha = 0.18f)
            textColor = highlightColor
            border = BorderStroke(1.2.dp, highlightColor.copy(alpha = 0.70f))
            bold = true
        }
        TimeSlotVisual.UPCOMING -> {
            bgColor = accent.copy(alpha = 0.13f)
            textColor = accent
            border = BorderStroke(1.dp, accent.copy(alpha = 0.30f))
            bold = true
        }
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = bgColor,
        border = border
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
        ) {
            if (visual == TimeSlotVisual.DONE) {
                Icon(
                    Icons.Outlined.Check,
                    contentDescription = null,
                    tint = textColor,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(Modifier.width(3.dp))
            }
            Text(
                text = formatTime(dose),
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (bold) FontWeight.SemiBold else FontWeight.Normal,
                color = textColor
            )
        }
    }
}

/**
 * Wraps [DoseCard] in a swipe container. Swiping right/left triggers the user's
 * configured action; the card snaps back (the row stays, only its status changes).
 * Only PENDING / SNOOZED doses are swipeable.
 */
@Composable
private fun SwipeableDoseCard(
    dose: DoseLog,
    medication: Medication,
    routineStreak: Int,
    isNextDue: Boolean,
    swipeRightAction: SwipeAction,
    swipeLeftAction: SwipeAction,
    onSwipeAction: (DoseLog, Medication, SwipeAction) -> Unit,
    onQuickDone: () -> Unit,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val actionable = dose.status == DoseStatus.PENDING || dose.status == DoseStatus.SNOOZED
    val rightEnabled = actionable && swipeRightAction != SwipeAction.NONE
    val leftEnabled = actionable && swipeLeftAction != SwipeAction.NONE

    if (!rightEnabled && !leftEnabled) {
        // Not swipeable, but still swallow horizontal drags so a swipe on a card
        // never changes the day (day swipe is for free space only).
        Box(Modifier.pointerInput(Unit) { detectHorizontalDragGestures { change, _ -> change.consume() } }) {
            DoseCard(dose, medication, routineStreak, isNextDue, onQuickDone, onClick, onLongClick)
        }
        return
    }

    // key(status) resets the swipe state once an action lands, so a card that
    // re-enters an actionable state starts from a clean Settled position.
    key(dose.status, swipeRightAction, swipeLeftAction) {
        val dismissState = rememberSwipeToDismissBoxState(
            confirmValueChange = { value ->
                when (value) {
                    SwipeToDismissBoxValue.StartToEnd -> onSwipeAction(dose, medication, swipeRightAction)
                    SwipeToDismissBoxValue.EndToStart -> onSwipeAction(dose, medication, swipeLeftAction)
                    SwipeToDismissBoxValue.Settled -> Unit
                }
                false // never dismiss — the card stays and re-renders with its new status
            },
            // Deliberately high threshold (40% of width) to avoid accidental triggers
            // from shaky scrolling — important for elderly users.
            positionalThreshold = { totalDistance -> totalDistance * 0.4f }
        )

        SwipeToDismissBox(
            state = dismissState,
            enableDismissFromStartToEnd = rightEnabled,
            enableDismissFromEndToStart = leftEnabled,
            backgroundContent = {
                val (action, alignment) = when (dismissState.dismissDirection) {
                    SwipeToDismissBoxValue.StartToEnd -> swipeRightAction to Alignment.CenterStart
                    SwipeToDismissBoxValue.EndToStart -> swipeLeftAction to Alignment.CenterEnd
                    SwipeToDismissBoxValue.Settled -> SwipeAction.NONE to Alignment.Center
                }
                if (action != SwipeAction.NONE) {
                    SwipeActionBackground(
                        action = action,
                        alignment = alignment,
                        isRoutine = medication.isRoutine
                    )
                }
            }
        ) {
            DoseCard(dose, medication, routineStreak, isNextDue, onQuickDone, onClick, onLongClick)
        }
    }
}

@Composable
private fun SwipeActionBackground(
    action: SwipeAction,
    alignment: Alignment,
    isRoutine: Boolean
) {
    val (color, icon, label) = when (action) {
        SwipeAction.TAKEN -> Triple(
            SwipeTakenGreen,
            Icons.Outlined.CheckCircle,
            stringResource(if (isRoutine) R.string.action_done else R.string.action_taken)
        )
        SwipeAction.SNOOZE -> Triple(SwipeSnoozeAmber, Icons.Outlined.Snooze, stringResource(R.string.action_snooze))
        SwipeAction.SKIP -> Triple(SwipeSkipGray, Icons.Outlined.RemoveCircle, stringResource(R.string.action_skip))
        SwipeAction.NONE -> return
    }
    Box(
        contentAlignment = alignment,
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(22.dp))
            .background(color)
            .padding(horizontal = 24.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(28.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                label,
                color = Color.White,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

/**
 * Soft Aura Wellness card:
 * - Pure elevated surface (`22.dp` rounded), warm coral spotlight border for the next-due item
 * - Box photo (if set) or pastel-tinted circular icon avatar
 * - Direct 1-tap "Aldım / Yaptım" pill on pending items for effortless check-off;
 *   tapping anywhere else on the card opens the full action dialog (Snooze / Skip / Photo).
 */
@Composable
private fun DoseCard(
    dose: DoseLog,
    medication: Medication,
    routineStreak: Int,
    isNextDue: Boolean,
    onQuickDone: () -> Unit,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    val accent = resolveMedicationColor(medication.colorHex)
    val isDone = dose.status == DoseStatus.TAKEN
    val actionable = dose.status == DoseStatus.PENDING || dose.status == DoseStatus.SNOOZED
    val coral = MaterialTheme.colorScheme.tertiary

    Card(
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isNextDue) 3.dp else 1.dp),
        border = if (isNextDue) {
            BorderStroke(1.5.dp, coral.copy(alpha = 0.78f))
        } else {
            BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.12f))
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // MediCare-style rounded-square product/icon thumbnail (`54.dp`, `16.dp` radius)
            val photo = rememberMedicationPhoto(medication.photoPath, displaySize = 54.dp)
            if (photo != null) {
                Image(
                    bitmap = photo,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alpha = if (isDone) 0.65f else 1f,
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(16.dp))
                )
            } else {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            if (isDone) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                            else MaterialTheme.colorScheme.surfaceVariant
                        )
                ) {
                    Icon(
                        RoutineCatalog.iconFor(medication),
                        contentDescription = null,
                        tint = if (isDone) accent.copy(alpha = 0.55f) else accent,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }

            Spacer(Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = medication.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None,
                    color = if (isDone) MaterialTheme.colorScheme.onSurfaceVariant
                    else MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(3.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = medication.subtitleText(),
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (medication.isRoutine && routineStreak >= 2) {
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.LocalFireDepartment,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(13.dp)
                                )
                                Spacer(Modifier.width(2.dp))
                                Text(
                                    text = stringResource(R.string.routine_streak_short, routineStreak),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.width(10.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formatTime(dose),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = when {
                        isNextDue -> coral
                        dose.status == DoseStatus.PENDING -> MaterialTheme.colorScheme.onSurface
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
                Spacer(Modifier.height(6.dp))
                if (actionable) {
                    val btnColor = if (isNextDue) coral else MaterialTheme.colorScheme.primary
                    Surface(
                        onClick = onQuickDone,
                        shape = CircleShape,
                        color = btnColor,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Outlined.Check,
                                contentDescription = stringResource(
                                    if (medication.isRoutine) R.string.action_done else R.string.action_taken
                                ),
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                } else {
                    StatusChip(dose.status, isRoutine = medication.isRoutine)
                }
            }
        }
    }
}

/** Status as a quiet tonal pill: icon + word. Text labels are far clearer than icon-only for elderly users. */
@Composable
private fun StatusChip(status: DoseStatus, isRoutine: Boolean = false) {
    data class ChipStyle(val color: Color, val icon: ImageVector, val label: String)

    val style = when (status) {
        DoseStatus.TAKEN -> ChipStyle(
            MaterialTheme.colorScheme.primary,
            Icons.Outlined.CheckCircle,
            stringResource(if (isRoutine) R.string.history_status_done else R.string.history_status_taken)
        )
        DoseStatus.MISSED -> ChipStyle(
            MaterialTheme.colorScheme.error,
            Icons.Outlined.Warning,
            stringResource(R.string.history_status_missed)
        )
        DoseStatus.SKIPPED -> ChipStyle(
            MaterialTheme.colorScheme.onSurfaceVariant,
            Icons.Outlined.RemoveCircle,
            stringResource(R.string.history_status_skipped)
        )
        DoseStatus.SNOOZED -> ChipStyle(
            MaterialTheme.colorScheme.tertiary,
            Icons.Outlined.HourglassEmpty,
            stringResource(R.string.history_status_snoozed)
        )
        DoseStatus.PENDING -> ChipStyle(
            MaterialTheme.colorScheme.onSurfaceVariant,
            Icons.Outlined.Schedule,
            stringResource(R.string.history_status_pending)
        )
    }
    Surface(shape = RoundedCornerShape(50), color = style.color.copy(alpha = 0.14f)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
        ) {
            Icon(style.icon, contentDescription = null, tint = style.color, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text(style.label, color = style.color, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun DoseActionDialog(
    dose: DoseLog,
    medication: Medication,
    onDismiss: () -> Unit,
    onTaken: () -> Unit,
    onSkip: () -> Unit,
    onSnooze: () -> Unit,
    onReschedule: () -> Unit,
    onSaveNote: (String) -> Unit,
    onUndo: () -> Unit,
    onPauseTemporarily: () -> Unit,
    onOpenMedication: () -> Unit
) {
    val actionable = dose.status == DoseStatus.PENDING || dose.status == DoseStatus.SNOOZED
    var noteText by remember(dose.id, dose.note) { mutableStateOf(dose.note.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(medication.name, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column {
                // Box photo so the user instantly recognizes WHICH medication —
                // proportional, capped height, never a full-screen takeover.
                MedicationPhotoBox(path = medication.photoPath, maxHeight = 160.dp)
                if (medication.photoPath != null) {
                    Spacer(Modifier.height(12.dp))
                }
                Text(
                    "${formatTime(dose)} · ${medication.subtitleText()}",
                    style = MaterialTheme.typography.bodyLarge
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it.take(140) },
                        placeholder = { Text(stringResource(R.string.dose_note_hint)) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    if (noteText.trim() != dose.note.orEmpty().trim()) {
                        IconButton(onClick = { onSaveNote(noteText) }) {
                            Icon(
                                Icons.Outlined.Check,
                                contentDescription = stringResource(R.string.dose_note_save),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            // Big, full-width stacked buttons — large touch targets, obvious hierarchy.
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (actionable) {
                    Button(
                        onClick = {
                            if (noteText.trim() != dose.note.orEmpty().trim()) onSaveNote(noteText)
                            onTaken()
                        },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Icon(Icons.Outlined.CheckCircle, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            stringResource(if (medication.isRoutine) R.string.action_done else R.string.action_taken),
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            onClick = onSnooze,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Outlined.Snooze, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.action_snooze))
                        }
                        OutlinedButton(
                            onClick = onSkip,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Outlined.RemoveCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(stringResource(R.string.action_skip))
                        }
                    }
                    OutlinedButton(
                        onClick = onReschedule,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(46.dp)
                    ) {
                        Icon(Icons.Outlined.Schedule, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.dose_action_reschedule))
                    }
                } else {
                    FilledTonalButton(
                        onClick = onUndo,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth().height(50.dp)
                    ) {
                        Text(stringResource(R.string.dose_action_undo), style = MaterialTheme.typography.titleMedium)
                    }
                }
                OutlinedButton(
                    onClick = onPauseTemporarily,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(46.dp)
                ) {
                    Text(stringResource(R.string.med_pause_temp_button))
                }
                TextButton(onClick = onOpenMedication, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        stringResource(
                            if (medication.isRoutine) R.string.dose_action_open_routine
                            else R.string.dose_action_open_med
                        )
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    )
}

// Saturated semantic colors for swipe backgrounds — same in light & dark, white content
// keeps contrast high in both.
private val SwipeTakenGreen = Color(0xFF2E9E5B)
private val SwipeSnoozeAmber = Color(0xFFE8930C)
private val SwipeSkipGray = Color(0xFF67737E)

private val TIME_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
private val DATE_FMT_LONG: DateTimeFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)

/** Date line under the day title: only for Yesterday/Tomorrow, whose title is a word.
 *  Other non-today days already show the date as the title, so no repeat. */
internal fun dayHeaderSubtitleDate(selected: LocalDate, today: LocalDate): LocalDate? =
    if (selected == today.minusDays(1) || selected == today.plusDays(1)) selected else null

private val DAY_SWIPE_THRESHOLD = 64.dp

/** Day step for a finished horizontal swipe: left (negative dx) = next day,
 *  right = previous day, shorter than the threshold = no change. */
internal fun swipeDayDelta(totalDx: Float, thresholdPx: Float): Int = when {
    totalDx <= -thresholdPx -> 1
    totalDx >= thresholdPx -> -1
    else -> 0
}

private fun formatTime(dose: DoseLog): String =
    dose.scheduledAt.atZone(ZoneId.systemDefault()).toLocalTime().format(TIME_FMT)

private fun formatDurationShort(totalMinutes: Long): String {
    val safe = totalMinutes.coerceAtLeast(1)
    val h = safe / 60
    val m = safe % 60
    return when {
        h > 0 && m > 0 -> "${h}h ${m}m"
        h > 0 -> "${h}h"
        else -> "${m}m"
    }
}
