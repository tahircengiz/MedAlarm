package com.medalarm.app.domain.repository

import com.medalarm.app.domain.model.DoseLog
import kotlinx.coroutines.flow.Flow
import java.time.Instant

interface DoseLogRepository {

    suspend fun get(id: Long): DoseLog?
    fun observe(id: Long): Flow<DoseLog?>

    fun observeRange(startInclusive: Instant, endExclusive: Instant): Flow<List<DoseLog>>
    fun observeRangeForMedication(
        medicationId: Long,
        startInclusive: Instant,
        endExclusive: Instant
    ): Flow<List<DoseLog>>

    suspend fun insert(log: DoseLog): Long
    suspend fun insertAll(logs: List<DoseLog>): List<Long>

    suspend fun findOverduePending(now: Instant): List<DoseLog>
    suspend fun findNextPending(medicationId: Long, scheduleId: Long, after: Instant): DoseLog?

    /** Any dose already materialized at this exact slot, regardless of status.
     *  Lets the generator skip slots the user already acted on instead of
     *  resurrecting them as a fresh PENDING. */
    suspend fun findAtSlot(medicationId: Long, scheduleId: Long, scheduledAt: Instant): DoseLog?

    suspend fun markTaken(id: Long, at: Instant)
    suspend fun markSkipped(id: Long, at: Instant)
    suspend fun snooze(id: Long, until: Instant, at: Instant)

    /** Reverts a dose back to PENDING (undo). Caller restores stock if it was TAKEN. */
    suspend fun revertToPending(id: Long)

    /** Bulk-flips PENDING doses older than [threshold] to MISSED. Returns count flipped. */
    suspend fun markOverdueAsMissed(threshold: Instant): Int

    /** Future, not-yet-acted doses for a medication (scheduledAt > [after]). */
    suspend fun getFuturePending(medicationId: Long, after: Instant): List<DoseLog>

    /** Deletes future PENDING doses for a medication. Caller cancels their alarms first. */
    suspend fun deleteFuturePending(medicationId: Long, after: Instant)

    /** PENDING or SNOOZED doses for [medicationId] at or after [fromInclusive]. */
    suspend fun getActionableFrom(medicationId: Long, fromInclusive: Instant): List<DoseLog>

    /** Deletes PENDING or SNOOZED doses for [medicationId] at or after [fromInclusive]. */
    suspend fun deleteActionableFrom(medicationId: Long, fromInclusive: Instant)

    /** Every dose row, for the one-time de-dup heal. */
    suspend fun getAll(): List<DoseLog>

    /** Deletes dose rows by id (used by the de-dup heal). */
    suspend fun deleteByIds(ids: List<Long>)

    /** Moves a single dose to [newScheduledAt] and resets it to PENDING. */
    suspend fun reschedule(id: Long, newScheduledAt: Instant)

    /** Saves or clears a short note attached to a dose log. */
    suspend fun updateNote(id: Long, note: String?)

    /** TAKEN doses taken at or after [since], ordered most-recent first (PRN & spacing checks). */
    suspend fun findTakenSince(since: Instant): List<DoseLog>
}
