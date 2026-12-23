package com.openscaleapp.ui.dashboard.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Cake
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MonitorHeart
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.openscaleapp.R
import com.openscaleapp.domain.model.BodyComposition
import com.openscaleapp.domain.model.MetricStatus
import com.openscaleapp.domain.model.ScaleMeasurement
import com.openscaleapp.domain.model.UserProfile
import com.openscaleapp.domain.usecase.BodyCompositionCalculator
import com.openscaleapp.ui.components.ExpressiveMetricCard
import com.openscaleapp.ui.components.MetricSectionHeader
import com.openscaleapp.ui.dashboard.MetricCategoryFilter
import com.openscaleapp.ui.theme.ExpressiveShapes
import com.openscaleapp.ui.theme.LocalIsDarkTheme
import com.openscaleapp.ui.theme.SemanticPalette
import java.util.Locale

@Composable
fun ExpressiveMetricsSection(
    measurement: ScaleMeasurement?,
    bodyComposition: BodyComposition?,
    filter: MetricCategoryFilter,
    modifier: Modifier = Modifier,
    userProfile: UserProfile = UserProfile()
) {
    val isDark = LocalIsDarkTheme.current
    val unitKg = stringResource(R.string.unit_kg)
    val unitKcal = stringResource(R.string.unit_kcal)
    val ranges = remember(userProfile, measurement?.weightKg) {
        BodyCompositionCalculator.calculateNormalRanges(userProfile, measurement?.weightKg)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (filter == MetricCategoryFilter.ALL) {
            MetricSectionHeader(title = stringResource(R.string.section_primary_metrics))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ExpressiveMetricCard(
                    title = stringResource(R.string.metric_bmi),
                    value = bodyComposition?.let { String.format(Locale.US, "%.1f", it.bmi) } ?: "--",
                    unit = stringResource(R.string.unit_bmi),
                    status = bodyComposition?.bmiStatus,
                    normalRangeText = String.format(Locale.US, "%.1f–%.1f", ranges.bmiMin, ranges.bmiMax),
                    shape = ExpressiveShapes.GridTopStart,
                    modifier = Modifier.weight(1f)
                )
                ExpressiveMetricCard(
                    title = stringResource(R.string.metric_obesity_degree),
                    value = bodyComposition?.obesityDegree?.let { String.format(Locale.US, "%.1f", it) } ?: "--",
                    unit = stringResource(R.string.unit_percent),
                    status = bodyComposition?.obesityDegreeStatus,
                    normalRangeText = String.format(Locale.US, "%.1f…+%.1f%%", ranges.obesityDegreeMin, ranges.obesityDegreeMax),
                    shape = ExpressiveShapes.GridTopEnd,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (filter == MetricCategoryFilter.ALL || filter == MetricCategoryFilter.FAT) {
            MetricSectionHeader(title = stringResource(R.string.section_fat))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ExpressiveMetricCard(
                        title = stringResource(R.string.metric_body_fat),
                        value = bodyComposition?.bodyFatRate?.let { String.format(Locale.US, "%.1f", it) } ?: "--",
                        unit = stringResource(R.string.unit_percent),
                        status = bodyComposition?.bodyFatStatus,
                        normalRangeText = String.format(Locale.US, "%.1f–%.1f%%", ranges.bodyFatMin, ranges.bodyFatMax),
                        shape = ExpressiveShapes.GridTopStart,
                        modifier = Modifier.weight(1f)
                    )
                    ExpressiveMetricCard(
                        title = stringResource(R.string.metric_fat_mass),
                        value = bodyComposition?.fatMassKg?.let { String.format(Locale.US, "%.1f", it) } ?: "--",
                        unit = stringResource(R.string.unit_kg),
                        status = bodyComposition?.fatMassStatus,
                        normalRangeText = if (ranges.fatMassMinKg != null && ranges.fatMassMaxKg != null) {
                            String.format(Locale.US, "%.1f–%.1f %s", ranges.fatMassMinKg, ranges.fatMassMaxKg, unitKg)
                        } else {
                            null
                        },
                        shape = ExpressiveShapes.GridTopEnd,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ExpressiveMetricCard(
                        title = stringResource(R.string.metric_visceral_fat),
                        value = bodyComposition?.visceralFat?.let { String.format(Locale.US, "%.1f", it) } ?: "--",
                        unit = stringResource(R.string.unit_index),
                        status = bodyComposition?.visceralFatStatus,
                        normalRangeText = String.format(Locale.US, "≤ %.1f", ranges.visceralFatMax),
                        shape = ExpressiveShapes.GridBottomStart,
                        modifier = Modifier.weight(1f)
                    )
                    ExpressiveMetricCard(
                        title = stringResource(R.string.metric_weight_without_fat),
                        value = bodyComposition?.leanMassKg?.let { String.format(Locale.US, "%.2f", it) } ?: "--",
                        unit = stringResource(R.string.unit_kg),
                        status = null,
                        shape = ExpressiveShapes.GridBottomEnd,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        if (filter == MetricCategoryFilter.ALL || filter == MetricCategoryFilter.MUSCLE) {
            MetricSectionHeader(title = stringResource(R.string.section_muscle_bone))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ExpressiveMetricCard(
                        title = stringResource(R.string.metric_skeletal_muscle_rate),
                        value = bodyComposition?.skeletalMuscleRate?.let { String.format(Locale.US, "%.1f", it) } ?: "--",
                        unit = stringResource(R.string.unit_percent),
                        status = bodyComposition?.skeletalMuscleStatus,
                        normalRangeText = String.format(Locale.US, "≥ %.1f%%", ranges.skeletalMuscleMinPct),
                        leadingIcon = Icons.Rounded.FitnessCenter,
                        shape = ExpressiveShapes.GridTopStart,
                        modifier = Modifier.weight(1f)
                    )
                    ExpressiveMetricCard(
                        title = stringResource(R.string.metric_skeletal_muscle_mass),
                        value = bodyComposition?.skeletalMuscleKg?.let { String.format(Locale.US, "%.1f", it) } ?: "--",
                        unit = stringResource(R.string.unit_kg),
                        status = bodyComposition?.skeletalMuscleStatus,
                        normalRangeText = ranges.skeletalMuscleMinKg?.let {
                            String.format(Locale.US, "≥ %.1f %s", it, unitKg)
                        },
                        shape = ExpressiveShapes.GridTopEnd,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ExpressiveMetricCard(
                        title = stringResource(R.string.metric_muscle_rate),
                        value = bodyComposition?.muscleRate?.let { String.format(Locale.US, "%.1f", it) } ?: "--",
                        unit = stringResource(R.string.unit_percent),
                        status = bodyComposition?.muscleStatus,
                        normalRangeText = ranges.muscleMinPct?.let {
                            String.format(Locale.US, "≥ %.1f%%", it)
                        },
                        shape = ExpressiveShapes.GridInner,
                        modifier = Modifier.weight(1f)
                    )
                    ExpressiveMetricCard(
                        title = stringResource(R.string.metric_muscle_mass),
                        value = bodyComposition?.muscleMassKg?.let { String.format(Locale.US, "%.1f", it) } ?: "--",
                        unit = stringResource(R.string.unit_kg),
                        status = bodyComposition?.muscleStatus,
                        normalRangeText = ranges.muscleMinKg?.let {
                            String.format(Locale.US, "≥ %.1f %s", it, unitKg)
                        },
                        shape = ExpressiveShapes.GridInner,
                        modifier = Modifier.weight(1f)
                    )
                }
                ExpressiveMetricCard(
                    title = stringResource(R.string.metric_bone_mass),
                    value = bodyComposition?.boneMassKg?.let { String.format(Locale.US, "%.1f", it) } ?: "--",
                    unit = stringResource(R.string.unit_kg),
                    status = bodyComposition?.boneMassStatus,
                    normalRangeText = ranges.boneMassMinKg?.let {
                        String.format(Locale.US, "≥ %.1f %s", it, unitKg)
                    },
                    shape = ExpressiveShapes.GroupBottom,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        if (filter == MetricCategoryFilter.ALL || filter == MetricCategoryFilter.METABOLISM) {
            MetricSectionHeader(title = stringResource(R.string.section_water_protein))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ExpressiveMetricCard(
                        title = stringResource(R.string.metric_water_rate),
                        value = bodyComposition?.waterRate?.let { String.format(Locale.US, "%.1f", it) } ?: "--",
                        unit = stringResource(R.string.unit_percent),
                        status = bodyComposition?.waterStatus,
                        normalRangeText = String.format(Locale.US, "%.0f–%.0f%%", ranges.waterMinPct, ranges.waterMaxPct),
                        leadingIcon = Icons.Rounded.WaterDrop,
                        shape = ExpressiveShapes.GridTopStart,
                        modifier = Modifier.weight(1f)
                    )
                    ExpressiveMetricCard(
                        title = stringResource(R.string.metric_water_mass),
                        value = bodyComposition?.waterMassKg?.let { String.format(Locale.US, "%.1f", it) } ?: "--",
                        unit = stringResource(R.string.unit_kg),
                        status = bodyComposition?.waterStatus,
                        normalRangeText = if (ranges.waterMinKg != null && ranges.waterMaxKg != null) {
                            String.format(Locale.US, "%.1f–%.1f %s", ranges.waterMinKg, ranges.waterMaxKg, unitKg)
                        } else {
                            null
                        },
                        shape = ExpressiveShapes.GridTopEnd,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ExpressiveMetricCard(
                        title = stringResource(R.string.metric_protein_rate),
                        value = bodyComposition?.proteinRate?.let { String.format(Locale.US, "%.1f", it) } ?: "--",
                        unit = stringResource(R.string.unit_percent),
                        status = bodyComposition?.proteinStatus,
                        normalRangeText = String.format(Locale.US, "≥ %.1f%%", ranges.proteinMinPct),
                        shape = ExpressiveShapes.GridInner,
                        modifier = Modifier.weight(1f)
                    )
                    ExpressiveMetricCard(
                        title = stringResource(R.string.metric_bmr),
                        value = bodyComposition?.bmrKcal?.let { String.format(Locale.US, "%.1f", it) } ?: "--",
                        unit = stringResource(R.string.unit_kcal),
                        status = bodyComposition?.bmrStatus,
                        normalRangeText = if (ranges.bmrMinKcal != null && ranges.bmrMaxKcal != null) {
                            String.format(Locale.US, "%.0f–%.0f %s", ranges.bmrMinKcal, ranges.bmrMaxKcal, unitKcal)
                        } else {
                            null
                        },
                        leadingIcon = Icons.Rounded.LocalFireDepartment,
                        shape = ExpressiveShapes.GridInner,
                        modifier = Modifier.weight(1f)
                    )
                }
                ExpressiveMetricCard(
                    title = stringResource(R.string.metric_body_age),
                    value = bodyComposition?.bodyAge?.toString() ?: "--",
                    unit = stringResource(R.string.unit_years),
                    status = if (bodyComposition?.bodyAge != null) MetricStatus.HEALTHY else null,
                    leadingIcon = Icons.Rounded.Cake,
                    shape = ExpressiveShapes.GroupBottom,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        if (filter == MetricCategoryFilter.ALL) {
            MetricSectionHeader(title = stringResource(R.string.section_bioimpedance))
            val hasContact = measurement?.hasImpedance == true
            val impedanceValue = measurement?.let {
                if (it.hasImpedance) String.format(Locale.US, "%.1f", it.impedanceOhm) else "0.0"
            } ?: "--"
            ExpressiveMetricCard(
                title = stringResource(R.string.metric_impedance),
                value = impedanceValue,
                unit = stringResource(R.string.unit_ohm),
                leadingIcon = if (hasContact) Icons.Rounded.Bolt else Icons.Rounded.MonitorHeart,
                badgeText = if (hasContact) {
                    stringResource(R.string.impedance_contact_detected)
                } else {
                    stringResource(R.string.impedance_step_barefoot)
                },
                badgeTextColor = if (hasContact) {
                    if (isDark) SemanticPalette.PositiveDark else SemanticPalette.PositiveLight
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                badgeContainerColor = if (hasContact) {
                    if (isDark) SemanticPalette.PositiveContainerDark else SemanticPalette.PositiveContainerLight
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHighest
                },
                shape = ExpressiveShapes.GroupSingle,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
