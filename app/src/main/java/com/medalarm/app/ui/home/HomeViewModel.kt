package com.medalarm.app.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.medalarm.app.domain.model.DoseLog
import com.medalarm.app.domain.model.Medication
import com.medalarm.app.domain.model.SwipeAction
import com.medalarm.app.domain.repository.DoseLogRepository
import com.medalarm.app.domain.repository.MedicationRepository
import com.medalarm.app.domain.repository.RoutineDailyLogRepository
import com.medalarm.app.domain.repository.SettingsRepository
import com.medalarm.app.domain.usecase.AlarmRegistrar
import com.medalarm.app.domain.usecase.MarkDoseTakenUseCase
import com.medalarm.app.domain.usecase.PauseMedicationUseCase
import com.medalarm.app.domain.usecase.RevertDoseUseCase
import com.medalarm.app.domain.usecase.SkipDoseUseCase
import com.medalarm.app.domain.usecase.SnoozeDoseUseCase
import com.medalarm.app.domain.usecase.StreakCalculator
import com.medalarm.app.notification.NotificationHelper
import com.medalarm.app.permission.OemAutostartHelper
import com.medalarm.app.permission.SystemHealthChecker
import com.medalarm.app.permission.SystemHealthReport
import com.medalarm.app.ui.common.ItemFilter
import com.medalarm.app.widget.WidgetUpdater
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

data class HomeUiState(
    val selectedDate: LocalDate = LocalDate.now(),
    val filter: ItemFilter = ItemFilter.ALL,
    val medications: List<Medication> = emptyList(),
    val doses: List<DoseLog> = emptyList(),
    /** Active items matching [filter] that are temporarily paused on [selectedDate]. */
    val pausedMedicationsOnSelectedDate: List<Medication> = emptyList(),
    /** Quick-logged extra counts per routine id on [selectedDate]. */
    val routineExtraCounts: Map<Long, Int> = emptyMap(),
    val routineStreaks: Map<Long, Int> = emptyMap(),
    /** Completion ratios (0f..1f) for the last 7 days (oldest → today) under the current filter. */
    val last7DaysRatio: List<Float> = emptyList(),
    val hasMedications: Boolean = false,
    val hasRoutines: Boolean = false,
    val healthReport: SystemHealthReport? = null,
    val swipeRightAction: SwipeAction = SwipeAction.TAKEN,
    val swipeLeftAction: SwipeAction = SwipeAction.SNOOZE,
    val vacationModeActive: Boolean = false,
    val vacationUntilDate: LocalDate? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HomeViewModel @Inject constructor(
    medicationRepository: MedicationRepository,
    private val doseLogRepository: DoseLogRepository,
    private val routineDailyLogRepository: RoutineDailyLogRepository,
    private val settingsRepository: SettingsRepository,
    private val systemHealthChecker: SystemHealthChecker,
    private val oemAutostartHelper: OemAutostartHelper,
    private val markDoseTakenUseCase: MarkDoseTakenUseCase,
    private val skipDoseUseCase: SkipDoseUseCase,
    private val snoozeDoseUseCase: SnoozeDoseUseCase,
    private val revertDoseUseCase: RevertDoseUseCase,
    private val pauseMedicationUseCase: PauseMedicationUseCase,
    private val streakCalculator: StreakCalculator,
    private val alarmRegistrar: AlarmRegistrar,
    private val notificationHelper: NotificationHelper,
    private val widgetUpdater: WidgetUpdater
) : ViewModel() {

    private val _healthReport = MutableStateFlow<SystemHealthReport?>(null)
    private val _selectedDate = MutableStateFlow(LocalDate.now())
    private val _filter = MutableStateFlow(ItemFilter.ALL)

    private val streakLogsFlow = run {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val start = today.minusDays(STREAK_LOOKBACK_DAYS).atStartOfDay(zone).toInstant()
        val end = today.plusDays(1).atStartOfDay(zone).toInstant()
        doseLogRepository.observeRange(start, end)
    }

    private val recentRoutineExtrasFlow = run {
        val today = LocalDate.now()
        routineDailyLogRepository.observeRange(today.minusDays(STREAK_LOOKBACK_DAYS), today)
    }

    private val selectedDayExtrasFlow = _selectedDate.flatMapLatest { date ->
        routineDailyLogRepository.observeForDate(date)
    }

    val uiState: StateFlow<HomeUiState> = combine(
        combine(
            medicationRepository.observeActive(),
            _selectedDate.flatMapLatest { date ->
                val zone = ZoneId.systemDefault()
                val start = date.atStartOfDay(zone).toInstant()
                val end = date.plusDays(1).atStartOfDay(zone).toInstant()
                doseLogRepository.observeRange(start, end)
            },
            _selectedDate,
            _filter,
            streakLogsFlow
        ) { meds, doses, date, filter, recentLogs ->
            BaseHomeData(meds, doses, date, filter, recentLogs)
        },
        selectedDayExtrasFlow,
        recentRoutineExtrasFlow,
        _healthReport,
        settingsRepository.settings
    ) { base, selectedExtras, recentExtras, health, settings ->
        val meds = base.meds
        val doses = base.doses
        val date = base.date
        val filter = base.filter
        val recentLogs = base.recentLogs
        val byId = meds.associateBy { it.id }
        val filteredDoses = doses
            .filter { dose ->
                val med = byId[dose.medicationId] ?: return@filter false
                filter.matches(med.itemKind)
            }
            .sortedBy { it.scheduledAt }
        val routineIds = meds.filter { it.isRoutine }.map { it.id }.toSet()
        val dailyGoalsById = meds
            .filter { it.hasDailyGoal }
            .associate { it.id to it.dailyGoalTarget!! }
        val extrasByRoutine = recentExtras
            .groupBy { it.medicationId }
            .mapValues { (_, list) -> list.associate { it.date to it.extraCount } }
        val streaks = streakCalculator.computeCurrentStreaks(
            logs = recentLogs,
            routineIds = routineIds,
            dailyGoalsById = dailyGoalsById,
            extraCountsByRoutine = extrasByRoutine
        )
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val recentByDay = recentLogs
            .filter { log ->
                val med = byId[log.medicationId] ?: return@filter false
                filter.matches(med.itemKind)
            }
            .groupBy { it.scheduledAt.atZone(zone).toLocalDate() }
        val last7 = (6L downTo 0L).map { offset ->
            val dayLogs = recentByDay[today.minusDays(offset)].orEmpty()
            if (dayLogs.isEmpty()) 0f
            else dayLogs.count { it.status == com.medalarm.app.domain.model.DoseStatus.TAKEN }.toFloat() / dayLogs.size
        }
        val pausedOnDate = meds.filter {
            filter.matches(it.itemKind) && it.isTemporarilyPausedOn(date)
        }
        HomeUiState(
            selectedDate = date,
            filter = filter,
            medications = meds,
            doses = filteredDoses,
            pausedMedicationsOnSelectedDate = pausedOnDate,
            routineExtraCounts = selectedExtras,
            routineStreaks = streaks,
            last7DaysRatio = last7,
            hasMedications = meds.any { it.isMedication },
            hasRoutines = routineIds.isNotEmpty(),
            healthReport = health,
            swipeRightAction = settings.swipeRightAction,
            swipeLeftAction = settings.swipeLeftAction,
            vacationModeActive = settings.isVacationActiveOn(today),
            vacationUntilDate = settings.vacationUntilEpochDay?.let(LocalDate::ofEpochDay)
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), HomeUiState())

    fun setFilter(filter: ItemFilter) {
        _filter.value = filter
    }

    fun selectDate(date: LocalDate) {
        _selectedDate.value = date
    }

    fun jumpToToday() {
        _selectedDate.value = LocalDate.now()
    }

    fun shiftDay(delta: Int) {
        _selectedDate.update { it.plusDays(delta.toLong()) }
    }

    fun refreshHealth() {
        viewModelScope.launch {
            val settings = settingsRepository.get()
            val report = systemHealthChecker.check(
                settings,
                oemAutostartSupported = oemAutostartHelper.isAggressive()
            )
            _healthReport.update { report }
        }
    }

    // --- Manual dose actions (from the Home dose dialog) ---
    // These mirror the notification action handlers so manual marking and
    // notification marking behave identically.

    fun markTaken(doseLogId: Long) = viewModelScope.launch {
        alarmRegistrar.cancelAutoSnoozeCheck(doseLogId)
        notificationHelper.cancel(doseLogId)
        val result = markDoseTakenUseCase(doseLogId)
        if (result.crossedThreshold && result.medication != null) {
            notificationHelper.postLowStock(result.medication)
        }
        widgetUpdater.refresh()
    }

    fun skip(doseLogId: Long) = viewModelScope.launch {
        alarmRegistrar.cancelAutoSnoozeCheck(doseLogId)
        notificationHelper.cancel(doseLogId)
        skipDoseUseCase(doseLogId)
        widgetUpdater.refresh()
    }

    fun snooze(doseLogId: Long) = viewModelScope.launch {
        alarmRegistrar.cancelAutoSnoozeCheck(doseLogId)
        notificationHelper.cancel(doseLogId)
        snoozeDoseUseCase(doseLogId)
        widgetUpdater.refresh()
    }

    fun revert(doseLogId: Long) = viewModelScope.launch {
        revertDoseUseCase(doseLogId)
        widgetUpdater.refresh()
    }

    /** Adjusts the quick-logged daily goal counter (+1 / -1) for [medicationId] on the selected date. */
    fun adjustRoutineGoal(medicationId: Long, delta: Int) = viewModelScope.launch {
        routineDailyLogRepository.adjustExtraCount(medicationId, _selectedDate.value, delta)
    }

    fun disableVacationMode() = viewModelScope.launch {
        settingsRepository.setVacationMode(enabled = false, untilEpochDay = null)
    }

    fun pauseMedicationForDays(
        medicationId: Long,
        days: Int,
        activeDoseLogId: Long? = null
    ) = viewModelScope.launch {
        if (activeDoseLogId != null) {
            notificationHelper.cancel(activeDoseLogId)
        }
        pauseMedicationUseCase.pauseForDays(medicationId, days)
        widgetUpdater.refresh()
    }

    fun pauseMedicationIndefinitely(
        medicationId: Long,
        activeDoseLogId: Long? = null
    ) = viewModelScope.launch {
        if (activeDoseLogId != null) {
            notificationHelper.cancel(activeDoseLogId)
        }
        pauseMedicationUseCase.pauseIndefinitely(medicationId)
        widgetUpdater.refresh()
    }

    fun resumeMedication(medicationId: Long) = viewModelScope.launch {
        pauseMedicationUseCase.resume(medicationId)
        widgetUpdater.refresh()
    }

    /** Dispatches a configured swipe gesture to the matching dose action. */
    fun performSwipeAction(doseLogId: Long, action: SwipeAction) {
        when (action) {
            SwipeAction.TAKEN -> markTaken(doseLogId)
            SwipeAction.SNOOZE -> snooze(doseLogId)
            SwipeAction.SKIP -> skip(doseLogId)
            SwipeAction.NONE -> Unit
        }
    }

    private data class BaseHomeData(
        val meds: List<Medication>,
        val doses: List<DoseLog>,
        val date: LocalDate,
        val filter: ItemFilter,
        val recentLogs: List<DoseLog>
    )

    private companion object {
        const val STREAK_LOOKBACK_DAYS = 60L
    }
}
