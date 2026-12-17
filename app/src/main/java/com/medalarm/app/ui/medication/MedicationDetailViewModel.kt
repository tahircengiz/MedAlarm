package com.medalarm.app.ui.medication

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.medalarm.app.data.image.MedicationPhotoStore
import com.medalarm.app.domain.model.DoseStatus
import com.medalarm.app.domain.model.Medication
import com.medalarm.app.domain.model.Schedule
import com.medalarm.app.domain.repository.DoseLogRepository
import com.medalarm.app.domain.repository.MedicationRepository
import com.medalarm.app.domain.repository.RoutineDailyLogRepository
import com.medalarm.app.domain.usecase.AlarmRegistrar
import com.medalarm.app.domain.usecase.GenerateUpcomingDosesUseCase
import com.medalarm.app.domain.usecase.PauseMedicationUseCase
import com.medalarm.app.domain.usecase.StockEstimator
import com.medalarm.app.domain.usecase.StockRunoutEstimate
import com.medalarm.app.domain.usecase.StreakCalculator
import com.medalarm.app.domain.usecase.StreakSummary
import com.medalarm.app.domain.usecase.TempDosageUseCase
import com.medalarm.app.ui.navigation.Routes
import com.medalarm.app.widget.WidgetUpdater
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

data class MedicationDetailUiState(
    val medication: Medication? = null,
    val schedules: List<Schedule> = emptyList(),
    val streak: StreakSummary? = null,
    /** Today's scheduled TAKEN count + quick-logged extra count for goal-enabled routines. */
    val todayTakenCount: Int = 0,
    val todayExtraCount: Int = 0,
    val stockEstimate: StockRunoutEstimate? = null,
    val isLoading: Boolean = true
)

@HiltViewModel
class MedicationDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val medicationRepository: MedicationRepository,
    private val doseLogRepository: DoseLogRepository,
    private val routineDailyLogRepository: RoutineDailyLogRepository,
    private val generateUpcomingDosesUseCase: GenerateUpcomingDosesUseCase,
    private val pauseMedicationUseCase: PauseMedicationUseCase,
    private val tempDosageUseCase: TempDosageUseCase,
    private val streakCalculator: StreakCalculator,
    private val alarmRegistrar: AlarmRegistrar,
    private val photoStore: MedicationPhotoStore,
    private val widgetUpdater: WidgetUpdater
) : ViewModel() {

    private val medicationId: Long =
        savedStateHandle.get<String>(Routes.MEDICATION_ID_KEY)?.toLongOrNull() ?: -1L

    private val recentLogsFlow = run {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val start = today.minusDays(STREAK_LOOKBACK_DAYS).atStartOfDay(zone).toInstant()
        val end = today.plusDays(1).atStartOfDay(zone).toInstant()
        doseLogRepository.observeRangeForMedication(medicationId, start, end)
    }

    private val recentExtrasFlow = run {
        val today = LocalDate.now()
        routineDailyLogRepository.observeRangeForMedication(
            medicationId,
            today.minusDays(STREAK_LOOKBACK_DAYS),
            today
        )
    }

    val uiState: StateFlow<MedicationDetailUiState> = combine(
        medicationRepository.observe(medicationId),
        medicationRepository.observeSchedules(medicationId),
        recentLogsFlow,
        recentExtrasFlow
    ) { med, schedules, recentLogs, recentExtras ->
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val extrasByDate = recentExtras.associate { it.date to it.extraCount }
        val todayTaken = recentLogs.count {
            it.status == DoseStatus.TAKEN && it.scheduledAt.atZone(zone).toLocalDate() == today
        }
        val todayExtra = extrasByDate[today] ?: 0
        val streak = if (med?.isRoutine == true) {
            streakCalculator.compute(
                logs = recentLogs,
                today = today,
                zone = zone,
                dailyGoalTarget = med.dailyGoalTarget,
                extraCountsByDate = extrasByDate
            )
        } else {
            null
        }
        MedicationDetailUiState(
            medication = med,
            schedules = schedules,
            streak = streak,
            todayTakenCount = todayTaken,
            todayExtraCount = todayExtra,
            stockEstimate = med?.let { StockEstimator.estimate(it, schedules, today) },
            isLoading = false
        )
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        MedicationDetailUiState()
    )

    fun pauseForDays(days: Int, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            pauseMedicationUseCase.pauseForDays(medicationId, days)
            widgetUpdater.refresh()
            onDone()
        }
    }

    fun pauseIndefinitely(onDone: () -> Unit = {}) {
        viewModelScope.launch {
            pauseMedicationUseCase.pauseIndefinitely(medicationId)
            widgetUpdater.refresh()
            onDone()
        }
    }

    fun resume(onDone: () -> Unit = {}) {
        viewModelScope.launch {
            pauseMedicationUseCase.resume(medicationId)
            widgetUpdater.refresh()
            onDone()
        }
    }

    fun setTempDosage(amount: Float, days: Int) {
        viewModelScope.launch {
            tempDosageUseCase.setTempDosage(medicationId, amount, days)
            widgetUpdater.refresh()
        }
    }

    fun clearTempDosage() {
        viewModelScope.launch {
            tempDosageUseCase.clearTempDosage(medicationId)
            widgetUpdater.refresh()
        }
    }

    /** Clears the box photo: unlink from the medication first, then delete the file. */
    fun deletePhoto() {
        viewModelScope.launch {
            val current = medicationRepository.get(medicationId) ?: return@launch
            val path = current.photoPath ?: return@launch
            medicationRepository.update(current.copy(photoPath = null, updatedAt = Instant.now()))
            photoStore.deleteQuietly(path)
        }
    }

    fun addStock(amount: Float) {
        if (amount <= 0f) return
        viewModelScope.launch {
            medicationRepository.addStock(medicationId, amount)
        }
    }

    /** Sets the stock to an exact value (manual correction). */
    fun setStock(amount: Float) {
        if (amount < 0f) return
        viewModelScope.launch {
            medicationRepository.setStock(medicationId, amount)
        }
    }

    fun adjustTodayGoal(delta: Int) {
        viewModelScope.launch {
            routineDailyLogRepository.adjustExtraCount(medicationId, LocalDate.now(), delta)
        }
    }

    fun delete(onDone: () -> Unit) {
        viewModelScope.launch {
            val now = Instant.now()
            // Cancel every future alarm, then drop the rows so a deleted med leaves
            // nothing scheduled. Past/acted doses remain for history.
            doseLogRepository.getFuturePending(medicationId, after = now).forEach {
                alarmRegistrar.cancel(it.id)
            }
            doseLogRepository.deleteFuturePending(medicationId, after = now)
            medicationRepository.softDelete(medicationId)
            widgetUpdater.refresh()
            onDone()
        }
    }

    private companion object {
        const val STREAK_LOOKBACK_DAYS = 90L
    }
}
