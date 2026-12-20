package com.openscaleapp.ui.settings

import com.openscaleapp.domain.model.AppLanguage
import com.openscaleapp.domain.model.AppTheme
import com.openscaleapp.domain.model.Gender
import com.openscaleapp.domain.model.UserProfile
import com.openscaleapp.domain.model.WeightUnit
import com.openscaleapp.ui.dashboard.FakeHistoryRepository
import com.openscaleapp.ui.dashboard.FakeProfileRepository
import com.openscaleapp.ui.dashboard.FakeScaleScannerRepository
import com.openscaleapp.ui.dashboard.FakeSettingsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var profileRepo: FakeProfileRepository
    private lateinit var settingsRepo: FakeSettingsRepository
    private lateinit var scannerRepo: FakeScaleScannerRepository
    private lateinit var historyRepo: FakeHistoryRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        profileRepo = FakeProfileRepository(UserProfile(Gender.MALE, 178f, 31))
        settingsRepo = FakeSettingsRepository()
        scannerRepo = FakeScaleScannerRepository()
        historyRepo = FakeHistoryRepository()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun appearanceSettings_persistThemeLanguageAndDynamicColor() = runTest(testDispatcher) {
        val viewModel = SettingsViewModel(profileRepo, settingsRepo, scannerRepo, historyRepo)
        runCurrent()

        viewModel.setAppTheme(AppTheme.DARK)
        viewModel.setAppLanguage(AppLanguage.EN)
        viewModel.setDynamicColor(false)
        runCurrent()

        val settings = viewModel.uiState.value.appSettings
        assertEquals(AppTheme.DARK, settings.theme)
        assertEquals(AppLanguage.EN, settings.language)
        assertFalse(settings.dynamicColor)
    }

    @Test
    fun saveProfile_updatesRepository() = runTest(testDispatcher) {
        val viewModel = SettingsViewModel(profileRepo, settingsRepo, scannerRepo, historyRepo)
        runCurrent()

        val updated = UserProfile(gender = Gender.FEMALE, heightCm = 165f, ageYears = 28)
        viewModel.saveProfile(updated)
        runCurrent()

        assertEquals(updated, profileRepo.userProfile.value)
        assertEquals(updated, viewModel.uiState.value.userProfile)
        assertTrue(viewModel.uiState.value.profileSavedFeedback)
    }

    @Test
    fun injectDemoLocked_and_clearAllHistory_updateHistoryRepository() = runTest(testDispatcher) {
        val viewModel = SettingsViewModel(profileRepo, settingsRepo, scannerRepo, historyRepo)
        runCurrent()

        viewModel.injectDemoMeasurement(isStabilized = true, weightKg = 76.65f, unit = WeightUnit.KG)
        runCurrent()
        assertEquals(1, historyRepo.history.value.size)

        viewModel.clearAllHistory()
        runCurrent()
        assertTrue(historyRepo.history.value.isEmpty())
    }
}
