package com.medalarm.app.domain.usecase

import com.medalarm.app.domain.repository.MedicationRepository
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject

/**
 * Sets or clears a temporary dosage override ("half tablet for 5 days, then back to normal").
 * Regenerates future PENDING doses so their dosage snapshots immediately reflect the override
 * for dates `<= tempDosageUntil` and revert automatically afterwards.
 */
class TempDosageUseCase @Inject constructor(
    private val medicationRepository: MedicationRepository,
    private val generateUpcomingDosesUseCase: GenerateUpcomingDosesUseCase
) {
    suspend fun setTempDosage(
        medicationId: Long,
        tempAmount: Float,
        days: Int,
        today: LocalDate = LocalDate.now(),
        now: Instant = Instant.now()
    ): LocalDate? {
        if (tempAmount <= 0f) return null
        val med = medicationRepository.get(medicationId) ?: return null
        val safeDays = days.coerceIn(1, 90)
        val until = today.plusDays((safeDays - 1).toLong())
        medicationRepository.update(
            med.copy(
                tempDosageAmount = tempAmount,
                tempDosageUntil = until,
                updatedAt = now
            )
        )
        generateUpcomingDosesUseCase(medicationId, resetFuture = true, now = now)
        return until
    }

    suspend fun clearTempDosage(
        medicationId: Long,
        now: Instant = Instant.now()
    ) {
        val med = medicationRepository.get(medicationId) ?: return
        medicationRepository.update(
            med.copy(
                tempDosageAmount = null,
                tempDosageUntil = null,
                updatedAt = now
            )
        )
        generateUpcomingDosesUseCase(medicationId, resetFuture = true, now = now)
    }
}
