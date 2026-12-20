package com.openscaleapp.ui.dashboard

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.openscaleapp.domain.model.DeviceType
import com.openscaleapp.domain.model.Gender
import com.openscaleapp.domain.model.ScaleMeasurement
import com.openscaleapp.domain.model.UserProfile
import com.openscaleapp.domain.model.WeightUnit
import com.openscaleapp.domain.usecase.BodyCompositionCalculator
import com.openscaleapp.ui.theme.OpenScaleAppTheme
import org.junit.Before
import org.junit.Rule
import org.junit.Test

/** UI tests for [DashboardScreenContent]. */
class DashboardScreenTest {

    @get:Rule val composeTestRule = createAndroidComposeRule<ComponentActivity>()

    @Before
    fun setup() {
        val sampleMeasurement = ScaleMeasurement(
            weightKg = 77.10f,
            displayWeight = 77.10f,
            impedanceOhm = 600.0f,
            isStabilized = true,
            unit = WeightUnit.KG,
            deviceType = DeviceType.BODY_FAT_SCALE,
            sequenceIndex = 42,
            productId = 0x0A11,
            macAddress = "80:F4:16:01:47:50"
        )
        val profile = UserProfile(gender = Gender.MALE, heightCm = 178f, ageYears = 30)
        val sampleComposition = BodyCompositionCalculator.calculate(sampleMeasurement, profile)

        composeTestRule.setContent {
            OpenScaleAppTheme(darkTheme = false, dynamicColor = false) {
                DashboardScreenContent(
                    uiState = DashboardUiState(
                        isScanning = false,
                        hasPermissions = true,
                        isBluetoothEnabled = true,
                        isLocationEnabled = true,
                        scaleMeasurement = sampleMeasurement,
                        bodyComposition = sampleComposition,
                        userProfile = profile
                    ),
                    onRequestPermissions = {},
                    onStartWeighIn = {},
                    onCancelWeighIn = {},
                    onSelectFilter = {},
                    onCycleTheme = {}
                )
            }
        }
    }

    @Test
    fun weightDisplay_exists() {
        composeTestRule.onNodeWithText("77.10").assertExists()
    }
}
