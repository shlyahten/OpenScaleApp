package com.openscaleapp.ui.history

import android.content.res.Configuration
import androidx.compose.animation.AnimatedContentScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingDown
import androidx.compose.material.icons.automirrored.rounded.TrendingFlat
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SearchBar
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberSearchBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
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
import com.openscaleapp.ui.theme.ExpressiveShapes
import com.openscaleapp.ui.theme.LocalIsDarkTheme
import com.openscaleapp.ui.theme.OpenScaleAppTheme
import com.openscaleapp.ui.theme.SemanticPalette
import java.util.Locale
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.persistentMapOf

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun HistoryScreen(
    onRecordClick: (String) -> Unit,
    sharedTransitionScope: SharedTransitionScope,
    animatedContentScope: AnimatedContentScope,
    modifier: Modifier = Modifier,
    viewModel: HistoryViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    HistoryScreenContent(
        uiState = uiState,
        onSearchQueryChange = viewModel::onSearchQueryChange,
        onFilterChange = viewModel::onFilterChange,
        onRecordClick = onRecordClick,
        onDeleteRecord = viewModel::deleteRecord,
        onClearAll = viewModel::clearAllHistory,
        sharedTransitionScope = sharedTransitionScope,
        animatedContentScope = animatedContentScope,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalSharedTransitionApi::class)
@Composable
fun HistoryScreenContent(
    uiState: HistoryUiState,
    onSearchQueryChange: (String) -> Unit,
    onFilterChange: (HistoryFilter) -> Unit,
    onRecordClick: (String) -> Unit,
    onDeleteRecord: (String) -> Unit,
    onClearAll: () -> Unit,
    sharedTransitionScope: SharedTransitionScope? = null,
    animatedContentScope: AnimatedContentScope? = null,
    modifier: Modifier = Modifier
) {
    var showClearDialog by remember { mutableStateOf(false) }
    val haptic = LocalHapticFeedback.current

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text(stringResource(R.string.history_clear_dialog_title)) },
            text = { Text(stringResource(R.string.history_clear_dialog_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        showClearDialog = false
                        onClearAll()
                    }
                ) {
                    Text(
                        text = stringResource(R.string.history_delete_button),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text(stringResource(R.string.history_cancel_button))
                }
            }
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.history_title, uiState.totalCount),
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                actions = {
                    if (uiState.totalCount > 0) {
                        IconButton(onClick = { showClearDialog = true }) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteSweep,
                                contentDescription = stringResource(R.string.history_clear_all),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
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
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (uiState.totalCount > 0) {
                val searchBarState = rememberSearchBarState()
                val textFieldState = rememberTextFieldState(initialText = uiState.searchQuery)

                LaunchedEffect(textFieldState) {
                    snapshotFlow { textFieldState.text.toString() }.collect { query ->
                        onSearchQueryChange(query)
                    }
                }
                LaunchedEffect(uiState.searchQuery) {
                    if (textFieldState.text.toString() != uiState.searchQuery) {
                        textFieldState.setTextAndPlaceCursorAtEnd(uiState.searchQuery)
                    }
                }

                SearchBar(
                    state = searchBarState,
                    inputField = {
                        SearchBarDefaults.InputField(
                            textFieldState = textFieldState,
                            searchBarState = searchBarState,
                            onSearch = { query -> onSearchQueryChange(query) },
                            placeholder = {
                                Text(stringResource(R.string.history_search_placeholder))
                            },
                            leadingIcon = {
                                Icon(Icons.Rounded.Search, contentDescription = null)
                            },
                            trailingIcon = {
                                if (textFieldState.text.isNotEmpty()) {
                                    IconButton(onClick = {
                                        textFieldState.setTextAndPlaceCursorAtEnd("")
                                        onSearchQueryChange("")
                                    }) {
                                        Icon(Icons.Rounded.Close, contentDescription = null)
                                    }
                                }
                            }
                        )
                    },
                    shape = ExpressiveShapes.PillShape,
                    colors = SearchBarDefaults.colors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                )

                Spacer(modifier = Modifier.height(10.dp))

                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(HistoryFilter.entries.size) { index ->
                        val filter = HistoryFilter.entries[index]
                        val labelRes = when (filter) {
                            HistoryFilter.ALL -> R.string.history_filter_all
                            HistoryFilter.BIOIMPEDANCE -> R.string.history_filter_bioimpedance
                            HistoryFilter.WEIGHT_ONLY -> R.string.history_filter_weight_only
                        }
                        FilterChip(
                            selected = uiState.selectedFilter == filter,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onFilterChange(filter)
                            },
                            label = { Text(stringResource(labelRes)) },
                            leadingIcon = if (filter == HistoryFilter.BIOIMPEDANCE) {
                                {
                                    Icon(
                                        imageVector = Icons.Rounded.Bolt,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else null,
                            shape = ExpressiveShapes.PillShape
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
            }

            if (uiState.records.isEmpty()) {
                EmptyHistoryState(
                    message = if (uiState.totalCount == 0) {
                        stringResource(R.string.history_empty)
                    } else {
                        stringResource(R.string.history_no_results)
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp)
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    itemsIndexed(
                        items = uiState.records,
                        key = { _, item -> item.id }
                    ) { index, record ->
                        HistoryRecordRow(
                            record = record,
                            deltaKg = uiState.weightDeltasKg[record.id],
                            shapeIndex = index,
                            totalCount = uiState.records.size,
                            onClick = { onRecordClick(record.id) },
                            onDelete = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onDeleteRecord(record.id)
                            },
                            sharedTransitionScope = sharedTransitionScope,
                            animatedContentScope = animatedContentScope
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
private fun HistoryRecordRow(
    record: WeighInRecord,
    deltaKg: Float?,
    shapeIndex: Int,
    totalCount: Int,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    sharedTransitionScope: SharedTransitionScope?,
    animatedContentScope: AnimatedContentScope?
) {
    val isDark = LocalIsDarkTheme.current
    val unitStr = record.unit.localizedLabel()
    val cardShape = ExpressiveShapes.groupedItemShape(shapeIndex, totalCount)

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

    Surface(
        modifier = cardModifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = cardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val weightTextModifier = if (sharedTransitionScope != null && animatedContentScope != null) {
                        with(sharedTransitionScope) {
                            Modifier.sharedElement(
                                sharedContentState = rememberSharedContentState(key = "record-weight-${record.id}"),
                                animatedVisibilityScope = animatedContentScope
                            )
                        }
                    } else {
                        Modifier
                    }

                    Text(
                        text = String.format(Locale.US, "%.2f %s", record.displayWeight, unitStr),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = weightTextModifier
                    )

                    if (deltaKg != null) {
                        val deltaColor = when {
                            deltaKg < -0.05f -> if (isDark) SemanticPalette.PositiveDark else SemanticPalette.PositiveLight
                            deltaKg > 0.05f -> if (isDark) SemanticPalette.WarningDark else SemanticPalette.WarningLight
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        val deltaBg = when {
                            deltaKg < -0.05f -> if (isDark) SemanticPalette.PositiveContainerDark else SemanticPalette.PositiveContainerLight
                            deltaKg > 0.05f -> if (isDark) SemanticPalette.WarningContainerDark else SemanticPalette.WarningContainerLight
                            else -> MaterialTheme.colorScheme.surfaceContainerHighest
                        }
                        val icon = when {
                            deltaKg < -0.05f -> Icons.AutoMirrored.Rounded.TrendingDown
                            deltaKg > 0.05f -> Icons.AutoMirrored.Rounded.TrendingUp
                            else -> Icons.AutoMirrored.Rounded.TrendingFlat
                        }
                        val kgUnit = stringResource(R.string.unit_kg)
                        val deltaText = when {
                            deltaKg > 0f -> stringResource(R.string.record_weight_delta_plus, deltaKg, kgUnit)
                            deltaKg < 0f -> stringResource(R.string.record_weight_delta_minus, deltaKg, kgUnit)
                            else -> stringResource(R.string.record_weight_delta_zero, kgUnit)
                        }
                        Surface(
                            shape = ExpressiveShapes.PillShape,
                            color = deltaBg
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = deltaColor,
                                    modifier = Modifier.size(12.dp)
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

                Spacer(modifier = Modifier.height(4.dp))

                val comp = record.bodyComposition
                val details = buildList {
                    comp.bodyFatRate?.let { add("${stringResource(R.string.filter_fat)}:\u00A0${it}%") }
                    add("${stringResource(R.string.metric_bmi)}:\u00A0${comp.bmi}")
                    comp.muscleMassKg?.let {
                        add("${stringResource(R.string.filter_muscle)}:\u00A0$it\u00A0${stringResource(R.string.unit_kg)}")
                    }
                }.joinToString(" • ")

                Text(
                    text = details,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = formatRecordDate(record.timestampMs),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline
                )
            }

            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = stringResource(R.string.history_delete_item_content_desc),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun EmptyHistoryState(
    message: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Surface(
            shape = ExpressiveShapes.HighlightCardShape,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.size(72.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.History,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(20.dp)
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

private fun sampleHistoryUiState(): HistoryUiState {
    val profile = UserProfile(gender = Gender.MALE, heightCm = 178f, ageYears = 31)
    val now = System.currentTimeMillis()
    val r1 = WeighInRecord(
        id = "1",
        timestampMs = now,
        weightKg = 76.65f,
        displayWeight = 76.65f,
        impedanceOhm = 600f,
        macAddress = "80:F4:16:01:47:50",
        bodyComposition = BodyCompositionCalculator.calculate(
            ScaleMeasurement(76.65f, 76.65f, 600f, true, WeightUnit.KG, DeviceType.BODY_FAT_SCALE, 1, 0x0A11, "80:F4:16:01:47:50"),
            profile
        )
    )
    val r2 = WeighInRecord(
        id = "2",
        timestampMs = now - 86_400_000L,
        weightKg = 77.10f,
        displayWeight = 77.10f,
        impedanceOhm = 605f,
        macAddress = "80:F4:16:01:47:50",
        bodyComposition = BodyCompositionCalculator.calculate(
            ScaleMeasurement(77.10f, 77.10f, 605f, true, WeightUnit.KG, DeviceType.BODY_FAT_SCALE, 2, 0x0A11, "80:F4:16:01:47:50"),
            profile
        )
    )
    return HistoryUiState(
        records = persistentListOf(r1, r2),
        weightDeltasKg = persistentMapOf("1" to -0.45f),
        totalCount = 2
    )
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Preview(name = "History Light", showBackground = true)
@Composable
private fun HistoryScreenLightPreview() {
    OpenScaleAppTheme(darkTheme = false, dynamicColor = false) {
        SharedTransitionLayout {
            HistoryScreenContent(
                uiState = sampleHistoryUiState(),
                onSearchQueryChange = {},
                onFilterChange = {},
                onRecordClick = {},
                onDeleteRecord = {},
                onClearAll = {}
            )
        }
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
@Preview(
    name = "History Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun HistoryScreenDarkPreview() {
    OpenScaleAppTheme(darkTheme = true, dynamicColor = false) {
        SharedTransitionLayout {
            HistoryScreenContent(
                uiState = sampleHistoryUiState(),
                onSearchQueryChange = {},
                onFilterChange = {},
                onRecordClick = {},
                onDeleteRecord = {},
                onClearAll = {}
            )
        }
    }
}
