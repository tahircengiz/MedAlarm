package com.medalarm.app.notification

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.net.Uri
import androidx.annotation.RawRes
import androidx.core.content.getSystemService
import com.medalarm.app.R
import com.medalarm.app.domain.model.ItemKind
import com.medalarm.app.domain.model.Medication
import com.medalarm.app.ui.common.RoutineCatalog

/**
 * Notification channels with distinct offline CC0 sounds embedded in `res/raw/`:
 * - Medication (`sound_medication_pill.ogg`): pill bottle shake (Freesound #762399, CC0)
 * - Water routine (`sound_routine_water.ogg`): water drop (Freesound #273870, CC0)
 * - Exercise/walk/stretch (`sound_routine_exercise.ogg`): gym/service bell ding (Freesound #879808, CC0)
 *
 * Because Android 8+ locks a channel's sound at creation time, introducing a new
 * bundled sound uses a versioned channel ID and deletes the superseded legacy ID.
 */
object NotificationChannels {

    private const val LEGACY_ID_MEDICATION_ALARM = "medication_alarm"
    private const val LEGACY_ID_MEDICATION_ALARM_V2 = "medication_alarm_v2"
    private const val LEGACY_ID_ROUTINE_WATER_V1 = "routine_water_v1"
    private const val LEGACY_ID_ROUTINE_EXERCISE_V1 = "routine_exercise_v1"

    /** High-importance channel for medication dose reminders (pill bottle shake sound). */
    const val ID_MEDICATION_ALARM = "medication_alarm_v3"

    /** Dedicated channel for water intake routines (water droplet sound). */
    const val ID_ROUTINE_WATER = "routine_water_v2"

    /** Dedicated channel for exercise / walk / stretch routines (short bell ding). */
    const val ID_ROUTINE_EXERCISE = "routine_exercise_v2"

    /** Calmer default-importance channel for other daily wellness routines. */
    const val ID_ROUTINE_REMINDER = "routine_reminder"

    /** Silent low-importance channel for quiet hours or user-silenced items. */
    const val ID_ROUTINE_SILENT = "routine_silent_v1"

    /** Per-item sound override keys persisted on [Medication.soundKey]. Null = automatic. */
    const val SOUND_PILL = "pill"
    const val SOUND_WATER = "water"
    const val SOUND_EXERCISE = "exercise"
    const val SOUND_DEFAULT = "default"
    const val SOUND_SILENT = "silent"

    /** Default-importance channel for stock-running-out reminders. */
    const val ID_LOW_STOCK = "low_stock"

    /**
     * Default-importance channel for warnings that the app's own ability to deliver
     * reminders is at risk (revoked permission, battery optimization, etc.).
     */
    const val ID_SYSTEM_HEALTH = "system_health"

    private val EXERCISE_ICON_KEYS = setOf(
        RoutineCatalog.ICON_EXERCISE,
        RoutineCatalog.ICON_WALK,
        RoutineCatalog.ICON_STRETCH
    )

    /** Resolves which notification channel should fire for a medication or routine. */
    fun channelIdFor(medication: Medication, quietHoursActive: Boolean = false): String =
        channelIdFor(
            itemKind = medication.itemKind,
            iconKey = medication.iconKey,
            soundKey = medication.soundKey,
            quietHoursActive = quietHoursActive
        )

    fun channelIdFor(
        itemKind: ItemKind,
        iconKey: String?,
        soundKey: String? = null,
        quietHoursActive: Boolean = false
    ): String {
        // Quiet hours silence wellness routines only — critical medications always ring.
        if (itemKind == ItemKind.ROUTINE && quietHoursActive) return ID_ROUTINE_SILENT

        when (soundKey) {
            SOUND_PILL -> return ID_MEDICATION_ALARM
            SOUND_WATER -> return ID_ROUTINE_WATER
            SOUND_EXERCISE -> return ID_ROUTINE_EXERCISE
            SOUND_DEFAULT -> return ID_ROUTINE_REMINDER
            SOUND_SILENT -> return ID_ROUTINE_SILENT
        }

        return when {
            itemKind == ItemKind.MEDICATION -> ID_MEDICATION_ALARM
            iconKey == RoutineCatalog.ICON_WATER -> ID_ROUTINE_WATER
            iconKey in EXERCISE_ICON_KEYS -> ID_ROUTINE_EXERCISE
            else -> ID_ROUTINE_REMINDER
        }
    }

    /**
     * Builds a build-stable `android.resource://<pkg>/raw/<entryName>` URI.
     *
     * IMPORTANT: Never use numeric `R.raw.*` IDs in `NotificationChannel.setSound(...)` —
     * resource integers shift whenever new resource types (like layouts/drawables) are
     * added in an app update, silently breaking cached Android 8+ channel sounds!
     */
    fun rawSoundUri(context: Context, @RawRes rawResId: Int): Uri =
        rawSoundUriByName(context.packageName, context.resources.getResourceEntryName(rawResId))

    internal fun rawSoundUriByName(packageName: String, rawEntryName: String): Uri =
        Uri.parse("android.resource://$packageName/raw/$rawEntryName")

    /**
     * Creates all channels. Safe to call repeatedly — Android merges by ID.
     * Call from [com.medalarm.app.MedAlarmApplication.onCreate].
     */
    fun createAll(context: Context) {
        val nm = context.getSystemService<NotificationManager>() ?: return

        // Remove legacy channels (including v1/v2 channels that cached volatile numeric R.raw IDs).
        nm.deleteNotificationChannel(LEGACY_ID_MEDICATION_ALARM)
        nm.deleteNotificationChannel(LEGACY_ID_MEDICATION_ALARM_V2)
        nm.deleteNotificationChannel(LEGACY_ID_ROUTINE_WATER_V1)
        nm.deleteNotificationChannel(LEGACY_ID_ROUTINE_EXERCISE_V1)

        val alarmAudioAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ALARM)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val routineAudioAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        nm.createNotificationChannel(
            NotificationChannel(
                ID_MEDICATION_ALARM,
                context.getString(R.string.channel_medication_alarm_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.channel_medication_alarm_description)
                enableVibration(true)
                setBypassDnd(false)
                lockscreenVisibility = NotificationManager.IMPORTANCE_HIGH
                setSound(rawSoundUri(context, R.raw.sound_medication_pill), alarmAudioAttrs)
            }
        )

        nm.createNotificationChannel(
            NotificationChannel(
                ID_ROUTINE_WATER,
                context.getString(R.string.channel_routine_water_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.channel_routine_water_description)
                enableVibration(true)
                setBypassDnd(false)
                setSound(rawSoundUri(context, R.raw.sound_routine_water), routineAudioAttrs)
            }
        )

        nm.createNotificationChannel(
            NotificationChannel(
                ID_ROUTINE_EXERCISE,
                context.getString(R.string.channel_routine_exercise_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.channel_routine_exercise_description)
                enableVibration(true)
                setBypassDnd(false)
                setSound(rawSoundUri(context, R.raw.sound_routine_exercise), routineAudioAttrs)
            }
        )

        nm.createNotificationChannel(
            NotificationChannel(
                ID_ROUTINE_REMINDER,
                context.getString(R.string.channel_routine_reminder_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.channel_routine_reminder_description)
                enableVibration(true)
                setBypassDnd(false)
                setSound(
                    android.provider.Settings.System.DEFAULT_NOTIFICATION_URI,
                    routineAudioAttrs
                )
            }
        )

        nm.createNotificationChannel(
            NotificationChannel(
                ID_ROUTINE_SILENT,
                context.getString(R.string.channel_routine_silent_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = context.getString(R.string.channel_routine_silent_description)
                enableVibration(false)
                setSound(null, null)
            }
        )

        nm.createNotificationChannel(
            NotificationChannel(
                ID_LOW_STOCK,
                context.getString(R.string.channel_low_stock_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.channel_low_stock_description)
                enableVibration(false)
            }
        )

        nm.createNotificationChannel(
            NotificationChannel(
                ID_SYSTEM_HEALTH,
                context.getString(R.string.channel_system_health_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.channel_system_health_description)
                enableVibration(false)
            }
        )
    }
}
