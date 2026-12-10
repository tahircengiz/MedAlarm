package com.medalarm.app.ui.history

import com.medalarm.app.domain.model.DoseLog
import com.medalarm.app.domain.model.DoseStatus
import com.medalarm.app.domain.model.Medication
import java.time.LocalDate
import java.time.ZoneId

enum class TimeOfDaySlot {
    MORNING,    // 05:00 - 11:59
    AFTERNOON,  // 12:00 - 16:59
    EVENING,    // 17:00 - 21:59
    NIGHT;      // 22:00 - 04:59

    companion object {
        fun fromHour(hour: Int): TimeOfDaySlot = when (hour) {
            in 5..11 -> MORNING
            in 12..16 -> AFTERNOON
            in 17..21 -> EVENING
            else -> NIGHT
        }
    }
}

data class HeatmapDay(
    val date: LocalDate,
    val taken: Int,
    val total: Int
) {
    val ratio: Float? get() = if (total == 0) null else taken.toFloat() / total
    val isPerfect: Boolean get() = total > 0 && taken >= total
}

data class AdherenceFraction(
    val taken: Int = 0,
    val total: Int = 0
) {
    val ratio: Float get() = if (total == 0) 0f else taken.toFloat() / total
    val percent: Int get() = (ratio * 100).toInt()
}

data class HistoryInsights(
    val heatmap30Days: List<HeatmapDay> = emptyList(),
    val bestStreakDays: Int = 0,
    val perfectDaysCount: Int = 0,
    val medicationAdherence: AdherenceFraction = AdherenceFraction(),
    val routineAdherence: AdherenceFraction = AdherenceFraction(),
    val weakestSlot: TimeOfDaySlot? = null,
    val weakestSlotMissedPct: Int = 0
)

/**
 * Pure analytics computation for the History screen:
 * - 30-day calendar heatmap (filtered logs)
 * - Best streak & perfect-day count across the 30-day window
 * - Medication vs. routine adherence comparison (all active/archived items in the range)
 * - Most-frequently-missed time-of-day slot
 */
fun computeHistoryInsights(
    filteredLogsForHeatmap: List<DoseLog>,
    allLogsInRange: List<DoseLog>,
    medicationsById: Map<Long, Medication>,
    today: LocalDate = LocalDate.now(),
    zone: ZoneId = ZoneId.systemDefault()
): HistoryInsights {
    val settledHeatmap = filteredLogsForHeatmap.filter { it.status != DoseStatus.PENDING }
    val byDate = settledHeatmap.groupBy { it.scheduledAt.atZone(zone).toLocalDate() }

    val heatmap = (29L downTo 0L).map { offset ->
        val date = today.minusDays(offset)
        val dayLogs = byDate[date].orEmpty()
        HeatmapDay(
            date = date,
            taken = dayLogs.count { it.status == DoseStatus.TAKEN },
            total = dayLogs.size
        )
    }

    var bestStreak = 0
    var run = 0
    heatmap.forEach { day ->
        when {
            day.total == 0 -> Unit // rest day doesn't break streak
            day.isPerfect -> {
                run++
                if (run > bestStreak) bestStreak = run
            }
            else -> run = 0
        }
    }
    val perfectDays = heatmap.count { it.isPerfect }

    val settledAll = allLogsInRange.filter { it.status != DoseStatus.PENDING }
    val medLogs = settledAll.filter { medicationsById[it.medicationId]?.isMedication == true }
    val routineLogs = settledAll.filter { medicationsById[it.medicationId]?.isRoutine == true }

    val medAdherence = AdherenceFraction(
        taken = medLogs.count { it.status == DoseStatus.TAKEN },
        total = medLogs.size
    )
    val routineAdherence = AdherenceFraction(
        taken = routineLogs.count { it.status == DoseStatus.TAKEN },
        total = routineLogs.size
    )

    // Weakest time-of-day slot among settled filtered logs in the chosen range
    val filteredSettledInRange = allLogsInRange
        .filter { it.status != DoseStatus.PENDING && it in filteredLogsForHeatmap }
        .ifEmpty { settledHeatmap }
    val bySlot = filteredSettledInRange.groupBy {
        TimeOfDaySlot.fromHour(it.scheduledAt.atZone(zone).hour)
    }
    val weakestEntry = bySlot.entries
        .map { (slot, list) ->
            val missed = list.count { it.status != DoseStatus.TAKEN }
            val missedRatio = if (list.isEmpty()) 0f else missed.toFloat() / list.size
            Triple(slot, missed, missedRatio)
        }
        .filter { it.second > 0 }
        .maxByOrNull { it.third }

    return HistoryInsights(
        heatmap30Days = heatmap,
        bestStreakDays = bestStreak,
        perfectDaysCount = perfectDays,
        medicationAdherence = medAdherence,
        routineAdherence = routineAdherence,
        weakestSlot = weakestEntry?.first,
        weakestSlotMissedPct = weakestEntry?.let { (it.third * 100).toInt() } ?: 0
    )
}
