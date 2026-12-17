package com.medalarm.app.domain.usecase

import com.medalarm.app.domain.repository.DoseLogRepository
import com.medalarm.app.domain.repository.MedicationRepository
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

/**
 * Coordinates temporary ("I won't take Forziga for X days") and indefinite pausing
 * of a medication or routine:
 *
 * - On timed pause (`pauseForDays(id, days)`): sets `pausedUntil = today + (days - 1)`
 *   inclusive, cancels and deletes any PENDING/SNOOZED doses from today onwards (so paused
 *   days never ring, never clutter the Home/Widget timeline, and never become MISSED),
 *   preserves TAKEN/SKIPPED history, and regenerates upcoming doses starting on the
 *   automatic resume day (`pausedUntil + 1`).
 * - On indefinite pause (`pauseIndefinitely(id)`): sets `isActive = false`, clears future
 *   and today's actionable doses/alarms.
 * - On early resume (`resume(id)`): restores `isActive = true, pausedUntil = null` and
 *   immediately regenerates upcoming doses + arms the next alarm.
 */
class PauseMedicationUseCase @Inject constructor(
    private val medicationRepository: MedicationRepository,
    private val doseLogRepository: DoseLogRepository,
    private val generateUpcomingDosesUseCase: GenerateUpcomingDosesUseCase,
    private val alarmRegistrar: AlarmRegistrar
) {

    /**
     * Temporarily pauses [medicationId] for [days] calendar days starting from [today]
     * (inclusive). E.g. `days = 1` pauses today only and resumes tomorrow;
     * `days = 5` pauses today through `today + 4` and resumes on `today + 5`.
     *
     * @return the inclusive `pausedUntil` date, or null if medication was not found.
     */
    suspend fun pauseForDays(
        medicationId: Long,
        days: Int,
        today: LocalDate = LocalDate.now(),
        now: Instant = Instant.now(),
        zone: ZoneId = ZoneId.systemDefault()
    ): LocalDate? {
        val safeDays = days.coerceIn(1, MAX_PAUSE_DAYS)
        val untilDate = today.plusDays((safeDays - 1).toLong())
        return pauseUntil(medicationId, untilDate, today = today, now = now, zone = zone)
    }

    /**
     * Temporarily pauses [medicationId] through [untilDate] inclusive.
     */
    suspend fun pauseUntil(
        medicationId: Long,
        untilDate: LocalDate,
        today: LocalDate = LocalDate.now(),
        now: Instant = Instant.now(),
        zone: ZoneId = ZoneId.systemDefault()
    ): LocalDate? {
        val current = medicationRepository.get(medicationId) ?: return null
        medicationRepository.update(
            current.copy(
                isActive = true,
                pausedUntil = untilDate,
                updatedAt = now
            )
        )
        clearActionableFromStartOfDay(medicationId, today, zone)
        // Regenerate starting automatically at untilDate + 1 day and arm its alarm.
        generateUpcomingDosesUseCase(medicationId, resetFuture = false, now = now)
        return untilDate
    }

    /** Indefinitely pauses [medicationId] (`isActive = false`) until manually resumed. */
    suspend fun pauseIndefinitely(
        medicationId: Long,
        today: LocalDate = LocalDate.now(),
        now: Instant = Instant.now(),
        zone: ZoneId = ZoneId.systemDefault()
    ) {
        val current = medicationRepository.get(medicationId) ?: return
        medicationRepository.update(
            current.copy(
                isActive = false,
                pausedUntil = null,
                updatedAt = now
            )
        )
        clearActionableFromStartOfDay(medicationId, today, zone)
    }

    /** Resumes a temporarily or indefinitely paused item immediately. */
    suspend fun resume(
        medicationId: Long,
        now: Instant = Instant.now()
    ) {
        val current = medicationRepository.get(medicationId) ?: return
        medicationRepository.update(
            current.copy(
                isActive = true,
                pausedUntil = null,
                updatedAt = now
            )
        )
        generateUpcomingDosesUseCase(medicationId, resetFuture = true, now = now)
    }

    private suspend fun clearActionableFromStartOfDay(
        medicationId: Long,
        today: LocalDate,
        zone: ZoneId
    ) {
        val startOfToday = today.atStartOfDay(zone).toInstant()
        doseLogRepository.getActionableFrom(medicationId, fromInclusive = startOfToday).forEach { dose ->
            alarmRegistrar.cancel(dose.id)
            alarmRegistrar.cancelAutoSnoozeCheck(dose.id)
        }
        doseLogRepository.deleteActionableFrom(medicationId, fromInclusive = startOfToday)
    }

    companion object {
        const val MAX_PAUSE_DAYS = 90
    }
}
