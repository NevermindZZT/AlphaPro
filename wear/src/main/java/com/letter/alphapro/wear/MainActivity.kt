package com.letter.alphapro.wear

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.letter.alphapro.core.bluetooth.SonyBleConnectionState
import com.letter.alphapro.wear.service.WatchCameraService
import com.letter.alphapro.wear.ui.screens.WearConnectScreen
import com.letter.alphapro.wear.ui.screens.WearPermissionGate
import com.letter.alphapro.wear.ui.screens.WearShutterScreen
import com.letter.alphapro.wear.ui.screens.hasAllPermissions
import com.letter.alphapro.wear.ui.theme.AlphaWearTheme
import com.letter.alphapro.wear.ui.theme.WatchBackground
import com.letter.alphapro.wear.viewmodel.WearCameraViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: WearCameraViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // If permissions are already granted and we have a recorded camera, trigger auto-reconnect
        if (hasAllPermissions(this)) {
            WatchCameraService.start(this)
            val lastAddress = viewModel.lastDeviceAddress
            if (!lastAddress.isNullOrBlank() && viewModel.connectionState.value !is SonyBleConnectionState.Ready) {
                viewModel.reconnectLastCamera()
            }
        }

        setContent {
            AlphaWearTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = WatchBackground
                ) {
                    WearPermissionGate {
                        WearAppContent(viewModel = viewModel)
                    }
                }
            }
        }
    }
}

@Composable
fun WearAppContent(viewModel: WearCameraViewModel) {
    val connectionState by viewModel.connectionState.collectAsState()
    val remoteFeedback by viewModel.remoteFeedback.collectAsState()
    val isGpsSyncEnabled by viewModel.isGpsSyncEnabled.collectAsState()
    val isVibrationEnabled by viewModel.isVibrationEnabled.collectAsState()
    val currentLocation by viewModel.currentLocation.collectAsState()
    val discoveredCameras by viewModel.discoveredCameras.collectAsState()
    val isScanning by viewModel.isScanning.collectAsState()

    when (val state = connectionState) {
        is SonyBleConnectionState.Ready -> {
            WearShutterScreen(
                cameraName = state.deviceName,
                feedback = remoteFeedback,
                isGpsSyncEnabled = isGpsSyncEnabled,
                isVibrationEnabled = isVibrationEnabled,
                currentLocation = currentLocation,
                onShutterClick = { viewModel.takePhoto() },
                onFocusPress = { down -> viewModel.halfPressAf(down) },
                onToggleRecording = { viewModel.toggleMovieRecording() },
                onToggleGpsSync = { viewModel.toggleGpsSync() },
                onToggleVibration = { viewModel.toggleVibration() },
                onDisconnect = { viewModel.disconnectCamera() }
            )
        }
        else -> {
            WearConnectScreen(
                connectionState = state,
                lastDeviceAddress = viewModel.lastDeviceAddress,
                lastDeviceName = viewModel.lastDeviceName,
                discoveredCameras = discoveredCameras,
                isScanning = isScanning,
                onConnectCamera = { address -> viewModel.connectCamera(address) },
                onReconnectLast = { viewModel.reconnectLastCamera() },
                onStartScan = { viewModel.startScan() },
                onStopScan = { viewModel.stopScan() }
            )
        }
    }
}
