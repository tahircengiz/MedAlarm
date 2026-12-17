package com.medalarm.app.domain.repository

import com.medalarm.app.domain.model.DailyHealthNote
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface DailyHealthNoteRepository {
    fun observeForDate(date: LocalDate): Flow<DailyHealthNote?>
    fun observeRange(startInclusive: LocalDate, endInclusive: LocalDate): Flow<List<DailyHealthNote>>
    suspend fun save(date: LocalDate, content: String)
}
