package com.medalarm.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import java.time.Instant
import java.time.LocalDate

@Entity(
    tableName = "routine_daily_logs",
    primaryKeys = ["medicationId", "date"],
    foreignKeys = [
        ForeignKey(
            entity = MedicationEntity::class,
            parentColumns = ["id"],
            childColumns = ["medicationId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("medicationId"),
        Index("date")
    ]
)
data class RoutineDailyLogEntity(
    val medicationId: Long,
    val date: LocalDate,
    val extraCount: Int,
    val updatedAt: Instant
)
