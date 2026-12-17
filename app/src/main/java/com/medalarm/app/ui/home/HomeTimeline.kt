package com.medalarm.app.ui.home

import com.medalarm.app.domain.model.DoseLog
import com.medalarm.app.domain.model.DoseStatus
import com.medalarm.app.domain.model.Medication
import java.time.Instant

/**
 * One item rendered in the Home day list.
 *
 * - Medications always stay as individual [SingleDose] rows (every dose explicit).
 * - Single-occurrence routines also render as [SingleDose].
 * - Multi-occurrence routines on the same day (e.g. water every 2h) collapse into one
 *   [GroupedRoutine] card showing all of that day's times as interactive chips.
 */
sealed interface HomeTimelineEntry {
    val key: String
    val sortTime: Instant

    data class SingleDose(
        val dose: DoseLog,
        val medication: Medication
    ) : HomeTimelineEntry {
        override val key: String = "dose-${dose.id}"
        override val sortTime: Instant = dose.scheduledAt
    }

    data class GroupedRoutine(
        val medication: Medication,
        val doses: List<DoseLog>
    ) : HomeTimelineEntry {
        override val key: String = "routine-${medication.id}"

        /** Earliest PENDING/SNOOZED slot for quick check-off, or null if all slots are settled. */
        val primaryActionableDose: DoseLog?
            get() = doses.firstOrNull { it.status == DoseStatus.PENDING || it.status == DoseStatus.SNOOZED }

        /** Completed count out of total slots for this routine on the selected day. */
        val completedCount: Int
            get() = doses.count { it.status == DoseStatus.TAKEN }

        override val sortTime: Instant
            get() = sortTimeAt(Instant.now())

        /**
         * Places the routine card at its next upcoming actionable time when one exists,
         * otherwise at its earliest actionable time, otherwise at its last time of the day,
         * or at the end of the day if the routine has a daily goal with no scheduled doses today.
         */
        fun sortTimeAt(now: Instant): Instant {
            val upcomingActionable = doses.firstOrNull {
                (it.status == DoseStatus.PENDING || it.status == DoseStatus.SNOOZED) &&
                    !it.scheduledAt.isBefore(now)
            }
            return upcomingActionable?.scheduledAt
                ?: primaryActionableDose?.scheduledAt
                ?: doses.lastOrNull()?.scheduledAt
                ?: Instant.MAX
        }

        /** Next upcoming (not yet passed) actionable slot, used to highlight the active chip. */
        fun nextUpcomingDose(now: Instant): DoseLog? = doses.firstOrNull {
            (it.status == DoseStatus.PENDING || it.status == DoseStatus.SNOOZED) &&
                !it.scheduledAt.isBefore(now)
        }
    }
}

/** Visual classification for a single time chip inside [HomeTimelineEntry.GroupedRoutine]. */
enum class TimeSlotVisual {
    /** Completed (TAKEN) — greyed out with checkmark. */
    DONE,

    /** Skipped, missed, or a pending slot whose clock time has already passed — greyed out. */
    PAST_OR_SKIPPED,

    /** Very next upcoming actionable slot — highlighted accent. */
    NEXT_UPCOMING,

    /** Later upcoming actionable slot — colored accent. */
    UPCOMING
}

fun classifyTimeSlot(
    dose: DoseLog,
    nextUpcomingId: Long?,
    now: Instant
): TimeSlotVisual = when {
    dose.status == DoseStatus.TAKEN -> TimeSlotVisual.DONE
    dose.status == DoseStatus.SKIPPED || dose.status == DoseStatus.MISSED -> TimeSlotVisual.PAST_OR_SKIPPED
    dose.scheduledAt.isBefore(now) -> TimeSlotVisual.PAST_OR_SKIPPED
    dose.id == nextUpcomingId -> TimeSlotVisual.NEXT_UPCOMING
    else -> TimeSlotVisual.UPCOMING
}

/**
 * Transforms a day's sorted [doses] into [HomeTimelineEntry] items, collapsing any
 * routine with 2+ occurrences on that day (or any routine with a daily goal counter)
 * into a single [HomeTimelineEntry.GroupedRoutine].
 */
fun buildHomeTimelineEntries(
    doses: List<DoseLog>,
    medicationsById: Map<Long, Medication>,
    now: Instant = Instant.now(),
    extraGoalRoutines: List<Medication> = emptyList()
): List<HomeTimelineEntry> {
    val entries = mutableListOf<Pair<Instant, HomeTimelineEntry>>()
    val routineBuckets = linkedMapOf<Long, MutableList<DoseLog>>()

    doses.sortedBy { it.scheduledAt }.forEach { dose ->
        val med = medicationsById[dose.medicationId] ?: return@forEach
        if (med.isRoutine) {
            routineBuckets.getOrPut(med.id) { mutableListOf() }.add(dose)
        } else {
            entries += dose.scheduledAt to HomeTimelineEntry.SingleDose(dose, med)
        }
    }

    routineBuckets.forEach { (medId, list) ->
        val med = medicationsById[medId] ?: return@forEach
        if (list.size >= 2 || med.hasDailyGoal) {
            val grouped = HomeTimelineEntry.GroupedRoutine(med, list.sortedBy { it.scheduledAt })
            entries += grouped.sortTimeAt(now) to grouped
        } else {
            val only = list.first()
            entries += only.scheduledAt to HomeTimelineEntry.SingleDose(only, med)
        }
    }

    // Active goal-enabled routines with 0 scheduled doses on this day (e.g. rest day)
    // still appear so the user can quick-log with +1.
    extraGoalRoutines.forEach { med ->
        if (med.hasDailyGoal && med.id !in routineBuckets) {
            val grouped = HomeTimelineEntry.GroupedRoutine(med, emptyList())
            entries += grouped.sortTimeAt(now) to grouped
        }
    }

    return entries.sortedBy { it.first }.map { it.second }
}
