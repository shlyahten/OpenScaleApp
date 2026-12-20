package com.openscaleapp.ui.dashboard

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.openscaleapp.domain.model.AppTheme
import com.openscaleapp.domain.model.BleScannerState
import com.openscaleapp.domain.model.BodyComposition
import com.openscaleapp.domain.model.DeviceType
import com.openscaleapp.domain.model.ScaleMeasurement
import com.openscaleapp.domain.model.WeighInRecord
import com.openscaleapp.domain.repository.HistoryRepository
import com.openscaleapp.domain.repository.ProfileRepository
import com.openscaleapp.domain.repository.ScaleScannerRepository
import com.openscaleapp.domain.repository.SettingsRepository
import com.openscaleapp.domain.usecase.BodyCompositionCalculator
import com.openscaleapp.domain.usecase.CalculateWeightDeltaUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val scanner: ScaleScannerRepository,
    private val userProfileRepository: ProfileRepository,
    private val historyRepository: HistoryRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        DashboardUiState(
            hasPermissions = scanner.hasRequiredPermissions(),
            isBluetoothEnabled = scanner.isBluetoothEnabled(),
            isLocationEnabled = scanner.isLocationEnabled(),
            userProfile = userProfileRepository.userProfile.value,
            appTheme = settingsRepository.settings.value.theme
        )
    )
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    private var scanTimerJob: Job? = null
    private var stabilizationJob: Job? = null
    private var hasLiveSessionMeasurement = false

    init {
        viewModelScope.launch {
            userProfileRepository.userProfile.collect { profile ->
                _uiState.update { current ->
                    if (current.isShowingLatestRecord) {
                        current.copy(userProfile = profile)
                    } else {
                        val recomputed = current.scaleMeasurement?.let {
                            BodyCompositionCalculator.calculate(it, profile)
                        }
                        current.copy(userProfile = profile, bodyComposition = recomputed)
                    }
                }
            }
        }

        viewModelScope.launch {
            historyRepository.history.collect { list ->
                _uiState.update { current ->
                    val latest = list.firstOrNull()
                    if (latest == null) {
                        if (current.isShowingLatestRecord) {
                            current.copy(
                                scaleMeasurement = null,
                                bodyComposition = null,
                                weightDeltaKg = null,
                                isShowingLatestRecord = false
                            )
                        } else {
                            current.copy(weightDeltaKg = null)
                        }
                    } else if (!current.isScanning && (!hasLiveSessionMeasurement || current.isShowingLatestRecord)) {
                        val delta = CalculateWeightDeltaUseCase(latest, list)
                        current.copy(
                            scaleMeasurement = latest.toScaleMeasurement(),
                            bodyComposition = latest.bodyComposition,
                            weightDeltaKg = delta,
                            isShowingLatestRecord = true,
                            isScanTimeout = false
                        )
                    } else {
                        val delta = CalculateWeightDeltaUseCase(latest, list)
                        current.copy(weightDeltaKg = delta)
                    }
                }
            }
        }

        viewModelScope.launch {
            scanner.measurements.collect { measurement ->
                handleIncomingMeasurement(measurement)
            }
        }

        viewModelScope.launch {
            scanner.scannerState.collect { state ->
                when (state) {
                    is BleScannerState.Idle -> {
                        _uiState.update {
                            it.copy(
                                isScanning = false,
                                isBluetoothEnabled = scanner.isBluetoothEnabled(),
                                isLocationEnabled = scanner.isLocationEnabled()
                            )
                        }
                    }
                    is BleScannerState.Scanning -> {
                        _uiState.update {
                            it.copy(
                                isScanning = true,
                                scanError = null,
                                isBluetoothEnabled = true,
                                isLocationEnabled = true
                            )
                        }
                    }
                    is BleScannerState.BluetoothDisabled -> {
                        cancelScanJobs()
                        _uiState.update {
                            it.copy(isScanning = false, scanRemainingSeconds = 0, isBluetoothEnabled = false)
                        }
                    }
                    is BleScannerState.LocationDisabled -> {
                        cancelScanJobs()
                        _uiState.update {
                            it.copy(isScanning = false, scanRemainingSeconds = 0, isLocationEnabled = false)
                        }
                    }
                    is BleScannerState.MissingPermissions -> {
                        cancelScanJobs()
                        _uiState.update {
                            it.copy(isScanning = false, scanRemainingSeconds = 0, hasPermissions = false)
                        }
                    }
                    is BleScannerState.Error -> {
                        cancelScanJobs()
                        _uiState.update {
                            it.copy(isScanning = false, scanRemainingSeconds = 0, scanError = state.error)
                        }
                    }
                }
            }
        }

        viewModelScope.launch {
            settingsRepository.settings.collect { appSettings ->
                _uiState.update { it.copy(appTheme = appSettings.theme) }
            }
        }
    }

    private fun handleIncomingMeasurement(measurement: ScaleMeasurement) {
        if (!_uiState.value.isScanning) {
            return
        }

        hasLiveSessionMeasurement = true
        val profile = _uiState.value.userProfile
        val composition = BodyCompositionCalculator.calculate(measurement, profile)

        _uiState.update { current ->
            current.copy(
                scaleMeasurement = measurement,
                bodyComposition = composition,
                isShowingLatestRecord = false,
                scanError = null,
                isScanTimeout = false
            )
        }

        if (measurement.isStabilized) {
            Log.i(
                "DashboardViewModel",
                "Stabilized measurement: ${measurement.displayWeight} ${measurement.unit}, Z=${measurement.impedanceOhm}"
            )

            if (measurement.deviceType == DeviceType.BODY_FAT_SCALE) {
                if (measurement.impedanceOhm > 0f) {
                    finalizeAndSaveMeasurement(measurement, composition)
                } else if (stabilizationJob == null || stabilizationJob?.isActive != true) {
                    stabilizationJob = viewModelScope.launch {
                        delay(2500)
                        if (_uiState.value.isScanning) {
                            val currentM = _uiState.value.scaleMeasurement ?: measurement
                            val currentC = _uiState.value.bodyComposition ?: composition
                            finalizeAndSaveMeasurement(currentM, currentC)
                        }
                    }
                }
            } else {
                finalizeAndSaveMeasurement(measurement, composition)
            }
        }
    }

    private fun finalizeAndSaveMeasurement(
        measurement: ScaleMeasurement,
        composition: BodyComposition
    ) {
        cancelScanJobs()
        scanner.stopScan()

        val record = WeighInRecord(
            timestampMs = System.currentTimeMillis(),
            weightKg = measurement.weightKg,
            displayWeight = measurement.displayWeight,
            unit = measurement.unit,
            impedanceOhm = measurement.impedanceOhm,
            deviceType = measurement.deviceType,
            macAddress = measurement.macAddress,
            bodyComposition = composition
        )

        val currentList = historyRepository.history.value
        val delta = CalculateWeightDeltaUseCase(record, currentList)

        _uiState.update {
            it.copy(
                isScanning = false,
                scanRemainingSeconds = 0,
                scaleMeasurement = measurement,
                bodyComposition = composition,
                weightDeltaKg = delta,
                isShowingLatestRecord = false
            )
        }

        viewModelScope.launch {
            historyRepository.saveRecord(record)
        }
    }

    private fun cancelScanJobs() {
        scanTimerJob?.cancel()
        scanTimerJob = null
        stabilizationJob?.cancel()
        stabilizationJob = null
    }

    fun refreshDeviceState() {
        _uiState.update {
            it.copy(
                hasPermissions = scanner.hasRequiredPermissions(),
                isBluetoothEnabled = scanner.isBluetoothEnabled(),
                isLocationEnabled = scanner.isLocationEnabled()
            )
        }
    }

    fun startWeighIn(timeoutSeconds: Int = DEFAULT_SCAN_TIMEOUT_SECONDS) {
        val hasPerms = scanner.hasRequiredPermissions()
        val btEnabled = scanner.isBluetoothEnabled()
        val locEnabled = scanner.isLocationEnabled()

        if (!hasPerms || !btEnabled || !locEnabled) {
            _uiState.update {
                it.copy(
                    hasPermissions = hasPerms,
                    isBluetoothEnabled = btEnabled,
                    isLocationEnabled = locEnabled
                )
            }
            return
        }

        cancelScanJobs()
        _uiState.update {
            it.copy(
                isScanning = true,
                scanRemainingSeconds = timeoutSeconds,
                hasPermissions = hasPerms,
                isBluetoothEnabled = btEnabled,
                isLocationEnabled = locEnabled,
                scanError = null,
                isScanTimeout = false,
                isShowingLatestRecord = false
            )
        }
        scanner.startScan()

        scanTimerJob = viewModelScope.launch {
            for (sec in timeoutSeconds downTo 1) {
                _uiState.update { it.copy(scanRemainingSeconds = sec) }
                delay(1000)
            }
            if (_uiState.value.isScanning) {
                scanner.stopScan()
                _uiState.update {
                    it.copy(
                        isScanning = false,
                        scanRemainingSeconds = 0,
                        isScanTimeout = true
                    )
                }
            }
        }
    }

    fun cancelWeighIn() {
        cancelScanJobs()
        scanner.stopScan()
        _uiState.update { it.copy(isScanning = false, scanRemainingSeconds = 0) }
    }

    fun onPermissionsResult(allGranted: Boolean) {
        _uiState.update { it.copy(hasPermissions = allGranted) }
        if (allGranted) {
            startWeighIn()
        }
    }

    fun selectFilter(filter: MetricCategoryFilter) {
        _uiState.update { it.copy(selectedFilter = filter) }
    }

    fun cycleTheme() {
        val nextTheme = when (_uiState.value.appTheme) {
            AppTheme.SYSTEM -> AppTheme.LIGHT
            AppTheme.LIGHT -> AppTheme.DARK
            AppTheme.DARK -> AppTheme.SYSTEM
        }
        viewModelScope.launch {
            settingsRepository.setAppTheme(nextTheme)
        }
    }

    override fun onCleared() {
        super.onCleared()
        cancelScanJobs()
        scanner.stopScan()
    }

    companion object {
        const val DEFAULT_SCAN_TIMEOUT_SECONDS = 30
    }
}
