package com.hackathon.parentalcontrols

import com.hackathon.parentalcontrols.domain.enforcement.*
import com.hackathon.parentalcontrols.domain.policies.AppPolicy
import com.hackathon.parentalcontrols.domain.policies.PolicyDecision
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class EnforcementTest {
    private class MemStore : UsageStore {
        val m = HashMap<Pair<String, String>, Long>()
        override suspend fun load(dayKey: String, packageName: String) = m[dayKey to packageName] ?: 0L
        override suspend fun save(dayKey: String, packageName: String, durationMillis: Long, checkpointAt: Long) { m[dayKey to packageName] = durationMillis }
    }

    private var t = 0L
    private var day = "2026-11-14"
    private val store = MemStore()
    private fun acct(s: UsageStore = store) = UsageAccountant({ t }, { 1_000_000L + t }, { day }, s)
    private fun limit(min: Int) = AppPolicy(1, "p", PolicyDecision.APPROVED_WITH_LIMIT, min, 1, 0)

    @Test fun countsOnlyForegroundTimeAndSwitching() = runTest {
        val a = acct()
        a.onForeground("a"); t += 10_000; a.onForeground("b"); t += 5_000; a.onForeground(null); t += 99_000
        assertEquals(10_000, a.usedToday("a")); assertEquals(5_000, a.usedToday("b"))
    }

    @Test fun sameAppRepeatedForegroundEventsDoNotDoubleCount() = runTest {
        val a = acct(); a.onForeground("a"); t += 4_000; a.onForeground("a"); t += 4_000; a.onForeground("a")
        assertEquals(8_000, a.usedToday("a"))
    }

    @Test fun screenOffOrAllowlistedStopsCounting() = runTest {
        val a = acct(); a.onForeground("a"); t += 3_000; a.onForeground(null); t += 60_000; a.onForeground("a"); t += 2_000
        assertEquals(5_000, a.usedToday("a"))
    }

    @Test fun inFlightTimeIsVisibleBeforeAnyTick() = runTest {
        val a = acct(); a.onForeground("a"); t += 7_000
        assertEquals(7_000, a.usedToday("a"))
    }

    @Test fun processDeathLosesAtMostOneTick() = runTest {
        val a = acct(); a.onForeground("a"); t += 5_000; a.tick(); t += 4_000 // crash before next tick
        val restarted = acct(); assertEquals(5_000, restarted.usedToday("a"))
    }

    @Test fun totalsSurviveAndAccumulateAcrossRestarts() = runTest {
        var a = acct(); a.onForeground("a"); t += 5_000; a.onForeground(null)
        a = acct(); a.onForeground("a"); t += 5_000; a.onForeground(null)
        assertEquals(10_000, a.usedToday("a"))
    }

    @Test fun dailyResetUsesNewDayKey() = runTest {
        val a = acct(); a.onForeground("a"); t += 5_000; a.tick(); day = "2026-11-15"
        assertEquals(0, a.usedToday("a"))
        a.tick(); t += 3_000
        assertEquals(3_000, a.usedToday("a"))
        assertEquals(5_000, store.load("2026-11-14", "a"))
    }

    @Test fun reconcileOnlyRaisesTotals() = runTest {
        val a = acct(); a.onForeground("a"); t += 5_000; a.onForeground(null)
        a.reconcileTo("a", 2_000); assertEquals(5_000, a.usedToday("a"))
        a.reconcileTo("a", 9_000); assertEquals(9_000, a.usedToday("a"))
    }

    @Test fun verdictRules() {
        assertEquals(Verdict.Allow, EnforcementRules.verdict(null, 999_999_999))
        assertTrue(EnforcementRules.verdict(AppPolicy(1, "p", PolicyDecision.DENIED, null, 1, 0), 0) is Verdict.Block)
        assertEquals(Verdict.Allow, EnforcementRules.verdict(limit(1), 59_999))
        assertEquals(BlockReason.LIMIT_REACHED, (EnforcementRules.verdict(limit(1), 60_000) as Verdict.Block).reason)
        assertEquals(Verdict.Allow, EnforcementRules.verdict(AppPolicy(1, "p", PolicyDecision.APPROVED, null, 1, 0), 10_000_000))
        assertEquals(30_000L, EnforcementRules.remainingMillis(limit(1), 30_000))
        assertEquals(0L, EnforcementRules.remainingMillis(limit(1), 90_000))
    }

    @Test fun clockWatcherFlagsJumpsAndZoneChanges() {
        val w = ClockWatcher()
        assertNull(w.check(1_000_000, 0, "UTC"))
        assertNull(w.check(1_005_000, 5_000, "UTC"))
        assertNotNull(w.check(1_005_000 + 3_600_000, 10_000, "UTC"))
        assertNotNull(w.check(1_020_000 + 3_600_000, 25_000, "Asia/Tokyo"))
    }
}

class SettingsGuardTest {
    @org.junit.Test fun blocksPagesThatCanDisableOrWipeTheGuard() {
        listOf("com.android.settings.Settings\$AccessibilitySettingsActivity", "com.android.settings.applications.InstalledAppDetails",
            "com.android.settings.Settings\$DateTimeSettingsActivity", "com.android.settings.deviceadminadd.DeviceAdminAdd", "com.android.settings.Settings\$AppInfoActivity")
            .forEach { org.junit.Assert.assertTrue(it, SettingsGuard.isSensitive("com.android.settings", it)) }
    }

    @org.junit.Test fun leavesEverydaySettingsAndOtherAppsAlone() {
        listOf("com.android.settings.Settings", "com.android.settings.wifi.WifiSettings", "com.android.settings.Settings\$BluetoothSettingsActivity")
            .forEach { org.junit.Assert.assertFalse(it, SettingsGuard.isSensitive("com.android.settings", it)) }
        org.junit.Assert.assertFalse(SettingsGuard.isSensitive("com.other.app", "com.other.AccessibilityActivity"))
        org.junit.Assert.assertFalse(SettingsGuard.isSensitive("com.android.settings", null))
    }

    @org.junit.Test fun parentGraceWindowStaysOpenAfterRelocking() {
        var t = 0L; val s = com.hackathon.parentalcontrols.ui.session.SessionManager({ t })
        org.junit.Assert.assertFalse(s.unlockedWithin(SettingsGuard.PARENT_GRACE_MILLIS))
        s.enterParentMode(); s.enterChildMode(); t = 60_000
        org.junit.Assert.assertTrue(s.unlockedWithin(SettingsGuard.PARENT_GRACE_MILLIS))
        t = SettingsGuard.PARENT_GRACE_MILLIS + 1
        org.junit.Assert.assertFalse(s.unlockedWithin(SettingsGuard.PARENT_GRACE_MILLIS))
    }
}
