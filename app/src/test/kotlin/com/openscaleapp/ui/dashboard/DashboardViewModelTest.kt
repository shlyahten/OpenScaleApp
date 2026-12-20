package com.openscaleapp.ui.dashboard

import com.openscaleapp.domain.model.AppLanguage
import com.openscaleapp.domain.model.AppSettings
import com.openscaleapp.domain.model.AppTheme
import com.openscaleapp.domain.model.BleScanError
import com.openscaleapp.domain.model.BleScannerState
import com.openscaleapp.domain.model.DeviceType
import com.openscaleapp.domain.model.Gender
import com.openscaleapp.domain.model.ScaleMeasurement
import com.openscaleapp.domain.model.UserProfile
import com.openscaleapp.domain.model.WeighInRecord
import com.openscaleapp.domain.model.WeightUnit
import com.openscaleapp.domain.repository.HistoryRepository
import com.openscaleapp.domain.repository.ProfileRepository
import com.openscaleapp.domain.repository.ScaleScannerRepository
import com.openscaleapp.domain.repository.SettingsRepository
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var fakeScanner: FakeScaleScannerRepository
    private lateinit var fakeProfileRepo: FakeProfileRepository
    private lateinit var fakeHistoryRepo: FakeHistoryRepository
    private lateinit var fakeSettingsRepo: FakeSettingsRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeScanner = FakeScaleScannerRepository()
        fakeProfileRepo = FakeProfileRepository(UserProfile(gender = Gender.MALE, heightCm = 180f, ageYears = 30))
        fakeHistoryRepo = FakeHistoryRepository()
        fakeSettingsRepo = FakeSettingsRepository()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createViewModel() = DashboardViewModel(
        scanner = fakeScanner,
        userProfileRepository = fakeProfileRepo,
        historyRepository = fakeHistoryRepo,
        settingsRepository = fakeSettingsRepo
    )

    @Test
    fun initialState_reflectsScannerAndProfile() = runTest(testDispatcher) {
        val viewModel = createViewModel()
        advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.hasPermissions)
        assertTrue(state.isBluetoothEnabled)
        assertTrue(state.isLocationEnabled)
        assertFalse(state.isScanning)
        assertNull(state.scaleMeasurement)
        assertEquals(180f, state.userProfile.heightCm, 0.01f)
    }

    @Test
    fun onMeasurementReceived_stabilizedWithImpedance_stopsScanAndSavesHistory() = runTest(testDispatcher) {
        val viewModel = createViewModel()
        runCurrent()

        viewModel.startWeighIn()
        runCurrent()
        assertTrue(viewModel.uiState.value.isScanning)

        val sample = ScaleMeasurement(
            weightKg = 77.10f,
            displayWeight = 77.10f,
            impedanceOhm = 600.0f,
            isStabilized = true,
            unit = WeightUnit.KG,
            deviceType = DeviceType.BODY_FAT_SCALE,
            sequenceIndex = 1,
            productId = 0x0A11,
            macAddress = "80:F4:16:01:47:50"
        )

        fakeScanner.injectMeasurementForTesting(sample)
        runCurrent()

        val state = viewModel.uiState.value
        assertFalse(state.isScanning)
        assertFalse(fakeScanner.isScanningActive)
        assertEquals(77.10f, state.scaleMeasurement?.weightKg ?: 0f, 0.01f)
        assertNotNull(state.bodyComposition)
        assertEquals(23.8f, state.bodyComposition!!.bmi, 0.1f)
        assertEquals(1, fakeHistoryRepo.history.value.size)
    }

    @Test
    fun onMeasurementReceived_bodyFatScaleWithoutImpedance_waits2500msFallback() = runTest(testDispatcher) {
        val viewModel = createViewModel()
        runCurrent()

        viewModel.startWeighIn()
        runCurrent()

        val weightOnly = ScaleMeasurement(
            weightKg = 77.10f,
            displayWeight = 77.10f,
            impedanceOhm = 0f,
            isStabilized = true,
            unit = WeightUnit.KG,
            deviceType = DeviceType.BODY_FAT_SCALE,
            sequenceIndex = 2,
            productId = 0x0A11,
            macAddress = "80:F4:16:01:47:50"
        )
        fakeScanner.injectMeasurementForTesting(weightOnly)
        runCurrent()
        assertTrue(viewModel.uiState.value.isScanning)

        advanceTimeBy(2600)
        runCurrent()
        assertFalse(viewModel.uiState.value.isScanning)
        assertEquals(1, fakeHistoryRepo.history.value.size)
    }

    @Test
    fun onMeasurementReceived_lbUnit_usesKgForBmi() = runTest(testDispatcher) {
        val viewModel = createViewModel()
        runCurrent()

        viewModel.startWeighIn()
        runCurrent()

        val sample = ScaleMeasurement(
            weightKg = 77.10f,
            displayWeight = 169.98f,
            impedanceOhm = 600.0f,
            isStabilized = true,
            unit = WeightUnit.LB,
            deviceType = DeviceType.BODY_FAT_SCALE,
            sequenceIndex = 1,
            productId = 0x0A11,
            macAddress = "80:F4:16:01:47:50"
        )
        fakeScanner.injectMeasurementForTesting(sample)
        runCurrent()

        val state = viewModel.uiState.value
        assertEquals(WeightUnit.LB, state.scaleMeasurement?.unit)
        assertEquals(169.98f, state.scaleMeasurement?.displayWeight ?: 0f, 0.1f)
        assertEquals(23.8f, state.bodyComposition!!.bmi, 0.1f)
    }

    @Test
    fun startWeighIn_timeoutExpires_setsIsScanTimeout() = runTest(testDispatcher) {
        val viewModel = createViewModel()
        runCurrent()

        viewModel.startWeighIn(timeoutSeconds = 5)
        runCurrent()
        assertTrue(viewModel.uiState.value.isScanning)

        advanceTimeBy(6000)
        runCurrent()

        assertFalse(viewModel.uiState.value.isScanning)
        assertFalse(fakeScanner.isScanningActive)
        assertTrue(viewModel.uiState.value.isScanTimeout)
        assertNull(viewModel.uiState.value.scanError)
    }

    @Test
    fun scannerState_handlesErrorsAndHardwareDisabled() = runTest(testDispatcher) {
        val viewModel = createViewModel()
        advanceUntilIdle()

        fakeScanner.setScannerState(BleScannerState.BluetoothDisabled)
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isBluetoothEnabled)

        fakeScanner.setScannerState(BleScannerState.LocationDisabled)
        advanceUntilIdle()
        assertFalse(viewModel.uiState.value.isLocationEnabled)

        fakeScanner.setScannerState(BleScannerState.Error(BleScanError.ScanFailed(2)))
        advanceUntilIdle()
        assertEquals(BleScanError.ScanFailed(2), viewModel.uiState.value.scanError)
    }

    @Test
    fun selectFilter_and_cycleTheme_updateState() = runTest(testDispatcher) {
        val viewModel = createViewModel()
        runCurrent()

        viewModel.selectFilter(MetricCategoryFilter.MUSCLE)
        assertEquals(MetricCategoryFilter.MUSCLE, viewModel.uiState.value.selectedFilter)

        assertEquals(AppTheme.SYSTEM, viewModel.uiState.value.appTheme)
        viewModel.cycleTheme()
        runCurrent()
        assertEquals(AppTheme.LIGHT, viewModel.uiState.value.appTheme)
        viewModel.cycleTheme()
        runCurrent()
        assertEquals(AppTheme.DARK, viewModel.uiState.value.appTheme)
        viewModel.cycleTheme()
        runCurrent()
        assertEquals(AppTheme.SYSTEM, viewModel.uiState.value.appTheme)
    }
}

internal class FakeScaleScannerRepository : ScaleScannerRepository {
    private val _scannerState = MutableStateFlow<BleScannerState>(BleScannerState.Idle)
    override val scannerState: StateFlow<BleScannerState> = _scannerState.asStateFlow()

    private val _measurements = MutableSharedFlow<ScaleMeasurement>(extraBufferCapacity = 64)
    override val measurements: SharedFlow<ScaleMeasurement> = _measurements.asSharedFlow()

    var isScanningActive = false
    var fakeBluetoothEnabled = true
    var fakeLocationEnabled = true

    override fun hasRequiredPermissions(): Boolean = true
    override fun isBluetoothEnabled(): Boolean = fakeBluetoothEnabled
    override fun isLocationEnabled(): Boolean = fakeLocationEnabled

    fun setScannerState(state: BleScannerState) {
        _scannerState.value = state
    }

    override fun startScan() {
        isScanningActive = true
        _scannerState.value = BleScannerState.Scanning
    }

    override fun stopScan() {
        isScanningActive = false
        _scannerState.value = BleScannerState.Idle
    }

    override fun injectMeasurementForTesting(measurement: ScaleMeasurement) {
        _measurements.tryEmit(measurement)
    }
}

internal class FakeProfileRepository(initialProfile: UserProfile) : ProfileRepository {
    private val _userProfile = MutableStateFlow(initialProfile)
    override val userProfile: StateFlow<UserProfile> = _userProfile.asStateFlow()

    override suspend fun saveProfile(profile: UserProfile) {
        _userProfile.value = profile
    }
}

internal class FakeHistoryRepository : HistoryRepository {
    private val _history = MutableStateFlow<ImmutableList<WeighInRecord>>(persistentListOf())
    override val history: StateFlow<ImmutableList<WeighInRecord>> = _history.asStateFlow()

    override suspend fun saveRecord(record: WeighInRecord) {
        val current = _history.value.toMutableList()
        current.removeAll { it.id == record.id }
        current.add(0, record)
        _history.value = current.sortedByDescending { it.timestampMs }.toImmutableList()
    }

    override suspend fun deleteRecord(id: String) {
        _history.value = _history.value.filterNot { it.id == id }.toImmutableList()
    }

    override suspend fun clearHistory() {
        _history.value = persistentListOf()
    }
}

internal class FakeSettingsRepository : SettingsRepository {
    private val _settings = MutableStateFlow(AppSettings())
    override val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    override suspend fun setAppTheme(theme: AppTheme) {
        _settings.value = _settings.value.copy(theme = theme)
    }

    override suspend fun setAppLanguage(language: AppLanguage) {
        _settings.value = _settings.value.copy(language = language)
    }

    override suspend fun setDynamicColor(enabled: Boolean) {
        _settings.value = _settings.value.copy(dynamicColor = enabled)
    }
}
