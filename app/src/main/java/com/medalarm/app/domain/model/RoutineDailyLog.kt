package com.medalarm.app.domain.model

import java.time.Instant
import java.time.LocalDate

/**
 * Extra quick-logged progress for a daily routine on a specific calendar date
 * (e.g. tapping "+1 glass" outside of a scheduled reminder alarm).
 *
 * Total daily progress for a goal-enabled routine =
 * `completedScheduledDoses + extraCount`.
 */
data class RoutineDailyLog(
    val medicationId: Long,
    val date: LocalDate,
    val extraCount: Int,
    val updatedAt: Instant
)
