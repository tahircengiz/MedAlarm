package com.medalarm.app.domain.usecase

import com.google.common.truth.Truth.assertThat
import com.medalarm.app.domain.model.DoseLog
import com.medalarm.app.domain.model.DoseStatus
import com.medalarm.app.domain.model.ItemKind
import com.medalarm.app.domain.model.Medication
import com.medalarm.app.domain.model.MedicationUnit
import com.medalarm.app.domain.model.Schedule
import com.medalarm.app.domain.model.ScheduleType
import org.junit.jupiter.api.Test
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit

class StockAndSpacingTest {

    private val today = LocalDate.of(2026, 12, 17)
    private val now = Instant.parse("2026-12-17T10:00:00Z")

    private fun med(
        id: Long,
        name: String,
        dosage: Float = 1f,
        stock: Float? = null,
        spacingMedId: Long? = null,
        spacingHours: Int? = null,
        isAsNeeded: Boolean = false,
        minIntervalHours: Int? = null
    ) = Medication(
        id = id,
        name = name,
        itemKind = ItemKind.MEDICATION,
        unit = MedicationUnit.TABLET,
        dosageAmount = dosage,
        startDate = today,
        stockAmount = stock,
        spacingMedicationId = spacingMedId,
        spacingHours = spacingHours,
        isAsNeeded = isAsNeeded,
        minIntervalHours = minIntervalHours,
        createdAt = now,
        updatedAt = now
    )

    @Test
    fun `StockEstimator computes exact days remaining for daily and weekly schedules`() {
        val forziga = med(1, "Forziga", dosage = 1f, stock = 12f)
        val twiceDaily = Schedule(
            id = 1,
            medicationId = 1,
            type = ScheduleType.DAILY_TIMES,
            times = listOf(LocalTime.of(9, 0), LocalTime.of(21, 0))
        )
        val est = StockEstimator.estimate(forziga, listOf(twiceDaily), today = today)
        assertThat(est).isNotNull()
        assertThat(est!!.daysRemaining).isEqualTo(6)
        assertThat(est.estimatedDepletionDate).isEqualTo(LocalDate.of(2026, 12, 23))

        // Weekly schedule: 1 tablet 2 days/week -> 2/7 per day -> 4 tablets = 14 days
        val weekly = Schedule(
            id = 2,
            medicationId = 1,
            type = ScheduleType.WEEKLY_DAYS,
            times = listOf(LocalTime.of(9, 0)),
            daysOfWeek = setOf(DayOfWeek.MONDAY, DayOfWeek.THURSDAY)
        )
        val estWeekly = StockEstimator.estimate(forziga.copy(stockAmount = 4f), listOf(weekly), today = today)
        assertThat(estWeekly!!.daysRemaining).isEqualTo(14)
    }

    @Test
    fun `SpacingChecker detects symmetric cross-medication conflict and PRN cooldown`() {
        val thyroid = med(1, "Levotiron")
        val iron = med(2, "Demir", spacingMedId = 1L, spacingHours = 2)
        val parol = med(3, "Parol", isAsNeeded = true, minIntervalHours = 6)

        val recent = listOf(
            DoseLog(
                id = 10,
                medicationId = 1L,
                scheduleId = 1L,
                scheduledAt = now.minus(45, ChronoUnit.MINUTES),
                status = DoseStatus.TAKEN,
                actionAt = now.minus(45, ChronoUnit.MINUTES),
                dosageAmountSnapshot = 1f,
                unitSnapshot = MedicationUnit.TABLET
            ),
            DoseLog(
                id = 11,
                medicationId = 3L,
                scheduleId = 2L,
                scheduledAt = now.minus(2, ChronoUnit.HOURS),
                status = DoseStatus.TAKEN,
                actionAt = now.minus(2, ChronoUnit.HOURS),
                dosageAmountSnapshot = 1f,
                unitSnapshot = MedicationUnit.TABLET
            )
        )

        // Iron taken 45 min after Thyroid (requires 2h = 120 min -> 75 min remaining)
        val conflict = SpacingChecker.checkCrossMedicationConflict(
            target = iron,
            allMedications = listOf(thyroid, iron, parol),
            recentTakenLogs = recent,
            now = now
        )
        assertThat(conflict).isNotNull()
        assertThat(conflict!!.otherMedication.name).isEqualTo("Levotiron")
        assertThat(conflict.takenMinutesAgo).isEqualTo(45L)
        assertThat(conflict.waitRemainingMinutes).isEqualTo(75L)

        // Symmetric check: if iron was taken 30 min ago and user takes thyroid, still caught!
        val ironRecent = listOf(
            recent[0].copy(id = 12, medicationId = 2L, actionAt = now.minus(30, ChronoUnit.MINUTES))
        )
        val symmetric = SpacingChecker.checkCrossMedicationConflict(
            target = thyroid,
            allMedications = listOf(thyroid, iron),
            recentTakenLogs = ironRecent,
            now = now
        )
        assertThat(symmetric).isNotNull()
        assertThat(symmetric!!.otherMedication.name).isEqualTo("Demir")
        assertThat(symmetric.waitRemainingMinutes).isEqualTo(90L)

        // PRN cooldown: Parol taken 2h ago with 6h minInterval -> 240 min remaining
        val prnWait = SpacingChecker.checkPrnWaitRemainingMinutes(parol, recent, now)
        assertThat(prnWait).isEqualTo(240L)
    }
}
