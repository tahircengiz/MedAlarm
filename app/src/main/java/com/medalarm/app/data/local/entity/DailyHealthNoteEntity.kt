package com.medalarm.app.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.Instant
import java.time.LocalDate

@Entity(tableName = "daily_health_notes")
data class DailyHealthNoteEntity(
    @PrimaryKey val date: LocalDate,
    val content: String,
    val updatedAt: Instant
)
