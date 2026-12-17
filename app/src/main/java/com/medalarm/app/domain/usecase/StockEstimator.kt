package com.medalarm.app.domain.usecase

import com.medalarm.app.domain.model.Medication
import com.medalarm.app.domain.model.Schedule
import com.medalarm.app.domain.model.ScheduleType
import java.time.LocalDate
import kotlin.math.floor

data class StockRunoutEstimate(
    val daysRemaining: Int,
    val estimatedDepletionDate: LocalDate,
    val dailyUsage: Float
)

/**
 * Pure domain calculator estimating how many days of medication stock remain
 * based on active [Schedule] frequency and per-dose amount.
 */
object StockEstimator {

    fun estimate(
        medication: Medication,
        schedules: List<Schedule>,
        today: LocalDate = LocalDate.now()
    ): StockRunoutEstimate? {
        if (medication.isRoutine || medication.isAsNeeded) return null
        val stock = medication.stockAmount ?: return null
        if (stock < 0f) return null

        val dailyDoses = schedules.sumOf { dosesPerDay(it) }
        val dailyUsage = dailyDoses * medication.effectiveDosageOn(today).toDouble()
        if (dailyUsage <= 0.0) return null

        val daysRemaining = floor((stock.toDouble() / dailyUsage) + 1e-6).toInt().coerceAtLeast(0)
        return StockRunoutEstimate(
            daysRemaining = daysRemaining,
            estimatedDepletionDate = today.plusDays(daysRemaining.toLong()),
            dailyUsage = dailyUsage.toFloat()
        )
    }

    private fun dosesPerDay(schedule: Schedule): Double = when (schedule.type) {
        ScheduleType.DAILY_TIMES -> schedule.times.size.toDouble()
        ScheduleType.WEEKLY_DAYS -> {
            if (schedule.daysOfWeek.isEmpty()) 0.0
            else schedule.times.size * (schedule.daysOfWeek.size / 7.0)
        }
        ScheduleType.INTERVAL_HOURS -> {
            val h = schedule.intervalHours ?: return 0.0
            if (h <= 0) 0.0
            else if (schedule.intervalStartTime != null && schedule.intervalEndTime != null) {
                Schedule.boundedIntervalTimes(h, schedule.intervalStartTime, schedule.intervalEndTime).size.toDouble()
            } else {
                24.0 / h.toDouble()
            }
        }
    }
}
