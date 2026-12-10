package com.medalarm.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.medalarm.app.MainActivity
import com.medalarm.app.R
import com.medalarm.app.domain.repository.DoseLogRepository
import com.medalarm.app.domain.repository.MedicationRepository
import com.medalarm.app.domain.usecase.AlarmRegistrar
import com.medalarm.app.domain.usecase.MarkDoseTakenUseCase
import com.medalarm.app.notification.NotificationHelper
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import timber.log.Timber
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import javax.inject.Inject

/**
 * Native Soft Aura Home Screen Widget:
 * - Shows today's completion progress bar & count
 * - Highlights the next upcoming (or overdue) medication / routine
 * - One-tap "Aldım / Yaptım" action directly from the launcher
 */
@AndroidEntryPoint
class MedAlarmWidgetProvider : AppWidgetProvider() {

    @Inject lateinit var medicationRepository: MedicationRepository
    @Inject lateinit var doseLogRepository: DoseLogRepository
    @Inject lateinit var markDoseTakenUseCase: MarkDoseTakenUseCase
    @Inject lateinit var alarmRegistrar: AlarmRegistrar
    @Inject lateinit var notificationHelper: NotificationHelper

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        if (appWidgetIds.isEmpty()) return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                updateWidgets(context, appWidgetManager, appWidgetIds)
            } catch (t: Throwable) {
                Timber.e(t, "Failed to update MedAlarm widgets")
            } finally {
                pendingResult.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        val action = intent.action ?: return
        if (action != ACTION_MARK_TAKEN && action != ACTION_REFRESH) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                if (action == ACTION_MARK_TAKEN) {
                    val doseLogId = intent.getLongExtra(EXTRA_DOSE_LOG_ID, -1L)
                    if (doseLogId != -1L) {
                        alarmRegistrar.cancelAutoSnoozeCheck(doseLogId)
                        notificationHelper.cancel(doseLogId)
                        val result = markDoseTakenUseCase(doseLogId)
                        if (result.crossedThreshold && result.medication != null) {
                            notificationHelper.postLowStock(result.medication)
                        }
                    }
                }
                val manager = AppWidgetManager.getInstance(context)
                val ids = manager.getAppWidgetIds(
                    ComponentName(context, MedAlarmWidgetProvider::class.java)
                )
                if (ids.isNotEmpty()) {
                    updateWidgets(context, manager, ids)
                }
            } catch (t: Throwable) {
                Timber.e(t, "Failed to handle widget action $action")
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun updateWidgets(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val start = today.atStartOfDay(zone).toInstant()
        val end = today.plusDays(1).atStartOfDay(zone).toInstant()

        val meds = medicationRepository.observeActive().first()
        val doses = doseLogRepository.observeRange(start, end).first()
        val summary = resolveWidgetSummary(
            todayDoses = doses,
            medicationsById = meds.associateBy { it.id },
            now = Instant.now()
        )

        val views = buildRemoteViews(context, summary, zone)
        appWidgetIds.forEach { widgetId ->
            appWidgetManager.updateAppWidget(widgetId, views)
        }
    }

    private fun buildRemoteViews(
        context: Context,
        summary: WidgetSummary,
        zone: ZoneId
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_medalarm_today)

        // Tap anywhere on the card → launch app
        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openAppPi = PendingIntent.getActivity(
            context,
            REQ_OPEN_APP,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_root, openAppPi)

        // Refresh button
        val refreshIntent = Intent(context, MedAlarmWidgetProvider::class.java).apply {
            action = ACTION_REFRESH
        }
        val refreshPi = PendingIntent.getBroadcast(
            context,
            REQ_REFRESH,
            refreshIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_refresh_btn, refreshPi)

        // Progress badge + bar
        val badgeText = if (summary.totalCount == 0) {
            context.getString(R.string.widget_empty_badge)
        } else {
            "${summary.takenCount} / ${summary.totalCount}"
        }
        views.setTextViewText(R.id.widget_progress_badge, badgeText)
        views.setProgressBar(R.id.widget_progress_bar, 100, summary.progressPercent, false)

        val nextDose = summary.nextDose
        val nextMed = summary.nextMedication
        if (nextDose != null && nextMed != null) {
            val timeStr = TIME_FMT.format(nextDose.scheduledAt.atZone(zone))
            views.setTextViewText(R.id.widget_next_label, context.getString(R.string.widget_next_label))
            views.setTextViewText(R.id.widget_next_name, nextMed.name)
            views.setTextViewText(R.id.widget_next_time, timeStr)

            val btnLabel = if (nextMed.isRoutine) {
                "✓ ${context.getString(R.string.action_done)}"
            } else {
                "✓ ${context.getString(R.string.action_taken)}"
            }
            views.setTextViewText(R.id.widget_done_btn, btnLabel)
            views.setViewVisibility(R.id.widget_done_btn, View.VISIBLE)

            val markIntent = Intent(context, MedAlarmWidgetProvider::class.java).apply {
                action = ACTION_MARK_TAKEN
                putExtra(EXTRA_DOSE_LOG_ID, nextDose.id)
            }
            val markPi = PendingIntent.getBroadcast(
                context,
                REQ_MARK_BASE + (nextDose.id.toInt() and 0xFFFF),
                markIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_done_btn, markPi)
        } else if (summary.allDone) {
            views.setTextViewText(R.id.widget_next_label, context.getString(R.string.widget_all_done_label))
            views.setTextViewText(R.id.widget_next_name, context.getString(R.string.home_aura_all_done))
            views.setTextViewText(R.id.widget_next_time, context.getString(R.string.home_progress_done_all))
            views.setViewVisibility(R.id.widget_done_btn, View.GONE)
        } else {
            views.setTextViewText(R.id.widget_next_label, context.getString(R.string.home_today))
            views.setTextViewText(R.id.widget_next_name, context.getString(R.string.widget_no_doses))
            views.setTextViewText(R.id.widget_next_time, context.getString(R.string.widget_tap_to_open))
            views.setViewVisibility(R.id.widget_done_btn, View.GONE)
        }

        return views
    }

    companion object {
        const val ACTION_MARK_TAKEN = "com.medalarm.app.widget.ACTION_MARK_TAKEN"
        const val ACTION_REFRESH = "com.medalarm.app.widget.ACTION_REFRESH"
        const val EXTRA_DOSE_LOG_ID = "dose_log_id"

        private const val REQ_OPEN_APP = 7001
        private const val REQ_REFRESH = 7002
        private const val REQ_MARK_BASE = 8000

        private val TIME_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

        fun requestRefresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(
                ComponentName(context, MedAlarmWidgetProvider::class.java)
            )
            if (ids.isEmpty()) return
            val intent = Intent(context, MedAlarmWidgetProvider::class.java).apply {
                action = ACTION_REFRESH
            }
            context.sendBroadcast(intent)
        }
    }
}
