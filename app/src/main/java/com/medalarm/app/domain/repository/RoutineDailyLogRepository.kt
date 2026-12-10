package com.medalarm.app.domain.repository

import com.medalarm.app.domain.model.RoutineDailyLog
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface RoutineDailyLogRepository {
    /** Observes extra quick-logged counts keyed by routine (medication) id for [date]. */
    fun observeForDate(date: LocalDate): Flow<Map<Long, Int>>

    /** Observes all routine quick-log entries within `[startInclusive, endInclusive]`. */
    fun observeRange(startInclusive: LocalDate, endInclusive: LocalDate): Flow<List<RoutineDailyLog>>

    /** Observes routine quick-log entries for one routine within `[startInclusive, endInclusive]`. */
    fun observeRangeForMedication(
        medicationId: Long,
        startInclusive: LocalDate,
        endInclusive: LocalDate
    ): Flow<List<RoutineDailyLog>>

    /**
     * Adjusts the quick-logged count for [medicationId] on [date] by [delta] (+1 / -1),
     * floored at 0. Returns the new extra count.
     */
    suspend fun adjustExtraCount(medicationId: Long, date: LocalDate, delta: Int): Int
}
