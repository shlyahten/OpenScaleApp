package com.openscaleapp.ui.components

import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import com.openscaleapp.R
import com.openscaleapp.domain.model.AppLanguage
import com.openscaleapp.domain.model.AppTheme
import com.openscaleapp.domain.model.BleScanError
import com.openscaleapp.domain.model.BmiCategory
import com.openscaleapp.domain.model.DeviceType
import com.openscaleapp.domain.model.MetricStatus
import com.openscaleapp.domain.model.WeightUnit
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Composable
fun MetricStatus.localizedLabel(): String = when (this) {
    MetricStatus.LOW -> stringResource(R.string.status_low)
    MetricStatus.HEALTHY -> stringResource(R.string.status_healthy)
    MetricStatus.PERFECT -> stringResource(R.string.status_perfect)
    MetricStatus.HIGH -> stringResource(R.string.status_high)
    MetricStatus.OVERWEIGHT -> stringResource(R.string.status_overweight)
    MetricStatus.ALERT -> stringResource(R.string.status_alert)
}

@Composable
fun BmiCategory.localizedLabel(): String = when (this) {
    BmiCategory.UNDERWEIGHT -> stringResource(R.string.bmi_underweight)
    BmiCategory.NORMAL -> stringResource(R.string.bmi_normal)
    BmiCategory.OVERWEIGHT -> stringResource(R.string.bmi_overweight)
    BmiCategory.OBESE -> stringResource(R.string.bmi_obese)
}

@Composable
fun WeightUnit.localizedLabel(): String = when (this) {
    WeightUnit.KG, WeightUnit.UNKNOWN -> stringResource(R.string.unit_kg)
    WeightUnit.LB -> stringResource(R.string.unit_lb)
    WeightUnit.ST -> stringResource(R.string.unit_st)
}

@Composable
fun DeviceType.localizedLabel(): String = when (this) {
    DeviceType.BODY_FAT_SCALE -> stringResource(R.string.scale_type_body_fat)
    DeviceType.SIMPLE_SCALE, DeviceType.UNKNOWN -> stringResource(R.string.scale_type_standard)
}

@Composable
fun AppTheme.localizedLabel(): String = when (this) {
    AppTheme.SYSTEM -> stringResource(R.string.theme_system)
    AppTheme.LIGHT -> stringResource(R.string.theme_light)
    AppTheme.DARK -> stringResource(R.string.theme_dark)
}

@Composable
fun AppLanguage.localizedLabel(): String = when (this) {
    AppLanguage.SYSTEM -> stringResource(R.string.language_system)
    AppLanguage.EN -> stringResource(R.string.language_en)
    AppLanguage.RU -> stringResource(R.string.language_ru)
}

@Composable
fun BleScanError.localizedMessage(): String = when (this) {
    BleScanError.ScannerUnavailable -> stringResource(R.string.error_ble_scanner_unavailable)
    is BleScanError.ScanFailed -> stringResource(R.string.error_ble_scan_failed, errorCode)
    is BleScanError.StartFailed -> stringResource(R.string.error_ble_start_failed, reason.orEmpty())
}

@Composable
fun currentAppLocale(): Locale {
    val config = LocalConfiguration.current
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
        config.locales.get(0) ?: Locale.getDefault()
    } else {
        @Suppress("DEPRECATION")
        config.locale ?: Locale.getDefault()
    }
}

@Composable
fun formatRecordDate(timestampMs: Long): String {
    val locale = currentAppLocale()
    val date = Date(timestampMs)
    val now = Calendar.getInstance()
    val recordCal = Calendar.getInstance().apply { time = date }
    val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }

    val timeStr = SimpleDateFormat("HH:mm", locale).format(date)

    return when {
        now.get(Calendar.YEAR) == recordCal.get(Calendar.YEAR) &&
            now.get(Calendar.DAY_OF_YEAR) == recordCal.get(Calendar.DAY_OF_YEAR) -> {
            stringResource(R.string.history_today_at, timeStr)
        }
        yesterday.get(Calendar.YEAR) == recordCal.get(Calendar.YEAR) &&
            yesterday.get(Calendar.DAY_OF_YEAR) == recordCal.get(Calendar.DAY_OF_YEAR) -> {
            stringResource(R.string.history_yesterday_at, timeStr)
        }
        else -> {
            SimpleDateFormat("d MMMM yyyy, HH:mm", locale).format(date)
        }
    }
}
