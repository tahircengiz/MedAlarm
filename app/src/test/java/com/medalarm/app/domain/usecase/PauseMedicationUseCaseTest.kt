package com.medalarm.app.domain.usecase

import com.google.common.truth.Truth.assertThat
import com.medalarm.app.domain.model.DoseLog
import com.medalarm.app.domain.model.DoseStatus
import com.medalarm.app.domain.model.ItemKind
import com.medalarm.app.domain.model.Medication
import com.medalarm.app.domain.model.MedicationUnit
import com.medalarm.app.domain.model.Schedule
import com.medalarm.app.domain.model.ScheduleType
import com.medalarm.app.domain.repository.DoseLogRepository
import com.medalarm.app.domain.repository.MedicationRepository
import com.medalarm.app.domain.repository.StockAdjustResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class PauseMedicationUseCaseTest {

    private val zone = ZoneId.systemDefault()
    private val today = LocalDate.of(2026, 12, 17)
    private val now = today.atTime(11, 15).atZone(zone).toInstant()

    private fun med(id: Long = 1L) = Medication(
        id = id,
        name = "Forziga",
        itemKind = ItemKind.MEDICATION,
        unit = MedicationUnit.TABLET,
        dosageAmount = 1f,
        startDate = today.minusDays(10),
        createdAt = now,
        updatedAt = now
    )

    private fun schedule(medId: Long = 1L) = Schedule(
        id = 10L,
        medicationId = medId,
        type = ScheduleType.DAILY_TIMES,
        times = listOf(LocalTime.of(9, 0), LocalTime.of(21, 0))
    )

    @Test
    fun `pauseForDays clears today and paused days pending doses while keeping TAKEN and arming resume day`() = runTest {
        val medRepo = PauseFakeMedRepo(med(), listOf(schedule()))
        val doseRepo = PauseFakeDoseRepo()
        val alarm = RecordingAlarmRegistrar()
        val generator = GenerateUpcomingDosesUseCase(medRepo, doseRepo, ScheduleCalculator(), alarm)
        val useCase = PauseMedicationUseCase(medRepo, doseRepo, generator, alarm)

        // Seed: yesterday TAKEN, today 09:00 PENDING (overdue), today 21:00 PENDING, tomorrow 09:00 PENDING
        doseRepo.insert(
            DoseLog(
                medicationId = 1L,
                scheduleId = 10L,
                scheduledAt = today.minusDays(1).atTime(9, 0).atZone(zone).toInstant(),
                status = DoseStatus.TAKEN,
                dosageAmountSnapshot = 1f,
                unitSnapshot = MedicationUnit.TABLET
            )
        )
        doseRepo.insert(
            DoseLog(
                medicationId = 1L,
                scheduleId = 10L,
                scheduledAt = today.atTime(9, 0).atZone(zone).toInstant(),
                status = DoseStatus.PENDING,
                dosageAmountSnapshot = 1f,
                unitSnapshot = MedicationUnit.TABLET
            )
        )
        doseRepo.insert(
            DoseLog(
                medicationId = 1L,
                scheduleId = 10L,
                scheduledAt = today.atTime(21, 0).atZone(zone).toInstant(),
                status = DoseStatus.PENDING,
                dosageAmountSnapshot = 1f,
                unitSnapshot = MedicationUnit.TABLET
            )
        )
        doseRepo.insert(
            DoseLog(
                medicationId = 1L,
                scheduleId = 10L,
                scheduledAt = today.plusDays(1).atTime(9, 0).atZone(zone).toInstant(),
                status = DoseStatus.PENDING,
                dosageAmountSnapshot = 1f,
                unitSnapshot = MedicationUnit.TABLET
            )
        )

        // Pause Forziga for 5 days (Dec 17..Dec 21 inclusive; auto-resumes Dec 22)
        val until = useCase.pauseForDays(1L, days = 5, today = today, now = now, zone = zone)
        assertThat(until).isEqualTo(LocalDate.of(2026, 12, 21))
        assertThat(medRepo.stored?.isActive).isTrue()
        assertThat(medRepo.stored?.pausedUntil).isEqualTo(LocalDate.of(2026, 12, 21))

        // History preserved (yesterday TAKEN still there)
        assertThat(doseRepo.store.count { it.status == DoseStatus.TAKEN }).isEqualTo(1)

        // ZERO pending doses on paused days Dec 17..Dec 21
        val pendingDates = doseRepo.store
            .filter { it.status == DoseStatus.PENDING }
            .map { it.scheduledAt.atZone(zone).toLocalDate() }
        assertThat(pendingDates).isNotEmpty()
        assertThat(pendingDates.min()).isEqualTo(LocalDate.of(2026, 12, 22))

        // Alarm armed for the very first dose on resume day (Dec 22 09:00)
        val lastArmed = alarm.scheduled.last()
        assertThat(lastArmed.second.atZone(zone).toLocalDate()).isEqualTo(LocalDate.of(2026, 12, 22))
        assertThat(lastArmed.second.atZone(zone).toLocalTime()).isEqualTo(LocalTime.of(9, 0))
    }

    @Test
    fun `pauseForDays longer than default 14 day window still arms resume day alarm`() = runTest {
        val medRepo = PauseFakeMedRepo(med(), listOf(schedule()))
        val doseRepo = PauseFakeDoseRepo()
        val alarm = RecordingAlarmRegistrar()
        val generator = GenerateUpcomingDosesUseCase(medRepo, doseRepo, ScheduleCalculator(), alarm)
        val useCase = PauseMedicationUseCase(medRepo, doseRepo, generator, alarm)

        val until = useCase.pauseForDays(1L, days = 20, today = today, now = now, zone = zone)
        val expectedResume = today.plusDays(20)
        assertThat(until).isEqualTo(today.plusDays(19))

        val pendingDates = doseRepo.store
            .filter { it.status == DoseStatus.PENDING }
            .map { it.scheduledAt.atZone(zone).toLocalDate() }
        assertThat(pendingDates).isNotEmpty()
        assertThat(pendingDates.min()).isEqualTo(expectedResume)
        assertThat(alarm.scheduled.last().second.atZone(zone).toLocalDate()).isEqualTo(expectedResume)
    }

    @Test
    fun `resume clears pausedUntil and immediately regenerates upcoming doses`() = runTest {
        val medRepo = PauseFakeMedRepo(med(), listOf(schedule()))
        val doseRepo = PauseFakeDoseRepo()
        val alarm = RecordingAlarmRegistrar()
        val generator = GenerateUpcomingDosesUseCase(medRepo, doseRepo, ScheduleCalculator(), alarm)
        val useCase = PauseMedicationUseCase(medRepo, doseRepo, generator, alarm)

        useCase.pauseForDays(1L, days = 5, today = today, now = now, zone = zone)
        useCase.resume(1L, now = now)

        assertThat(medRepo.stored?.pausedUntil).isNull()
        assertThat(medRepo.stored?.isActive).isTrue()
        val earliestPending = doseRepo.store
            .filter { it.status == DoseStatus.PENDING }
            .minBy { it.scheduledAt }
        assertThat(earliestPending.scheduledAt.atZone(zone).toLocalDate()).isEqualTo(today)
        assertThat(earliestPending.scheduledAt.atZone(zone).toLocalTime()).isEqualTo(LocalTime.of(21, 0))
    }
}

private class RecordingAlarmRegistrar : AlarmRegistrar {
    val scheduled = mutableListOf<Pair<Long, Instant>>()
    val cancelled = mutableListOf<Long>()
    override fun scheduleExact(doseLogId: Long, triggerAt: Instant) {
        scheduled += doseLogId to triggerAt
    }
    override fun cancel(doseLogId: Long) { cancelled += doseLogId }
    override fun scheduleAutoSnoozeCheck(doseLogId: Long, fireAt: Instant) = Unit
    override fun cancelAutoSnoozeCheck(doseLogId: Long) = Unit
}

private class PauseFakeMedRepo(
    var stored: Medication?,
    private val schedules: List<Schedule>
) : MedicationRepository {
    override suspend fun get(id: Long): Medication? = stored?.takeIf { it.id == id }
    override suspend fun update(medication: Medication) { stored = medication }
    override suspend fun getSchedules(medicationId: Long): List<Schedule> = schedules
    override fun observeActive(): Flow<List<Medication>> = nyi()
    override fun observeAll(): Flow<List<Medication>> = nyi()
    override fun observe(id: Long): Flow<Medication?> = nyi()
    override suspend fun add(medication: Medication, schedules: List<Schedule>) = nyi()
    override suspend fun softDelete(id: Long) = nyi()
    override suspend fun adjustStock(id: Long, amount: Float): StockAdjustResult = nyi()
    override suspend fun addStock(id: Long, amount: Float) = nyi()
    override suspend fun setStock(id: Long, amount: Float) = nyi()
    override suspend fun markLowStockNotified(id: Long) = nyi()
    override fun observeSchedules(medicationId: Long): Flow<List<Schedule>> = nyi()
    override suspend fun addSchedule(schedule: Schedule) = nyi()
    override suspend fun updateSchedule(schedule: Schedule) = nyi()
    override suspend fun deleteSchedule(scheduleId: Long) = nyi()
    override suspend fun getAllSchedulesForActiveMedications() = nyi()
    private fun nyi(): Nothing = throw NotImplementedError()
}

private class PauseFakeDoseRepo : DoseLogRepository {
    val store = mutableListOf<DoseLog>()
    private var nextId = 1L
    override suspend fun insert(log: DoseLog): Long {
        val id = nextId++
        store += log.copy(id = id)
        return id
    }
    override suspend fun findNextPending(medicationId: Long, scheduleId: Long, after: Instant): DoseLog? =
        store.filter {
            it.medicationId == medicationId && it.scheduleId == scheduleId &&
                it.status == DoseStatus.PENDING && it.scheduledAt.isAfter(after)
        }.minByOrNull { it.scheduledAt }
    override suspend fun findAtSlot(medicationId: Long, scheduleId: Long, scheduledAt: Instant): DoseLog? =
        store.firstOrNull {
            it.medicationId == medicationId && it.scheduleId == scheduleId && it.scheduledAt == scheduledAt
        }
    override suspend fun getFuturePending(medicationId: Long, after: Instant): List<DoseLog> =
        store.filter {
            it.medicationId == medicationId && it.status == DoseStatus.PENDING && it.scheduledAt.isAfter(after)
        }
    override suspend fun deleteFuturePending(medicationId: Long, after: Instant) {
        store.removeAll {
            it.medicationId == medicationId && it.status == DoseStatus.PENDING && it.scheduledAt.isAfter(after)
        }
    }
    override suspend fun getActionableFrom(medicationId: Long, fromInclusive: Instant): List<DoseLog> =
        store.filter {
            it.medicationId == medicationId &&
                (it.status == DoseStatus.PENDING || it.status == DoseStatus.SNOOZED) &&
                !it.scheduledAt.isBefore(fromInclusive)
        }
    override suspend fun deleteActionableFrom(medicationId: Long, fromInclusive: Instant) {
        store.removeAll {
            it.medicationId == medicationId &&
                (it.status == DoseStatus.PENDING || it.status == DoseStatus.SNOOZED) &&
                !it.scheduledAt.isBefore(fromInclusive)
        }
    }
    override suspend fun get(id: Long) = nyi()
    override fun observe(id: Long): Flow<DoseLog?> = nyi()
    override fun observeRange(startInclusive: Instant, endExclusive: Instant) = nyi()
    override fun observeRangeForMedication(medicationId: Long, startInclusive: Instant, endExclusive: Instant) = nyi()
    override suspend fun insertAll(logs: List<DoseLog>) = nyi()
    override suspend fun findOverduePending(now: Instant) = nyi()
    override suspend fun markTaken(id: Long, at: Instant) = nyi()
    override suspend fun markSkipped(id: Long, at: Instant) = nyi()
    override suspend fun snooze(id: Long, until: Instant, at: Instant) = nyi()
    override suspend fun revertToPending(id: Long) = nyi()
    override suspend fun markOverdueAsMissed(threshold: Instant) = nyi()
    override suspend fun getAll() = nyi()
    override suspend fun deleteByIds(ids: List<Long>) = nyi()
    override suspend fun reschedule(id: Long, newScheduledAt: Instant) = nyi()
    override suspend fun updateNote(id: Long, note: String?) = nyi()
    override suspend fun findTakenSince(since: Instant) = nyi()
    private fun nyi(): Nothing = throw NotImplementedError()
}
