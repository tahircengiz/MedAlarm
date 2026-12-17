@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.medalarm.app.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import android.content.Intent
import android.media.MediaPlayer
import android.provider.Settings as AndroidSettings
import androidx.annotation.RawRes
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.HealthAndSafety
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.SwipeRight
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.ui.window.Dialog
import androidx.compose.foundation.shape.RoundedCornerShape
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.medalarm.app.BuildConfig
import com.medalarm.app.R
import com.medalarm.app.domain.model.AppLanguage
import com.medalarm.app.domain.model.SwipeAction
import com.medalarm.app.domain.model.ThemeMode
import com.medalarm.app.domain.model.UserSettings
import com.medalarm.app.notification.NotificationChannels
import com.medalarm.app.ui.common.AuraCard

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenSystemStatus: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenMedications: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val settings by viewModel.settings.collectAsState()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title)) },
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
        val s = settings ?: return@Scaffold
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item { AuraCard { Column(Modifier.padding(vertical = 10.dp)) { AppearanceSection(s, viewModel) } } }
            item { AuraCard { Column(Modifier.padding(vertical = 10.dp)) { EaseOfUseSection(s, viewModel) } } }
            item { AuraCard { Column(Modifier.padding(vertical = 10.dp)) { RemindersSection(s, viewModel) } } }
            item {
                AuraCard {
                    Column(Modifier.padding(vertical = 10.dp)) {
                        SystemSection(
                            onOpenSystemStatus = onOpenSystemStatus,
                            onOpenBackup = onOpenBackup,
                            onOpenMedications = onOpenMedications
                        )
                    }
                }
            }
            item { AuraCard { Column(Modifier.padding(vertical = 10.dp)) { AboutSection() } } }
        }
    }
}

@Composable
private fun SectionHeader(title: String, icon: ImageVector? = null) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
    ) {
        if (icon != null) {
            Icon(
                icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(
            title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun AppearanceSection(s: UserSettings, vm: SettingsViewModel) {
    Column {
        SectionHeader(stringResource(R.string.settings_section_appearance), Icons.Outlined.Palette)

        Text(stringResource(R.string.settings_theme), modifier = Modifier.padding(horizontal = 24.dp), style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(4.dp))
        SegmentedRow(
            options = listOf(
                ThemeMode.SYSTEM to stringResource(R.string.settings_theme_system),
                ThemeMode.LIGHT to stringResource(R.string.settings_theme_light),
                ThemeMode.DARK to stringResource(R.string.settings_theme_dark)
            ),
            selected = s.themeMode,
            onSelect = vm::setTheme
        )

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
            SwitchRow(
                label = stringResource(R.string.settings_dynamic_color),
                checked = s.useDynamicColor,
                onChange = vm::setDynamicColor
            )
        }

        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.settings_language), modifier = Modifier.padding(horizontal = 24.dp), style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(4.dp))
        SegmentedRow(
            options = listOf(
                AppLanguage.SYSTEM to stringResource(R.string.settings_language_system),
                AppLanguage.TR to stringResource(R.string.settings_language_tr),
                AppLanguage.EN to stringResource(R.string.settings_language_en)
            ),
            selected = s.language,
            onSelect = vm::setLanguage
        )
    }
}

@Composable
private fun EaseOfUseSection(s: UserSettings, vm: SettingsViewModel) {
    Column {
        SectionHeader(stringResource(R.string.settings_section_ease), Icons.Outlined.SwipeRight)

        SwitchRow(
            label = stringResource(R.string.settings_large_text),
            checked = s.largeTextMode,
            onChange = vm::setLargeTextMode
        )

        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.settings_swipe_hint),
            modifier = Modifier.padding(horizontal = 24.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.settings_swipe_right),
            modifier = Modifier.padding(horizontal = 24.dp),
            style = MaterialTheme.typography.bodyMedium
        )
        Spacer(Modifier.height(4.dp))
        SegmentedRow(
            options = swipeActionOptions(),
            selected = s.swipeRightAction,
            onSelect = vm::setSwipeRightAction
        )

        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.settings_swipe_left),
            modifier = Modifier.padding(horizontal = 24.dp),
            style = MaterialTheme.typography.bodyMedium
        )
        Spacer(Modifier.height(4.dp))
        SegmentedRow(
            options = swipeActionOptions(),
            selected = s.swipeLeftAction,
            onSelect = vm::setSwipeLeftAction
        )
    }
}

@Composable
private fun swipeActionOptions(): List<Pair<SwipeAction, String>> = listOf(
    SwipeAction.TAKEN to stringResource(R.string.action_taken),
    SwipeAction.SNOOZE to stringResource(R.string.action_snooze),
    SwipeAction.SKIP to stringResource(R.string.action_skip),
    SwipeAction.NONE to stringResource(R.string.settings_swipe_off)
)

@Composable
private fun RemindersSection(s: UserSettings, vm: SettingsViewModel) {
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

    fun openChannelSettings(channelId: String) {
        val intent = Intent(AndroidSettings.ACTION_CHANNEL_NOTIFICATION_SETTINGS).apply {
            putExtra(AndroidSettings.EXTRA_APP_PACKAGE, ctx.packageName)
            putExtra(AndroidSettings.EXTRA_CHANNEL_ID, channelId)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        runCatching { ctx.startActivity(intent) }
    }

    Column {
        SectionHeader(stringResource(R.string.settings_section_reminders), Icons.Outlined.NotificationsActive)

        SwitchRow(
            label = stringResource(R.string.settings_vibration),
            checked = s.vibrationEnabled,
            onChange = vm::setVibration
        )
        SwitchRow(
            label = stringResource(R.string.settings_tts),
            checked = s.ttsEnabled,
            onChange = vm::setTts
        )

        // Notification sound — Android 8+ only allows changing channel sound via
        // system settings UI (channel sound is immutable after creation).
        // Each custom channel also has a quick inline preview button.
        SoundChannelRow(
            label = stringResource(R.string.settings_notification_sound),
            onPreview = { previewRawSound(R.raw.sound_medication_pill) },
            onOpenSettings = { openChannelSettings(NotificationChannels.ID_MEDICATION_ALARM) }
        )
        SoundChannelRow(
            label = stringResource(R.string.settings_water_notification_sound),
            onPreview = { previewRawSound(R.raw.sound_routine_water) },
            onOpenSettings = { openChannelSettings(NotificationChannels.ID_ROUTINE_WATER) }
        )
        SoundChannelRow(
            label = stringResource(R.string.settings_exercise_notification_sound),
            onPreview = { previewRawSound(R.raw.sound_routine_exercise) },
            onOpenSettings = { openChannelSettings(NotificationChannels.ID_ROUTINE_EXERCISE) }
        )
        NavigationRow(
            label = stringResource(R.string.settings_routine_notification_sound),
            onClick = { openChannelSettings(NotificationChannels.ID_ROUTINE_REMINDER) }
        )

        Spacer(Modifier.height(12.dp))
        HorizontalDivider(
            modifier = Modifier.padding(horizontal = 24.dp),
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)
        )
        Spacer(Modifier.height(8.dp))

        // Quiet hours for routines (critical medications ALWAYS ring normally)
        var pickQuietStart by remember { mutableStateOf(false) }
        var pickQuietEnd by remember { mutableStateOf(false) }
        SwitchRow(
            label = stringResource(R.string.settings_quiet_hours_title),
            checked = s.quietHoursEnabled,
            onChange = vm::setQuietHoursEnabled
        )
        Text(
            stringResource(R.string.settings_quiet_hours_hint),
            modifier = Modifier.padding(horizontal = 24.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (s.quietHoursEnabled) {
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { pickQuietStart = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("${stringResource(R.string.settings_quiet_hours_start)}: ${formatMinuteOfDay(s.quietHoursStartMinute)}")
                }
                OutlinedButton(
                    onClick = { pickQuietEnd = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("${stringResource(R.string.settings_quiet_hours_end)}: ${formatMinuteOfDay(s.quietHoursEndMinute)}")
                }
            }
        }
        if (pickQuietStart) {
            SettingsTimePickerDialog(
                initialMinuteOfDay = s.quietHoursStartMinute,
                onDismiss = { pickQuietStart = false },
                onPick = { picked ->
                    vm.setQuietHoursRange(picked, s.quietHoursEndMinute)
                    pickQuietStart = false
                }
            )
        }
        if (pickQuietEnd) {
            SettingsTimePickerDialog(
                initialMinuteOfDay = s.quietHoursEndMinute,
                onDismiss = { pickQuietEnd = false },
                onPick = { picked ->
                    vm.setQuietHoursRange(s.quietHoursStartMinute, picked)
                    pickQuietEnd = false
                }
            )
        }

        Spacer(Modifier.height(12.dp))
        HorizontalDivider(
            modifier = Modifier.padding(horizontal = 24.dp),
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)
        )
        Spacer(Modifier.height(8.dp))

        // Vacation mode: pauses routine notifications while keeping medications active
        val today = LocalDate.now()
        val vacationActive = s.isVacationActiveOn(today)
        SwitchRow(
            label = stringResource(R.string.settings_vacation_title),
            checked = vacationActive,
            onChange = { enabled -> vm.setVacationMode(enabled, untilEpochDay = null) }
        )
        Text(
            stringResource(R.string.settings_vacation_hint),
            modifier = Modifier.padding(horizontal = 24.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (vacationActive) {
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = s.vacationUntilEpochDay == null,
                    onClick = { vm.setVacationMode(true, null) },
                    label = { Text(stringResource(R.string.settings_vacation_indefinite)) }
                )
                val threeDays = today.plusDays(2).toEpochDay()
                FilterChip(
                    selected = s.vacationUntilEpochDay == threeDays,
                    onClick = { vm.setVacationMode(true, threeDays) },
                    label = { Text(stringResource(R.string.settings_vacation_3_days)) }
                )
                val sevenDays = today.plusDays(6).toEpochDay()
                FilterChip(
                    selected = s.vacationUntilEpochDay == sevenDays,
                    onClick = { vm.setVacationMode(true, sevenDays) },
                    label = { Text(stringResource(R.string.settings_vacation_7_days)) }
                )
            }
            s.vacationUntilEpochDay?.let { epochDay ->
                val formatted = LocalDate.ofEpochDay(epochDay)
                    .format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))
                Text(
                    stringResource(R.string.settings_vacation_until, formatted),
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        Spacer(Modifier.height(12.dp))
        HorizontalDivider(
            modifier = Modifier.padding(horizontal = 24.dp),
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)
        )
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.settings_snooze_minutes),
            modifier = Modifier.padding(horizontal = 24.dp),
            style = MaterialTheme.typography.bodyMedium
        )
        SliderRow(
            value = s.defaultSnoozeMinutes.toFloat(),
            range = 5f..60f,
            steps = 10,
            valueLabel = stringResource(R.string.settings_value_minutes, s.defaultSnoozeMinutes),
            onChange = { vm.setSnoozeMinutes(it.toInt()) }
        )

        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.settings_snooze_count),
            modifier = Modifier.padding(horizontal = 24.dp),
            style = MaterialTheme.typography.bodyMedium
        )
        SliderRow(
            value = s.maxSnoozeCount.toFloat(),
            range = 0f..10f,
            steps = 9,
            valueLabel = if (s.maxSnoozeCount == 0) stringResource(R.string.settings_snooze_unlimited)
            else s.maxSnoozeCount.toString(),
            onChange = { vm.setMaxSnoozeCount(it.toInt()) }
        )

        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.settings_low_stock_default),
            modifier = Modifier.padding(horizontal = 24.dp),
            style = MaterialTheme.typography.bodyMedium
        )
        SliderRow(
            value = s.defaultLowStockThreshold,
            range = 0f..30f,
            steps = 29,
            valueLabel = s.defaultLowStockThreshold.toInt().toString(),
            onChange = vm::setLowStockDefault
        )
    }
}

@Composable
private fun SystemSection(
    onOpenSystemStatus: () -> Unit,
    onOpenBackup: () -> Unit,
    onOpenMedications: () -> Unit
) {
    Column {
        SectionHeader(stringResource(R.string.settings_section_system), Icons.Outlined.Tune)
        NavigationRow(
            label = stringResource(R.string.med_list_title),
            leadingIcon = Icons.Outlined.Medication,
            onClick = onOpenMedications
        )
        NavigationRow(
            label = stringResource(R.string.settings_open_system_status),
            leadingIcon = Icons.Outlined.HealthAndSafety,
            onClick = onOpenSystemStatus
        )
        NavigationRow(
            label = stringResource(R.string.backup_open_section),
            leadingIcon = Icons.Outlined.Backup,
            onClick = onOpenBackup
        )
    }
}

@Composable
private fun AboutSection() {
    val uriHandler = LocalUriHandler.current
    Column {
        SectionHeader(stringResource(R.string.settings_section_about), Icons.Outlined.Info)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(stringResource(R.string.settings_about_version), style = MaterialTheme.typography.bodyLarge)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (BuildConfig.VERSION_NAME.contains("beta", ignoreCase = true)) {
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(
                            stringResource(R.string.settings_version_beta),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }

        // Developer — tappable, opens the GitHub profile.
        LinkRow(
            label = stringResource(R.string.settings_about_developer),
            value = "@$GITHUB_USER",
            onClick = { uriHandler.openUri("https://github.com/$GITHUB_USER") }
        )

        // Source code — tappable, opens the repository.
        NavigationRow(
            label = stringResource(R.string.settings_about_source),
            leadingIcon = Icons.Outlined.Code,
            onClick = { uriHandler.openUri("https://github.com/$GITHUB_USER/MedAlarm") }
        )
    }
}

@Composable
private fun <T> SegmentedRow(
    options: List<Pair<T, String>>,
    selected: T,
    onSelect: (T) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { (value, label) ->
            val selectedNow = value == selected
            Surface(
                onClick = { onSelect(value) },
                shape = MaterialTheme.shapes.medium,
                color = if (selectedNow) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .weight(1f)
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selectedNow) MaterialTheme.colorScheme.onPrimaryContainer
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun SliderRow(
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    steps: Int,
    valueLabel: String,
    onChange: (Float) -> Unit
) {
    Column(modifier = Modifier.padding(horizontal = 24.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            Text(valueLabel, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            steps = steps
        )
    }
}

@Composable
private fun SoundChannelRow(
    label: String,
    onPreview: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Surface(
        onClick = onOpenSettings,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 24.dp, end = 12.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            IconButton(onClick = onPreview) {
                Icon(
                    Icons.AutoMirrored.Outlined.VolumeUp,
                    contentDescription = stringResource(R.string.settings_preview_sound),
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            Icon(
                Icons.Outlined.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(12.dp))
        }
    }
}

@Composable
private fun NavigationRow(
    label: String,
    leadingIcon: ImageVector? = null,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (leadingIcon != null) {
                Icon(
                    leadingIcon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(Modifier.width(16.dp))
            }
            Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
            Icon(
                Icons.Outlined.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/** Label on the left, a muted value (e.g. a handle) on the right; whole row tappable. */
@Composable
private fun LinkRow(label: String, value: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
        }
    }
}

/** GitHub handle used for the About → Developer / Source links. */
private const val GITHUB_USER = "tahircengiz"

private fun formatMinuteOfDay(minuteOfDay: Int): String {
    val clamped = minuteOfDay.coerceIn(0, 23 * 60 + 59)
    val h = clamped / 60
    val m = clamped % 60
    return "%02d:%02d".format(h, m)
}

@Composable
private fun SettingsTimePickerDialog(
    initialMinuteOfDay: Int,
    onDismiss: () -> Unit,
    onPick: (Int) -> Unit
) {
    val pickerState = rememberTimePickerState(
        initialHour = (initialMinuteOfDay / 60).coerceIn(0, 23),
        initialMinute = (initialMinuteOfDay % 60).coerceIn(0, 59),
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
                    TextButton(onClick = { onPick(pickerState.hour * 60 + pickerState.minute) }) {
                        Text(stringResource(R.string.save))
                    }
                }
            }
        }
    }
}
