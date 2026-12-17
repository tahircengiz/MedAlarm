package com.medalarm.app.ui.home

import com.google.common.truth.Truth.assertThat
import com.medalarm.app.domain.model.DoseLog
import com.medalarm.app.domain.model.DoseStatus
import com.medalarm.app.domain.model.ItemKind
import com.medalarm.app.domain.model.Medication
import com.medalarm.app.domain.model.MedicationUnit
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.LocalDate

class HomeTimelineTest {

    private val day = LocalDate.of(2026, 12, 10)
    private val now = Instant.parse("2026-12-10T12:00:00Z")

    private fun med(id: Long, name: String, kind: ItemKind) = Medication(
        id = id,
        name = name,
        itemKind = kind,
        unit = MedicationUnit.TABLET,
        dosageAmount = 1f,
        startDate = day,
        createdAt = now,
        updatedAt = now
    )

    private fun dose(id: Long, medId: Long, iso: String, status: DoseStatus = DoseStatus.PENDING) = DoseLog(
        id = id,
        medicationId = medId,
        scheduleId = 1,
        scheduledAt = Instant.parse(iso),
        status = status,
        dosageAmountSnapshot = 1f,
        unitSnapshot = MedicationUnit.TABLET
    )

    @Test
    fun `repeating routine collapses into one GroupedRoutine while repeating meds stay separate`() {
        val aspirin = med(1, "Aspirin", ItemKind.MEDICATION)
        val water = med(2, "Su iç", ItemKind.ROUTINE)
        val walk = med(3, "Yürüyüş", ItemKind.ROUTINE)
        val medsById = listOf(aspirin, water, walk).associateBy { it.id }

        val doses = listOf(
            dose(1, 1, "2026-12-10T08:00:00Z", DoseStatus.TAKEN),
            dose(2, 2, "2026-12-10T09:00:00Z", DoseStatus.TAKEN),
            dose(3, 2, "2026-12-10T11:00:00Z", DoseStatus.PENDING),
            dose(4, 2, "2026-12-10T13:00:00Z", DoseStatus.PENDING),
            dose(5, 3, "2026-12-10T18:00:00Z", DoseStatus.PENDING),
            dose(6, 1, "2026-12-10T20:00:00Z", DoseStatus.PENDING)
        )

        val entries = buildHomeTimelineEntries(doses, medsById, now = now)
        assertThat(entries).hasSize(4)

        // Aspirin morning (08:00), Water grouped at next upcoming (13:00), Walk single (18:00), Aspirin night (20:00)
        assertThat(entries[0]).isInstanceOf(HomeTimelineEntry.SingleDose::class.java)
        assertThat((entries[0] as HomeTimelineEntry.SingleDose).dose.id).isEqualTo(1L)

        assertThat(entries[1]).isInstanceOf(HomeTimelineEntry.GroupedRoutine::class.java)
        val grouped = entries[1] as HomeTimelineEntry.GroupedRoutine
        assertThat(grouped.doses.map { it.id }).containsExactly(2L, 3L, 4L).inOrder()
        assertThat(grouped.completedCount).isEqualTo(1)
        assertThat(grouped.primaryActionableDose?.id).isEqualTo(3L)
        assertThat(grouped.nextUpcomingDose(now)?.id).isEqualTo(4L)

        assertThat(entries[2]).isInstanceOf(HomeTimelineEntry.SingleDose::class.java)
        assertThat((entries[2] as HomeTimelineEntry.SingleDose).medication.id).isEqualTo(3L)

        assertThat(entries[3]).isInstanceOf(HomeTimelineEntry.SingleDose::class.java)
        assertThat((entries[3] as HomeTimelineEntry.SingleDose).dose.id).isEqualTo(6L)
    }

    @Test
    fun `classifyTimeSlot greys out done, skipped, missed, and past slots while coloring upcoming`() {
        val done = dose(1, 2, "2026-12-10T09:00:00Z", DoseStatus.TAKEN)
        val pastPending = dose(2, 2, "2026-12-10T11:00:00Z", DoseStatus.PENDING)
        val skipped = dose(3, 2, "2026-12-10T12:30:00Z", DoseStatus.SKIPPED)
        val nextUpcoming = dose(4, 2, "2026-12-10T13:00:00Z", DoseStatus.PENDING)
        val laterUpcoming = dose(5, 2, "2026-12-10T15:00:00Z", DoseStatus.PENDING)

        assertThat(classifyTimeSlot(done, nextUpcoming.id, now)).isEqualTo(TimeSlotVisual.DONE)
        assertThat(classifyTimeSlot(pastPending, nextUpcoming.id, now)).isEqualTo(TimeSlotVisual.PAST_OR_SKIPPED)
        assertThat(classifyTimeSlot(skipped, nextUpcoming.id, now)).isEqualTo(TimeSlotVisual.PAST_OR_SKIPPED)
        assertThat(classifyTimeSlot(nextUpcoming, nextUpcoming.id, now)).isEqualTo(TimeSlotVisual.NEXT_UPCOMING)
        assertThat(classifyTimeSlot(laterUpcoming, nextUpcoming.id, now)).isEqualTo(TimeSlotVisual.UPCOMING)
    }

    @Test
    fun `routine with daily goal renders as GroupedRoutine even with 1 or 0 scheduled doses`() {
        val singleGoal = med(10, "Su iç", ItemKind.ROUTINE).copy(dailyGoalTarget = 8, dailyGoalUnit = "bardak")
        val restDayGoal = med(11, "Esneme", ItemKind.ROUTINE).copy(dailyGoalTarget = 4, dailyGoalUnit = "kez")
        val medsById = listOf(singleGoal, restDayGoal).associateBy { it.id }

        val doses = listOf(
            dose(100, 10, "2026-12-10T10:00:00Z", DoseStatus.TAKEN)
        )
        val entries = buildHomeTimelineEntries(
            doses = doses,
            medicationsById = medsById,
            now = now,
            extraGoalRoutines = listOf(singleGoal, restDayGoal)
        )
        assertThat(entries).hasSize(2)
        val first = entries[0] as HomeTimelineEntry.GroupedRoutine
        val second = entries[1] as HomeTimelineEntry.GroupedRoutine
        assertThat(first.medication.id).isEqualTo(10L)
        assertThat(first.doses).hasSize(1)
        assertThat(second.medication.id).isEqualTo(11L)
        assertThat(second.doses).isEmpty()
    }
}
