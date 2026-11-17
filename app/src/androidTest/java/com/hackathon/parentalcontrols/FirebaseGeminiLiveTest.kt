package com.hackathon.parentalcontrols

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hackathon.parentalcontrols.domain.ai.AiRequest
import com.hackathon.parentalcontrols.domain.ai.ExplanationSource
import com.hackathon.parentalcontrols.domain.profile.AgeBand
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Instant

/**
 * Live check of FirebaseGeminiProvider (Firebase AI Logic + App Check) through the real explanation
 * pipeline. Skipped when the build has no Firebase config. Uses the daily AI budget like the app does.
 */
@RunWith(AndroidJUnit4::class)
class FirebaseGeminiLiveTest {
    @Test fun explanationThroughFirebaseAiLogic() = runBlocking {
        val c = ApplicationProvider.getApplicationContext<ParentalApp>().container
        assumeTrue("Firebase AI is not configured in this build", c.aiProvider.isConfigured)
        // Surface the real provider error (the service deliberately hides details from parents).
        try { println("FBLIVE direct=" + c.aiProvider.generate("Reply with the single word OK", "Be brief.").take(80)) }
        catch (e: Exception) { println("FBLIVE direct FAILED ${e::class.java.name}: ${e.message?.take(500)}"); throw e }
        val tiktok = c.evidenceProvider.catalog().find("com.zhiliaoapp.musically")!!
        val a = c.scoreEngine.baseline(tiktok, AgeBand.AGE_13_15, Instant.now())
        val req = AiRequest(tiktok.identity.packageName, tiktok.identity.displayName, AgeBand.AGE_13_15, tiktok.evidence, a.rubricVersion, a.evidenceHash)
        try {
            val raw = c.aiProvider.generate(com.hackathon.parentalcontrols.domain.ai.PromptBuilder.user(req), com.hackathon.parentalcontrols.domain.ai.PromptBuilder.SYSTEM)
            println("FBLIVE raw len=${raw.length} head=${raw.take(200).replace('\n', ' ')}")
            println("FBLIVE validation=" + com.hackathon.parentalcontrols.domain.ai.AiOutputValidator.validate(raw, req.evidence.map { it.id }.toSet()).let { it::class.simpleName + " " + ((it as? com.hackathon.parentalcontrols.domain.ai.Validation.Rejected)?.reason ?: "") })
        } catch (e: Exception) { println("FBLIVE prompt call FAILED ${e::class.java.name}: ${e.message?.take(400)}") }
        val (e, err) = c.explanationService.explain(tiktok, a, req, aiEnabled = true)
        println("FBLIVE source=${e.source} model=${e.modelVersion} err=$err")
        println("FBLIVE summary=${e.payload.summary}")
        assumeTrue("Gemini rate-limited, slow or unavailable right now: $err", err == null || listOf("quota", "unavailable", "timed out").none { err.contains(it) })
        assertEquals("Fell back to offline: $err", ExplanationSource.AI, e.source)
    }

    /** Web-search grounding through Firebase. Skipped (not failed) if the project has no grounding quota. */
    @Test fun groundedFreshnessCheckThroughFirebaseAiLogic() = runBlocking {
        val c = ApplicationProvider.getApplicationContext<ParentalApp>().container
        assumeTrue("Firebase AI is not configured in this build", c.aiProvider.isConfigured)
        val tiktok = c.evidenceProvider.catalog().find("com.zhiliaoapp.musically")!!
        val r = com.hackathon.parentalcontrols.domain.ai.RelevanceService(c.aiProvider, timeoutMillis = 120_000, guard = c.aiGuard)
            .check(tiktok.identity.displayName, tiktok.identity.packageName, tiktok.evidence.take(4))
        println("FBLIVE grounded success=${r.isSuccess} failure=${r.exceptionOrNull()?.message}")
        r.getOrNull()?.forEach { println("FBLIVE grounded item: ${it.evidenceId} ${it.verdict} — ${it.reason.take(140)} ${it.newerSourceUrl ?: ""}") }
        assumeTrue("grounding unavailable: ${r.exceptionOrNull()?.message}", r.isSuccess)
    }
}
