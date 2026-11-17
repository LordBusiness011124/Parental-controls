package com.hackathon.parentalcontrols

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.runBlocking
import com.hackathon.parentalcontrols.domain.research.toCatalogApp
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
        val svc = com.hackathon.parentalcontrols.domain.research.ResearchService(container.aiProvider, com.hackathon.parentalcontrols.data.research.HttpPageFetcher(), container.aiGuard, onDebug = { println("RLIVE dbg " + it.replace('\n', ' ')) })
        val out = svc.research(androidx.test.platform.app.InstrumentationRegistry.getArguments().getString("pkg") ?: "com.discord")
        println("RLIVE message=${out.message}")
        val r = out.research
        println("RLIVE name=${r?.appNameGuess} dev=${r?.developerGuess} evidence=${r?.evidence?.size} skipped=${r?.skipped?.size}")
        r?.let { rr -> val a = container.scoreEngine.baseline(rr.toCatalogApp(), com.hackathon.parentalcontrols.domain.profile.AgeBand.AGE_13_15, java.time.Instant.now())
            println("RLIVE dims=${rr.dimensions.map { it.dimension.name.take(4) }} score=${a.score} label=${a.label} conf=${a.confidence.level} note=${rr.ratingNote}") }
        r?.pagesRead?.forEach { println("RLIVE read: $it") }
        r?.skipped?.take(20)?.forEach { println("RLIVE skipped: ${it.take(140)}") }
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

    @Test fun discoverStepTiming() = runBlocking {
        assumeTrue("Firebase AI is not configured", container.aiProvider.isConfigured)
        for (i in 1..2) {
            val t0 = System.nanoTime()
            val r = try { container.aiProvider.generate(com.hackathon.parentalcontrols.domain.research.ResearchPrompts.discoverUser("com.supercell.brawlstars"), com.hackathon.parentalcontrols.domain.research.ResearchPrompts.DISCOVER_SYSTEM) } catch (e: Exception) { "ERR ${e::class.java.simpleName}: ${e.message?.take(160)}" }
            println("RLIVE discover #$i took ${(System.nanoTime() - t0) / 1_000_000} ms -> ${r.take(140).replace('\n', ' ')}")
        }
    }
}
