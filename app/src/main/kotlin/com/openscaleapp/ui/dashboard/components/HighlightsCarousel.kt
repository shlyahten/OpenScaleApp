package com.openscaleapp.ui.dashboard.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.carousel.HorizontalUncontainedCarousel
import androidx.compose.material3.carousel.rememberCarouselState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.openscaleapp.R
import com.openscaleapp.domain.model.BodyComposition
import com.openscaleapp.domain.model.MetricStatus
import com.openscaleapp.domain.model.UserProfile
import com.openscaleapp.domain.usecase.BodyCompositionCalculator
import com.openscaleapp.ui.components.MetricStatusBadge
import com.openscaleapp.ui.components.isOutOfNormalRange
import com.openscaleapp.ui.theme.ExpressiveShapes
import java.util.Locale

@Immutable
private data class HighlightItem(
    val title: String,
    val value: String,
    val unit: String,
    val icon: ImageVector,
    val status: MetricStatus?,
    val normalRangeText: String?,
    val containerColor: Color,
    val contentColor: Color
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HighlightsCarousel(
    bodyComposition: BodyComposition?,
    modifier: Modifier = Modifier,
    userProfile: UserProfile = UserProfile(),
    weightKg: Float? = null
) {
    val unitKg = stringResource(R.string.unit_kg)
    val unitKcal = stringResource(R.string.unit_kcal)
    val ranges = remember(userProfile, weightKg) {
        BodyCompositionCalculator.calculateNormalRanges(userProfile, weightKg)
    }

    val items = listOf(
        HighlightItem(
            title = stringResource(R.string.metric_bmi),
            value = bodyComposition?.let { String.format(Locale.US, "%.1f", it.bmi) } ?: "--",
            unit = stringResource(R.string.unit_bmi),
            icon = Icons.Rounded.AccessibilityNew,
            status = bodyComposition?.bmiStatus,
            normalRangeText = String.format(Locale.US, "%.1f–%.1f", ranges.bmiMin, ranges.bmiMax),
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        ),
        HighlightItem(
            title = stringResource(R.string.metric_body_fat),
            value = bodyComposition?.bodyFatRate?.let { String.format(Locale.US, "%.1f", it) } ?: "--",
            unit = stringResource(R.string.unit_percent),
            icon = Icons.Rounded.WaterDrop,
            status = bodyComposition?.bodyFatStatus,
            normalRangeText = String.format(Locale.US, "%.1f–%.1f%%", ranges.bodyFatMin, ranges.bodyFatMax),
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
        ),
        HighlightItem(
            title = stringResource(R.string.metric_muscle_mass),
            value = bodyComposition?.muscleMassKg?.let { String.format(Locale.US, "%.1f", it) } ?: "--",
            unit = stringResource(R.string.unit_kg),
            icon = Icons.Rounded.FitnessCenter,
            status = bodyComposition?.muscleStatus,
            normalRangeText = ranges.muscleMinKg?.let {
                String.format(Locale.US, "≥ %.1f %s", it, unitKg)
            },
            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer
        ),
        HighlightItem(
            title = stringResource(R.string.metric_bmr),
            value = bodyComposition?.bmrKcal?.let { String.format(Locale.US, "%.0f", it) } ?: "--",
            unit = stringResource(R.string.unit_kcal),
            icon = Icons.Rounded.LocalFireDepartment,
            status = bodyComposition?.bmrStatus,
            normalRangeText = if (ranges.bmrMinKcal != null && ranges.bmrMaxKcal != null) {
                String.format(Locale.US, "%.0f–%.0f %s", ranges.bmrMinKcal, ranges.bmrMaxKcal, unitKcal)
            } else {
                null
            },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            contentColor = MaterialTheme.colorScheme.onSurface
        )
    )

    val hasAnyNormHint = items.any {
        it.status != null && it.status.isOutOfNormalRange() && it.normalRangeText != null
    }
    val cardHeight = if (hasAnyNormHint) 156.dp else 138.dp

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = stringResource(R.string.dashboard_highlights),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp)
        )

        val carouselState = rememberCarouselState { items.size }
        HorizontalUncontainedCarousel(
            state = carouselState,
            itemWidth = 172.dp,
            itemSpacing = 10.dp,
            contentPadding = PaddingValues(horizontal = 0.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(cardHeight)
        ) { index ->
            val item = items[index]
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(cardHeight),
                shape = ExpressiveShapes.HighlightCardShape,
                color = item.containerColor
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = item.icon,
                            contentDescription = null,
                            tint = item.contentColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = item.title,
                            style = MaterialTheme.typography.labelLarge,
                            color = item.contentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            text = item.value,
                            style = MaterialTheme.typography.headlineMedium,
                            color = item.contentColor,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = item.unit,
                            style = MaterialTheme.typography.labelSmall,
                            color = item.contentColor.copy(alpha = 0.78f),
                            maxLines = 1,
                            modifier = Modifier.padding(bottom = 4.dp)
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (item.status != null) {
                            MetricStatusBadge(status = item.status)
                        } else {
                            Spacer(modifier = Modifier.height(22.dp))
                        }
                        if (item.status != null && item.status.isOutOfNormalRange() && item.normalRangeText != null) {
                            Text(
                                text = stringResource(R.string.metric_norm_hint, item.normalRangeText),
                                style = MaterialTheme.typography.labelSmall,
                                color = item.contentColor.copy(alpha = 0.82f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
