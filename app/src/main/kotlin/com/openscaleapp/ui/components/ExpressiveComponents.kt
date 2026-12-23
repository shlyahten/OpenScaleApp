package com.openscaleapp.ui.components

import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.material.icons.rounded.BluetoothDisabled
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocationOff
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.openscaleapp.R
import com.openscaleapp.domain.model.BleScanError
import com.openscaleapp.domain.model.MetricStatus
import com.openscaleapp.ui.theme.ExpressiveShapes
import com.openscaleapp.ui.theme.LocalIsDarkTheme
import com.openscaleapp.ui.theme.OpenScaleMotion
import com.openscaleapp.ui.theme.getMetricStatusColors

@Composable
fun MetricStatusBadge(
    status: MetricStatus,
    modifier: Modifier = Modifier,
    overrideText: String? = null
) {
    val isDark = LocalIsDarkTheme.current
    val colors = getMetricStatusColors(status, isDark)
    MetricStatusBadge(
        text = overrideText ?: status.localizedLabel(),
        textColor = colors.textColor,
        containerColor = colors.backgroundColor,
        modifier = modifier
    )
}

@Composable
fun MetricStatusBadge(
    text: String,
    textColor: Color,
    containerColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = ExpressiveShapes.PillShape,
        color = containerColor
    ) {
        Text(
            text = text,
            color = textColor,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

fun MetricStatus.isOutOfNormalRange(): Boolean =
    this != MetricStatus.HEALTHY && this != MetricStatus.PERFECT

@Composable
fun ExpressiveMetricCard(
    title: String,
    value: String,
    unit: String,
    modifier: Modifier = Modifier,
    shape: Shape = ExpressiveShapes.GroupSingle,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    status: MetricStatus? = null,
    normalRangeText: String? = null,
    badgeText: String? = null,
    badgeTextColor: Color? = null,
    badgeContainerColor: Color? = null,
    leadingIcon: ImageVector? = null
) {
    val isDark = LocalIsDarkTheme.current
    Surface(
        modifier = modifier,
        shape = shape,
        color = containerColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (leadingIcon != null) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                verticalAlignment = Alignment.Bottom
            ) {
                AnimatedContent(
                    targetState = value,
                    transitionSpec = {
                        fadeIn(OpenScaleMotion.effectsSpring()) togetherWith
                            fadeOut(OpenScaleMotion.effectsSpring())
                    },
                    label = "metricValue"
                ) { animatedValue ->
                    Text(
                        text = animatedValue,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                }
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = unit,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    modifier = Modifier.padding(bottom = 3.dp)
                )
            }

            when {
                badgeText != null && badgeTextColor != null && badgeContainerColor != null -> {
                    Spacer(modifier = Modifier.height(8.dp))
                    MetricStatusBadge(
                        text = badgeText,
                        textColor = badgeTextColor,
                        containerColor = badgeContainerColor
                    )
                }
                status != null -> {
                    val colors = getMetricStatusColors(status, isDark)
                    Spacer(modifier = Modifier.height(8.dp))
                    MetricStatusBadge(
                        text = badgeText ?: status.localizedLabel(),
                        textColor = colors.textColor,
                        containerColor = colors.backgroundColor
                    )
                }
            }

            if (status != null && status.isOutOfNormalRange() && normalRangeText != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.metric_norm_hint, normalRangeText),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun MetricSectionHeader(
    title: String,
    modifier: Modifier = Modifier
) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.padding(start = 4.dp, top = 6.dp, bottom = 2.dp)
    )
}

@Composable
fun BleDiagnosticBanners(
    hasPermissions: Boolean,
    isBluetoothEnabled: Boolean,
    isLocationEnabled: Boolean,
    isScanTimeout: Boolean,
    scanError: BleScanError?,
    onRequestPermissions: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AnimatedVisibility(
            visible = !hasPermissions,
            enter = expandVertically(OpenScaleMotion.spatialSpring()) + fadeIn(OpenScaleMotion.effectsSpring()),
            exit = shrinkVertically(OpenScaleMotion.spatialSpring()) + fadeOut(OpenScaleMotion.effectsSpring())
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = ExpressiveShapes.GroupSingle,
                color = MaterialTheme.colorScheme.errorContainer
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Security,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Text(
                            text = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                stringResource(R.string.error_permissions_required)
                            } else {
                                stringResource(R.string.error_permissions_required_legacy)
                            },
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                    Button(
                        onClick = onRequestPermissions,
                        shape = ExpressiveShapes.PillShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        )
                    ) {
                        Text(stringResource(R.string.action_grant_permissions))
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = !isBluetoothEnabled,
            enter = expandVertically(OpenScaleMotion.spatialSpring()) + fadeIn(OpenScaleMotion.effectsSpring()),
            exit = shrinkVertically(OpenScaleMotion.spatialSpring()) + fadeOut(OpenScaleMotion.effectsSpring())
        ) {
            DiagnosticBannerRow(
                icon = Icons.Rounded.BluetoothDisabled,
                message = stringResource(R.string.error_bluetooth_disabled),
                containerColor = MaterialTheme.colorScheme.errorContainer,
                contentColor = MaterialTheme.colorScheme.onErrorContainer
            )
        }

        AnimatedVisibility(
            visible = !isLocationEnabled,
            enter = expandVertically(OpenScaleMotion.spatialSpring()) + fadeIn(OpenScaleMotion.effectsSpring()),
            exit = shrinkVertically(OpenScaleMotion.spatialSpring()) + fadeOut(OpenScaleMotion.effectsSpring())
        ) {
            DiagnosticBannerRow(
                icon = Icons.Rounded.LocationOff,
                message = stringResource(R.string.error_location_disabled),
                containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer
            )
        }

        val message = when {
            isScanTimeout -> stringResource(R.string.error_scan_timeout)
            scanError != null -> scanError.localizedMessage()
            else -> null
        }

        AnimatedVisibility(
            visible = message != null,
            enter = expandVertically(OpenScaleMotion.spatialSpring()) + fadeIn(OpenScaleMotion.effectsSpring()),
            exit = shrinkVertically(OpenScaleMotion.spatialSpring()) + fadeOut(OpenScaleMotion.effectsSpring())
        ) {
            if (message != null) {
                DiagnosticBannerRow(
                    icon = Icons.Rounded.Info,
                    message = message,
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }
    }
}

@Composable
private fun DiagnosticBannerRow(
    icon: ImageVector,
    message: String,
    containerColor: Color,
    contentColor: Color
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = ExpressiveShapes.GroupSingle,
        color = containerColor
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = contentColor
            )
        }
    }
}
