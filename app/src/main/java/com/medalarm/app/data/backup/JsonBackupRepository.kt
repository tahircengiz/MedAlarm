package com.medalarm.app.data.backup

import android.content.Context
import android.net.Uri
import com.medalarm.app.BuildConfig
import com.medalarm.app.data.local.MedAlarmDatabase
import com.medalarm.app.data.local.dao.DailyHealthNoteDao
import com.medalarm.app.data.local.dao.DoseLogDao
import com.medalarm.app.data.local.dao.MedicationDao
import com.medalarm.app.data.local.dao.RoutineDailyLogDao
import com.medalarm.app.data.local.dao.ScheduleDao
import com.medalarm.app.data.local.entity.DailyHealthNoteEntity
import com.medalarm.app.data.local.entity.DoseLogEntity
import com.medalarm.app.data.local.entity.MedicationEntity
import com.medalarm.app.data.local.entity.RoutineDailyLogEntity
import com.medalarm.app.data.local.entity.ScheduleEntity
import com.medalarm.app.domain.repository.SettingsRepository
import androidx.room.withTransaction
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import timber.log.Timber
import java.time.Instant
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/**
 * One repository for both export and import of the user's full data set.
 * Pure file I/O happens off the main thread; DB writes use a single
 * Room transaction for atomicity.
 */
@Singleton
class JsonBackupRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val db: MedAlarmDatabase,
    private val medicationDao: MedicationDao,
    private val scheduleDao: ScheduleDao,
    private val doseLogDao: DoseLogDao,
    private val routineDailyLogDao: RoutineDailyLogDao,
    private val dailyHealthNoteDao: DailyHealthNoteDao,
    private val settingsRepository: SettingsRepository
) {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    enum class ImportMode { REPLACE, MERGE }

    suspend fun export(target: Uri): Result<Unit> = runCatching {
        withContext(Dispatchers.IO) {
            val meds = medicationDao.observeAll().first()
            val schedules = meds.flatMap { scheduleDao.getForMedication(it.id) }
            val now = Instant.now()
            val doseLogs = doseLogDao.observeRange(
                startInclusive = 0L,
                endExclusive = now.toEpochMilli() + ONE_YEAR_MILLIS
            ).first()
            val routineDailyLogs = routineDailyLogDao.getAll()
            val dailyHealthNotes = dailyHealthNoteDao.getAll()
            val settings = settingsRepository.get()

            val file = BackupFile(
                exportedAt = now.toString(),
                appVersion = BuildConfig.VERSION_NAME,
                medications = meds.map { it.toDto() },
                schedules = schedules.map { it.toDto() },
                doseLogs = doseLogs.map { it.toDto() },
                routineDailyLogs = routineDailyLogs.map { it.toDto() },
                dailyHealthNotes = dailyHealthNotes.map { it.toDto() },
                settings = SettingsDto(
                    language = settings.language.name,
                    themeMode = settings.themeMode.name,
                    useDynamicColor = settings.useDynamicColor,
                    ttsEnabled = settings.ttsEnabled,
                    defaultSnoozeMinutes = settings.defaultSnoozeMinutes,
                    maxSnoozeCount = settings.maxSnoozeCount,
                    vibrationEnabled = settings.vibrationEnabled,
                    notificationSoundUri = settings.notificationSoundUri,
                    defaultLowStockThreshold = settings.defaultLowStockThreshold,
                    swipeRightAction = settings.swipeRightAction.name,
                    swipeLeftAction = settings.swipeLeftAction.name,
                    largeTextMode = settings.largeTextMode,
                    quietHoursEnabled = settings.quietHoursEnabled,
                    quietHoursStartMinute = settings.quietHoursStartMinute,
                    quietHoursEndMinute = settings.quietHoursEndMinute,
                    vacationModeEnabled = settings.vacationModeEnabled,
                    vacationUntilEpochDay = settings.vacationUntilEpochDay
                )
            )

            val bytes = json.encodeToString(BackupFile.serializer(), file).toByteArray(Charsets.UTF_8)
            context.contentResolver.openOutputStream(target, "w")?.use { stream ->
                stream.write(bytes)
                stream.flush()
            } ?: error("Could not open output stream for $target")
        }
    }.onFailure { Timber.e(it, "Backup export failed") }

    suspend fun import(source: Uri, mode: ImportMode): Result<Unit> = runCatching {
        withContext(Dispatchers.IO) {
            val text = context.contentResolver.openInputStream(source)?.use {
                it.readBytes().toString(Charsets.UTF_8)
            } ?: error("Could not read $source")

            val file = json.decodeFromString(BackupFile.serializer(), text)
            require(file.version == BackupFile.SCHEMA_VERSION) {
                "Unsupported backup version ${file.version}"
            }

            db.withTransaction {
                if (mode == ImportMode.REPLACE) {
                    db.clearAllTables()
                }
                file.medications.forEach { medicationDao.insert(it.toEntity()) }
                file.schedules.forEach { scheduleDao.insert(it.toEntity()) }
                doseLogDao.insertAll(file.doseLogs.map { it.toEntity() })
                if (file.routineDailyLogs.isNotEmpty()) {
                    routineDailyLogDao.insertAll(file.routineDailyLogs.map { it.toEntity() })
                }
                if (file.dailyHealthNotes.isNotEmpty()) {
                    dailyHealthNoteDao.insertAll(file.dailyHealthNotes.map { it.toEntity() })
                }
                Unit
            }
        }
    }.onFailure { Timber.e(it, "Backup import failed") }

    private companion object {
        // ~1 year window covers the realistic export horizon for personal data.
        val ONE_YEAR_MILLIS = 365L * 24 * 60 * 60 * 1000
    }
}

// ---------- Entity ↔ DTO mappers ----------

private fun MedicationEntity.toDto() = MedicationDto(
    id = id,
    name = name,
    itemKind = itemKind,
    unit = unit,
    dosageAmount = dosageAmount,
    notes = notes,
    colorHex = colorHex,
    iconKey = iconKey,
    photoPath = photoPath,
    startDate = startDate.toString(),
    endDate = endDate?.toString(),
    stockAmount = stockAmount,
    stockThreshold = stockThreshold,
    lowStockNotified = lowStockNotified,
    isActive = isActive,
    dailyGoalTarget = dailyGoalTarget,
    dailyGoalUnit = dailyGoalUnit,
    soundKey = soundKey,
    pausedUntil = pausedUntil?.toString(),
    isAsNeeded = isAsNeeded,
    minIntervalHours = minIntervalHours,
    tempDosageAmount = tempDosageAmount,
    tempDosageUntil = tempDosageUntil?.toString(),
    spacingMedicationId = spacingMedicationId,
    spacingHours = spacingHours,
    createdAt = createdAt.toString(),
    updatedAt = updatedAt.toString()
)

private fun MedicationDto.toEntity() = MedicationEntity(
    id = id,
    name = name,
    itemKind = itemKind,
    unit = unit,
    dosageAmount = dosageAmount,
    notes = notes,
    colorHex = colorHex,
    iconKey = iconKey,
    photoPath = photoPath,
    startDate = LocalDate.parse(startDate),
    endDate = endDate?.let(LocalDate::parse),
    stockAmount = stockAmount,
    stockThreshold = stockThreshold,
    lowStockNotified = lowStockNotified,
    isActive = isActive,
    dailyGoalTarget = dailyGoalTarget,
    dailyGoalUnit = dailyGoalUnit,
    soundKey = soundKey,
    pausedUntil = pausedUntil?.let(LocalDate::parse),
    isAsNeeded = isAsNeeded,
    minIntervalHours = minIntervalHours,
    tempDosageAmount = tempDosageAmount,
    tempDosageUntil = tempDosageUntil?.let(LocalDate::parse),
    spacingMedicationId = spacingMedicationId,
    spacingHours = spacingHours,
    createdAt = Instant.parse(createdAt),
    updatedAt = Instant.parse(updatedAt)
)

private fun DailyHealthNoteEntity.toDto() = DailyHealthNoteDto(
    date = date.toString(),
    content = content,
    updatedAt = updatedAt.toString()
)

private fun DailyHealthNoteDto.toEntity() = DailyHealthNoteEntity(
    date = LocalDate.parse(date),
    content = content,
    updatedAt = Instant.parse(updatedAt)
)

private fun RoutineDailyLogEntity.toDto() = RoutineDailyLogDto(
    medicationId = medicationId,
    date = date.toString(),
    extraCount = extraCount,
    updatedAt = updatedAt.toString()
)

private fun RoutineDailyLogDto.toEntity() = RoutineDailyLogEntity(
    medicationId = medicationId,
    date = LocalDate.parse(date),
    extraCount = extraCount,
    updatedAt = Instant.parse(updatedAt)
)

private fun ScheduleEntity.toDto() = ScheduleDto(
    id = id,
    medicationId = medicationId,
    type = type,
    times = times,
    intervalHours = intervalHours,
    intervalStartTime = intervalStartTime,
    intervalEndTime = intervalEndTime,
    daysOfWeekBitmask = daysOfWeekBitmask,
    mealRelation = mealRelation
)

private fun ScheduleDto.toEntity() = ScheduleEntity(
    id = id,
    medicationId = medicationId,
    type = type,
    times = times,
    intervalHours = intervalHours,
    intervalStartTime = intervalStartTime,
    intervalEndTime = intervalEndTime,
    daysOfWeekBitmask = daysOfWeekBitmask,
    mealRelation = mealRelation
)

private fun DoseLogEntity.toDto() = DoseLogDto(
    id = id,
    medicationId = medicationId,
    scheduleId = scheduleId,
    scheduledAt = scheduledAt.toString(),
    status = status,
    actionAt = actionAt?.toString(),
    snoozeCount = snoozeCount,
    snoozeUntil = snoozeUntil?.toString(),
    dosageAmountSnapshot = dosageAmountSnapshot,
    unitSnapshot = unitSnapshot,
    note = note
)

private fun DoseLogDto.toEntity() = DoseLogEntity(
    id = id,
    medicationId = medicationId,
    scheduleId = scheduleId,
    scheduledAt = Instant.parse(scheduledAt),
    status = status,
    actionAt = actionAt?.let(Instant::parse),
    snoozeCount = snoozeCount,
    snoozeUntil = snoozeUntil?.let(Instant::parse),
    dosageAmountSnapshot = dosageAmountSnapshot,
    unitSnapshot = unitSnapshot,
    note = note
)
