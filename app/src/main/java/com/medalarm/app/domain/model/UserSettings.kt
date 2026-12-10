package com.medalarm.app.domain.model

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

data class UserSettings(
    val language: AppLanguage = AppLanguage.SYSTEM,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    // Default off: the app ships with its own calm teal identity. Users who prefer
    // Material You can still turn wallpaper colors on in Settings → Appearance.
    val useDynamicColor: Boolean = false,
    val ttsEnabled: Boolean = false,

    // Snooze
    val defaultSnoozeMinutes: Int = 15,
    /** Maximum times a single dose can be snoozed. 0 = unlimited. */
    val maxSnoozeCount: Int = 3,

    // Notifications
    val vibrationEnabled: Boolean = true,
    /** Null = system default. */
    val notificationSoundUri: String? = null,

    // Quiet hours for routines (critical medications ALWAYS ring normally)
    val quietHoursEnabled: Boolean = false,
    /** Minutes since midnight, e.g. 23*60 = 1380 (23:00). */
    val quietHoursStartMinute: Int = 23 * 60,
    /** Minutes since midnight, e.g. 7*60 = 420 (07:00). */
    val quietHoursEndMinute: Int = 7 * 60,

    // Vacation mode: pauses routine notifications while keeping medications active.
    val vacationModeEnabled: Boolean = false,
    /** Optional inclusive end date (epochDay). Null = indefinite until turned off. */
    val vacationUntilEpochDay: Long? = null,

    // Stock
    val defaultLowStockThreshold: Float = 5f,

    // Home screen swipe gestures (elderly-friendly quick actions)
    val swipeRightAction: SwipeAction = SwipeAction.TAKEN,
    val swipeLeftAction: SwipeAction = SwipeAction.SNOOZE,

    /** Larger typography across the app for low-vision / elderly users. */
    val largeTextMode: Boolean = false,

    // Disclaimer / onboarding
    val disclaimerAccepted: Boolean = false,
    val disclaimerAcceptedAt: Instant? = null,
    val onboardingCompleted: Boolean = false,

    /** Set after the user confirms in-app that they enabled OEM autostart.
     *  We cannot read this state from Android, so we trust the user's confirmation. */
    val userConfirmedOemAutostart: Boolean = false
) {
    /**
     * Returns true when [time] falls within the configured Quiet Hours window.
     * Supports both overnight windows (e.g. 23:00–07:00) and same-day windows (e.g. 13:00–15:00).
     */
    fun isInQuietHours(time: LocalTime): Boolean {
        if (!quietHoursEnabled) return false
        val minute = time.hour * 60 + time.minute
        return if (quietHoursStartMinute <= quietHoursEndMinute) {
            minute in quietHoursStartMinute until quietHoursEndMinute
        } else {
            minute >= quietHoursStartMinute || minute < quietHoursEndMinute
        }
    }

    /** True when vacation mode is active on [date] (pauses routines only, never medications). */
    fun isVacationActiveOn(date: LocalDate = LocalDate.now()): Boolean {
        if (!vacationModeEnabled) return false
        val until = vacationUntilEpochDay ?: return true
        return date.toEpochDay() <= until
    }
}

enum class AppLanguage { SYSTEM, TR, EN }
enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** What a horizontal swipe on a Home dose card does. NONE disables that direction. */
enum class SwipeAction { TAKEN, SNOOZE, SKIP, NONE }
