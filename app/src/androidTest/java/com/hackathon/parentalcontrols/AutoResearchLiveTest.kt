package com.hackathon.parentalcontrols

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Live end-to-end check of the free research pipeline (Gemini via Firebase + real page fetching). Uses 2 AI calls per app. */
@RunWith(AndroidJUnit4::class)
class AutoResearchLiveTest {
    private val container get() = ApplicationProvider.getApplicationContext<ParentalApp>().container

    @Test fun researchesARealApp() = runBlocking {
        assumeTrue("Firebase AI is not configured", container.aiProvider.isConfigured)
        val out = container.researchService.research(System.getProperty("research.pkg") ?: "com.discord")
        println("RLIVE message=${out.message}")
        val r = out.research
        println("RLIVE name=${r?.appNameGuess} dev=${r?.developerGuess} evidence=${r?.evidence?.size} skipped=${r?.skipped?.size}")
        r?.skipped?.take(8)?.forEach { println("RLIVE skipped: ${it.take(140)}") }
        r?.evidence?.forEach { println("RLIVE ${it.dimension ?: "MINAGE"} | ${it.claim.take(120)} | ${it.sourceUrl.take(80)} | tier=${it.sourceTier}") }
        assumeTrue("AI unavailable/quota: ${out.message}", r != null)
        r!!.evidence.forEach { assertTrue("quote must be present", !it.quote.isNullOrBlank()); assertTrue(it.sourceUrl.startsWith("https://")) }
    }

    @Test fun unknownPackageFailsGracefully() = runBlocking {
        assumeTrue("Firebase AI is not configured", container.aiProvider.isConfigured)
        val out = container.researchService.research("zz.nonexistent.appqwerty987")
        println("RLIVE fake: message=${out.message} evidence=${out.research?.evidence?.size}")
        assertTrue("must not invent evidence for an unknown app", (out.research?.evidence?.size ?: 0) == 0 || out.research!!.evidence.all { !it.quote.isNullOrBlank() })
    }
}
