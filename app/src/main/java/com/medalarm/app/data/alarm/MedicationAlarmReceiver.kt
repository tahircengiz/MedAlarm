package com.medalarm.app.data.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.medalarm.app.domain.model.DoseStatus
import com.medalarm.app.domain.model.Medication
import com.medalarm.app.domain.model.UserSettings
import com.medalarm.app.domain.repository.DoseLogRepository
import com.medalarm.app.domain.repository.MedicationRepository
import com.medalarm.app.domain.repository.RoutineDailyLogRepository
import com.medalarm.app.domain.repository.SettingsRepository
import com.medalarm.app.domain.usecase.AlarmRegistrar
import com.medalarm.app.domain.usecase.GenerateUpcomingDosesUseCase
import com.medalarm.app.notification.NotificationChannels
import com.medalarm.app.notification.NotificationHelper
import com.medalarm.app.tts.TtsHelper
import com.medalarm.app.widget.WidgetUpdater
import dagger.hilt.android.AndroidEntryPoint
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

/**
 * Fires when AlarmManager triggers a scheduled dose. Loads the dose + medication,
 * posts the notification, and schedules the next dose for the same (med, schedule).
 *
 * Uses goAsync() to keep the receiver alive while the coroutine does its work —
 * the standard pattern for receivers that need to do I/O.
 */
@AndroidEntryPoint
class MedicationAlarmReceiver : BroadcastReceiver() {

    @Inject lateinit var doseLogRepository: DoseLogRepository
    @Inject lateinit var medicationRepository: MedicationRepository
    @Inject lateinit var routineDailyLogRepository: RoutineDailyLogRepository
    @Inject lateinit var settingsRepository: SettingsRepository
    @Inject lateinit var notificationHelper: NotificationHelper
    @Inject lateinit var generateUpcomingDosesUseCase: GenerateUpcomingDosesUseCase
    @Inject lateinit var ttsHelper: TtsHelper
    @Inject lateinit var alarmRegistrar: AlarmRegistrar
    @Inject lateinit var widgetUpdater: WidgetUpdater

    override fun onReceive(context: Context, intent: Intent) {
        val doseLogId = intent.getLongExtra(AlarmIntents.EXTRA_DOSE_LOG_ID, -1L)
        if (doseLogId == -1L) {
            Timber.w("MedicationAlarmReceiver received without doseLogId")
            return
        }

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val log = doseLogRepository.get(doseLogId) ?: return@launch
                val medication = medicationRepository.get(log.medicationId) ?: return@launch
                if (!medication.isActive) return@launch

                val settings = settingsRepository.get()
                val today = LocalDate.now()
                val pausedByItem = medication.isTemporarilyPausedOn(today)
                val pausedByVacation = medication.isRoutine && settings.isVacationActiveOn(today)

                if (pausedByItem || pausedByVacation) {
                    // Still keep the upcoming window topped up so reminders resume smoothly
                    // once the pause / vacation date passes.
                    generateUpcomingDosesUseCase(medicationId = log.medicationId)
                    widgetUpdater.refresh()
                    return@launch
                }

                val quietHoursActive = settings.isInQuietHours(LocalTime.now())
                val snoozeEnabled = settings.maxSnoozeCount == 0 ||
                    log.snoozeCount < settings.maxSnoozeCount

                val goalLabel = if (medication.hasDailyGoal && medication.dailyGoalTarget != null) {
                    val zone = ZoneId.systemDefault()
                    val start = today.atStartOfDay(zone).toInstant()
                    val end = today.plusDays(1).atStartOfDay(zone).toInstant()
                    val todayTaken = doseLogRepository
                        .observeRangeForMedication(medication.id, start, end)
                        .first()
                        .count { it.status == DoseStatus.TAKEN }
                    val extra = routineDailyLogRepository.observeForDate(today).first()[medication.id] ?: 0
                    val totalNow = todayTaken + extra
                    val unitPart = medication.dailyGoalUnit?.takeIf { it.isNotBlank() }?.let { " $it" }.orEmpty()
                    "$totalNow/${medication.dailyGoalTarget}$unitPart"
                } else null

                notificationHelper.postMedicationAlarm(
                    doseLog = log,
                    medication = medication,
                    snoozeButtonEnabled = snoozeEnabled,
                    quietHoursActive = quietHoursActive,
                    goalProgressLabel = goalLabel
                )

                // No-response re-reminder: if the user doesn't act within one snooze
                // interval, AutoSnoozeReceiver re-alerts (and keeps doing so up to the
                // cap). Only arm it while snooze is still allowed.
                if (snoozeEnabled) {
                    alarmRegistrar.scheduleAutoSnoozeCheck(
                        doseLogId = log.id,
                        fireAt = java.time.Instant.now()
                            .plus(settings.defaultSnoozeMinutes.toLong(), ChronoUnit.MINUTES)
                    )
                }

                // Top up the 14-day PENDING window — also registers the alarm for
                // the soonest remaining PENDING in any schedule of this medication.
                generateUpcomingDosesUseCase(medicationId = log.medicationId)
                widgetUpdater.refresh()

                // Speak the medication name ONLY for medications (never wellness routines,
                // which rely on their dedicated calm sounds like water drop / exercise bell).
                val channelId = NotificationChannels.channelIdFor(medication, quietHoursActive)
                if (shouldSpeakMedicationName(settings, medication, channelId)) {
                    // Let the short notification sound ring cleanly before TTS speaks.
                    delay(TTS_AFTER_SOUND_DELAY_MS)
                    ttsHelper.speak(
                        text = medication.name,
                        utteranceId = "dose-${log.id}"
                    )
                }
            } catch (t: Throwable) {
                Timber.e(t, "Failed to handle medication alarm doseLogId=$doseLogId")
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        private const val TTS_AFTER_SOUND_DELAY_MS = 1_200L

        internal fun shouldSpeakMedicationName(
            settings: UserSettings,
            medication: Medication,
            channelId: String
        ): Boolean =
            settings.ttsEnabled &&
                medication.isMedication &&
                channelId != NotificationChannels.ID_ROUTINE_SILENT
    }
}
