package com.hackathon.parentalcontrols.domain.enforcement

import com.hackathon.parentalcontrols.domain.policies.AppPolicy
import com.hackathon.parentalcontrols.domain.policies.PolicyDecision
import com.hackathon.parentalcontrols.domain.profile.InstalledApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StrictModeTest {
    private fun policy(pkg: String, d: PolicyDecision = PolicyDecision.APPROVED, limit: Int? = null) = AppPolicy(1, pkg, d, limit, 1, 0)

    @Test fun `an undecided app is allowed when strict mode is off`() {
        assertEquals(Verdict.Allow, EnforcementRules.verdict(null, 0, blockUnreviewed = false))
    }

    @Test fun `an undecided downloaded app is blocked when strict mode is on`() {
        val v = EnforcementRules.verdict(null, 0, blockUnreviewed = true)
        assertTrue(v is Verdict.Block && v.reason == BlockReason.NOT_REVIEWED)
    }

    @Test fun `a parent decision always wins over strict mode`() {
        assertEquals(Verdict.Allow, EnforcementRules.verdict(policy("a.b"), 0, blockUnreviewed = true))
        val denied = EnforcementRules.verdict(policy("a.b", PolicyDecision.DENIED), 0, blockUnreviewed = true)
        assertTrue(denied is Verdict.Block && denied.reason == BlockReason.DENIED)
        val limited = EnforcementRules.verdict(policy("a.b", PolicyDecision.APPROVED_WITH_LIMIT, 10), 11 * 60_000L, blockUnreviewed = true)
        assertTrue(limited is Verdict.Block && limited.reason == BlockReason.LIMIT_REACHED)
    }

    @Test fun `new apps lists only undecided non-system apps other than this one`() {
        val apps = listOf(
            InstalledApp("com.example.game", "Zed Game", null, false),
            InstalledApp("com.example.chat", "alpha chat", null, false),
            InstalledApp("com.android.camera", "Camera", null, true),
            InstalledApp("com.hackathon.parentalcontrols", "Family App Check", null, false),
            InstalledApp("com.example.known", "Known", null, false),
        )
        val pending = NewApps.pending(apps, listOf(policy("com.example.known", PolicyDecision.DENIED)), "com.hackathon.parentalcontrols")
        assertEquals(listOf("com.example.chat", "com.example.game"), pending.map { it.packageName })
    }
}
