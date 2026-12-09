package com.medalarm.app.domain.usecase

import com.medalarm.app.domain.model.DoseLog
import com.medalarm.app.domain.model.DoseStatus
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

/** Visual state for a single day in a routine's 7-day consistency strip. */
enum class DayCompletion {
    /** Every scheduled reminder on this day was completed (TAKEN). */
    COMPLETE,

    /** At least one reminder was completed, but not all. */
    PARTIAL,

    /** Today still has pending/snoozed reminders and none completed yet. */
    PENDING,

    /** Past scheduled day with zero completed reminders. */
    MISSED,

    /** No reminders were scheduled on this day (rest day). */
    NONE
}

data class DayDot(
    val date: LocalDate,
    val completion: DayCompletion
)

data class StreakSummary(
    val currentStreak: Int,
    val bestStreak: Int,
    val last7Days: List<DayDot>
)

/**
 * Pure domain calculation of daily routine streaks and 7-day consistency dots
 * from [DoseLog] history. No extra DB tables or migrations required.
 *
 * Rules:
 * - Only dates `<= today` that had at least one scheduled log participate in streaks
 *   (rest days on WEEKLY_DAYS schedules do not break a streak).
 * - A scheduled day is COMPLETE when every log on that day has status [DoseStatus.TAKEN].
 * - Today is IN_PROGRESS (neither increments nor breaks the streak yet) if it is not yet
 *   COMPLETE and still has at least one [DoseStatus.PENDING] or [DoseStatus.SNOOZED] log.
 * - Any other non-complete scheduled day breaks the streak.
 */
@Singleton
class StreakCalculator @Inject constructor() {

    fun compute(
        logs: List<DoseLog>,
        today: LocalDate = LocalDate.now(),
        zone: ZoneId = ZoneId.systemDefault()
    ): StreakSummary {
        val byDate: Map<LocalDate, List<DoseLog>> = logs
            .groupBy { it.scheduledAt.atZone(zone).toLocalDate() }
            .filterKeys { !it.isAfter(today) }

        val scheduledDates = byDate.keys.sorted()

        // Current streak: walk scheduled days backward from most recent.
        var currentStreak = 0
        for (date in scheduledDates.asReversed()) {
            val dayLogs = byDate.getValue(date)
            val allTaken = dayLogs.all { it.status == DoseStatus.TAKEN }
            if (allTaken) {
                currentStreak++
            } else if (date == today && dayLogs.any { it.status == DoseStatus.PENDING || it.status == DoseStatus.SNOOZED }) {
                // Today is still underway — don't break yesterday's streak yet.
                continue
            } else {
                break
            }
        }

        // Best streak: longest run of consecutive COMPLETE scheduled days in the window.
        var bestStreak = 0
        var run = 0
        for (date in scheduledDates) {
            val dayLogs = byDate.getValue(date)
            if (dayLogs.all { it.status == DoseStatus.TAKEN }) {
                run++
                if (run > bestStreak) bestStreak = run
            } else if (date == today && dayLogs.any { it.status == DoseStatus.PENDING || it.status == DoseStatus.SNOOZED }) {
                // Today still open — ignore for best calculation.
            } else {
                run = 0
            }
        }

        val last7Days = (6L downTo 0L).map { offset ->
            val date = today.minusDays(offset)
            val dayLogs = byDate[date]
            val completion = when {
                dayLogs.isNullOrEmpty() -> DayCompletion.NONE
                dayLogs.all { it.status == DoseStatus.TAKEN } -> DayCompletion.COMPLETE
                dayLogs.any { it.status == DoseStatus.TAKEN } -> DayCompletion.PARTIAL
                date == today && dayLogs.any { it.status == DoseStatus.PENDING || it.status == DoseStatus.SNOOZED } ->
                    DayCompletion.PENDING
                else -> DayCompletion.MISSED
            }
            DayDot(date = date, completion = completion)
        }

        return StreakSummary(
            currentStreak = currentStreak,
            bestStreak = bestStreak,
            last7Days = last7Days
        )
    }

    /** Computes current streak per routine id for compact Home card badges. */
    fun computeCurrentStreaks(
        logs: List<DoseLog>,
        routineIds: Set<Long>,
        today: LocalDate = LocalDate.now(),
        zone: ZoneId = ZoneId.systemDefault()
    ): Map<Long, Int> {
        if (routineIds.isEmpty()) return emptyMap()
        val grouped = logs.filter { it.medicationId in routineIds }.groupBy { it.medicationId }
        return routineIds.associateWith { id ->
            compute(grouped[id].orEmpty(), today = today, zone = zone).currentStreak
        }
    }
}
