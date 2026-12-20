package com.openscaleapp.domain.model

import androidx.compose.runtime.Immutable

@Immutable
sealed interface BleScanError {
    data object ScannerUnavailable : BleScanError
    data class ScanFailed(val errorCode: Int) : BleScanError
    data class StartFailed(val reason: String?) : BleScanError
}

@Immutable
sealed interface BleScannerState {
    data object Idle : BleScannerState
    data object Scanning : BleScannerState
    data object BluetoothDisabled : BleScannerState
    data object LocationDisabled : BleScannerState
    data object MissingPermissions : BleScannerState
    data class Error(val error: BleScanError) : BleScannerState
}
