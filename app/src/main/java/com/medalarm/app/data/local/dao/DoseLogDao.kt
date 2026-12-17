package com.medalarm.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.medalarm.app.data.local.entity.DoseLogEntity
import com.medalarm.app.domain.model.DoseStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface DoseLogDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(log: DoseLogEntity): Long

    /**
     * Bulk insert used by the nightly PENDING-generation worker. Returns the
     * row IDs of newly-inserted logs; collisions (UNIQUE-style ignores via
     * application-level dedup) are skipped silently.
     */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(logs: List<DoseLogEntity>): List<Long>

    @Update
    suspend fun update(log: DoseLogEntity)

    @Query("SELECT * FROM dose_logs WHERE id = :id")
    suspend fun getById(id: Long): DoseLogEntity?

    @Query("SELECT * FROM dose_logs WHERE id = :id")
    fun observeById(id: Long): Flow<DoseLogEntity?>

    @Query("""
        SELECT * FROM dose_logs
        WHERE scheduledAt BETWEEN :startInclusive AND :endExclusive
        ORDER BY scheduledAt
    """)
    fun observeRange(startInclusive: Long, endExclusive: Long): Flow<List<DoseLogEntity>>

    @Query("""
        SELECT * FROM dose_logs
        WHERE medicationId = :medId
          AND scheduledAt BETWEEN :startInclusive AND :endExclusive
        ORDER BY scheduledAt
    """)
    fun observeRangeForMedication(
        medId: Long,
        startInclusive: Long,
        endExclusive: Long
    ): Flow<List<DoseLogEntity>>

    @Query("""
        SELECT * FROM dose_logs
        WHERE status = 'PENDING' AND scheduledAt <= :now
        ORDER BY scheduledAt
    """)
    suspend fun findOverduePending(now: Long): List<DoseLogEntity>

    /**
     * Returns the latest PENDING dose for a medication+schedule combination
     * that is still in the future. Used by the scheduler to avoid duplicates.
     */
    @Query("""
        SELECT * FROM dose_logs
        WHERE medicationId = :medId
          AND scheduleId = :scheduleId
          AND status = 'PENDING'
          AND scheduledAt > :after
        ORDER BY scheduledAt
        LIMIT 1
    """)
    suspend fun findNextPending(medId: Long, scheduleId: Long, after: Long): DoseLogEntity?

    /**
     * Any dose already materialized at this exact slot, regardless of status.
     * Used by the generator to avoid resurrecting a dose the user already acted
     * on (SKIPPED/TAKEN/SNOOZED/MISSED) as a fresh PENDING — a status-scoped
     * lookup like [findNextPending] can't see those and would re-insert them.
     */
    @Query("""
        SELECT * FROM dose_logs
        WHERE medicationId = :medId
          AND scheduleId = :scheduleId
          AND scheduledAt = :scheduledAt
        LIMIT 1
    """)
    suspend fun findAtSlot(medId: Long, scheduleId: Long, scheduledAt: Long): DoseLogEntity?

    @Query("UPDATE dose_logs SET status = :status, actionAt = :actionAt WHERE id = :id")
    suspend fun updateStatus(id: Long, status: DoseStatus, actionAt: Long?)

    /** Reverts a dose to a clean PENDING state (undo a Taken/Skip/Missed). */
    @Query("""
        UPDATE dose_logs
        SET status = 'PENDING', actionAt = NULL, snoozeUntil = NULL, snoozeCount = 0
        WHERE id = :id
    """)
    suspend fun revertToPending(id: Long)

    @Query("""
        UPDATE dose_logs
        SET status = 'SNOOZED',
            snoozeCount = snoozeCount + 1,
            snoozeUntil = :snoozeUntil,
            actionAt = :actionAt
        WHERE id = :id
    """)
    suspend fun snooze(id: Long, snoozeUntil: Long, actionAt: Long)

    @Query("""
        UPDATE dose_logs SET status = 'MISSED'
        WHERE status = 'PENDING' AND scheduledAt < :threshold
    """)
    suspend fun markOverdueAsMissed(threshold: Long): Int

    /** Future, not-yet-acted doses for a medication — used to cancel their alarms
     *  before deleting them when a schedule changes or a medication is paused. */
    @Query("""
        SELECT * FROM dose_logs
        WHERE medicationId = :medId AND status = 'PENDING' AND scheduledAt > :after
    """)
    suspend fun getFuturePending(medId: Long, after: Long): List<DoseLogEntity>

    @Query("""
        DELETE FROM dose_logs
        WHERE medicationId = :medId AND status = 'PENDING' AND scheduledAt > :after
    """)
    suspend fun deleteFuturePending(medId: Long, after: Long)

    /** Actionable (PENDING/SNOOZED) doses from [fromInclusive] onwards — used when
     *  pausing a medication so today's un-taken doses are cleanly cleared without
     *  touching TAKEN/SKIPPED/MISSED history. */
    @Query("""
        SELECT * FROM dose_logs
        WHERE medicationId = :medId
          AND status IN ('PENDING', 'SNOOZED')
          AND scheduledAt >= :fromInclusive
    """)
    suspend fun getActionableFrom(medId: Long, fromInclusive: Long): List<DoseLogEntity>

    @Query("""
        DELETE FROM dose_logs
        WHERE medicationId = :medId
          AND status IN ('PENDING', 'SNOOZED')
          AND scheduledAt >= :fromInclusive
    """)
    suspend fun deleteActionableFrom(medId: Long, fromInclusive: Long)

    /** Every dose row — used by the one-time de-dup heal to collapse duplicate slots
     *  created by the pre-fix resurrection bug. */
    @Query("SELECT * FROM dose_logs")
    suspend fun getAll(): List<DoseLogEntity>

    @Query("DELETE FROM dose_logs WHERE id IN (:ids)")
    suspend fun deleteByIds(ids: List<Long>)

    /** Moves a single dose to a new time (today's one-off reschedule) without altering the schedule. */
    @Query("""
        UPDATE dose_logs
        SET scheduledAt = :scheduledAt, status = 'PENDING', snoozeUntil = NULL, snoozeCount = 0
        WHERE id = :id
    """)
    suspend fun reschedule(id: Long, scheduledAt: Long)

    /** Attaches or clears a short note on a specific dose log. */
    @Query("UPDATE dose_logs SET note = :note WHERE id = :id")
    suspend fun updateNote(id: Long, note: String?)

    /** All TAKEN doses whose actionAt (or scheduledAt fallback) is at or after [sinceMillis]. */
    @Query("""
        SELECT * FROM dose_logs
        WHERE status = 'TAKEN' AND COALESCE(actionAt, scheduledAt) >= :sinceMillis
        ORDER BY COALESCE(actionAt, scheduledAt) DESC
    """)
    suspend fun findTakenSince(sinceMillis: Long): List<DoseLogEntity>
}
