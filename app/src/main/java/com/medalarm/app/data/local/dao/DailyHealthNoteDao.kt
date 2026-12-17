package com.medalarm.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.medalarm.app.data.local.entity.DailyHealthNoteEntity
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface DailyHealthNoteDao {

    @Query("SELECT * FROM daily_health_notes WHERE date = :date LIMIT 1")
    fun observeForDate(date: LocalDate): Flow<DailyHealthNoteEntity?>

    @Query("SELECT * FROM daily_health_notes WHERE date >= :start AND date <= :end ORDER BY date DESC")
    fun observeRange(start: LocalDate, end: LocalDate): Flow<List<DailyHealthNoteEntity>>

    @Query("SELECT * FROM daily_health_notes ORDER BY date DESC")
    suspend fun getAll(): List<DailyHealthNoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: DailyHealthNoteEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<DailyHealthNoteEntity>)

    @Query("DELETE FROM daily_health_notes WHERE date = :date")
    suspend fun deleteForDate(date: LocalDate)
}
