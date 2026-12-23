package com.openscaleapp.ui.history

import android.content.res.Configuration
import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.openscaleapp.R
import com.openscaleapp.domain.model.DeviceType
import com.openscaleapp.domain.model.Gender
import com.openscaleapp.domain.model.ScaleMeasurement
import com.openscaleapp.domain.model.UserProfile
import com.openscaleapp.domain.model.WeighInRecord
import com.openscaleapp.domain.model.WeightUnit
import com.openscaleapp.domain.usecase.BodyCompositionCalculator
import com.openscaleapp.ui.components.formatRecordDate
import com.openscaleapp.ui.components.localizedLabel
import com.openscaleapp.ui.dashboard.MetricCategoryFilter
import com.openscaleapp.ui.dashboard.components.ExpressiveMetricsSection
import com.openscaleapp.ui.theme.ExpressiveShapes
import com.openscaleapp.ui.theme.OpenScaleAppTheme
import java.util.Locale

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun RecordDetailScreen(
    recordId: String,
    onBack: () -> Unit,
    sharedTransitionScope: SharedTransitionScope,
    animatedContentScope: AnimatedContentScope,
    modifier: Modifier = Modifier,
    viewModel: HistoryViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val record = uiState.records.firstOrNull { it.id == recordId }

    RecordDetailContent(
        record = record,
        userProfile = uiState.userProfile,
        onBack = onBack,
        onDelete = {
            if (record != null) {
                viewModel.deleteRecord(record.id)
                onBack()
            }
        },
        sharedTransitionScope = sharedTransitionScope,
        animatedContentScope = animatedContentScope,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalSharedTransitionApi::class)
@Composable
fun RecordDetailContent(
    record: WeighInRecord?,
    onBack: () -> Unit,
    onDelete: () -> Unit,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedContentScope: AnimatedContentScope? = null,
    userProfile: UserProfile = UserProfile(),
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .navigationBarsPadding(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.record_detail_title),
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.record_back_content_desc)
                        )
                    }
                },
                actions = {
                    if (record != null) {
                        IconButton(onClick = onDelete) {
                            Icon(
                                imageVector = Icons.Rounded.Delete,
                                contentDescription = stringResource(R.string.history_delete_item_content_desc),
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                },
                windowInsets = WindowInsets(0, 0, 0, 0),
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        if (record == null) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = stringResource(R.string.history_no_results),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            return@Scaffold
        }

        val unitStr = record.unit.localizedLabel()
        val cardModifier = if (sharedTransitionScope != null && animatedContentScope != null) {
            with(sharedTransitionScope) {
                Modifier.sharedBounds(
                    sharedContentState = rememberSharedContentState(key = "record-card-${record.id}"),
                    animatedVisibilityScope = animatedContentScope
                )
            }
        } else {
            Modifier
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "summary_hero") {
                Surface(
                    modifier = cardModifier.fillMaxWidth(),
                    shape = ExpressiveShapes.HeroCardShape,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = formatRecordDate(record.timestampMs),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        val weightModifier = if (sharedTransitionScope != null && animatedContentScope != null) {
                            with(sharedTransitionScope) {
                                Modifier.sharedElement(
                                    sharedContentState = rememberSharedContentState(key = "record-weight-${record.id}"),
                                    animatedVisibilityScope = animatedContentScope
                                )
                            }
                        } else {
                            Modifier
                        }

                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(
                                text = String.format(Locale.US, "%.2f", record.displayWeight),
                                style = MaterialTheme.typography.displayLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = weightModifier
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = unitStr,
                                style = MaterialTheme.typography.headlineSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.78f),
                                modifier = Modifier.padding(bottom = 10.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = stringResource(R.string.mac_label, record.macAddress),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
                            )
                            Text(
                                text = record.deviceType.localizedLabel(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
                            )
                        }
                    }
                }
            }

            item(key = "all_metrics") {
                ExpressiveMetricsSection(
                    measurement = record.toScaleMeasurement(),
                    bodyComposition = record.bodyComposition,
                    filter = MetricCategoryFilter.ALL,
                    userProfile = userProfile
                )
            }
        }
    }
}

private fun sampleDetailRecord(): WeighInRecord {
    val profile = UserProfile(gender = Gender.MALE, heightCm = 178f, ageYears = 31)
    return WeighInRecord(
        id = "detail-sample",
        timestampMs = System.currentTimeMillis(),
        weightKg = 76.65f,
        displayWeight = 76.65f,
        impedanceOhm = 600f,
        macAddress = "80:F4:16:01:47:50",
        bodyComposition = BodyCompositionCalculator.calculate(
            ScaleMeasurement(76.65f, 76.65f, 600f, true, WeightUnit.KG, DeviceType.BODY_FAT_SCALE, 1, 0x0A11, "80:F4:16:01:47:50"),
            profile
        )
    )
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Preview(name = "Record Detail Light", showBackground = true)
@Composable
private fun RecordDetailLightPreview() {
    OpenScaleAppTheme(darkTheme = false, dynamicColor = false) {
        RecordDetailContent(
            record = sampleDetailRecord(),
            onBack = {},
            onDelete = {}
        )
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Preview(
    name = "Record Detail Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun RecordDetailDarkPreview() {
    OpenScaleAppTheme(darkTheme = true, dynamicColor = false) {
        RecordDetailContent(
            record = sampleDetailRecord(),
            onBack = {},
            onDelete = {}
        )
    }
}
