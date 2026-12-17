package com.medalarm.app.domain.usecase

import com.medalarm.app.domain.model.DoseLog
import com.medalarm.app.domain.model.DoseStatus
import com.medalarm.app.domain.model.Medication
import java.time.Duration
import java.time.Instant

data class SpacingConflict(
    val otherMedication: Medication,
    val takenMinutesAgo: Long,
    val requiredHours: Int,
    val waitRemainingMinutes: Long
)

/**
 * Checks whether taking [target] at [now] violates a configured minimum separation
 * window against another medication (symmetric: checks both `target -> other` and
 * `other -> target` rules) OR violates [target]'s own PRN `minIntervalHours`.
 */
object SpacingChecker {

    /**
     * Checks cross-medication spacing conflicts against recently taken doses.
     * Returns the conflict with the longest remaining wait time, or null if clear.
     */
    fun checkCrossMedicationConflict(
        target: Medication,
        allMedications: List<Medication>,
        recentTakenLogs: List<DoseLog>,
        now: Instant = Instant.now()
    ): SpacingConflict? {
        val byId = allMedications.associateBy { it.id }
        val rules = mutableListOf<Pair<Medication, Int>>()

        // Rule on target pointing to another med
        val directOtherId = target.spacingMedicationId
        val directHours = target.spacingHours
        if (directOtherId != null && directHours != null && directHours > 0) {
            byId[directOtherId]?.let { rules += it to directHours }
        }

        // Symmetric rules on other meds pointing to target
        allMedications.forEach { other ->
            if (other.id != target.id &&
                other.spacingMedicationId == target.id &&
                (other.spacingHours ?: 0) > 0
            ) {
                rules += other to other.spacingHours!!
            }
        }

        if (rules.isEmpty()) return null

        val conflicts = rules.mapNotNull { (other, reqHours) ->
            val lastTaken = recentTakenLogs
                .filter { it.medicationId == other.id && it.status == DoseStatus.TAKEN }
                .maxByOrNull { it.actionAt ?: it.scheduledAt }
                ?: return@mapNotNull null

            val takenAt = lastTaken.actionAt ?: lastTaken.scheduledAt
            val elapsedMin = Duration.between(takenAt, now).toMinutes()
            val requiredMin = reqHours * 60L
            if (elapsedMin in 0 until requiredMin) {
                SpacingConflict(
                    otherMedication = other,
                    takenMinutesAgo = elapsedMin,
                    requiredHours = reqHours,
                    waitRemainingMinutes = requiredMin - elapsedMin
                )
            } else {
                null
            }
        }

        return conflicts.maxByOrNull { it.waitRemainingMinutes }
    }

    /**
     * Checks PRN ("as-needed") minimum safe interval since the last taken dose of [target].
     * Returns remaining wait minutes if too soon, or null if safe / no minInterval set.
     */
    fun checkPrnWaitRemainingMinutes(
        target: Medication,
        recentTakenLogs: List<DoseLog>,
        now: Instant = Instant.now()
    ): Long? {
        val minHours = target.minIntervalHours?.takeIf { it > 0 } ?: return null
        val lastTaken = recentTakenLogs
            .filter { it.medicationId == target.id && it.status == DoseStatus.TAKEN }
            .maxByOrNull { it.actionAt ?: it.scheduledAt }
            ?: return null
        val takenAt = lastTaken.actionAt ?: lastTaken.scheduledAt
        val elapsedMin = Duration.between(takenAt, now).toMinutes()
        val requiredMin = minHours * 60L
        return if (elapsedMin in 0 until requiredMin) requiredMin - elapsedMin else null
    }
}
