package com.medalarm.app.notification

import com.google.common.truth.Truth.assertThat
import com.medalarm.app.data.alarm.MedicationAlarmReceiver
import com.medalarm.app.domain.model.ItemKind
import com.medalarm.app.domain.model.Medication
import com.medalarm.app.domain.model.MedicationUnit
import com.medalarm.app.domain.model.UserSettings
import com.medalarm.app.ui.common.RoutineCatalog
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

class NotificationChannelsTest {

    @Test
    fun `medications always route to medication alarm channel`() {
        assertThat(NotificationChannels.channelIdFor(ItemKind.MEDICATION, null))
            .isEqualTo(NotificationChannels.ID_MEDICATION_ALARM)
        assertThat(NotificationChannels.channelIdFor(ItemKind.MEDICATION, RoutineCatalog.ICON_WATER))
            .isEqualTo(NotificationChannels.ID_MEDICATION_ALARM)
    }

    @Test
    fun `water routine routes to water channel`() {
        assertThat(NotificationChannels.channelIdFor(ItemKind.ROUTINE, RoutineCatalog.ICON_WATER))
            .isEqualTo(NotificationChannels.ID_ROUTINE_WATER)
    }

    @Test
    fun `exercise, walk, and stretch routines route to exercise channel`() {
        assertThat(NotificationChannels.channelIdFor(ItemKind.ROUTINE, RoutineCatalog.ICON_EXERCISE))
            .isEqualTo(NotificationChannels.ID_ROUTINE_EXERCISE)
        assertThat(NotificationChannels.channelIdFor(ItemKind.ROUTINE, RoutineCatalog.ICON_WALK))
            .isEqualTo(NotificationChannels.ID_ROUTINE_EXERCISE)
        assertThat(NotificationChannels.channelIdFor(ItemKind.ROUTINE, RoutineCatalog.ICON_STRETCH))
            .isEqualTo(NotificationChannels.ID_ROUTINE_EXERCISE)
    }

    @Test
    fun `other routines fall back to general routine channel`() {
        assertThat(NotificationChannels.channelIdFor(ItemKind.ROUTINE, RoutineCatalog.ICON_MEDITATION))
            .isEqualTo(NotificationChannels.ID_ROUTINE_REMINDER)
        assertThat(NotificationChannels.channelIdFor(ItemKind.ROUTINE, RoutineCatalog.ICON_SLEEP))
            .isEqualTo(NotificationChannels.ID_ROUTINE_REMINDER)
        assertThat(NotificationChannels.channelIdFor(ItemKind.ROUTINE, null))
            .isEqualTo(NotificationChannels.ID_ROUTINE_REMINDER)
    }

    @Test
    fun `quiet hours silences routines but never silences medications`() {
        assertThat(
            NotificationChannels.channelIdFor(
                itemKind = ItemKind.ROUTINE,
                iconKey = RoutineCatalog.ICON_WATER,
                quietHoursActive = true
            )
        ).isEqualTo(NotificationChannels.ID_ROUTINE_SILENT)

        assertThat(
            NotificationChannels.channelIdFor(
                itemKind = ItemKind.MEDICATION,
                iconKey = null,
                quietHoursActive = true
            )
        ).isEqualTo(NotificationChannels.ID_MEDICATION_ALARM)
    }

    @Test
    fun `per-item soundKey overrides automatic channel selection`() {
        assertThat(
            NotificationChannels.channelIdFor(
                itemKind = ItemKind.ROUTINE,
                iconKey = RoutineCatalog.ICON_MEDITATION,
                soundKey = NotificationChannels.SOUND_WATER
            )
        ).isEqualTo(NotificationChannels.ID_ROUTINE_WATER)

        assertThat(
            NotificationChannels.channelIdFor(
                itemKind = ItemKind.ROUTINE,
                iconKey = RoutineCatalog.ICON_WATER,
                soundKey = NotificationChannels.SOUND_SILENT
            )
        ).isEqualTo(NotificationChannels.ID_ROUTINE_SILENT)
    }

    @Test
    fun `UserSettings quiet hours and vacation mode evaluate windows accurately`() {
        val overnight = UserSettings(
            quietHoursEnabled = true,
            quietHoursStartMinute = 23 * 60,
            quietHoursEndMinute = 7 * 60
        )
        assertThat(overnight.isInQuietHours(LocalTime.of(23, 30))).isTrue()
        assertThat(overnight.isInQuietHours(LocalTime.of(3, 0))).isTrue()
        assertThat(overnight.isInQuietHours(LocalTime.of(7, 0))).isFalse()
        assertThat(overnight.isInQuietHours(LocalTime.of(14, 0))).isFalse()

        val today = LocalDate.of(2026, 12, 10)
        val vacation = UserSettings(
            vacationModeEnabled = true,
            vacationUntilEpochDay = today.plusDays(2).toEpochDay()
        )
        assertThat(vacation.isVacationActiveOn(today)).isTrue()
        assertThat(vacation.isVacationActiveOn(today.plusDays(2))).isTrue()
        assertThat(vacation.isVacationActiveOn(today.plusDays(3))).isFalse()
    }

    @Test
    fun `TTS speaks medication names only and never speaks wellness routines`() {
        val now = Instant.parse("2026-12-16T08:00:00Z")
        val today = LocalDate.of(2026, 12, 16)
        val med = Medication(
            id = 1,
            name = "Aspirin",
            itemKind = ItemKind.MEDICATION,
            unit = MedicationUnit.TABLET,
            dosageAmount = 1f,
            startDate = today,
            createdAt = now,
            updatedAt = now
        )
        val waterRoutine = med.copy(
            id = 2,
            name = "Su İç",
            itemKind = ItemKind.ROUTINE,
            iconKey = RoutineCatalog.ICON_WATER,
            soundKey = NotificationChannels.SOUND_WATER
        )
        val ttsOn = UserSettings(ttsEnabled = true)

        assertThat(
            MedicationAlarmReceiver.shouldSpeakMedicationName(
                ttsOn, med, NotificationChannels.ID_MEDICATION_ALARM
            )
        ).isTrue()

        // Silent medication skips TTS
        assertThat(
            MedicationAlarmReceiver.shouldSpeakMedicationName(
                ttsOn, med, NotificationChannels.ID_ROUTINE_SILENT
            )
        ).isFalse()

        // Water & exercise routines never trigger TTS even when ttsEnabled=true
        assertThat(
            MedicationAlarmReceiver.shouldSpeakMedicationName(
                ttsOn, waterRoutine, NotificationChannels.ID_ROUTINE_WATER
            )
        ).isFalse()
    }
}
