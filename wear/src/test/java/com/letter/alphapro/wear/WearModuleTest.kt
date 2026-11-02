package com.letter.alphapro.wear

import com.letter.alphapro.core.bluetooth.SonyRemoteFeedback
import com.letter.alphapro.core.bluetooth.SonyRemoteFeedbackParser
import com.letter.alphapro.wear.ui.screens.requiredPermissions
import org.junit.Assert.*
import org.junit.Test

class WearModuleTest {

    @Test
    fun testRequiredPermissionsIncludesLocationAndBluetooth() {
        val permissions = requiredPermissions().toList()
        assertTrue("Must require FINE_LOCATION", permissions.contains(android.Manifest.permission.ACCESS_FINE_LOCATION))
        assertTrue("Must require COARSE_LOCATION", permissions.contains(android.Manifest.permission.ACCESS_COARSE_LOCATION))
    }

    @Test
    fun testRemoteFeedbackFocusParsing() {
        val initial = SonyRemoteFeedback()
        // Sony AF focus acquired packet: [0x02, 0x3f, 0x20]
        val afPacket = byteArrayOf(0x02, 0x3f.toByte(), 0x20)
        val updated = SonyRemoteFeedbackParser.update(initial, afPacket)

        assertNotNull("Updated feedback must not be null", updated)
        assertTrue("Focus must be acquired", updated?.focusAcquired == true)
        assertEquals("Sequence should increment", 1L, updated?.sequence)
    }

    @Test
    fun testRemoteFeedbackRecordingParsing() {
        val initial = SonyRemoteFeedback()
        // Sony recording active packet: [0x02, 0xd5, 0x20]
        val recPacket = byteArrayOf(0x02, 0xd5.toByte(), 0x20)
        val updated = SonyRemoteFeedbackParser.update(initial, recPacket)

        assertNotNull("Updated feedback must not be null", updated)
        assertTrue("Recording must be active", updated?.recording == true)
    }
}
