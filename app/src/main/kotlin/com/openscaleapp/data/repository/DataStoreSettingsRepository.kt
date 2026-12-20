package com.openscaleapp.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.openscaleapp.di.ApplicationScope
import com.openscaleapp.domain.model.AppLanguage
import com.openscaleapp.domain.model.AppSettings
import com.openscaleapp.domain.model.AppTheme
import com.openscaleapp.domain.repository.SettingsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "app_settings",
    produceMigrations = { context ->
        listOf(
            SharedPreferencesMigration(
                context = context,
                sharedPreferencesName = LEGACY_SETTINGS_PREFS,
                keysToMigrate = setOf(KEY_THEME_NAME, KEY_LANGUAGE_NAME, KEY_DYNAMIC_COLOR_NAME)
            )
        )
    }
)

private const val LEGACY_SETTINGS_PREFS = "openscale_settings"
private const val KEY_THEME_NAME = "app_theme"
private const val KEY_LANGUAGE_NAME = "app_language"
private const val KEY_DYNAMIC_COLOR_NAME = "dynamic_color"

@Singleton
class DataStoreSettingsRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
    @param:ApplicationScope private val applicationScope: CoroutineScope
) : SettingsRepository {

    private val dataStore = context.settingsDataStore

    override val settings: StateFlow<AppSettings> = dataStore.data
        .catch { emit(emptyPreferences()) }
        .map { prefs ->
            val themeName = prefs[KEY_THEME] ?: AppTheme.SYSTEM.name
            val theme = runCatching { AppTheme.valueOf(themeName) }.getOrDefault(AppTheme.SYSTEM)
            val langName = prefs[KEY_LANGUAGE] ?: AppLanguage.SYSTEM.name
            val language = runCatching { AppLanguage.valueOf(langName) }.getOrDefault(AppLanguage.SYSTEM)
            val dynamicColor = prefs[KEY_DYNAMIC_COLOR] ?: true
            AppSettings(theme = theme, language = language, dynamicColor = dynamicColor)
        }
        .stateIn(
            scope = applicationScope,
            started = SharingStarted.Eagerly,
            initialValue = AppSettings()
        )

    override suspend fun setAppTheme(theme: AppTheme) {
        dataStore.edit { prefs ->
            prefs[KEY_THEME] = theme.name
        }
    }

    override suspend fun setAppLanguage(language: AppLanguage) {
        dataStore.edit { prefs ->
            prefs[KEY_LANGUAGE] = language.name
        }
    }

    override suspend fun setDynamicColor(enabled: Boolean) {
        dataStore.edit { prefs ->
            prefs[KEY_DYNAMIC_COLOR] = enabled
        }
    }

    companion object {
        private val KEY_THEME = stringPreferencesKey(KEY_THEME_NAME)
        private val KEY_LANGUAGE = stringPreferencesKey(KEY_LANGUAGE_NAME)
        private val KEY_DYNAMIC_COLOR = booleanPreferencesKey(KEY_DYNAMIC_COLOR_NAME)
    }
}
