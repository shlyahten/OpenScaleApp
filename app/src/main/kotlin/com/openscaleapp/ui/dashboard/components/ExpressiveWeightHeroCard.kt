package com.openscaleapp.ui.dashboard.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingFlat
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.openscaleapp.R
import com.openscaleapp.domain.model.ScaleMeasurement
import com.openscaleapp.domain.model.WeightUnit
import com.openscaleapp.ui.components.formatRecordDate
import com.openscaleapp.ui.components.localizedLabel
import com.openscaleapp.ui.theme.ExpressiveShapes
import com.openscaleapp.ui.theme.LocalIsDarkTheme
import com.openscaleapp.ui.theme.OpenScaleMotion
import com.openscaleapp.ui.theme.SemanticPalette
import java.util.Locale

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveWeightHeroCard(
    measurement: ScaleMeasurement?,
    isScanning: Boolean,
    scanRemainingSeconds: Int,
    weightDeltaKg: Float?,
    isShowingLatestRecord: Boolean,
    onStartWeighIn: () -> Unit,
    onCancelWeighIn: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val isDark = LocalIsDarkTheme.current

    val containerColor = when {
        isScanning -> MaterialTheme.colorScheme.primaryContainer
        measurement?.isStabilized == true -> MaterialTheme.colorScheme.surfaceContainerHigh
        else -> MaterialTheme.colorScheme.surfaceContainer
    }

    val contentColor = when {
        isScanning -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = ExpressiveShapes.HeroCardShape,
        color = containerColor,
        tonalElevation = if (isScanning) 4.dp else 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Status Pill + Optional Morphing Loading Indicator
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = ExpressiveShapes.PillShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.85f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        when {
                            isScanning -> Icon(
                                imageVector = Icons.Rounded.MonitorWeight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            isShowingLatestRecord && measurement != null -> Icon(
                                imageVector = Icons.Rounded.History,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(16.dp)
                            )
                            measurement?.isStabilized == true -> Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = if (isDark) SemanticPalette.PositiveDark else SemanticPalette.PositiveLight,
                                modifier = Modifier.size(16.dp)
                            )
                        }

                        val statusText = when {
                            isScanning && measurement == null -> stringResource(R.string.status_searching, scanRemainingSeconds)
                            isScanning -> stringResource(R.string.status_measuring)
                            isShowingLatestRecord && measurement != null -> stringResource(R.string.archived_record)
                            measurement?.isStabilized == true -> stringResource(R.string.status_completed)
                            else -> stringResource(R.string.status_ready)
                        }
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // Weight Delta Pill
                if (!isScanning && weightDeltaKg != null && measurement != null) {
                    val deltaColor = when {
                        weightDeltaKg < -0.05f -> if (isDark) SemanticPalette.PositiveDark else SemanticPalette.PositiveLight
                        weightDeltaKg > 0.05f -> if (isDark) SemanticPalette.WarningDark else SemanticPalette.WarningLight
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    val deltaBg = when {
                        weightDeltaKg < -0.05f -> if (isDark) SemanticPalette.PositiveContainerDark else SemanticPalette.PositiveContainerLight
                        weightDeltaKg > 0.05f -> if (isDark) SemanticPalette.WarningContainerDark else SemanticPalette.WarningContainerLight
                        else -> MaterialTheme.colorScheme.surfaceContainerLowest
                    }
                    val deltaIcon = when {
                        weightDeltaKg < -0.05f -> Icons.AutoMirrored.Rounded.TrendingDown
                        weightDeltaKg > 0.05f -> Icons.AutoMirrored.Rounded.TrendingUp
                        else -> Icons.AutoMirrored.Rounded.TrendingFlat
                    }
                    val unitLabel = stringResource(R.string.unit_kg)
                    val deltaText = when {
                        weightDeltaKg > 0f -> stringResource(R.string.record_weight_delta_plus, weightDeltaKg, unitLabel)
                        weightDeltaKg < 0f -> stringResource(R.string.record_weight_delta_minus, weightDeltaKg, unitLabel)
                        else -> stringResource(R.string.record_weight_delta_zero, unitLabel)
                    }
                    Surface(
                        shape = ExpressiveShapes.PillShape,
                        color = deltaBg
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = deltaIcon,
                                contentDescription = null,
                                tint = deltaColor,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = deltaText,
                                style = MaterialTheme.typography.labelSmall,
                                color = deltaColor
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Expressive Weight Readout with ContainedLoadingIndicator during BLE discovery
            AnimatedContent(
                targetState = isScanning && measurement == null,
                transitionSpec = {
                    (fadeIn(OpenScaleMotion.effectsSpring()) + scaleIn(OpenScaleMotion.spatialSpring(), initialScale = 0.85f)) togetherWith
                        (fadeOut(OpenScaleMotion.effectsSpring()) + scaleOut(OpenScaleMotion.spatialSpring(), targetScale = 0.85f))
                },
                label = "heroDisplayMode"
            ) { waitingForScale ->
                if (waitingForScale) {
                    ContainedLoadingIndicator(
                        modifier = Modifier.size(72.dp),
                        containerColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    val weightText = measurement?.let { String.format(Locale.US, "%.2f", it.displayWeight) } ?: "--.--"
                    val unitText = measurement?.unit?.localizedLabel() ?: WeightUnit.KG.localizedLabel()
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        AnimatedContent(
                            targetState = weightText,
                            transitionSpec = {
                                (slideInVertically(OpenScaleMotion.fastSpatialSpring()) { it / 3 } +
                                    fadeIn(OpenScaleMotion.effectsSpring())) togetherWith
                                    (slideOutVertically(OpenScaleMotion.fastSpatialSpring()) { -it / 3 } +
                                        fadeOut(OpenScaleMotion.effectsSpring()))
                            },
                            label = "heroWeightText"
                        ) { animatedWeight ->
                            Text(
                                text = animatedWeight,
                                style = MaterialTheme.typography.displayLarge,
                                color = when {
                                    isScanning -> contentColor
                                    measurement?.isStabilized == true -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.outline
                                }
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = unitText,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(bottom = 10.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Subtitle / Guidance / Wavy Progress Indicator
            AnimatedVisibility(visible = isScanning) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (measurement != null) {
                            stringResource(R.string.hint_measuring)
                        } else {
                            stringResource(R.string.hint_step_on)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    val animatedProgress by animateFloatAsState(
                        targetValue = (scanRemainingSeconds / 30f).coerceIn(0f, 1f),
                        animationSpec = OpenScaleMotion.spatialSpring(),
                        label = "scanProgress"
                    )
                    LinearWavyProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier.fillMaxWidth(0.88f),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.6f)
                    )
                }
            }

            if (!isScanning) {
                if (measurement != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isShowingLatestRecord) {
                                formatRecordDate(measurement.timestampMs)
                            } else {
                                stringResource(R.string.mac_label, measurement.macAddress)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = measurement.deviceType.localizedLabel(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Text(
                        text = stringResource(R.string.hint_start),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // Primary Expressive Pill CTA
            AnimatedContent(
                targetState = isScanning,
                transitionSpec = {
                    fadeIn(OpenScaleMotion.effectsSpring()) togetherWith fadeOut(OpenScaleMotion.effectsSpring())
                },
                label = "heroButton"
            ) { scanning ->
                if (scanning) {
                    FilledTonalButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onCancelWeighIn()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                        shape = ExpressiveShapes.PillShape,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                            contentColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.cancel_search),
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                } else {
                    Button(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onStartWeighIn()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                        shape = ExpressiveShapes.PillShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.weigh_in_button),
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
            }
        }
    }
}
