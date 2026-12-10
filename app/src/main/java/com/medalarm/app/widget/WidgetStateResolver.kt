package com.medalarm.app.widget

import com.medalarm.app.domain.model.DoseLog
import com.medalarm.app.domain.model.DoseStatus
import com.medalarm.app.domain.model.Medication
import java.time.Instant

data class WidgetSummary(
    val takenCount: Int,
    val totalCount: Int,
    val nextDose: DoseLog?,
    val nextMedication: Medication?
) {
    val progressPercent: Int
        get() = if (totalCount == 0) 0 else ((takenCount * 100) / totalCount).coerceIn(0, 100)

    val allDone: Boolean
        get() = totalCount > 0 && takenCount >= totalCount
}

/**
 * Pure summary builder for the Home Screen AppWidget.
 *
 * Selects the soonest upcoming actionable (PENDING/SNOOZED) dose if one exists,
 * falling back to the earliest overdue actionable dose so late doses stay prominent.
 */
fun resolveWidgetSummary(
    todayDoses: List<DoseLog>,
    medicationsById: Map<Long, Medication>,
    now: Instant = Instant.now()
): WidgetSummary {
    val activeDoses = todayDoses
        .filter { medicationsById[it.medicationId]?.isActive == true }
        .sortedBy { it.scheduledAt }

    val taken = activeDoses.count { it.status == DoseStatus.TAKEN }
    val actionable = activeDoses.filter {
        it.status == DoseStatus.PENDING || it.status == DoseStatus.SNOOZED
    }
    val next = actionable.firstOrNull { !it.scheduledAt.isBefore(now) }
        ?: actionable.firstOrNull()

    return WidgetSummary(
        takenCount = taken,
        totalCount = activeDoses.size,
        nextDose = next,
        nextMedication = next?.let { medicationsById[it.medicationId] }
    )
}
