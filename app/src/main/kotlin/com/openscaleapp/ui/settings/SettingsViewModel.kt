package com.openscaleapp.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.openscaleapp.domain.model.AppLanguage
import com.openscaleapp.domain.model.AppTheme
import com.openscaleapp.domain.model.DeviceType
import com.openscaleapp.domain.model.ScaleMeasurement
import com.openscaleapp.domain.model.UserProfile
import com.openscaleapp.domain.model.WeighInRecord
import com.openscaleapp.domain.model.WeightUnit
import com.openscaleapp.domain.repository.HistoryRepository
import com.openscaleapp.domain.repository.ProfileRepository
import com.openscaleapp.domain.repository.ScaleScannerRepository
import com.openscaleapp.domain.repository.SettingsRepository
import com.openscaleapp.domain.usecase.BodyCompositionCalculator
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val profileRepository: ProfileRepository,
    private val settingsRepository: SettingsRepository,
    private val scannerRepository: ScaleScannerRepository,
    private val historyRepository: HistoryRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        SettingsUiState(
            userProfile = profileRepository.userProfile.value,
            appSettings = settingsRepository.settings.value
        )
    )
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            profileRepository.userProfile.collect { profile ->
                _uiState.update { it.copy(userProfile = profile) }
            }
        }
        viewModelScope.launch {
            settingsRepository.settings.collect { settings ->
                _uiState.update { it.copy(appSettings = settings) }
            }
        }
    }

    fun saveProfile(profile: UserProfile) {
        viewModelScope.launch {
            profileRepository.saveProfile(profile)
            _uiState.update { it.copy(profileSavedFeedback = true) }
            delay(2000)
            _uiState.update { it.copy(profileSavedFeedback = false) }
        }
    }

    fun setAppTheme(theme: AppTheme) {
        viewModelScope.launch {
            settingsRepository.setAppTheme(theme)
        }
    }

    fun setAppLanguage(language: AppLanguage) {
        viewModelScope.launch {
            settingsRepository.setAppLanguage(language)
        }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch {
            settingsRepository.setDynamicColor(enabled)
        }
    }

    fun injectDemoMeasurement(
        isStabilized: Boolean = true,
        weightKg: Float = 76.65f,
        impedanceOhm: Float = 600.0f,
        unit: WeightUnit = WeightUnit.KG
    ) {
        val displayWeight = if (unit == WeightUnit.LB) weightKg / 0.45359237f else weightKg
        val measurement = ScaleMeasurement(
            weightKg = weightKg,
            displayWeight = displayWeight,
            impedanceOhm = impedanceOhm,
            isStabilized = isStabilized,
            unit = unit,
            deviceType = DeviceType.BODY_FAT_SCALE,
            sequenceIndex = 42,
            productId = 0x0A11,
            macAddress = "80:F4:16:01:47:50"
        )
        viewModelScope.launch {
            if (isStabilized) {
                val composition = BodyCompositionCalculator.calculate(measurement, _uiState.value.userProfile)
                historyRepository.saveRecord(
                    WeighInRecord(
                        timestampMs = System.currentTimeMillis(),
                        weightKg = measurement.weightKg,
                        displayWeight = measurement.displayWeight,
                        unit = measurement.unit,
                        impedanceOhm = measurement.impedanceOhm,
                        deviceType = measurement.deviceType,
                        macAddress = measurement.macAddress,
                        bodyComposition = composition
                    )
                )
            }
            scannerRepository.injectMeasurementForTesting(measurement)
            _uiState.update { it.copy(demoInjectedFeedback = true) }
            delay(2000)
            _uiState.update { it.copy(demoInjectedFeedback = false) }
        }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            historyRepository.clearHistory()
        }
    }
}
