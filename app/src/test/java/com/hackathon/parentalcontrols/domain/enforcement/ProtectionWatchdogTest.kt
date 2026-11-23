package com.hackathon.parentalcontrols.domain.enforcement

import com.hackathon.parentalcontrols.domain.enforcement.ProtectionWatchdog.Finding
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ProtectionWatchdogTest {
    private val minute = 60_000L
    private val pkg = "com.hackathon.parentalcontrols"
    private val cls = "com.hackathon.parentalcontrols.platform.enforcement.GuardAccessibilityService"

    @Test fun `no findings when the service is on and the heartbeat is recent`() {
        assertTrue(ProtectionWatchdog.evaluate(lastBeatMillis = 0, nowMillis = 20 * minute, serviceEnabled = true).isEmpty())
    }

    @Test fun `a switched-off service is reported`() {
        assertEquals(listOf(Finding.ServiceOff), ProtectionWatchdog.evaluate(0, 10 * minute, serviceEnabled = false))
    }

    @Test fun `a long silence is reported as a gap and a first run is not`() {
        assertEquals(listOf(Finding.Gap(0, 60 * minute)), ProtectionWatchdog.evaluate(0, 60 * minute, serviceEnabled = true))
        assertTrue(ProtectionWatchdog.evaluate(null, 999 * minute, serviceEnabled = true).isEmpty())
    }

    @Test fun `both problems can be reported together`() {
        assertEquals(2, ProtectionWatchdog.evaluate(0, 90 * minute, serviceEnabled = false).size)
    }

    @Test fun `the enabled-services setting is parsed in full and abbreviated forms`() {
        assertTrue(ProtectionWatchdog.isServiceEnabled("$pkg/$cls", pkg, cls))
        assertTrue(ProtectionWatchdog.isServiceEnabled("other.app/.Svc:$pkg/.platform.enforcement.GuardAccessibilityService", pkg, cls))
        assertFalse(ProtectionWatchdog.isServiceEnabled("other.app/.Svc", pkg, cls))
        assertFalse(ProtectionWatchdog.isServiceEnabled(null, pkg, cls))
        assertFalse(ProtectionWatchdog.isServiceEnabled("", pkg, cls))
    }

    @Test fun `usb debugging and automatic time off are reported`() {
        assertEquals(listOf(Finding.UsbDebuggingOn), ProtectionWatchdog.evaluate(0, minute, serviceEnabled = true, usbDebuggingOn = true))
        assertEquals(listOf(Finding.AutoTimeOff), ProtectionWatchdog.evaluate(0, minute, serviceEnabled = true, autoTimeOn = false))
    }

    @Test fun `uninstall protection is reported only when it was on and is now off`() {
        assertEquals(listOf(Finding.UninstallProtectionOff), ProtectionWatchdog.evaluate(0, minute, true, adminWasActive = true, adminActive = false))
        assertTrue(ProtectionWatchdog.evaluate(0, minute, true, adminWasActive = false, adminActive = false).isEmpty())
        assertTrue(ProtectionWatchdog.evaluate(0, minute, true, adminWasActive = true, adminActive = true).isEmpty())
    }
}
