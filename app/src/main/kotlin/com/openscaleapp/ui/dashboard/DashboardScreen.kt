package com.openscaleapp.ui.dashboard

import android.content.res.Configuration
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.openscaleapp.R
import com.openscaleapp.data.ble.BleScaleScanner
import com.openscaleapp.domain.model.AppTheme
import com.openscaleapp.domain.model.DeviceType
import com.openscaleapp.domain.model.Gender
import com.openscaleapp.domain.model.ScaleMeasurement
import com.openscaleapp.domain.model.UserProfile
import com.openscaleapp.domain.model.WeightUnit
import com.openscaleapp.domain.usecase.BodyCompositionCalculator
import com.openscaleapp.ui.components.BleDiagnosticBanners
import com.openscaleapp.ui.dashboard.components.ExpressiveMetricsSection
import com.openscaleapp.ui.dashboard.components.ExpressiveWeightHeroCard
import com.openscaleapp.ui.dashboard.components.HighlightsCarousel
import com.openscaleapp.ui.theme.ExpressiveShapes
import com.openscaleapp.ui.theme.OpenScaleAppTheme
import com.openscaleapp.ui.theme.OpenScaleMotion

@Composable
fun DashboardScreen(
    modifier: Modifier = Modifier,
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val allGranted = permissions.values.all { it }
        viewModel.onPermissionsResult(allGranted)
    }

    LaunchedEffect(Unit) {
        if (!uiState.hasPermissions) {
            permissionLauncher.launch(BleScaleScanner.getRequiredPermissions())
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> viewModel.refreshDeviceState()
                Lifecycle.Event.ON_STOP -> viewModel.cancelWeighIn()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            viewModel.cancelWeighIn()
        }
    }

    DashboardScreenContent(
        uiState = uiState,
        onRequestPermissions = {
            permissionLauncher.launch(BleScaleScanner.getRequiredPermissions())
        },
        onStartWeighIn = viewModel::startWeighIn,
        onCancelWeighIn = viewModel::cancelWeighIn,
        onSelectFilter = viewModel::selectFilter,
        onCycleTheme = viewModel::cycleTheme,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreenContent(
    uiState: DashboardUiState,
    onRequestPermissions: () -> Unit,
    onStartWeighIn: () -> Unit,
    onCancelWeighIn: () -> Unit,
    onSelectFilter: (MetricCategoryFilter) -> Unit,
    onCycleTheme: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    val listState = rememberLazyListState()
    val haptic = LocalHapticFeedback.current

    val showCompactFab by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 380
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge
                        )
                        AnimatedVisibility(
                            visible = uiState.isScanning,
                            enter = scaleIn(OpenScaleMotion.spatialSpring()) + fadeIn(),
                            exit = scaleOut(OpenScaleMotion.spatialSpring()) + fadeOut()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .background(MaterialTheme.colorScheme.primary, CircleShape)
                                )
                            }
                        }
                    }
                },
                actions = {
                    val themeIcon = when (uiState.appTheme) {
                        AppTheme.LIGHT -> Icons.Rounded.LightMode
                        AppTheme.DARK -> Icons.Rounded.DarkMode
                        AppTheme.SYSTEM -> Icons.Rounded.BrightnessAuto
                    }
                    IconButton(onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onCycleTheme()
                    }) {
                        Icon(
                            imageVector = themeIcon,
                            contentDescription = stringResource(R.string.theme_dialog_title),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                scrollBehavior = scrollBehavior,
                windowInsets = WindowInsets(0, 0, 0, 0),
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer
                )
            )
        },
        floatingActionButton = {
            AnimatedVisibility(
                visible = showCompactFab,
                enter = slideInVertically(OpenScaleMotion.spatialSpring()) { it } + fadeIn(OpenScaleMotion.effectsSpring()),
                exit = slideOutVertically(OpenScaleMotion.spatialSpring()) { it } + fadeOut(OpenScaleMotion.effectsSpring())
            ) {
                val isScanning = uiState.isScanning
                ExtendedFloatingActionButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        if (isScanning) onCancelWeighIn() else onStartWeighIn()
                    },
                    shape = ExpressiveShapes.PillShape,
                    containerColor = if (isScanning) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    contentColor = if (isScanning) {
                        MaterialTheme.colorScheme.onErrorContainer
                    } else {
                        MaterialTheme.colorScheme.onPrimary
                    },
                    elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp),
                    icon = {
                        Icon(
                            imageVector = if (isScanning) Icons.Rounded.Close else Icons.Rounded.PlayArrow,
                            contentDescription = null
                        )
                    },
                    text = {
                        Text(
                            text = if (isScanning) {
                                stringResource(R.string.cancel_search)
                            } else {
                                stringResource(R.string.weigh_in_button)
                            },
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                )
            }
        }
    ) { innerPadding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "banners") {
                BleDiagnosticBanners(
                    hasPermissions = uiState.hasPermissions,
                    isBluetoothEnabled = uiState.isBluetoothEnabled,
                    isLocationEnabled = uiState.isLocationEnabled,
                    isScanTimeout = uiState.isScanTimeout,
                    scanError = uiState.scanError,
                    onRequestPermissions = onRequestPermissions
                )
            }

            item(key = "hero") {
                ExpressiveWeightHeroCard(
                    measurement = uiState.scaleMeasurement,
                    isScanning = uiState.isScanning,
                    scanRemainingSeconds = uiState.scanRemainingSeconds,
                    weightDeltaKg = uiState.weightDeltaKg,
                    isShowingLatestRecord = uiState.isShowingLatestRecord,
                    onStartWeighIn = onStartWeighIn,
                    onCancelWeighIn = onCancelWeighIn
                )
            }

            if (uiState.bodyComposition != null) {
                item(key = "highlights") {
                    HighlightsCarousel(
                        bodyComposition = uiState.bodyComposition,
                        userProfile = uiState.userProfile,
                        weightKg = uiState.scaleMeasurement?.weightKg
                    )
                }
            }

            item(key = "filter_bar") {
                MetricFilterBar(
                    selectedFilter = uiState.selectedFilter,
                    onSelectFilter = { filter ->
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectFilter(filter)
                    }
                )
            }

            item(key = "metrics_section") {
                AnimatedContent(
                    targetState = uiState.selectedFilter,
                    transitionSpec = {
                        fadeIn(OpenScaleMotion.effectsSpring()) togetherWith
                            fadeOut(OpenScaleMotion.effectsSpring())
                    },
                    label = "metricsFilterTransition"
                ) { activeFilter ->
                    ExpressiveMetricsSection(
                        measurement = uiState.scaleMeasurement,
                        bodyComposition = uiState.bodyComposition,
                        filter = activeFilter,
                        userProfile = uiState.userProfile
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricFilterBar(
    selectedFilter: MetricCategoryFilter,
    onSelectFilter: (MetricCategoryFilter) -> Unit,
    modifier: Modifier = Modifier
) {
    val entries = MetricCategoryFilter.entries
    SingleChoiceSegmentedButtonRow(
        modifier = modifier.fillMaxWidth()
    ) {
        entries.forEachIndexed { index, filter ->
            val labelRes = when (filter) {
                MetricCategoryFilter.ALL -> R.string.filter_all
                MetricCategoryFilter.FAT -> R.string.filter_fat
                MetricCategoryFilter.MUSCLE -> R.string.filter_muscle
                MetricCategoryFilter.METABOLISM -> R.string.filter_metabolism
            }
            SegmentedButton(
                selected = selectedFilter == filter,
                onClick = { onSelectFilter(filter) },
                shape = SegmentedButtonDefaults.itemShape(index = index, count = entries.size),
                label = {
                    Text(
                        text = stringResource(labelRes),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1
                    )
                }
            )
        }
    }
}

private fun sampleDashboardUiState(): DashboardUiState {
    val measurement = ScaleMeasurement(
        weightKg = 76.65f,
        displayWeight = 76.65f,
        impedanceOhm = 600.0f,
        isStabilized = true,
        unit = WeightUnit.KG,
        deviceType = DeviceType.BODY_FAT_SCALE,
        sequenceIndex = 42,
        productId = 0x0A11,
        macAddress = "80:F4:16:01:47:50"
    )
    val profile = UserProfile(gender = Gender.MALE, heightCm = 178f, ageYears = 31)
    return DashboardUiState(
        hasPermissions = true,
        isBluetoothEnabled = true,
        isLocationEnabled = true,
        scaleMeasurement = measurement,
        bodyComposition = BodyCompositionCalculator.calculate(measurement, profile),
        weightDeltaKg = -0.35f,
        userProfile = profile
    )
}

@Preview(name = "Dashboard Light", showBackground = true)
@Composable
private fun DashboardScreenLightPreview() {
    OpenScaleAppTheme(darkTheme = false, dynamicColor = false) {
        DashboardScreenContent(
            uiState = sampleDashboardUiState(),
            onRequestPermissions = {},
            onStartWeighIn = {},
            onCancelWeighIn = {},
            onSelectFilter = {},
            onCycleTheme = {}
        )
    }
}

@Preview(
    name = "Dashboard Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun DashboardScreenDarkPreview() {
    OpenScaleAppTheme(darkTheme = true, dynamicColor = false) {
        DashboardScreenContent(
            uiState = sampleDashboardUiState(),
            onRequestPermissions = {},
            onStartWeighIn = {},
            onCancelWeighIn = {},
            onSelectFilter = {},
            onCycleTheme = {}
        )
    }
}
