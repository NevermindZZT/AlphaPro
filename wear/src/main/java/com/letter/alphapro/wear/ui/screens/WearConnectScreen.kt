package com.letter.alphapro.wear.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.BluetoothSearching
import androidx.compose.material.icons.rounded.Camera
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.letter.alphapro.core.bluetooth.DiscoveredCamera
import com.letter.alphapro.core.bluetooth.SonyBleConnectionState
import com.letter.alphapro.wear.R
import com.letter.alphapro.wear.ui.components.WatchChip
import com.letter.alphapro.wear.ui.components.WatchTimeText
import com.letter.alphapro.wear.ui.theme.*

@Composable
fun WearConnectScreen(
    connectionState: SonyBleConnectionState,
    lastDeviceAddress: String?,
    lastDeviceName: String?,
    discoveredCameras: List<DiscoveredCamera>,
    isScanning: Boolean,
    onConnectCamera: (String) -> Unit,
    onReconnectLast: () -> Unit,
    onStartScan: () -> Unit,
    onStopScan: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isConnecting = connectionState is SonyBleConnectionState.Connecting

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(WatchBackground),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Top Time Text for Circular Screens
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(bottom = 2.dp)
            ) {
                WatchTimeText()
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.app_name),
                    color = SonyOrange,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
                if (isConnecting) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            color = SonyOrange,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(R.string.wear_status_connecting),
                            color = Color.LightGray,
                            fontSize = 10.sp
                        )
                    }
                } else if (connectionState is SonyBleConnectionState.Error) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = connectionState.message,
                        color = RecordingRed,
                        fontSize = 10.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // Quick Reconnect Chip (if previously connected)
        if (!lastDeviceAddress.isNullOrBlank() && !isConnecting) {
            item {
                WatchChip(
                    onClick = onReconnectLast,
                    primaryText = lastDeviceName ?: "Sony Camera",
                    secondaryText = "点击快速重连",
                    icon = Icons.Rounded.Refresh,
                    iconTint = FocusGreen,
                    containerColor = WatchSurfaceVariant,
                    height = 46.dp
                )
            }
        }

        // Start/Stop Scan Chip
        item {
            WatchChip(
                onClick = { if (isScanning) onStopScan() else onStartScan() },
                primaryText = if (isScanning) stringResource(R.string.wear_status_scanning) else stringResource(R.string.wear_btn_scan),
                secondaryText = if (isScanning) "正在搜索附近的索尼相机…" else null,
                icon = Icons.AutoMirrored.Rounded.BluetoothSearching,
                iconTint = Color.White,
                containerColor = if (isScanning) WatchSurface else SonyOrangeDark,
                height = 46.dp
            )
        }

        // Discovered Devices List
        if (discoveredCameras.isNotEmpty()) {
            items(discoveredCameras, key = { it.address }) { camera ->
                WatchChip(
                    onClick = { onConnectCamera(camera.address) },
                    primaryText = camera.name.ifBlank { "Sony Camera" },
                    secondaryText = "${camera.address} (${camera.rssi}dBm)",
                    icon = Icons.Rounded.Camera,
                    iconTint = if (camera.isSonyCamera) SonyOrange else Color.Gray,
                    containerColor = WatchSurface,
                    height = 46.dp
                )
            }
        } else if (isScanning) {
            item {
                Text(
                    text = "搜索中，请稍候…",
                    color = Color.Gray,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            }
        }

        // Bottom Spacer ensuring last item scrolls above the bottom circular chin
        item {
            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}
