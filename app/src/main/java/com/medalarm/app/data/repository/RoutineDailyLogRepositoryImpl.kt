package com.medalarm.app.data.repository

import androidx.room.withTransaction
import com.medalarm.app.data.local.MedAlarmDatabase
import com.medalarm.app.data.local.dao.RoutineDailyLogDao
import com.medalarm.app.data.local.entity.RoutineDailyLogEntity
import com.medalarm.app.domain.model.RoutineDailyLog
import com.medalarm.app.domain.repository.RoutineDailyLogRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.LocalDate

internal class RoutineDailyLogRepositoryImpl(
    private val db: MedAlarmDatabase,
    private val dao: RoutineDailyLogDao
) : RoutineDailyLogRepository {

    override fun observeForDate(date: LocalDate): Flow<Map<Long, Int>> =
        dao.observeForDate(date).map { list ->
            list.associate { it.medicationId to it.extraCount }
        }

    override fun observeRange(
        startInclusive: LocalDate,
        endInclusive: LocalDate
    ): Flow<List<RoutineDailyLog>> =
        dao.observeRange(startInclusive, endInclusive).map { list ->
            list.map { it.toDomain() }
        }

    override fun observeRangeForMedication(
        medicationId: Long,
        startInclusive: LocalDate,
        endInclusive: LocalDate
    ): Flow<List<RoutineDailyLog>> =
        dao.observeRangeForMedication(medicationId, startInclusive, endInclusive).map { list ->
            list.map { it.toDomain() }
        }

    override suspend fun adjustExtraCount(medicationId: Long, date: LocalDate, delta: Int): Int =
        db.withTransaction {
            val current = dao.get(medicationId, date)?.extraCount ?: 0
            val next = (current + delta).coerceAtLeast(0)
            dao.upsert(
                RoutineDailyLogEntity(
                    medicationId = medicationId,
                    date = date,
                    extraCount = next,
                    updatedAt = Instant.now()
                )
            )
            next
        }
}

private fun RoutineDailyLogEntity.toDomain() = RoutineDailyLog(
    medicationId = medicationId,
    date = date,
    extraCount = extraCount,
    updatedAt = updatedAt
)
