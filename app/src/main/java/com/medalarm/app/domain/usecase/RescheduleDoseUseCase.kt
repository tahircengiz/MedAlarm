package com.medalarm.app.domain.usecase

import com.medalarm.app.domain.repository.DoseLogRepository
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId
import javax.inject.Inject

/**
 * Moves a single materialized [com.medalarm.app.domain.model.DoseLog] to a different
 * clock time on its calendar date ("take today's dose at 18:00 instead") without
 * altering the medication's recurring schedule.
 */
class RescheduleDoseUseCase @Inject constructor(
    private val doseLogRepository: DoseLogRepository,
    private val alarmRegistrar: AlarmRegistrar
) {
    suspend operator fun invoke(
        doseLogId: Long,
        newTime: LocalTime,
        now: Instant = Instant.now(),
        zone: ZoneId = ZoneId.systemDefault()
    ): Instant? {
        val dose = doseLogRepository.get(doseLogId) ?: return null
        val doseDate = dose.scheduledAt.atZone(zone).toLocalDate()
        val newInstant = doseDate.atTime(newTime).atZone(zone).toInstant()

        alarmRegistrar.cancel(doseLogId)
        alarmRegistrar.cancelAutoSnoozeCheck(doseLogId)
        doseLogRepository.reschedule(doseLogId, newInstant)

        if (newInstant.isAfter(now)) {
            alarmRegistrar.scheduleExact(doseLogId, newInstant)
        }
        return newInstant
    }
}
