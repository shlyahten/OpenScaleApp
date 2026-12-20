package com.openscaleapp.data.ble

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.openscaleapp.domain.model.BleScanError
import com.openscaleapp.domain.model.BleScannerState
import com.openscaleapp.domain.model.ScaleMeasurement
import com.openscaleapp.domain.repository.ScaleScannerRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow

@Singleton
class BleScaleScanner @Inject constructor(
    @param:ApplicationContext private val context: Context
) : ScaleScannerRepository {

    private val bluetoothManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val bluetoothAdapter: BluetoothAdapter?
        get() = bluetoothManager?.adapter
    private val leScanner: BluetoothLeScanner?
        get() = bluetoothAdapter?.bluetoothLeScanner

    private val _scannerState = MutableStateFlow<BleScannerState>(BleScannerState.Idle)
    override val scannerState: StateFlow<BleScannerState> = _scannerState.asStateFlow()

    private val _measurements = MutableSharedFlow<ScaleMeasurement>(
        replay = 0,
        extraBufferCapacity = 64,
        onBufferOverflow = BufferOverflow.DROP_OLDEST
    )
    override val measurements: SharedFlow<ScaleMeasurement> = _measurements.asSharedFlow()

    private var activeCallback: ScanCallback? = null
    private var isReceiverRegistered = false

    private val stateReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            when (intent?.action) {
                BluetoothAdapter.ACTION_STATE_CHANGED -> {
                    val state = intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR)
                    when (state) {
                        BluetoothAdapter.STATE_OFF, BluetoothAdapter.STATE_TURNING_OFF -> {
                            stopScan()
                            _scannerState.value = BleScannerState.BluetoothDisabled
                        }
                        BluetoothAdapter.STATE_ON -> {
                            if (_scannerState.value is BleScannerState.BluetoothDisabled) {
                                _scannerState.value = BleScannerState.Idle
                            }
                        }
                    }
                }
                LocationManager.MODE_CHANGED_ACTION -> {
                    if (!isLocationEnabled() && _scannerState.value is BleScannerState.Scanning) {
                        stopScan()
                        _scannerState.value = BleScannerState.LocationDisabled
                    }
                }
            }
        }
    }

    init {
        registerStateReceiver()
    }

    private fun registerStateReceiver() {
        if (!isReceiverRegistered) {
            val filter = IntentFilter().apply {
                addAction(BluetoothAdapter.ACTION_STATE_CHANGED)
                if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                    addAction(LocationManager.MODE_CHANGED_ACTION)
                }
            }
            try {
                ContextCompat.registerReceiver(
                    context,
                    stateReceiver,
                    filter,
                    ContextCompat.RECEIVER_EXPORTED
                )
                isReceiverRegistered = true
            } catch (_: Exception) {
            }
        }
    }

    override fun hasRequiredPermissions(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_SCAN) == PackageManager.PERMISSION_GRANTED &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        }
    }

    override fun isBluetoothEnabled(): Boolean {
        return try {
            bluetoothAdapter?.isEnabled == true
        } catch (_: SecurityException) {
            false
        }
    }

    override fun isLocationEnabled(): Boolean {
        // Android 12+ scans with neverForLocation, so Location toggle is not required
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            return true
        }
        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return false
        return LocationManagerCompat.isLocationEnabled(locationManager)
    }

    @SuppressLint("MissingPermission")
    @Synchronized
    override fun startScan() {
        registerStateReceiver()
        if (!hasRequiredPermissions()) {
            _scannerState.value = BleScannerState.MissingPermissions
            return
        }

        if (!isBluetoothEnabled()) {
            _scannerState.value = BleScannerState.BluetoothDisabled
            return
        }

        if (!isLocationEnabled()) {
            _scannerState.value = BleScannerState.LocationDisabled
            return
        }

        val scanner = leScanner
        if (scanner == null) {
            _scannerState.value = BleScannerState.Error(BleScanError.ScannerUnavailable)
            return
        }

        if (activeCallback != null) {
            _scannerState.value = BleScannerState.Scanning
            return
        }

        val scanCallback = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult?) {
                result?.let { res ->
                    val devAddr = res.device?.address
                    res.scanRecord?.let { record ->
                        val measurement = ChipseaScaleParser.parse(record, devAddr)
                        if (measurement != null) {
                            val emitted = _measurements.tryEmit(measurement)
                            Log.i(
                                "BleScaleScanner",
                                "Scale packet received: ${measurement.displayWeight} ${measurement.unit}, Z=${measurement.impedanceOhm} Ohm, locked=${measurement.isStabilized}, MAC=${measurement.macAddress}, emitted=$emitted"
                            )
                        }
                    }
                }
            }

            override fun onBatchScanResults(results: MutableList<ScanResult>?) {
                results?.forEach { result ->
                    val devAddr = result.device?.address
                    result.scanRecord?.let { record ->
                        val measurement = ChipseaScaleParser.parse(record, devAddr)
                        if (measurement != null) {
                            _measurements.tryEmit(measurement)
                        }
                    }
                }
            }

            override fun onScanFailed(errorCode: Int) {
                Log.e("BleScaleScanner", "BLE Scan failed with errorCode=$errorCode")
                _scannerState.value = BleScannerState.Error(BleScanError.ScanFailed(errorCode))
                activeCallback = null
            }
        }

        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .setReportDelay(0)
            .build()

        try {
            scanner.startScan(null, settings, scanCallback)
            activeCallback = scanCallback
            _scannerState.value = BleScannerState.Scanning
        } catch (_: SecurityException) {
            _scannerState.value = BleScannerState.MissingPermissions
            activeCallback = null
        } catch (e: Exception) {
            _scannerState.value = BleScannerState.Error(BleScanError.StartFailed(e.message))
            activeCallback = null
        }
    }

    @SuppressLint("MissingPermission")
    @Synchronized
    override fun stopScan() {
        val callback = activeCallback ?: return
        try {
            if (hasRequiredPermissions() && isBluetoothEnabled()) {
                leScanner?.stopScan(callback)
            }
        } catch (_: Exception) {
            // Ignore clean-up errors
        } finally {
            activeCallback = null
            if (_scannerState.value is BleScannerState.Scanning) {
                _scannerState.value = BleScannerState.Idle
            }
        }
    }

    override fun injectMeasurementForTesting(measurement: ScaleMeasurement) {
        _measurements.tryEmit(measurement)
    }

    companion object {
        fun getRequiredPermissions(): Array<String> {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                arrayOf(
                    Manifest.permission.BLUETOOTH_SCAN,
                    Manifest.permission.BLUETOOTH_CONNECT
                )
            } else {
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            }
        }
    }
}
