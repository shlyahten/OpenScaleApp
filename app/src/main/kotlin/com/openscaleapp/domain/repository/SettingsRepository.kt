package com.openscaleapp.domain.repository

import com.openscaleapp.domain.model.AppLanguage
import com.openscaleapp.domain.model.AppSettings
import com.openscaleapp.domain.model.AppTheme
import kotlinx.coroutines.flow.StateFlow

interface SettingsRepository {
    val settings: StateFlow<AppSettings>
    suspend fun setAppTheme(theme: AppTheme)
    suspend fun setAppLanguage(language: AppLanguage)
    suspend fun setDynamicColor(enabled: Boolean)
}
