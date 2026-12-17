@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.foundation.layout.ExperimentalLayoutApi::class
)

package com.medalarm.app.ui.medication

import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.media.MediaPlayer
import android.net.Uri
import androidx.annotation.RawRes
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.hilt.navigation.compose.hiltViewModel
import com.canhub.cropper.CropImageContract
import com.canhub.cropper.CropImageContractOptions
import com.canhub.cropper.CropImageOptions
import com.canhub.cropper.CropImageView
import com.medalarm.app.R
import com.medalarm.app.notification.NotificationChannels
import com.medalarm.app.ui.common.AuraCard
import com.medalarm.app.ui.common.RoutineCatalog
import com.medalarm.app.ui.common.localizedLabel
import com.medalarm.app.ui.common.rememberMedicationPhoto
import com.medalarm.app.domain.model.MealRelation
import com.medalarm.app.domain.model.MedicationUnit
import com.medalarm.app.domain.model.ScheduleType
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun MedicationFormScreen(
    onClose: () -> Unit,
    onSaved: () -> Unit,
    viewModel: MedicationFormViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    LaunchedEffect(state.pendingTemplateKey) {
        val template = RoutineCatalog.templateFor(state.pendingTemplateKey) ?: return@LaunchedEffect
        val title = context.getString(template.titleRes)
        val note = template.defaultNoteRes?.let { context.getString(it) }
        val goalUnit = template.defaultDailyGoalUnitRes?.let { context.getString(it) }
        viewModel.applyTemplateText(title, note, goalUnit)
    }

    val titleRes = when {
        viewModel.isEditing && state.isRoutine -> R.string.routine_edit_title
        viewModel.isEditing -> R.string.med_edit_title
        state.isRoutine -> R.string.add_routine_title
        state.isOneTime -> R.string.add_one_time_title
        else -> R.string.add_med_title
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(titleRes)) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                navigationIcon = {
                    IconButton(onClick = onClose) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = stringResource(R.string.cancel))
                    }
                },
                actions = {
                    TextButton(
                        onClick = { viewModel.save { onSaved() } },
                        enabled = state.canSave
                    ) {
                        Text(stringResource(R.string.save))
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item { FormAuraCard { BasicsSection(state, viewModel) } }
            when {
                state.isRoutine -> {
                    item { FormAuraCard { DailyGoalSection(state, viewModel) } }
                    item { FormAuraCard { ScheduleSection(state, viewModel, showMealRelation = false) } }
                    item { FormAuraCard { SoundPickerSection(state, viewModel) } }
                    item { FormAuraCard { NotesSection(state, viewModel) } }
                }
                state.isOneTime -> {
                    // One-time: just when it's taken + an optional photo. No recurring
                    // schedule, treatment window, or stock tracking.
                    item { FormAuraCard { WhenOneTimeSection(state, viewModel) } }
                    item { FormAuraCard { PhotoSection(state, viewModel) } }
                }
                else -> {
                    item { FormAuraCard { PhotoSection(state, viewModel) } }
                    item { FormAuraCard { AsNeededSection(state, viewModel) } }
                    if (!state.isAsNeeded) {
                        item { FormAuraCard { ScheduleSection(state, viewModel, showMealRelation = true) } }
                        item { FormAuraCard { SoundPickerSection(state, viewModel) } }
                        item { FormAuraCard { TreatmentWindowSection(state, viewModel) } }
                    }
                    if (state.otherMedications.isNotEmpty()) {
                        item { FormAuraCard { SpacingSection(state, viewModel) } }
                    }
                    item { FormAuraCard { StockSection(state, viewModel) } }
                    item { FormAuraCard { NotesSection(state, viewModel) } }
                }
            }
            state.saveError?.let { err ->
                item {
                    Text(
                        stringResource(R.string.add_med_save_error) + ": " + err,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
private fun FormAuraCard(content: @Composable () -> Unit) {
    AuraCard {
        Box(modifier = Modifier.padding(16.dp)) {
            content()
        }
    }
}

@Composable
private fun SectionLabel(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun BasicsSection(state: MedicationFormState, vm: MedicationFormViewModel) {
    Column {
        SectionLabel(stringResource(R.string.add_med_section_basics))
        Spacer(Modifier.height(8.dp))

        OutlinedTextField(
            value = state.name,
            onValueChange = { value -> vm.update { it.copy(name = value) } },
            label = { Text(stringResource(R.string.add_med_name)) },
            placeholder = {
                Text(
                    stringResource(
                        if (state.isRoutine) R.string.add_routine_name_hint
                        else R.string.add_med_name_hint
                    )
                )
            },
            singleLine = true,
            isError = state.name.isNotEmpty() && state.nameError,
            supportingText = {
                if (state.name.isNotEmpty() && state.nameError) {
                    Text(stringResource(R.string.add_med_name_required))
                }
            },
            modifier = Modifier.fillMaxWidth()
        )

        if (state.isRoutine) {
            Spacer(Modifier.height(16.dp))
            Text(stringResource(R.string.add_routine_icon), style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                RoutineCatalog.iconOptions.forEach { option ->
                    val selected = (state.iconKey ?: RoutineCatalog.ICON_WELLNESS) == option.key
                    FilterChip(
                        selected = selected,
                        onClick = { vm.update { it.copy(iconKey = option.key) } },
                        leadingIcon = {
                            Icon(
                                option.icon,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        label = { Text(stringResource(option.labelRes)) }
                    )
                }
            }
        } else {
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = state.dosageRaw,
                onValueChange = { v ->
                    vm.update { it.copy(dosageRaw = v.filter { c -> c.isDigit() || c == '.' }) }
                },
                label = { Text(stringResource(R.string.add_med_dosage)) },
                placeholder = { Text(stringResource(R.string.add_med_dosage_hint)) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                isError = state.dosageRaw.isNotEmpty() && state.dosageError,
                supportingText = {
                    if (state.dosageRaw.isNotEmpty() && state.dosageError) {
                        Text(stringResource(R.string.add_med_dosage_invalid))
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(Modifier.height(12.dp))
            Text(stringResource(R.string.add_med_unit), style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                MedicationUnit.values().forEach { unit ->
                    FilterChip(
                        selected = state.unit == unit,
                        onClick = { vm.update { it.copy(unit = unit) } },
                        label = { Text(unit.localizedLabel()) }
                    )
                }
            }
        }

        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.add_med_color), style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            com.medalarm.app.ui.common.MedicationPalette.swatches.forEach { swatch ->
                val isSelected = state.colorHex == swatch.hex
                Surface(
                    onClick = { vm.update { it.copy(colorHex = swatch.hex) } },
                    color = swatch.color,
                    shape = androidx.compose.foundation.shape.CircleShape,
                    modifier = Modifier.size(36.dp),
                    border = if (isSelected) androidx.compose.foundation.BorderStroke(
                        3.dp,
                        MaterialTheme.colorScheme.onSurface
                    ) else null
                ) { Box(Modifier.size(36.dp)) {} }
            }
        }
    }
}

@Composable
private fun PhotoSection(state: MedicationFormState, vm: MedicationFormViewModel) {
    val context = LocalContext.current
    val hasCamera = remember {
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)
    }

    // Crop step: camera capture and gallery pick both feed their Uri into the
    // cropper, and only the cropped result is imported. Lets the user frame just
    // the box / label — easier to recognize at a glance.
    val cropImage = rememberLauncherForActivityResult(CropImageContract()) { result ->
        if (result.isSuccessful) {
            result.uriContent?.let { vm.setPhoto(it) }
        } else if (result.error != null) {
            vm.onPhotoCropFailed()
        }
        // Plain cancel (error == null, no uri): leave the current photo untouched.
    }

    fun launchCrop(source: Uri) {
        cropImage.launch(
            CropImageContractOptions(
                uri = source,
                cropImageOptions = CropImageOptions(
                    guidelines = CropImageView.Guidelines.ON,
                    outputCompressFormat = Bitmap.CompressFormat.JPEG,
                    outputCompressQuality = 90
                )
            )
        )
    }

    // The capture target lives in the ViewModel (SavedStateHandle), so it survives
    // the activity/process being recreated while the camera app is foregrounded.
    val takePicture = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        vm.consumeCameraCapture(success)?.let { launchCrop(it) }
    }
    val pickFromGallery = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { launchCrop(it) }
    }

    Column {
        SectionLabel(stringResource(R.string.add_med_section_photo))
        Spacer(Modifier.height(4.dp))
        Text(
            stringResource(R.string.add_med_photo_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))

        val photo = rememberMedicationPhoto(state.photoPath, displaySize = 160.dp)
        if (state.photoPath != null && photo != null) {
            Image(
                bitmap = photo,
                contentDescription = stringResource(R.string.med_photo_content_desc),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(160.dp)
                    .clip(MaterialTheme.shapes.medium)
            )
            Spacer(Modifier.height(8.dp))
        }

        if (state.photoImportFailed) {
            Text(
                stringResource(R.string.add_med_photo_error),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
            Spacer(Modifier.height(8.dp))
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            if (hasCamera) {
                OutlinedButton(onClick = {
                    takePicture.launch(vm.newCameraCaptureUri())
                }) {
                    Icon(Icons.Outlined.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.add_med_photo_take))
                }
            }
            OutlinedButton(onClick = {
                pickFromGallery.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            }) {
                Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.add_med_photo_pick))
            }
            if (state.photoPath != null) {
                OutlinedButton(onClick = { vm.removePhoto() }) {
                    Icon(Icons.Outlined.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.add_med_photo_remove))
                }
            }
        }
    }
}

private sealed interface TimePickerTarget {
    val index: Int
    val initialTime: LocalTime

    data class AddTime(override val index: Int) : TimePickerTarget {
        override val initialTime: LocalTime = LocalTime.of(8, 0)
    }

    data class IntervalStart(
        override val index: Int,
        override val initialTime: LocalTime
    ) : TimePickerTarget

    data class IntervalEnd(
        override val index: Int,
        override val initialTime: LocalTime
    ) : TimePickerTarget
}

@Composable
private fun ScheduleSection(
    state: MedicationFormState,
    vm: MedicationFormViewModel,
    showMealRelation: Boolean
) {
    var pickerTarget by remember { mutableStateOf<TimePickerTarget?>(null) }

    Column {
        SectionLabel(stringResource(R.string.add_med_section_schedule))
        Spacer(Modifier.height(8.dp))

        state.schedules.forEachIndexed { index, draft ->
            ScheduleBlock(
                index = index,
                draft = draft,
                canRemove = state.schedules.size > 1,
                showMealRelation = showMealRelation,
                vm = vm,
                onAddTime = { pickerTarget = TimePickerTarget.AddTime(index) },
                onPickIntervalStart = {
                    pickerTarget = TimePickerTarget.IntervalStart(index, draft.intervalStartTime)
                },
                onPickIntervalEnd = {
                    pickerTarget = TimePickerTarget.IntervalEnd(
                        index,
                        draft.intervalEndTime ?: LocalTime.of(21, 0)
                    )
                }
            )
            Spacer(Modifier.height(12.dp))
        }

        OutlinedButton(onClick = { vm.addScheduleDraft() }) {
            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.add_med_add_schedule))
        }
    }

    pickerTarget?.let { target ->
        TimePickerDialog(
            initialTime = target.initialTime,
            confirmLabelRes = if (target is TimePickerTarget.AddTime) R.string.add else R.string.save,
            onDismiss = { pickerTarget = null },
            onTimeSelected = { t ->
                when (target) {
                    is TimePickerTarget.AddTime -> vm.addTime(target.index, t)
                    is TimePickerTarget.IntervalStart -> vm.setIntervalStartTime(target.index, t)
                    is TimePickerTarget.IntervalEnd -> vm.setIntervalEndTime(target.index, t)
                }
                pickerTarget = null
            }
        )
    }
}

@Composable
private fun ScheduleBlock(
    index: Int,
    draft: ScheduleDraft,
    canRemove: Boolean,
    showMealRelation: Boolean,
    vm: MedicationFormViewModel,
    onAddTime: () -> Unit,
    onPickIntervalStart: () -> Unit,
    onPickIntervalEnd: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.add_med_schedule_n, index + 1),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                if (canRemove) {
                    IconButton(onClick = { vm.removeScheduleDraft(index) }) {
                        Icon(
                            Icons.Outlined.Delete,
                            contentDescription = stringResource(R.string.add_med_remove_schedule),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // Type: every day vs specific days of week vs every N hours
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                FilterChip(
                    selected = draft.type == ScheduleType.DAILY_TIMES,
                    onClick = { vm.setScheduleType(index, ScheduleType.DAILY_TIMES) },
                    label = { Text(stringResource(R.string.add_med_schedule_daily)) }
                )
                FilterChip(
                    selected = draft.type == ScheduleType.WEEKLY_DAYS,
                    onClick = { vm.setScheduleType(index, ScheduleType.WEEKLY_DAYS) },
                    label = { Text(stringResource(R.string.add_med_schedule_weekly)) }
                )
                FilterChip(
                    selected = draft.type == ScheduleType.INTERVAL_HOURS,
                    onClick = { vm.setScheduleType(index, ScheduleType.INTERVAL_HOURS) },
                    label = { Text(stringResource(R.string.add_med_schedule_interval)) }
                )
            }

            // Days of week (only for weekly)
            if (draft.type == ScheduleType.WEEKLY_DAYS) {
                Spacer(Modifier.height(12.dp))
                Text(stringResource(R.string.add_med_days), style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(8.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DayOfWeek.values().forEach { day ->
                        FilterChip(
                            selected = day in draft.daysOfWeek,
                            onClick = { vm.toggleDay(index, day) },
                            label = { Text(day.getDisplayName(TextStyle.SHORT, Locale.getDefault())) }
                        )
                    }
                }
                if (draft.daysOfWeek.isEmpty()) {
                    Text(
                        stringResource(R.string.add_med_at_least_one_day),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }

            if (draft.type == ScheduleType.INTERVAL_HOURS) {
                Spacer(Modifier.height(12.dp))
                Text(stringResource(R.string.add_med_interval_every), style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    INTERVAL_HOUR_OPTIONS.forEach { hours ->
                        FilterChip(
                            selected = draft.intervalHours == hours,
                            onClick = { vm.setIntervalHours(index, hours) },
                            label = { Text(stringResource(R.string.add_med_interval_hours_chip, hours)) }
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))
                OutlinedButton(
                    onClick = onPickIntervalStart,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "${stringResource(R.string.add_med_interval_start)}: ${draft.intervalStartTime.format(TIME_FMT)}"
                    )
                }

                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = draft.intervalEndTime != null,
                        onCheckedChange = { checked -> vm.setIntervalBounded(index, checked) }
                    )
                    Text(
                        stringResource(R.string.add_med_interval_limit_window),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                if (draft.intervalEndTime != null) {
                    OutlinedButton(
                        onClick = onPickIntervalEnd,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "${stringResource(R.string.add_med_interval_end)}: ${draft.intervalEndTime.format(TIME_FMT)}"
                        )
                    }
                }

                if (draft.intervalRangeError) {
                    Text(
                        stringResource(R.string.add_med_interval_range_error),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                } else {
                    Spacer(Modifier.height(8.dp))
                    val preview = draft.previewIntervalTimes()
                    val previewText = if (preview.isNotEmpty()) {
                        stringResource(
                            R.string.add_med_interval_preview_times,
                            preview.joinToString(" · ") { it.format(TIME_FMT) }
                        )
                    } else {
                        stringResource(
                            R.string.add_med_interval_preview_24h,
                            draft.intervalStartTime.format(TIME_FMT),
                            draft.intervalHours
                        )
                    }
                    Text(
                        previewText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                // Times (for DAILY_TIMES and WEEKLY_DAYS)
                Spacer(Modifier.height(12.dp))
                Text(stringResource(R.string.add_med_times), style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    draft.times.forEach { t ->
                        AssistChip(
                            onClick = { vm.removeTime(index, t) },
                            label = { Text(t.format(TIME_FMT)) },
                            trailingIcon = {
                                Icon(Icons.Outlined.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        )
                    }
                    AssistChip(
                        onClick = onAddTime,
                        label = { Text(stringResource(R.string.add_med_add_time)) },
                        leadingIcon = {
                            Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    )
                }
                if (draft.times.isEmpty()) {
                    Text(
                        stringResource(R.string.add_med_at_least_one_time),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }

            // Meal relation (medications only)
            if (showMealRelation) {
                Spacer(Modifier.height(12.dp))
                Text(stringResource(R.string.add_med_meal_relation), style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    MealRelation.values().forEach { rel ->
                        FilterChip(
                            selected = draft.mealRelation == rel,
                            onClick = { vm.setScheduleMeal(index, rel) },
                            label = { Text(rel.localizedLabel()) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TimePickerDialog(
    initialTime: LocalTime = LocalTime.of(8, 0),
    confirmLabelRes: Int = R.string.add,
    onDismiss: () -> Unit,
    onTimeSelected: (LocalTime) -> Unit
) {
    val pickerState = rememberTimePickerState(
        initialHour = initialTime.hour,
        initialMinute = initialTime.minute,
        is24Hour = true
    )
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                TimePicker(state = pickerState)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
                    TextButton(onClick = {
                        onTimeSelected(LocalTime.of(pickerState.hour, pickerState.minute))
                    }) {
                        Text(stringResource(confirmLabelRes))
                    }
                }
            }
        }
    }
}

/** One-time medication: a single date + time. */
@Composable
private fun WhenOneTimeSection(state: MedicationFormState, vm: MedicationFormViewModel) {
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    val time = state.schedules.firstOrNull()?.times?.firstOrNull() ?: LocalTime.of(8, 0)

    Column {
        SectionLabel(stringResource(R.string.add_one_time_when))
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = { showDatePicker = true },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("${stringResource(R.string.add_med_date)}: ${state.startDate.format(DATE_FMT)}")
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = { showTimePicker = true },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("${stringResource(R.string.add_med_time)}: ${time.format(TIME_FMT)}")
        }
    }

    if (showDatePicker) {
        DatePickerSimple(
            initial = state.startDate,
            onDismiss = { showDatePicker = false },
            onPick = { d ->
                vm.setSingleDayDate(d)
                showDatePicker = false
            }
        )
    }
    if (showTimePicker) {
        TimePickerDialog(
            onDismiss = { showTimePicker = false },
            onTimeSelected = { t ->
                vm.setOneTimeTime(t)
                showTimePicker = false
            }
        )
    }
}

private enum class TreatmentMode { SINGLE_DAY, RANGE, OPEN_ENDED }

@Composable
private fun TreatmentWindowSection(state: MedicationFormState, vm: MedicationFormViewModel) {
    Column {
        SectionLabel(stringResource(R.string.add_med_section_treatment))
        Spacer(Modifier.height(8.dp))

        var showStartPicker by remember { mutableStateOf(false) }
        var showEndPicker by remember { mutableStateOf(false) }
        var showSingleDayPicker by remember { mutableStateOf(false) }

        val mode = when {
            state.endDate == null -> TreatmentMode.OPEN_ENDED
            state.endDate == state.startDate -> TreatmentMode.SINGLE_DAY
            else -> TreatmentMode.RANGE
        }

        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(
                selected = mode == TreatmentMode.SINGLE_DAY,
                onClick = { vm.setSingleDay() },
                label = { Text(stringResource(R.string.add_med_treatment_single_day)) }
            )
            FilterChip(
                selected = mode == TreatmentMode.RANGE,
                onClick = { vm.setDateRange() },
                label = { Text(stringResource(R.string.add_med_treatment_range)) }
            )
            FilterChip(
                selected = mode == TreatmentMode.OPEN_ENDED,
                onClick = { vm.setOpenEnded() },
                label = { Text(stringResource(R.string.add_med_open_ended)) }
            )
        }

        Spacer(Modifier.height(12.dp))

        if (mode == TreatmentMode.SINGLE_DAY) {
            OutlinedButton(
                onClick = { showSingleDayPicker = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("${stringResource(R.string.add_med_date)}: ${state.startDate.format(DATE_FMT)}")
            }
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.add_med_single_day_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            OutlinedButton(
                onClick = { showStartPicker = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("${stringResource(R.string.add_med_start_date)}: ${state.startDate.format(DATE_FMT)}")
            }
            if (mode == TreatmentMode.RANGE) {
                Spacer(Modifier.height(8.dp))
                OutlinedButton(
                    onClick = { showEndPicker = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("${stringResource(R.string.add_med_end_date)}: ${state.endDate!!.format(DATE_FMT)}")
                }
            }
        }

        if (showStartPicker) {
            DatePickerSimple(
                initial = state.startDate,
                onDismiss = { showStartPicker = false },
                onPick = { d ->
                    vm.update { it.copy(startDate = d) }
                    showStartPicker = false
                }
            )
        }
        if (showEndPicker) {
            DatePickerSimple(
                initial = state.endDate ?: state.startDate.plusDays(6),
                onDismiss = { showEndPicker = false },
                onPick = { d ->
                    vm.update { it.copy(endDate = d) }
                    showEndPicker = false
                }
            )
        }
        if (showSingleDayPicker) {
            DatePickerSimple(
                initial = state.startDate,
                onDismiss = { showSingleDayPicker = false },
                onPick = { d ->
                    vm.setSingleDayDate(d)
                    showSingleDayPicker = false
                }
            )
        }
    }
}

@Composable
private fun DatePickerSimple(initial: LocalDate, onDismiss: () -> Unit, onPick: (LocalDate) -> Unit) {
    val pickerState = rememberDatePickerState(
        initialSelectedDateMillis = initial.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    )
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                val millis = pickerState.selectedDateMillis ?: return@TextButton
                val picked = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                onPick(picked)
            }) { Text(stringResource(R.string.save)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        }
    ) {
        DatePicker(state = pickerState)
    }
}

@Composable
private fun StockSection(state: MedicationFormState, vm: MedicationFormViewModel) {
    Column {
        SectionLabel(stringResource(R.string.add_med_section_stock))
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                checked = state.trackStock,
                onCheckedChange = { v -> vm.update { it.copy(trackStock = v) } }
            )
            Text(stringResource(R.string.add_med_track_stock))
        }
        if (state.trackStock) {
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = state.stockAmountRaw,
                    onValueChange = { v ->
                        vm.update {
                            it.copy(stockAmountRaw = v.filter { c -> c.isDigit() || c == '.' })
                        }
                    },
                    label = { Text(stringResource(R.string.add_med_stock_amount)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = state.stockThresholdRaw,
                    onValueChange = { v ->
                        vm.update {
                            it.copy(stockThresholdRaw = v.filter { c -> c.isDigit() || c == '.' })
                        }
                    },
                    label = { Text(stringResource(R.string.add_med_stock_threshold)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun DailyGoalSection(state: MedicationFormState, vm: MedicationFormViewModel) {
    Column {
        SectionLabel(stringResource(R.string.routine_goal_section))
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                checked = state.trackDailyGoal,
                onCheckedChange = { checked -> vm.update { it.copy(trackDailyGoal = checked) } }
            )
            Text(
                stringResource(R.string.routine_goal_enable),
                style = MaterialTheme.typography.bodyLarge
            )
        }
        Text(
            stringResource(R.string.routine_goal_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 12.dp)
        )
        if (state.trackDailyGoal) {
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = state.dailyGoalTargetRaw,
                    onValueChange = { v ->
                        vm.update { it.copy(dailyGoalTargetRaw = v.filter(Char::isDigit).take(4)) }
                    },
                    label = { Text(stringResource(R.string.routine_goal_target_label)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    isError = state.dailyGoalError,
                    supportingText = {
                        if (state.dailyGoalError) {
                            Text(stringResource(R.string.routine_goal_target_invalid))
                        }
                    },
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = state.dailyGoalUnit,
                    onValueChange = { v -> vm.update { it.copy(dailyGoalUnit = v.take(20)) } },
                    label = { Text(stringResource(R.string.routine_goal_unit_label)) },
                    placeholder = { Text(stringResource(R.string.routine_goal_unit_hint)) },
                    singleLine = true,
                    modifier = Modifier.weight(1.2f)
                )
            }
            Spacer(Modifier.height(8.dp))
            val unitPresets = listOf(
                stringResource(R.string.routine_goal_unit_glass),
                stringResource(R.string.routine_goal_unit_times),
                stringResource(R.string.routine_goal_unit_min),
                stringResource(R.string.routine_goal_unit_ml),
                stringResource(R.string.routine_goal_unit_steps)
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                unitPresets.forEach { preset ->
                    FilterChip(
                        selected = state.dailyGoalUnit.equals(preset, ignoreCase = true),
                        onClick = { vm.update { it.copy(dailyGoalUnit = preset) } },
                        label = { Text(preset) }
                    )
                }
            }
        }
    }
}

@Composable
private fun AsNeededSection(state: MedicationFormState, vm: MedicationFormViewModel) {
    Column {
        SectionLabel(stringResource(R.string.prn_section_title))
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                checked = state.isAsNeeded,
                onCheckedChange = { checked -> vm.update { it.copy(isAsNeeded = checked) } }
            )
            Text(stringResource(R.string.prn_form_toggle), style = MaterialTheme.typography.bodyLarge)
        }
        Text(
            stringResource(R.string.prn_form_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 12.dp)
        )
        if (state.isAsNeeded) {
            Spacer(Modifier.height(12.dp))
            Text(
                stringResource(R.string.prn_min_interval_label),
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                FilterChip(
                    selected = state.minIntervalHours == null,
                    onClick = { vm.update { it.copy(minIntervalHours = null) } },
                    label = { Text(stringResource(R.string.prn_min_interval_none)) }
                )
                listOf(4, 6, 8, 12).forEach { hours ->
                    FilterChip(
                        selected = state.minIntervalHours == hours,
                        onClick = { vm.update { it.copy(minIntervalHours = hours) } },
                        label = { Text(stringResource(R.string.prn_min_interval_hours, hours)) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SpacingSection(state: MedicationFormState, vm: MedicationFormViewModel) {
    Column {
        SectionLabel(stringResource(R.string.spacing_section_title))
        Spacer(Modifier.height(4.dp))
        Text(
            stringResource(R.string.spacing_section_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(10.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            FilterChip(
                selected = state.spacingMedicationId == null,
                onClick = { vm.update { it.copy(spacingMedicationId = null, spacingHours = null) } },
                label = { Text(stringResource(R.string.spacing_none)) }
            )
            state.otherMedications.forEach { other ->
                FilterChip(
                    selected = state.spacingMedicationId == other.id,
                    onClick = {
                        vm.update {
                            it.copy(
                                spacingMedicationId = other.id,
                                spacingHours = it.spacingHours ?: 2
                            )
                        }
                    },
                    label = { Text(other.name) }
                )
            }
        }
        if (state.spacingMedicationId != null) {
            Spacer(Modifier.height(10.dp))
            Text(stringResource(R.string.spacing_hours_label), style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(1, 2, 3, 4, 6).forEach { h ->
                    FilterChip(
                        selected = (state.spacingHours ?: 2) == h,
                        onClick = { vm.update { it.copy(spacingHours = h) } },
                        label = { Text(stringResource(R.string.prn_min_interval_hours, h)) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SoundPickerSection(state: MedicationFormState, vm: MedicationFormViewModel) {
    val ctx = LocalContext.current
    var activePlayer by remember { mutableStateOf<MediaPlayer?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { activePlayer?.release() }
            activePlayer = null
        }
    }

    fun previewRawSound(@RawRes rawResId: Int) {
        runCatching { activePlayer?.release() }
        activePlayer = runCatching {
            MediaPlayer.create(ctx, rawResId)?.apply {
                setOnCompletionListener { mp ->
                    runCatching { mp.release() }
                    if (activePlayer === mp) activePlayer = null
                }
                start()
            }
        }.getOrNull()
    }

    val options: List<Triple<String?, Int, Int?>> = listOf(
        Triple(null, R.string.form_sound_auto, null),
        Triple(NotificationChannels.SOUND_WATER, R.string.form_sound_water, R.raw.sound_routine_water),
        Triple(NotificationChannels.SOUND_PILL, R.string.form_sound_pill, R.raw.sound_medication_pill),
        Triple(NotificationChannels.SOUND_EXERCISE, R.string.form_sound_exercise, R.raw.sound_routine_exercise),
        Triple(NotificationChannels.SOUND_DEFAULT, R.string.form_sound_default, null),
        Triple(NotificationChannels.SOUND_SILENT, R.string.form_sound_silent, null)
    )

    Column {
        SectionLabel(stringResource(R.string.form_sound_section))
        Spacer(Modifier.height(8.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            options.forEach { (key, labelRes, rawRes) ->
                FilterChip(
                    selected = state.soundKey == key,
                    onClick = {
                        vm.update { it.copy(soundKey = key) }
                        if (rawRes != null) previewRawSound(rawRes)
                    },
                    leadingIcon = if (rawRes != null) {
                        {
                            Icon(
                                Icons.AutoMirrored.Outlined.VolumeUp,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    } else null,
                    label = { Text(stringResource(labelRes)) }
                )
            }
        }
    }
}

@Composable
private fun NotesSection(state: MedicationFormState, vm: MedicationFormViewModel) {
    Column {
        SectionLabel(
            stringResource(
                if (state.isRoutine) R.string.add_routine_section_goal
                else R.string.add_med_section_notes
            )
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = state.notes,
            onValueChange = { v -> vm.update { it.copy(notes = v) } },
            placeholder = {
                Text(
                    stringResource(
                        if (state.isRoutine) R.string.add_routine_notes_hint
                        else R.string.add_med_notes_hint
                    )
                )
            },
            modifier = Modifier.fillMaxWidth(),
            minLines = 2,
            maxLines = 5
        )
    }
}

private val INTERVAL_HOUR_OPTIONS = listOf(1, 2, 3, 4, 6, 8, 12)
private val TIME_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")
private val DATE_FMT: DateTimeFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
