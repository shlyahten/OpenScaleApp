package com.openscaleapp.ui.history

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.openscaleapp.domain.model.WeighInRecord
import com.openscaleapp.domain.repository.HistoryRepository
import com.openscaleapp.domain.repository.ProfileRepository
import com.openscaleapp.domain.usecase.BodyCompositionCalculator
import com.openscaleapp.domain.usecase.CalculateWeightDeltaUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import javax.inject.Inject
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableMap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@HiltViewModel
class HistoryViewModel @Inject constructor(
    private val historyRepository: HistoryRepository,
    profileRepository: ProfileRepository
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val selectedFilter = MutableStateFlow(HistoryFilter.ALL)

    val uiState: StateFlow<HistoryUiState> = combine(
        historyRepository.history,
        profileRepository.userProfile,
        searchQuery,
        selectedFilter
    ) { allRecords, profile, query, filter ->
        val recalculated = allRecords.map { record ->
            record.copy(
                bodyComposition = BodyCompositionCalculator.calculate(record.toScaleMeasurement(), profile)
            )
        }
        val deltaMap = CalculateWeightDeltaUseCase.calculateDeltaMap(recalculated)
        val filtered = recalculated.filter { record ->
            val matchesFilter = when (filter) {
                HistoryFilter.ALL -> true
                HistoryFilter.BIOIMPEDANCE -> record.impedanceOhm > 0f
                HistoryFilter.WEIGHT_ONLY -> record.impedanceOhm <= 0f
            }
            val matchesQuery = query.isBlank() || recordMatchesQuery(record, query.trim())
            matchesFilter && matchesQuery
        }

        HistoryUiState(
            records = filtered.toImmutableList(),
            weightDeltasKg = deltaMap.toImmutableMap(),
            userProfile = profile,
            totalCount = allRecords.size,
            searchQuery = query,
            selectedFilter = filter
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HistoryUiState(
            records = historyRepository.history.value,
            weightDeltasKg = CalculateWeightDeltaUseCase
                .calculateDeltaMap(historyRepository.history.value)
                .toImmutableMap(),
            userProfile = profileRepository.userProfile.value,
            totalCount = historyRepository.history.value.size
        )
    )

    fun onSearchQueryChange(newQuery: String) {
        searchQuery.value = newQuery
    }

    fun onFilterChange(filter: HistoryFilter) {
        selectedFilter.value = filter
    }

    fun deleteRecord(id: String) {
        viewModelScope.launch {
            historyRepository.deleteRecord(id)
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            historyRepository.clearHistory()
        }
    }

    private fun recordMatchesQuery(record: WeighInRecord, query: String): Boolean {
        val lowerQuery = query.lowercase(Locale.getDefault())
        val weightStr = String.format(Locale.US, "%.2f", record.displayWeight)
        val dateStr = SimpleDateFormat("d MMMM yyyy HH:mm", Locale.getDefault())
            .format(Date(record.timestampMs))
            .lowercase(Locale.getDefault())
        return weightStr.contains(lowerQuery) ||
            record.unit.name.lowercase(Locale.US).contains(lowerQuery) ||
            dateStr.contains(lowerQuery) ||
            record.macAddress.lowercase(Locale.US).contains(lowerQuery)
    }
}
