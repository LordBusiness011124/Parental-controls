package com.hackathon.parentalcontrols

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.hackathon.parentalcontrols.domain.ai.ModelLocation
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Live hybrid check: reports whether Gemini Nano exists here and where the child-search lookup ran. */
@RunWith(AndroidJUnit4::class)
class HybridInferenceLiveTest {
    @Test fun childSearchLookupReportsWhereItRan() = runBlocking {
        val c = ApplicationProvider.getApplicationContext<ParentalApp>().container
        assumeTrue("Firebase AI is not configured in this build", c.aiProvider.isConfigured)
        println("HYBRID onDeviceStatus=" + c.aiProvider.onDeviceStatus())
        try { val r = c.aiProvider.generateLocalFirst("Reply with the single word OK", "Be brief."); println("HYBRID direct location=${r.location} text=${r.text.take(60)}") } catch (e: Exception) { println("HYBRID direct FAILED ${e::class.java.name}: ${e.message?.take(400)}") }
        val out = try { c.researchService.resolvePackage("Twitch") } catch (e: Exception) { println("HYBRID FAILED ${e::class.java.name}: ${e.message}"); throw e }
        println("HYBRID resolve pkg=${out.packageName} location=${out.location} msg=${out.message}")
        assumeTrue("Gemini unavailable/quota: ${out.message}", out.packageName != null)
        assertTrue(out.location == ModelLocation.ON_DEVICE || out.location == ModelLocation.CLOUD)
    }
}
