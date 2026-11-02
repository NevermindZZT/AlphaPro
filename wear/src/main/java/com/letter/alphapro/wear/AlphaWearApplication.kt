package com.letter.alphapro.wear

import android.app.Application
import com.letter.alphapro.core.bluetooth.SonyBleGattManager
import com.letter.alphapro.core.bluetooth.SonyBleScanner
import com.letter.alphapro.core.bluetooth.SonyRemoteShutterController
import com.letter.alphapro.core.location.AdaptiveLocationEngine
import com.letter.alphapro.core.location.PlatformLocationSource
import com.letter.alphapro.wear.data.WearPreferences
import com.letter.alphapro.wear.util.VibrationHelper

class AlphaWearApplication : Application() {
    lateinit var gattManager: SonyBleGattManager
        private set
    lateinit var remoteController: SonyRemoteShutterController
        private set
    lateinit var bleScanner: SonyBleScanner
        private set
    lateinit var locationEngine: AdaptiveLocationEngine
        private set
    lateinit var preferences: WearPreferences
        private set
    lateinit var vibrationHelper: VibrationHelper
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this

        gattManager = SonyBleGattManager(this)
        remoteController = SonyRemoteShutterController(gattManager)
        bleScanner = SonyBleScanner(this)
        // Use PlatformLocationSource to ensure compatibility on any Android/WearOS watch without GMS
        val locationSource = PlatformLocationSource(this)
        locationEngine = AdaptiveLocationEngine(locationSource)
        preferences = WearPreferences(this)
        vibrationHelper = VibrationHelper(this)
    }

    companion object {
        lateinit var instance: AlphaWearApplication
            private set
    }
}
