package com.openscaleapp.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Expressive Oceanic Teal & Deep Indigo Fallback Palette (Light)
val primaryLight = Color(0xFF006494)
val onPrimaryLight = Color(0xFFFFFFFF)
val primaryContainerLight = Color(0xFFCBE6FF)
val onPrimaryContainerLight = Color(0xFF001E30)

val secondaryLight = Color(0xFF476072)
val onSecondaryLight = Color(0xFFFFFFFF)
val secondaryContainerLight = Color(0xFFCEE5F8)
val onSecondaryContainerLight = Color(0xFF071E2C)

val tertiaryLight = Color(0xFF006B5E)
val onTertiaryLight = Color(0xFFFFFFFF)
val tertiaryContainerLight = Color(0xFF9DF2E1)
val onTertiaryContainerLight = Color(0xFF00201B)

val errorLight = Color(0xFFBA1A1A)
val onErrorLight = Color(0xFFFFFFFF)
val errorContainerLight = Color(0xFFFFDAD6)
val onErrorContainerLight = Color(0xFF410002)

val backgroundLight = Color(0xFFF6FAFD)
val onBackgroundLight = Color(0xFF171C20)
val surfaceLight = Color(0xFFF6FAFD)
val onSurfaceLight = Color(0xFF171C20)
val surfaceVariantLight = Color(0xFFDCE4EC)
val onSurfaceVariantLight = Color(0xFF41484F)
val outlineLight = Color(0xFF717880)
val outlineVariantLight = Color(0xFFC0C7D0)

val surfaceDimLight = Color(0xFFD6DAE0)
val surfaceBrightLight = Color(0xFFF6FAFD)
val surfaceContainerLowestLight = Color(0xFFFFFFFF)
val surfaceContainerLowLight = Color(0xFFF0F4F9)
val surfaceContainerLight = Color(0xFFEAF0F5)
val surfaceContainerHighLight = Color(0xFFE4EAEF)
val surfaceContainerHighestLight = Color(0xFFDEE4E9)

val inverseSurfaceLight = Color(0xFF2C3135)
val inverseOnSurfaceLight = Color(0xFFEDF1F5)
val inversePrimaryLight = Color(0xFF8FCEFF)
val scrimLight = Color(0xFF000000)

// Expressive Oceanic Teal & Deep Indigo Fallback Palette (Dark)
val primaryDark = Color(0xFF8FCEFF)
val onPrimaryDark = Color(0xFF00344F)
val primaryContainerDark = Color(0xFF004B70)
val onPrimaryContainerDark = Color(0xFFCBE6FF)

val secondaryDark = Color(0xFFB3C9DC)
val onSecondaryDark = Color(0xFF1D3242)
val secondaryContainerDark = Color(0xFF334959)
val onSecondaryContainerDark = Color(0xFFCEE5F8)

val tertiaryDark = Color(0xFF81D5C5)
val onTertiaryDark = Color(0xFF003730)
val tertiaryContainerDark = Color(0xFF005046)
val onTertiaryContainerDark = Color(0xFF9DF2E1)

val errorDark = Color(0xFFFFB4AB)
val onErrorDark = Color(0xFF690005)
val errorContainerDark = Color(0xFF93000A)
val onErrorContainerDark = Color(0xFFFFDAD6)

val backgroundDark = Color(0xFF0E1419)
val onBackgroundDark = Color(0xFFDFE3E8)
val surfaceDark = Color(0xFF0E1419)
val onSurfaceDark = Color(0xFFDFE3E8)
val surfaceVariantDark = Color(0xFF41484F)
val onSurfaceVariantDark = Color(0xFFC0C7D0)
val outlineDark = Color(0xFF8A9199)
val outlineVariantDark = Color(0xFF41484F)

val surfaceDimDark = Color(0xFF0E1419)
val surfaceBrightDark = Color(0xFF343A40)
val surfaceContainerLowestDark = Color(0xFF090F14)
val surfaceContainerLowDark = Color(0xFF161C22)
val surfaceContainerDark = Color(0xFF1A2026)
val surfaceContainerHighDark = Color(0xFF252B31)
val surfaceContainerHighestDark = Color(0xFF30363C)

val inverseSurfaceDark = Color(0xFFDFE3E8)
val inverseOnSurfaceDark = Color(0xFF2C3135)
val inversePrimaryDark = Color(0xFF006494)
val scrimDark = Color(0xFF000000)

// Semantic Colors for Metric Status Badges & Indicators
@Immutable
data class MetricStatusColors(
    val textColor: Color,
    val backgroundColor: Color
)

object SemanticPalette {
    val PositiveLight = Color(0xFF15803D)
    val PositiveContainerLight = Color(0xFFD8F5E1)
    val PositiveDark = Color(0xFF7BE39C)
    val PositiveContainerDark = Color(0xFF124627)

    val OptimalLight = Color(0xFF0F6B43)
    val OptimalContainerLight = Color(0xFFBDF2D4)
    val OptimalDark = Color(0xFF8EF0BC)
    val OptimalContainerDark = Color(0xFF0B3D27)

    val InfoLight = Color(0xFF0369A1)
    val InfoContainerLight = Color(0xFFD8F0FE)
    val InfoDark = Color(0xFF7AD2FA)
    val InfoContainerDark = Color(0xFF0B4263)

    val WarningLight = Color(0xFFB45309)
    val WarningContainerLight = Color(0xFFFEECC8)
    val WarningDark = Color(0xFFFBD06A)
    val WarningContainerDark = Color(0xFF5C3405)

    val CautionLight = Color(0xFFC2410C)
    val CautionContainerLight = Color(0xFFFFE5D4)
    val CautionDark = Color(0xFFFCA572)
    val CautionContainerDark = Color(0xFF63240A)

    val AlertLight = Color(0xFFB91C1C)
    val AlertContainerLight = Color(0xFFFEE2E2)
    val AlertDark = Color(0xFFFFA3A3)
    val AlertContainerDark = Color(0xFF681414)
}

fun getMetricStatusColors(status: com.openscaleapp.domain.model.MetricStatus, isDark: Boolean): MetricStatusColors {
    return when (status) {
        com.openscaleapp.domain.model.MetricStatus.LOW -> if (isDark) {
            MetricStatusColors(SemanticPalette.InfoDark, SemanticPalette.InfoContainerDark)
        } else {
            MetricStatusColors(SemanticPalette.InfoLight, SemanticPalette.InfoContainerLight)
        }
        com.openscaleapp.domain.model.MetricStatus.HEALTHY -> if (isDark) {
            MetricStatusColors(SemanticPalette.PositiveDark, SemanticPalette.PositiveContainerDark)
        } else {
            MetricStatusColors(SemanticPalette.PositiveLight, SemanticPalette.PositiveContainerLight)
        }
        com.openscaleapp.domain.model.MetricStatus.PERFECT -> if (isDark) {
            MetricStatusColors(SemanticPalette.OptimalDark, SemanticPalette.OptimalContainerDark)
        } else {
            MetricStatusColors(SemanticPalette.OptimalLight, SemanticPalette.OptimalContainerLight)
        }
        com.openscaleapp.domain.model.MetricStatus.HIGH -> if (isDark) {
            MetricStatusColors(SemanticPalette.WarningDark, SemanticPalette.WarningContainerDark)
        } else {
            MetricStatusColors(SemanticPalette.WarningLight, SemanticPalette.WarningContainerLight)
        }
        com.openscaleapp.domain.model.MetricStatus.OVERWEIGHT -> if (isDark) {
            MetricStatusColors(SemanticPalette.CautionDark, SemanticPalette.CautionContainerDark)
        } else {
            MetricStatusColors(SemanticPalette.CautionLight, SemanticPalette.CautionContainerLight)
        }
        com.openscaleapp.domain.model.MetricStatus.ALERT -> if (isDark) {
            MetricStatusColors(SemanticPalette.AlertDark, SemanticPalette.AlertContainerDark)
        } else {
            MetricStatusColors(SemanticPalette.AlertLight, SemanticPalette.AlertContainerLight)
        }
    }
}
