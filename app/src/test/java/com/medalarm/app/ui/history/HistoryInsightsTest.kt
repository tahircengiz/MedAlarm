package com.medalarm.app.ui.history

import com.google.common.truth.Truth.assertThat
import com.medalarm.app.domain.model.DoseLog
import com.medalarm.app.domain.model.DoseStatus
import com.medalarm.app.domain.model.ItemKind
import com.medalarm.app.domain.model.Medication
import com.medalarm.app.domain.model.MedicationUnit
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

class HistoryInsightsTest {

    private val zone = ZoneOffset.UTC
    private val today = LocalDate.of(2026, 12, 10)
    private val now = Instant.parse("2026-12-10T12:00:00Z")

    private fun med(id: Long, kind: ItemKind) = Medication(
        id = id,
        name = "Item $id",
        itemKind = kind,
        unit = MedicationUnit.TABLET,
        dosageAmount = 1f,
        startDate = today.minusDays(30),
        createdAt = now,
        updatedAt = now
    )

    private fun log(id: Long, medId: Long, date: LocalDate, hour: Int, status: DoseStatus) = DoseLog(
        id = id,
        medicationId = medId,
        scheduleId = 1,
        scheduledAt = date.atTime(LocalTime.of(hour, 0)).atZone(zone).toInstant(),
        status = status,
        dosageAmountSnapshot = 1f,
        unitSnapshot = MedicationUnit.TABLET
    )

    @Test
    fun `computes 30-day heatmap, best streak, adherence split, and weakest slot`() {
        val aspirin = med(1, ItemKind.MEDICATION)
        val water = med(2, ItemKind.ROUTINE)
        val meds = mapOf(1L to aspirin, 2L to water)

        val logs = listOf(
            // 3 consecutive perfect days (today-4, today-3, today-2)
            log(1, 1, today.minusDays(4), 8, DoseStatus.TAKEN),
            log(2, 1, today.minusDays(3), 8, DoseStatus.TAKEN),
            log(3, 1, today.minusDays(2), 8, DoseStatus.TAKEN),
            // Yesterday: morning taken, evening missed -> breaks streak & makes EVENING weakest
            log(4, 1, today.minusDays(1), 8, DoseStatus.TAKEN),
            log(5, 2, today.minusDays(1), 20, DoseStatus.MISSED),
            // Today: routine taken, future pending ignored
            log(6, 2, today, 9, DoseStatus.TAKEN),
            log(7, 2, today, 21, DoseStatus.PENDING)
        )

        val insights = computeHistoryInsights(
            filteredLogsForHeatmap = logs,
            allLogsInRange = logs,
            medicationsById = meds,
            today = today,
            zone = zone
        )

        assertThat(insights.heatmap30Days).hasSize(30)
        assertThat(insights.bestStreakDays).isEqualTo(3)
        assertThat(insights.perfectDaysCount).isEqualTo(4) // -4, -3, -2, today
        assertThat(insights.medicationAdherence.taken).isEqualTo(4)
        assertThat(insights.medicationAdherence.total).isEqualTo(4)
        assertThat(insights.medicationAdherence.percent).isEqualTo(100)
        assertThat(insights.routineAdherence.taken).isEqualTo(1)
        assertThat(insights.routineAdherence.total).isEqualTo(2)
        assertThat(insights.routineAdherence.percent).isEqualTo(50)
        assertThat(insights.weakestSlot).isEqualTo(TimeOfDaySlot.EVENING)
        assertThat(insights.weakestSlotMissedPct).isEqualTo(100)
    }
}
