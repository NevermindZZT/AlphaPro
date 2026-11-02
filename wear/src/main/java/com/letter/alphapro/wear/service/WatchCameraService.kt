package com.letter.alphapro.wear.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.letter.alphapro.core.bluetooth.SonyBleConnectionState
import com.letter.alphapro.wear.AlphaWearApplication
import com.letter.alphapro.wear.MainActivity
import com.letter.alphapro.wear.R
import kotlinx.coroutines.*

class WatchCameraService : Service() {

    companion object {
        const val CHANNEL_ID = "alphapro_wear_channel"
        const val NOTIFICATION_ID = 2001

        const val ACTION_START = "com.letter.alphapro.wear.action.START"
        const val ACTION_CONNECT = "com.letter.alphapro.wear.action.CONNECT"
        const val ACTION_DISCONNECT = "com.letter.alphapro.wear.action.DISCONNECT"
        const val ACTION_STOP = "com.letter.alphapro.wear.action.STOP"

        const val EXTRA_DEVICE_ADDRESS = "extra_device_address"

        fun start(context: Context) {
            val intent = Intent(context, WatchCameraService::class.java).apply {
                action = ACTION_START
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun connect(context: Context, address: String) {
            val intent = Intent(context, WatchCameraService::class.java).apply {
                action = ACTION_CONNECT
                putExtra(EXTRA_DEVICE_ADDRESS, address)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun disconnect(context: Context) {
            val intent = Intent(context, WatchCameraService::class.java).apply {
                action = ACTION_DISCONNECT
            }
            context.startService(intent)
        }

        fun stop(context: Context) {
            val intent = Intent(context, WatchCameraService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }

    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var locationJob: Job? = null
    private var connectionJob: Job? = null

    private val app by lazy { AlphaWearApplication.instance }
    private val gattManager by lazy { app.gattManager }
    private val locationEngine by lazy { app.locationEngine }
    private val preferences by lazy { app.preferences }

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val initialNotification = buildNotification(
            title = getString(R.string.wear_notification_title),
            content = getString(R.string.wear_status_connecting)
        )

        val serviceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION or ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE
        } else {
            0
        }
        ServiceCompat.startForeground(this, NOTIFICATION_ID, initialNotification, serviceType)

        when (intent?.action) {
            ACTION_CONNECT -> {
                val address = intent.getStringExtra(EXTRA_DEVICE_ADDRESS)
                if (!address.isNullOrBlank()) {
                    preferences.lastDeviceAddress = address
                    gattManager.connect(address)
                }
            }
            ACTION_DISCONNECT -> {
                gattManager.disconnect()
            }
            ACTION_STOP -> {
                gattManager.disconnect()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
        }

        ensureLoopsRunning()
        return START_STICKY
    }

    private fun ensureLoopsRunning() {
        if (connectionJob == null || connectionJob?.isActive == false) {
            connectionJob = serviceScope.launch {
                gattManager.connectionState.collect { state ->
                    updateNotificationForState(state)
                }
            }
        }

        if (locationJob == null || locationJob?.isActive == false) {
            locationJob = serviceScope.launch {
                locationEngine.getFilteredLocationUpdates().collect { coord ->
                    if (preferences.isGpsSyncEnabled && gattManager.connectionState.value is SonyBleConnectionState.Ready) {
                        gattManager.sendLocation(coord.latitude, coord.longitude)
                    }
                }
            }
        }
    }

    private fun updateNotificationForState(state: SonyBleConnectionState) {
        val text = when (state) {
            is SonyBleConnectionState.Ready -> {
                preferences.lastDeviceName = state.deviceName
                getString(R.string.wear_status_ready) + ": " + state.deviceName
            }
            is SonyBleConnectionState.Connecting,
            is SonyBleConnectionState.Pairing,
            is SonyBleConnectionState.DiscoveringServices,
            is SonyBleConnectionState.Handshaking -> getString(R.string.wear_status_connecting)
            is SonyBleConnectionState.Disconnected -> getString(R.string.wear_status_disconnected)
            is SonyBleConnectionState.Error -> state.message
        }
        val notification = buildNotification(
            title = getString(R.string.wear_notification_title),
            content = text
        )
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(NOTIFICATION_ID, notification)
    }

    private fun buildNotification(title: String, content: String): Notification {
        val pendingIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0)
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(content)
            .setSmallIcon(R.drawable.ic_launcher_monochrome)
            .setOngoing(true)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.wear_notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.wear_notification_channel_desc)
            }
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
