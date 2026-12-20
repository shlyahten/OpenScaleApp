package com.openscaleapp.data.repository

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.openscaleapp.data.local.WeighInRecordJsonSerializer
import com.openscaleapp.di.ApplicationScope
import com.openscaleapp.domain.model.WeighInRecord
import com.openscaleapp.domain.repository.HistoryRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.serialization.json.Json

private val Context.historyDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "weigh_in_history",
    produceMigrations = { context ->
        listOf(
            SharedPreferencesMigration(
                context = context,
                sharedPreferencesName = LEGACY_HISTORY_PREFS,
                keysToMigrate = setOf(KEY_HISTORY_NAME)
            )
        )
    }
)

private const val LEGACY_HISTORY_PREFS = "chipsea_weigh_in_history"
private const val KEY_HISTORY_NAME = "history_records_json"

@Singleton
class DataStoreHistoryRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
    @param:ApplicationScope private val applicationScope: CoroutineScope,
    private val json: Json
) : HistoryRepository {

    private val dataStore = context.historyDataStore

    override val history: StateFlow<ImmutableList<WeighInRecord>> = dataStore.data
        .catch { emit(emptyPreferences()) }
        .map { prefs ->
            val rawJson = prefs[KEY_HISTORY] ?: return@map persistentListOf()
            runCatching {
                WeighInRecordJsonSerializer.decodeList(rawJson, json).toImmutableList()
            }.getOrElse { error ->
                Log.e("DataStoreHistoryRepo", "Failed to parse history JSON", error)
                persistentListOf()
            }
        }
        .stateIn(
            scope = applicationScope,
            started = SharingStarted.Eagerly,
            initialValue = persistentListOf()
        )

    override suspend fun saveRecord(record: WeighInRecord) {
        dataStore.edit { prefs ->
            val current = decodeSafe(prefs[KEY_HISTORY]).toMutableList()
            current.removeAll { it.id == record.id }
            current.add(0, record)
            val sorted = current.sortedByDescending { it.timestampMs }
            prefs[KEY_HISTORY] = WeighInRecordJsonSerializer.encodeList(sorted, json)
        }
    }

    override suspend fun deleteRecord(id: String) {
        dataStore.edit { prefs ->
            val current = decodeSafe(prefs[KEY_HISTORY]).filterNot { it.id == id }
            prefs[KEY_HISTORY] = WeighInRecordJsonSerializer.encodeList(current, json)
        }
    }

    override suspend fun clearHistory() {
        dataStore.edit { prefs ->
            prefs[KEY_HISTORY] = WeighInRecordJsonSerializer.encodeList(emptyList(), json)
        }
    }

    private fun decodeSafe(rawJson: String?): List<WeighInRecord> {
        if (rawJson.isNullOrBlank()) return emptyList()
        return runCatching {
            WeighInRecordJsonSerializer.decodeList(rawJson, json)
        }.getOrDefault(emptyList())
    }

    companion object {
        private val KEY_HISTORY = stringPreferencesKey(KEY_HISTORY_NAME)
    }
}
