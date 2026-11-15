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
        val (e, err) = c.explanationService.explain(tiktok, a, req, aiEnabled = true)
        println("FBLIVE source=${e.source} model=${e.modelVersion} err=$err")
        println("FBLIVE summary=${e.payload.summary}")
        assertEquals("Fell back to offline: $err", ExplanationSource.AI, e.source)
    }
}
