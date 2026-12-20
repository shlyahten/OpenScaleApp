package com.openscaleapp.domain.repository

import com.openscaleapp.domain.model.BleScannerState
import com.openscaleapp.domain.model.ScaleMeasurement
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow

interface ScaleScannerRepository {
    val scannerState: StateFlow<BleScannerState>
    val measurements: SharedFlow<ScaleMeasurement>
    fun hasRequiredPermissions(): Boolean
    fun isBluetoothEnabled(): Boolean
    fun isLocationEnabled(): Boolean = true
    fun startScan()
    fun stopScan()
    fun injectMeasurementForTesting(measurement: ScaleMeasurement)
}
