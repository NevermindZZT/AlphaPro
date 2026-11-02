package com.letter.alphapro.wear.data

import android.content.Context
import android.content.SharedPreferences

class WearPreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("alphapro_wear_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_LAST_DEVICE_ADDRESS = "last_device_address"
        private const val KEY_LAST_DEVICE_NAME = "last_device_name"
        private const val KEY_GPS_SYNC_ENABLED = "gps_sync_enabled"
        private const val KEY_VIBRATION_ENABLED = "vibration_enabled"
    }

    var lastDeviceAddress: String?
        get() = prefs.getString(KEY_LAST_DEVICE_ADDRESS, null)
        set(value) = prefs.edit().putString(KEY_LAST_DEVICE_ADDRESS, value).apply()

    var lastDeviceName: String?
        get() = prefs.getString(KEY_LAST_DEVICE_NAME, null)
        set(value) = prefs.edit().putString(KEY_LAST_DEVICE_NAME, value).apply()

    var isGpsSyncEnabled: Boolean
        get() = prefs.getBoolean(KEY_GPS_SYNC_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_GPS_SYNC_ENABLED, value).apply()

    var isVibrationEnabled: Boolean
        get() = prefs.getBoolean(KEY_VIBRATION_ENABLED, true)
        set(value) = prefs.edit().putBoolean(KEY_VIBRATION_ENABLED, value).apply()
}
