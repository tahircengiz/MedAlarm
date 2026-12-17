package com.medalarm.app.domain.model

import java.time.Instant
import java.time.LocalDate

/**
 * Short daily health / symptom / measurement note (e.g. blood pressure, fasting glucose,
 * side effects) attached to a calendar date and included in the 30-day doctor PDF report.
 */
data class DailyHealthNote(
    val date: LocalDate,
    val content: String,
    val updatedAt: Instant
)
