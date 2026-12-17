package com.medalarm.app.domain.usecase

import com.medalarm.app.domain.model.DoseLog
import com.medalarm.app.domain.model.DoseStatus
import com.medalarm.app.domain.model.Medication
import com.medalarm.app.domain.model.Schedule
import com.medalarm.app.domain.model.ScheduleType
import com.medalarm.app.domain.repository.DoseLogRepository
import com.medalarm.app.domain.repository.MedicationRepository
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

/**
 * Logs an immediate dose for a PRN ("as-needed") medication (pain reliever, antacid, etc.),
 * records it in [DoseLogRepository] for history & PDF doctor reports, and decrements stock
 * if stock tracking is enabled.
 */
class LogAsNeededDoseUseCase @Inject constructor(
    private val medicationRepository: MedicationRepository,
    private val doseLogRepository: DoseLogRepository
) {
    data class Result(
        val doseLogId: Long,
        val medication: Medication,
        val crossedThreshold: Boolean
    )

    suspend operator fun invoke(
        medicationId: Long,
        note: String? = null,
        now: Instant = Instant.now(),
        zone: ZoneId = ZoneId.systemDefault()
    ): Result? {
        val med = medicationRepository.get(medicationId) ?: return null
        val scheduleId = medicationRepository.getSchedules(medicationId).firstOrNull()?.id
            ?: medicationRepository.addSchedule(
                Schedule(
                    medicationId = medicationId,
                    type = ScheduleType.DAILY_TIMES,
                    times = emptyList()
                )
            )

        val today = now.atZone(zone).toLocalDate()
        val effectiveDosage = med.effectiveDosageOn(today)

        val doseId = doseLogRepository.insert(
            DoseLog(
                medicationId = medicationId,
                scheduleId = scheduleId,
                scheduledAt = now,
                status = DoseStatus.TAKEN,
                actionAt = now,
                dosageAmountSnapshot = effectiveDosage,
                unitSnapshot = med.unit,
                note = note?.trim()?.takeIf { it.isNotEmpty() }
            )
        )

        var crossed = false
        var updatedMed = med
        if (med.stockAmount != null) {
            val stockResult = medicationRepository.adjustStock(medicationId, -effectiveDosage)
            crossed = stockResult.crossedThreshold
            if (crossed) {
                medicationRepository.markLowStockNotified(medicationId)
                updatedMed = medicationRepository.get(medicationId) ?: med
            }
        }

        return Result(doseLogId = doseId, medication = updatedMed, crossedThreshold = crossed)
    }
}
