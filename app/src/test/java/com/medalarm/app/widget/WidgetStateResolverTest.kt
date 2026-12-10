package com.medalarm.app.widget

import com.google.common.truth.Truth.assertThat
import com.medalarm.app.domain.model.DoseLog
import com.medalarm.app.domain.model.DoseStatus
import com.medalarm.app.domain.model.ItemKind
import com.medalarm.app.domain.model.Medication
import com.medalarm.app.domain.model.MedicationUnit
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.LocalDate

class WidgetStateResolverTest {

    private val day = LocalDate.of(2026, 12, 10)
    private val now = Instant.parse("2026-12-10T12:00:00Z")

    private fun med(id: Long, name: String, kind: ItemKind = ItemKind.MEDICATION, active: Boolean = true) =
        Medication(
            id = id,
            name = name,
            itemKind = kind,
            unit = MedicationUnit.TABLET,
            dosageAmount = 1f,
            startDate = day,
            isActive = active,
            createdAt = now,
            updatedAt = now
        )

    private fun dose(id: Long, medId: Long, iso: String, status: DoseStatus) = DoseLog(
        id = id,
        medicationId = medId,
        scheduleId = 1,
        scheduledAt = Instant.parse(iso),
        status = status,
        dosageAmountSnapshot = 1f,
        unitSnapshot = MedicationUnit.TABLET
    )

    @Test
    fun `prefers soonest upcoming actionable dose over earlier overdue dose`() {
        val aspirin = med(1, "Aspirin")
        val water = med(2, "Su İç", ItemKind.ROUTINE)
        val meds = listOf(aspirin, water).associateBy { it.id }
        val doses = listOf(
            dose(1, 1, "2026-12-10T08:00:00Z", DoseStatus.TAKEN),
            dose(2, 2, "2026-12-10T10:00:00Z", DoseStatus.PENDING),
            dose(3, 2, "2026-12-10T13:00:00Z", DoseStatus.PENDING),
            dose(4, 1, "2026-12-10T20:00:00Z", DoseStatus.PENDING)
        )

        val summary = resolveWidgetSummary(doses, meds, now)
        assertThat(summary.takenCount).isEqualTo(1)
        assertThat(summary.totalCount).isEqualTo(4)
        assertThat(summary.progressPercent).isEqualTo(25)
        assertThat(summary.nextDose?.id).isEqualTo(3L)
        assertThat(summary.nextMedication?.name).isEqualTo("Su İç")
        assertThat(summary.allDone).isFalse()
    }

    @Test
    fun `falls back to overdue actionable dose when no upcoming doses remain`() {
        val aspirin = med(1, "Aspirin")
        val doses = listOf(
            dose(1, 1, "2026-12-10T08:00:00Z", DoseStatus.PENDING)
        )
        val summary = resolveWidgetSummary(doses, mapOf(1L to aspirin), now)
        assertThat(summary.nextDose?.id).isEqualTo(1L)
        assertThat(summary.allDone).isFalse()
    }

    @Test
    fun `marks allDone when every active dose is taken`() {
        val aspirin = med(1, "Aspirin")
        val inactive = med(2, "Paused", active = false)
        val doses = listOf(
            dose(1, 1, "2026-12-10T08:00:00Z", DoseStatus.TAKEN),
            dose(2, 2, "2026-12-10T14:00:00Z", DoseStatus.PENDING)
        )
        val summary = resolveWidgetSummary(doses, mapOf(1L to aspirin, 2L to inactive), now)
        assertThat(summary.takenCount).isEqualTo(1)
        assertThat(summary.totalCount).isEqualTo(1)
        assertThat(summary.progressPercent).isEqualTo(100)
        assertThat(summary.allDone).isTrue()
        assertThat(summary.nextDose).isNull()
    }
}
