package com.medalarm.app.domain.usecase

import com.google.common.truth.Truth.assertThat
import com.medalarm.app.domain.model.DoseLog
import com.medalarm.app.domain.model.DoseStatus
import com.medalarm.app.domain.model.MedicationUnit
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

class StreakCalculatorTest {

    private val calc = StreakCalculator()
    private val zone = ZoneOffset.UTC
    private val today = LocalDate.of(2025, 5, 10)

    private fun log(
        date: LocalDate,
        hour: Int = 9,
        status: DoseStatus = DoseStatus.TAKEN,
        medId: Long = 1
    ) = DoseLog(
        id = date.toEpochDay() * 100 + hour,
        medicationId = medId,
        scheduleId = 1,
        scheduledAt = date.atTime(LocalTime.of(hour, 0)).atZone(zone).toInstant(),
        status = status,
        dosageAmountSnapshot = 1f,
        unitSnapshot = MedicationUnit.OTHER
    )

    @Test
    fun `counts consecutive completed days including today`() {
        val logs = listOf(
            log(today.minusDays(2), status = DoseStatus.TAKEN),
            log(today.minusDays(1), status = DoseStatus.TAKEN),
            log(today, status = DoseStatus.TAKEN)
        )
        val summary = calc.compute(logs, today = today, zone = zone)
        assertThat(summary.currentStreak).isEqualTo(3)
        assertThat(summary.bestStreak).isEqualTo(3)
        assertThat(summary.last7Days).hasSize(7)
        assertThat(summary.last7Days.last().completion).isEqualTo(DayCompletion.COMPLETE)
    }

    @Test
    fun `pending today preserves yesterday streak without incrementing yet`() {
        val logs = listOf(
            log(today.minusDays(2), status = DoseStatus.TAKEN),
            log(today.minusDays(1), status = DoseStatus.TAKEN),
            log(today, 9, status = DoseStatus.TAKEN),
            log(today, 15, status = DoseStatus.PENDING)
        )
        val summary = calc.compute(logs, today = today, zone = zone)
        assertThat(summary.currentStreak).isEqualTo(2)
        assertThat(summary.bestStreak).isEqualTo(2)
        assertThat(summary.last7Days.last().completion).isEqualTo(DayCompletion.PARTIAL)
    }

    @Test
    fun `missed or skipped day breaks current streak while preserving best streak`() {
        val logs = listOf(
            log(today.minusDays(5), status = DoseStatus.TAKEN),
            log(today.minusDays(4), status = DoseStatus.TAKEN),
            log(today.minusDays(3), status = DoseStatus.TAKEN),
            log(today.minusDays(2), status = DoseStatus.MISSED),
            log(today.minusDays(1), status = DoseStatus.TAKEN),
            log(today, status = DoseStatus.PENDING)
        )
        val summary = calc.compute(logs, today = today, zone = zone)
        assertThat(summary.currentStreak).isEqualTo(1)
        assertThat(summary.bestStreak).isEqualTo(3)
        val missedDot = summary.last7Days.first { it.date == today.minusDays(2) }
        assertThat(missedDot.completion).isEqualTo(DayCompletion.MISSED)
    }

    @Test
    fun `unscheduled rest days do not break weekly routine streak`() {
        // Routine scheduled Mon / Wed / Fri (gaps between dates have no logs)
        val logs = listOf(
            log(today.minusDays(4), status = DoseStatus.TAKEN),
            log(today.minusDays(2), status = DoseStatus.TAKEN),
            log(today, status = DoseStatus.TAKEN)
        )
        val summary = calc.compute(logs, today = today, zone = zone)
        assertThat(summary.currentStreak).isEqualTo(3)
        assertThat(summary.bestStreak).isEqualTo(3)
        val restDot = summary.last7Days.first { it.date == today.minusDays(1) }
        assertThat(restDot.completion).isEqualTo(DayCompletion.NONE)
    }

    @Test
    fun `computeCurrentStreaks returns map keyed by routine id`() {
        val logs = listOf(
            log(today.minusDays(1), status = DoseStatus.TAKEN, medId = 10),
            log(today, status = DoseStatus.TAKEN, medId = 10),
            log(today.minusDays(1), status = DoseStatus.MISSED, medId = 20),
            log(today, status = DoseStatus.PENDING, medId = 20)
        )
        val map = calc.computeCurrentStreaks(logs, routineIds = setOf(10, 20), today = today, zone = zone)
        assertThat(map).containsExactly(10L, 2, 20L, 0)
    }

    @Test
    fun `daily goal reached via extra quick logs completes day and counts toward streak`() {
        val logs = listOf(
            // Yesterday: 1 scheduled TAKEN + 1 SKIPPED, plus 7 extra quick-logged = 8/8 -> COMPLETE
            log(today.minusDays(1), 9, status = DoseStatus.TAKEN),
            log(today.minusDays(1), 11, status = DoseStatus.SKIPPED),
            // Today: 0 scheduled reminders, 8 extra quick-logged -> COMPLETE
        )
        val extras = mapOf(
            today.minusDays(1) to 7,
            today to 8
        )
        val summary = calc.compute(
            logs = logs,
            today = today,
            zone = zone,
            dailyGoalTarget = 8,
            extraCountsByDate = extras
        )
        assertThat(summary.currentStreak).isEqualTo(2)
        assertThat(summary.bestStreak).isEqualTo(2)
        assertThat(summary.last7Days.last().completion).isEqualTo(DayCompletion.COMPLETE)
    }
}
