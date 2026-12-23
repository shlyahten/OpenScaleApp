package com.openscaleapp.ui.history

import androidx.compose.runtime.Immutable
import com.openscaleapp.domain.model.UserProfile
import com.openscaleapp.domain.model.WeighInRecord
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf

enum class HistoryFilter {
    ALL,
    BIOIMPEDANCE,
    WEIGHT_ONLY
}

@Immutable
data class HistoryUiState(
    val records: ImmutableList<WeighInRecord> = persistentListOf(),
    val weightDeltasKg: ImmutableMap<String, Float> = persistentMapOf(),
    val userProfile: UserProfile = UserProfile(),
    val totalCount: Int = 0,
    val searchQuery: String = "",
    val selectedFilter: HistoryFilter = HistoryFilter.ALL
)
