package com.openscaleapp.ui.settings

import androidx.compose.runtime.Immutable
import com.openscaleapp.domain.model.AppSettings
import com.openscaleapp.domain.model.UserProfile

@Immutable
data class SettingsUiState(
    val userProfile: UserProfile = UserProfile(),
    val appSettings: AppSettings = AppSettings(),
    val profileSavedFeedback: Boolean = false,
    val demoInjectedFeedback: Boolean = false
)
