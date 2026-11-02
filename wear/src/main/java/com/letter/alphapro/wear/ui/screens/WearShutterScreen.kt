package com.letter.alphapro.wear.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FiberManualRecord
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.GpsNotFixed
import androidx.compose.material.icons.rounded.GpsOff
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.letter.alphapro.core.bluetooth.SonyRemoteFeedback
import com.letter.alphapro.core.location.GeoCoordinate
import com.letter.alphapro.wear.R
import com.letter.alphapro.wear.ui.components.WatchChip
import com.letter.alphapro.wear.ui.components.WatchPageIndicator
import com.letter.alphapro.wear.ui.components.WatchTimeText
import com.letter.alphapro.wear.ui.theme.*

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WearShutterScreen(
    cameraName: String,
    feedback: SonyRemoteFeedback,
    isGpsSyncEnabled: Boolean,
    isVibrationEnabled: Boolean,
    currentLocation: GeoCoordinate?,
    onShutterClick: () -> Unit,
    onFocusPress: (Boolean) -> Unit,
    onToggleRecording: () -> Unit,
    onToggleGpsSync: () -> Unit,
    onToggleVibration: () -> Unit,
    onDisconnect: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 2 })

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(WatchBackground)
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            when (page) {
                0 -> ShutterControlPage(
                    cameraName = cameraName,
                    feedback = feedback,
                    isGpsSyncEnabled = isGpsSyncEnabled,
                    currentLocation = currentLocation,
                    onShutterClick = onShutterClick,
                    onFocusPress = onFocusPress,
                    onToggleRecording = onToggleRecording
                )
                1 -> CameraSettingsPage(
                    cameraName = cameraName,
                    isGpsSyncEnabled = isGpsSyncEnabled,
                    isVibrationEnabled = isVibrationEnabled,
                    currentLocation = currentLocation,
                    onToggleGpsSync = onToggleGpsSync,
                    onToggleVibration = onToggleVibration,
                    onDisconnect = onDisconnect
                )
            }
        }

        // Bottom Page Indicator centered at the bottom safe arc
        WatchPageIndicator(
            pageCount = 2,
            currentPage = pagerState.currentPage,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 6.dp)
        )
    }
}

/**
 * Page 1: Dedicated Camera Triggering Page, strictly centered for circular watch screens.
 */
@Composable
private fun ShutterControlPage(
    cameraName: String,
    feedback: SonyRemoteFeedback,
    isGpsSyncEnabled: Boolean,
    currentLocation: GeoCoordinate?,
    onShutterClick: () -> Unit,
    onFocusPress: (Boolean) -> Unit,
    onToggleRecording: () -> Unit
) {
    val isRecording = feedback.recording == true
    val isFocusAcquired = feedback.focusAcquired == true
    val isShutterActive = feedback.shutterActive == true

    val infiniteTransition = rememberInfiniteTransition(label = "recording_pulse")
    val recordingAlpha by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "recording_alpha"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Top Section: TimeText + Centered status pill
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(top = 2.dp)
        ) {
            WatchTimeText()
            Spacer(modifier = Modifier.height(2.dp))
            // Minimalist centered status capsule: [status-dot CameraName · GPS]
            Surface(
                shape = RoundedCornerShape(percent = 50),
                color = WatchSurfaceVariant,
                modifier = Modifier.height(20.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(if (isFocusAcquired) FocusGreen else SonyOrange)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = cameraName,
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (isGpsSyncEnabled) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "·",
                            color = Color.Gray,
                            fontSize = 10.sp
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = if (currentLocation != null) Icons.Rounded.GpsFixed else Icons.Rounded.GpsNotFixed,
                            contentDescription = null,
                            tint = if (currentLocation != null) FocusGreen else SonyOrange,
                            modifier = Modifier.size(10.dp)
                        )
                    }
                }
            }
        }

        // Center Section: Big Circular Shutter Button with tactile spring feedback
        var isPressed by remember { mutableStateOf(false) }
        val buttonScale by animateFloatAsState(
            targetValue = if (isPressed || isShutterActive) 0.88f else 1.0f,
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
            label = "shutter_scale"
        )

        Box(
            modifier = Modifier
                .size(86.dp)
                .scale(buttonScale)
                .clip(CircleShape)
                .background(Color.White)
                .border(3.5.dp, if (isFocusAcquired) FocusGreen else SonyOrange, CircleShape)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onPress = {
                            isPressed = true
                            onShutterClick()
                            tryAwaitRelease()
                            isPressed = false
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(SonyOrange),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.wear_btn_shutter),
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )
            }
        }

        // Bottom Section: Centered Compact Pill Buttons (AF Focus & Movie Record)
        // Grouped closely in the center (total width ~140dp) to avoid round screen clipping
        Row(
            modifier = Modifier
                .padding(bottom = 14.dp)
                .wrapContentWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // AF Focus Button
            var isAfPressed by remember { mutableStateOf(false) }
            val afBgColor by animateColorAsState(
                targetValue = when {
                    isFocusAcquired -> FocusGreen
                    isAfPressed -> SonyOrangeDark
                    else -> WatchSurfaceVariant
                },
                label = "af_bg"
            )

            Surface(
                shape = RoundedCornerShape(percent = 50),
                color = afBgColor,
                modifier = Modifier
                    .width(66.dp)
                    .height(34.dp)
                    .clip(RoundedCornerShape(percent = 50))
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onPress = {
                                isAfPressed = true
                                onFocusPress(true)
                                tryAwaitRelease()
                                isAfPressed = false
                                onFocusPress(false)
                            }
                        )
                    }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = stringResource(R.string.wear_btn_focus),
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }
            }

            // Movie Recording Toggle Button
            val recBgColor = if (isRecording) RecordingRed else WatchSurfaceVariant
            Surface(
                onClick = onToggleRecording,
                shape = RoundedCornerShape(percent = 50),
                color = recBgColor,
                modifier = Modifier
                    .width(66.dp)
                    .height(34.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = if (isRecording) Icons.Rounded.Stop else Icons.Rounded.FiberManualRecord,
                        contentDescription = null,
                        tint = if (isRecording) Color.White.copy(alpha = recordingAlpha) else RecordingRed,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = if (isRecording) stringResource(R.string.wear_btn_record_stop) else stringResource(R.string.wear_btn_record_start),
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}

/**
 * Page 2: Settings & Status details page for circular screens.
 */
@Composable
private fun CameraSettingsPage(
    cameraName: String,
    isGpsSyncEnabled: Boolean,
    isVibrationEnabled: Boolean,
    currentLocation: GeoCoordinate?,
    onToggleGpsSync: () -> Unit,
    onToggleVibration: () -> Unit,
    onDisconnect: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        WatchTimeText(modifier = Modifier.padding(top = 2.dp))

        // GPS Sync Toggle Chip
        val gpsDetail = when {
            !isGpsSyncEnabled -> stringResource(R.string.wear_gps_status_disabled)
            currentLocation != null -> "±${currentLocation.accuracy.toInt()}m (${String.format("%.2f", currentLocation.latitude)}, ${String.format("%.2f", currentLocation.longitude)})"
            else -> stringResource(R.string.wear_gps_status_locating)
        }
        WatchChip(
            onClick = onToggleGpsSync,
            primaryText = stringResource(R.string.wear_gps_toggle),
            secondaryText = gpsDetail,
            icon = if (isGpsSyncEnabled && currentLocation != null) Icons.Rounded.GpsFixed else if (isGpsSyncEnabled) Icons.Rounded.GpsNotFixed else Icons.Rounded.GpsOff,
            iconTint = if (isGpsSyncEnabled && currentLocation != null) FocusGreen else if (isGpsSyncEnabled) SonyOrange else Color.Gray,
            height = 44.dp
        )

        // Haptic Vibration Toggle Chip
        WatchChip(
            onClick = onToggleVibration,
            primaryText = "触感反馈",
            secondaryText = if (isVibrationEnabled) "已开启" else "已关闭",
            icon = Icons.Rounded.Vibration,
            iconTint = if (isVibrationEnabled) SonyOrange else Color.Gray,
            height = 44.dp
        )

        // Disconnect Button
        WatchChip(
            onClick = onDisconnect,
            primaryText = stringResource(R.string.wear_btn_disconnect),
            secondaryText = cameraName,
            icon = Icons.Rounded.PowerSettingsNew,
            iconTint = RecordingRed,
            containerColor = Color(0xFF281414),
            height = 44.dp
        )
    }
}
