package com.openscaleapp.ui.settings

import android.content.res.Configuration
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BugReport
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.openscaleapp.R
import com.openscaleapp.domain.model.AppLanguage
import com.openscaleapp.domain.model.AppTheme
import com.openscaleapp.domain.model.Gender
import com.openscaleapp.domain.model.UserProfile
import com.openscaleapp.domain.model.WeightUnit
import com.openscaleapp.ui.components.localizedLabel
import com.openscaleapp.ui.theme.ExpressiveShapes
import com.openscaleapp.ui.theme.OpenScaleAppTheme
import com.openscaleapp.ui.theme.OpenScaleMotion
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    SettingsScreenContent(
        uiState = uiState,
        onSaveProfile = viewModel::saveProfile,
        onSetAppTheme = viewModel::setAppTheme,
        onSetAppLanguage = viewModel::setAppLanguage,
        onSetDynamicColor = viewModel::setDynamicColor,
        onInjectDemoMeasuring = { viewModel.injectDemoMeasurement(isStabilized = false) },
        onInjectDemoLockedKg = { viewModel.injectDemoMeasurement(isStabilized = true, unit = WeightUnit.KG) },
        onInjectDemoLockedLb = { viewModel.injectDemoMeasurement(isStabilized = true, unit = WeightUnit.LB) },
        onClearAllHistory = viewModel::clearAllHistory,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreenContent(
    uiState: SettingsUiState,
    onSaveProfile: (UserProfile) -> Unit,
    onSetAppTheme: (AppTheme) -> Unit,
    onSetAppLanguage: (AppLanguage) -> Unit,
    onSetDynamicColor: (Boolean) -> Unit,
    onInjectDemoMeasuring: () -> Unit,
    onInjectDemoLockedKg: () -> Unit,
    onInjectDemoLockedLb: () -> Unit,
    onClearAllHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var showDevTools by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.nav_profile),
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                windowInsets = WindowInsets(0, 0, 0, 0),
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "profile_card") {
                ProfileEditorCard(
                    profile = uiState.userProfile,
                    showSavedFeedback = uiState.profileSavedFeedback,
                    onSaveProfile = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSaveProfile(it)
                    }
                )
            }

            item(key = "appearance_card") {
                AppearanceSettingsCard(
                    appTheme = uiState.appSettings.theme,
                    appLanguage = uiState.appSettings.language,
                    dynamicColor = uiState.appSettings.dynamicColor,
                    onSetAppTheme = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSetAppTheme(it)
                    },
                    onSetAppLanguage = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSetAppLanguage(it)
                    },
                    onSetDynamicColor = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSetDynamicColor(it)
                    }
                )
            }

            item(key = "testing_tools") {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = ExpressiveShapes.GroupSingle,
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.BugReport,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = stringResource(R.string.diagnostics_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            TextButton(onClick = { showDevTools = !showDevTools }) {
                                Text(
                                    text = if (showDevTools) {
                                        stringResource(R.string.diagnostics_collapse)
                                    } else {
                                        stringResource(R.string.diagnostics_expand)
                                    }
                                )
                                Icon(
                                    imageVector = if (showDevTools) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = null
                                )
                            }
                        }

                        AnimatedVisibility(
                            visible = showDevTools,
                            enter = expandVertically(OpenScaleMotion.spatialSpring()) + fadeIn(),
                            exit = shrinkVertically(OpenScaleMotion.spatialSpring()) + fadeOut()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onInjectDemoMeasuring()
                                        },
                                        shape = ExpressiveShapes.PillShape,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.demo_inject_measuring),
                                            maxLines = 1
                                        )
                                    }
                                    Button(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onInjectDemoLockedKg()
                                        },
                                        shape = ExpressiveShapes.PillShape,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.demo_inject_stabilized),
                                            maxLines = 1
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilledTonalButton(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onInjectDemoLockedLb()
                                        },
                                        shape = ExpressiveShapes.PillShape,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.demo_inject_lb),
                                            maxLines = 1
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            onClearAllHistory()
                                        },
                                        shape = ExpressiveShapes.PillShape,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(
                                            text = stringResource(R.string.history_clear_all),
                                            maxLines = 1
                                        )
                                    }
                                }

                                AnimatedVisibility(visible = uiState.demoInjectedFeedback) {
                                    Text(
                                        text = stringResource(R.string.demo_injected_feedback),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(top = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileEditorCard(
    profile: UserProfile,
    showSavedFeedback: Boolean,
    onSaveProfile: (UserProfile) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    var selectedGender by remember(profile) { mutableStateOf(profile.gender) }
    var heightText by remember(profile.heightCm) { mutableStateOf(profile.heightCm.roundToInt().toString()) }
    var ageText by remember(profile.ageYears) { mutableStateOf(profile.ageYears.toString()) }

    val parsedHeight = heightText.toIntOrNull()
    val parsedAge = ageText.toIntOrNull()
    val isHeightValid = parsedHeight != null && parsedHeight in 100..250
    val isAgeValid = parsedAge != null && parsedAge in 10..120
    val isFormValid = isHeightValid && isAgeValid

    val draftProfile = UserProfile(
        gender = selectedGender,
        heightCm = if (isHeightValid) parsedHeight.toFloat() else profile.heightCm,
        ageYears = if (isAgeValid) parsedAge else profile.ageYears
    )

    val hasChanges = isFormValid && draftProfile != profile

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = ExpressiveShapes.HeroCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = ExpressiveShapes.PillShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                Column {
                    Text(
                        text = stringResource(R.string.profile_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = stringResource(R.string.profile_standard_weight, draftProfile.standardWeightKg),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                val genders = Gender.entries
                genders.forEachIndexed { index, gender ->
                    SegmentedButton(
                        selected = selectedGender == gender,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            selectedGender = gender
                        },
                        shape = SegmentedButtonDefaults.itemShape(index = index, count = genders.size),
                        label = {
                            Text(
                                text = if (gender == Gender.MALE) {
                                    stringResource(R.string.profile_male)
                                } else {
                                    stringResource(R.string.profile_female)
                                }
                            )
                        }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                OutlinedTextField(
                    value = heightText,
                    onValueChange = { raw ->
                        val digits = raw.filter { it.isDigit() }.take(3)
                        heightText = digits
                    },
                    label = { Text(stringResource(R.string.profile_height)) },
                    suffix = { Text(stringResource(R.string.unit_cm)) },
                    isError = heightText.isNotEmpty() && !isHeightValid,
                    supportingText = if (heightText.isNotEmpty() && !isHeightValid) {
                        { Text(stringResource(R.string.profile_height_range_error)) }
                    } else null,
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Next
                    ),
                    textStyle = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )

                OutlinedTextField(
                    value = ageText,
                    onValueChange = { raw ->
                        val digits = raw.filter { it.isDigit() }.take(3)
                        ageText = digits
                    },
                    label = { Text(stringResource(R.string.profile_age)) },
                    suffix = { Text(stringResource(R.string.unit_years)) },
                    isError = ageText.isNotEmpty() && !isAgeValid,
                    supportingText = if (ageText.isNotEmpty() && !isAgeValid) {
                        { Text(stringResource(R.string.profile_age_range_error)) }
                    } else null,
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            focusManager.clearFocus()
                            if (isFormValid) {
                                onSaveProfile(draftProfile)
                            }
                        }
                    ),
                    textStyle = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
            }

            Button(
                onClick = {
                    focusManager.clearFocus()
                    onSaveProfile(draftProfile)
                },
                enabled = isFormValid && (hasChanges || !showSavedFeedback),
                shape = ExpressiveShapes.PillShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                if (showSavedFeedback) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.profile_saved))
                } else {
                    Text(stringResource(R.string.profile_save))
                }
            }
        }
    }
}

@Composable
private fun AppearanceSettingsCard(
    appTheme: AppTheme,
    appLanguage: AppLanguage,
    dynamicColor: Boolean,
    onSetAppTheme: (AppTheme) -> Unit,
    onSetAppLanguage: (AppLanguage) -> Unit,
    onSetDynamicColor: (Boolean) -> Unit
) {
    val supportsDynamicColor = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = ExpressiveShapes.GroupSingle,
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = ExpressiveShapes.PillShape,
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                Text(
                    text = stringResource(R.string.settings_appearance_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            // Material You Dynamic Color toggle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.settings_dynamic_color),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (supportsDynamicColor) {
                            stringResource(R.string.settings_dynamic_color_subtitle)
                        } else {
                            stringResource(R.string.settings_dynamic_color_unavailable)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Switch(
                    checked = dynamicColor && supportsDynamicColor,
                    enabled = supportsDynamicColor,
                    onCheckedChange = onSetDynamicColor
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.settings_theme),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                val themes = AppTheme.entries
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    themes.forEachIndexed { index, theme ->
                        SegmentedButton(
                            selected = appTheme == theme,
                            onClick = { onSetAppTheme(theme) },
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = themes.size),
                            label = {
                                Text(
                                    text = theme.localizedLabel(),
                                    maxLines = 1
                                )
                            }
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Translate,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.settings_language),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                val languages = AppLanguage.entries
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    languages.forEachIndexed { index, language ->
                        SegmentedButton(
                            selected = appLanguage == language,
                            onClick = { onSetAppLanguage(language) },
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = languages.size),
                            label = {
                                Text(
                                    text = language.localizedLabel(),
                                    maxLines = 1
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}

@Preview(name = "Settings Light", showBackground = true)
@Composable
private fun SettingsScreenLightPreview() {
    OpenScaleAppTheme(darkTheme = false, dynamicColor = false) {
        SettingsScreenContent(
            uiState = SettingsUiState(),
            onSaveProfile = {},
            onSetAppTheme = {},
            onSetAppLanguage = {},
            onSetDynamicColor = {},
            onInjectDemoMeasuring = {},
            onInjectDemoLockedKg = {},
            onInjectDemoLockedLb = {},
            onClearAllHistory = {}
        )
    }
}

@Preview(
    name = "Settings Dark",
    showBackground = true,
    uiMode = Configuration.UI_MODE_NIGHT_YES
)
@Composable
private fun SettingsScreenDarkPreview() {
    OpenScaleAppTheme(darkTheme = true, dynamicColor = false) {
        SettingsScreenContent(
            uiState = SettingsUiState(),
            onSaveProfile = {},
            onSetAppTheme = {},
            onSetAppLanguage = {},
            onSetDynamicColor = {},
            onInjectDemoMeasuring = {},
            onInjectDemoLockedKg = {},
            onInjectDemoLockedLb = {},
            onClearAllHistory = {}
        )
    }
}
