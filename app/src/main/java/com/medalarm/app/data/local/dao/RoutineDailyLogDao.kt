package com.medalarm.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.medalarm.app.data.local.entity.RoutineDailyLogEntity
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface RoutineDailyLogDao {

    @Query("SELECT * FROM routine_daily_logs WHERE date = :date")
    fun observeForDate(date: LocalDate): Flow<List<RoutineDailyLogEntity>>

    @Query("SELECT * FROM routine_daily_logs WHERE date >= :start AND date <= :end")
    fun observeRange(start: LocalDate, end: LocalDate): Flow<List<RoutineDailyLogEntity>>

    @Query(
        "SELECT * FROM routine_daily_logs " +
            "WHERE medicationId = :medicationId AND date >= :start AND date <= :end"
    )
    fun observeRangeForMedication(
        medicationId: Long,
        start: LocalDate,
        end: LocalDate
    ): Flow<List<RoutineDailyLogEntity>>

    @Query("SELECT * FROM routine_daily_logs WHERE medicationId = :medicationId AND date = :date LIMIT 1")
    suspend fun get(medicationId: Long, date: LocalDate): RoutineDailyLogEntity?

    @Query("SELECT * FROM routine_daily_logs")
    suspend fun getAll(): List<RoutineDailyLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: RoutineDailyLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entities: List<RoutineDailyLogEntity>)
}
