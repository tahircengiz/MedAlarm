package com.medalarm.app.data.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.medalarm.app.domain.repository.SettingsRepository
import com.medalarm.app.domain.usecase.AutoReAlertUseCase
import com.medalarm.app.notification.NotificationHelper
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import timber.log.Timber
import java.time.LocalDate
import java.time.LocalTime
import javax.inject.Inject

/**
 * Fires one snooze-interval after a reminder is posted. If the user hasn't acted,
 * [AutoReAlertUseCase] counts a snooze, schedules the next check, and tells us to
 * re-post the notification so the user is alerted again. The loop continues —
 * across the SNOOZED state — up to the snooze cap. The re-post cancels the old
 * notification first so every device treats it as new (sound + heads-up + watch).
 */
@AndroidEntryPoint
class AutoSnoozeReceiver : BroadcastReceiver() {

    @Inject lateinit var autoReAlertUseCase: AutoReAlertUseCase
    @Inject lateinit var notificationHelper: NotificationHelper
    @Inject lateinit var settingsRepository: SettingsRepository

    override fun onReceive(context: Context, intent: Intent) {
        val doseLogId = intent.getLongExtra(AlarmIntents.EXTRA_DOSE_LOG_ID, -1L)
        if (doseLogId == -1L) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (val result = autoReAlertUseCase(doseLogId)) {
                    is AutoReAlertUseCase.Result.ReAlert -> {
                        val settings = settingsRepository.get()
                        val today = LocalDate.now()
                        val paused = result.medication.isTemporarilyPausedOn(today) ||
                            (result.medication.isRoutine && settings.isVacationActiveOn(today))
                        if (!paused) {
                            notificationHelper.postMedicationAlarm(
                                doseLog = result.dose,
                                medication = result.medication,
                                snoozeButtonEnabled = result.snoozeStillAllowed,
                                // Cancel + fresh post so the device re-plays sound and
                                // the watch receives it again (updates don't bridge).
                                reAlert = true,
                                quietHoursActive = settings.isInQuietHours(LocalTime.now())
                            )
                        }
                    }
                    AutoReAlertUseCase.Result.Stop -> Unit
                }
            } catch (t: Throwable) {
                Timber.e(t, "Auto re-alert failed doseLogId=$doseLogId")
            } finally {
                pendingResult.finish()
            }
        }
    }
}
