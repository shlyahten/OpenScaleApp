package com.openscaleapp.ui.dashboard

import androidx.compose.runtime.Immutable
import com.openscaleapp.domain.model.AppTheme
import com.openscaleapp.domain.model.BleScanError
import com.openscaleapp.domain.model.BodyComposition
import com.openscaleapp.domain.model.ScaleMeasurement
import com.openscaleapp.domain.model.UserProfile

enum class MetricCategoryFilter {
    ALL,
    FAT,
    MUSCLE,
    METABOLISM
}

@Immutable
data class DashboardUiState(
    val isScanning: Boolean = false,
    val scanRemainingSeconds: Int = 0,
    val isBluetoothEnabled: Boolean = true,
    val isLocationEnabled: Boolean = true,
    val hasPermissions: Boolean = false,
    val scaleMeasurement: ScaleMeasurement? = null,
    val bodyComposition: BodyComposition? = null,
    val weightDeltaKg: Float? = null,
    val isShowingLatestRecord: Boolean = false,
    val userProfile: UserProfile = UserProfile(),
    val scanError: BleScanError? = null,
    val isScanTimeout: Boolean = false,
    val selectedFilter: MetricCategoryFilter = MetricCategoryFilter.ALL,
    val appTheme: AppTheme = AppTheme.SYSTEM
)
