package com.letter.alphapro.wear.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.letter.alphapro.core.bluetooth.DiscoveredCamera
import com.letter.alphapro.core.bluetooth.SonyBleConnectionState
import com.letter.alphapro.core.bluetooth.SonyRemoteFeedback
import com.letter.alphapro.core.location.GeoCoordinate
import com.letter.alphapro.wear.AlphaWearApplication
import com.letter.alphapro.wear.service.WatchCameraService
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class WearCameraViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as AlphaWearApplication
    private val gattManager = app.gattManager
    private val remoteController = app.remoteController
    private val bleScanner = app.bleScanner
    private val locationEngine = app.locationEngine
    private val preferences = app.preferences
    private val vibrationHelper = app.vibrationHelper

    val connectionState: StateFlow<SonyBleConnectionState> = gattManager.connectionState
    val remoteFeedback: StateFlow<SonyRemoteFeedback> = gattManager.remoteFeedback

    private val _isGpsSyncEnabled = MutableStateFlow(preferences.isGpsSyncEnabled)
    val isGpsSyncEnabled: StateFlow<Boolean> = _isGpsSyncEnabled.asStateFlow()

    private val _isVibrationEnabled = MutableStateFlow(preferences.isVibrationEnabled)
    val isVibrationEnabled: StateFlow<Boolean> = _isVibrationEnabled.asStateFlow()

    private val _currentLocation = MutableStateFlow<GeoCoordinate?>(null)
    val currentLocation: StateFlow<GeoCoordinate?> = _currentLocation.asStateFlow()

    private val _discoveredCameras = MutableStateFlow<List<DiscoveredCamera>>(emptyList())
    val discoveredCameras: StateFlow<List<DiscoveredCamera>> = _discoveredCameras.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    val lastDeviceAddress: String? get() = preferences.lastDeviceAddress
    val lastDeviceName: String? get() = preferences.lastDeviceName

    private var scanJob: Job? = null
    private var locationCollectorJob: Job? = null

    init {
        // Collect location updates for UI display
        locationCollectorJob = viewModelScope.launch {
            locationEngine.getFilteredLocationUpdates().collect { coord ->
                _currentLocation.value = coord
            }
        }

        // Monitor remote feedback for haptic notification (e.g. Focus acquired)
        viewModelScope.launch {
            var lastFocus = false
            remoteFeedback.collect { feedback ->
                val focusNow = feedback.focusAcquired == true
                if (focusNow && !lastFocus && preferences.isVibrationEnabled) {
                    vibrationHelper.vibrateFocusLock()
                }
                lastFocus = focusNow
            }
        }
    }

    fun startScan() {
        if (_isScanning.value) return
        _isScanning.value = true
        scanJob?.cancel()
        scanJob = viewModelScope.launch {
            try {
                // Scan Sony cameras with stable insertion order
                bleScanner.startScan(sonyOnly = false).collect { list ->
                    _discoveredCameras.value = list
                }
            } finally {
                _isScanning.value = false
            }
        }
    }

    fun stopScan() {
        scanJob?.cancel()
        scanJob = null
        _isScanning.value = false
    }

    fun connectCamera(address: String) {
        stopScan()
        WatchCameraService.connect(getApplication(), address)
    }

    fun disconnectCamera() {
        WatchCameraService.disconnect(getApplication())
    }

    fun reconnectLastCamera() {
        val lastAddr = lastDeviceAddress ?: return
        connectCamera(lastAddr)
    }

    fun takePhoto() {
        viewModelScope.launch {
            if (preferences.isVibrationEnabled) {
                vibrationHelper.vibrateClick()
            }
            remoteController.takePhoto()
        }
    }

    fun halfPressAf(down: Boolean) {
        viewModelScope.launch {
            if (down) {
                remoteController.halfPressAfDown()
            } else {
                remoteController.halfPressAfUp()
            }
        }
    }

    fun toggleMovieRecording() {
        viewModelScope.launch {
            if (preferences.isVibrationEnabled) {
                vibrationHelper.vibrateRecordToggle()
            }
            remoteController.toggleMovieRecording()
        }
    }

    fun toggleGpsSync() {
        val newSetting = !_isGpsSyncEnabled.value
        preferences.isGpsSyncEnabled = newSetting
        _isGpsSyncEnabled.value = newSetting
    }

    fun toggleVibration() {
        val newSetting = !preferences.isVibrationEnabled
        preferences.isVibrationEnabled = newSetting
        _isVibrationEnabled.value = newSetting
    }

    override fun onCleared() {
        super.onCleared()
        scanJob?.cancel()
        locationCollectorJob?.cancel()
    }
}
