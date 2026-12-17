package com.medalarm.app.data.repository

import com.medalarm.app.data.local.dao.DailyHealthNoteDao
import com.medalarm.app.data.local.entity.DailyHealthNoteEntity
import com.medalarm.app.domain.model.DailyHealthNote
import com.medalarm.app.domain.repository.DailyHealthNoteRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Instant
import java.time.LocalDate

internal class DailyHealthNoteRepositoryImpl(
    private val dao: DailyHealthNoteDao
) : DailyHealthNoteRepository {

    override fun observeForDate(date: LocalDate): Flow<DailyHealthNote?> =
        dao.observeForDate(date).map { it?.toDomain() }

    override fun observeRange(
        startInclusive: LocalDate,
        endInclusive: LocalDate
    ): Flow<List<DailyHealthNote>> =
        dao.observeRange(startInclusive, endInclusive).map { list -> list.map { it.toDomain() } }

    override suspend fun save(date: LocalDate, content: String) {
        val trimmed = content.trim()
        if (trimmed.isEmpty()) {
            dao.deleteForDate(date)
        } else {
            dao.upsert(
                DailyHealthNoteEntity(
                    date = date,
                    content = trimmed,
                    updatedAt = Instant.now()
                )
            )
        }
    }
}

private fun DailyHealthNoteEntity.toDomain() = DailyHealthNote(
    date = date,
    content = content,
    updatedAt = updatedAt
)
