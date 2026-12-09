package com.medalarm.app.ui.medication

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.medalarm.app.domain.model.Medication
import com.medalarm.app.domain.repository.MedicationRepository
import com.medalarm.app.ui.common.ItemFilter
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class MedicationListUiState(
    val filter: ItemFilter = ItemFilter.ALL,
    val active: List<Medication> = emptyList(),
    val inactive: List<Medication> = emptyList()
)

@HiltViewModel
class MedicationListViewModel @Inject constructor(
    medicationRepository: MedicationRepository
) : ViewModel() {

    private val _filter = MutableStateFlow(ItemFilter.ALL)

    val uiState: StateFlow<MedicationListUiState> = combine(
        medicationRepository.observeAll(),
        _filter
    ) { all, filter ->
        val matching = all.filter { filter.matches(it.itemKind) }
        MedicationListUiState(
            filter = filter,
            active = matching.filter { it.isActive }.sortedBy { it.name.lowercase() },
            inactive = matching.filter { !it.isActive }.sortedBy { it.name.lowercase() }
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), MedicationListUiState())

    fun setFilter(filter: ItemFilter) {
        _filter.value = filter
    }
}
