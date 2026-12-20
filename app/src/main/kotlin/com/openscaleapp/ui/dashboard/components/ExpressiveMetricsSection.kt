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
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.openscaleapp.R
import com.openscaleapp.domain.model.BodyComposition
import com.openscaleapp.domain.model.MetricStatus
import com.openscaleapp.domain.model.ScaleMeasurement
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
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current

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
                    shape = ExpressiveShapes.GridTopStart,
                    modifier = Modifier.weight(1f)
                )
                ExpressiveMetricCard(
                    title = stringResource(R.string.metric_obesity_degree),
                    value = bodyComposition?.obesityDegree?.let { String.format(Locale.US, "%.1f", it) } ?: "--",
                    unit = stringResource(R.string.unit_percent),
                    status = bodyComposition?.obesityDegreeStatus,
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
                        shape = ExpressiveShapes.GridTopStart,
                        modifier = Modifier.weight(1f)
                    )
                    ExpressiveMetricCard(
                        title = stringResource(R.string.metric_fat_mass),
                        value = bodyComposition?.fatMassKg?.let { String.format(Locale.US, "%.1f", it) } ?: "--",
                        unit = stringResource(R.string.unit_kg),
                        status = bodyComposition?.fatMassStatus,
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
                        leadingIcon = Icons.Rounded.FitnessCenter,
                        shape = ExpressiveShapes.GridTopStart,
                        modifier = Modifier.weight(1f)
                    )
                    ExpressiveMetricCard(
                        title = stringResource(R.string.metric_skeletal_muscle_mass),
                        value = bodyComposition?.skeletalMuscleKg?.let { String.format(Locale.US, "%.1f", it) } ?: "--",
                        unit = stringResource(R.string.unit_kg),
                        status = bodyComposition?.skeletalMuscleStatus,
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
                        shape = ExpressiveShapes.GridInner,
                        modifier = Modifier.weight(1f)
                    )
                    ExpressiveMetricCard(
                        title = stringResource(R.string.metric_muscle_mass),
                        value = bodyComposition?.muscleMassKg?.let { String.format(Locale.US, "%.1f", it) } ?: "--",
                        unit = stringResource(R.string.unit_kg),
                        status = bodyComposition?.muscleStatus,
                        shape = ExpressiveShapes.GridInner,
                        modifier = Modifier.weight(1f)
                    )
                }
                ExpressiveMetricCard(
                    title = stringResource(R.string.metric_bone_mass),
                    value = bodyComposition?.boneMassKg?.let { String.format(Locale.US, "%.1f", it) } ?: "--",
                    unit = stringResource(R.string.unit_kg),
                    status = bodyComposition?.boneMassStatus,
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
                        leadingIcon = Icons.Rounded.WaterDrop,
                        shape = ExpressiveShapes.GridTopStart,
                        modifier = Modifier.weight(1f)
                    )
                    ExpressiveMetricCard(
                        title = stringResource(R.string.metric_water_mass),
                        value = bodyComposition?.waterMassKg?.let { String.format(Locale.US, "%.1f", it) } ?: "--",
                        unit = stringResource(R.string.unit_kg),
                        status = bodyComposition?.waterStatus,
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
                        shape = ExpressiveShapes.GridInner,
                        modifier = Modifier.weight(1f)
                    )
                    ExpressiveMetricCard(
                        title = stringResource(R.string.metric_bmr),
                        value = bodyComposition?.bmrKcal?.let { String.format(Locale.US, "%.1f", it) } ?: "--",
                        unit = stringResource(R.string.unit_kcal),
                        status = bodyComposition?.bmrStatus,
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
