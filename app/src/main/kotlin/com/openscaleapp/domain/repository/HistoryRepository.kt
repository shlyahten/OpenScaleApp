package com.openscaleapp.domain.repository

import com.openscaleapp.domain.model.WeighInRecord
import kotlinx.collections.immutable.ImmutableList
import kotlinx.coroutines.flow.StateFlow

interface HistoryRepository {
    val history: StateFlow<ImmutableList<WeighInRecord>>
    suspend fun saveRecord(record: WeighInRecord)
    suspend fun deleteRecord(id: String)
    suspend fun clearHistory()
}
