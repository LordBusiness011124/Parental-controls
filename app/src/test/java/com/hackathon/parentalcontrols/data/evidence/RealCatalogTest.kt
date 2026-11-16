package com.hackathon.parentalcontrols.data.evidence

import com.hackathon.parentalcontrols.domain.evidence.EvidenceStatus
import com.hackathon.parentalcontrols.domain.profile.AgeBand
import com.hackathon.parentalcontrols.domain.scoring.ScoreEngine
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.time.Instant
import java.time.LocalDate

/** Provenance rules for the real catalog: nothing ships without a source, a quote, and consistent references. */
class RealCatalogTest {
    private val catalog = CatalogParser.parse(File("src/main/assets/catalog/real_catalog.json").readText())
    private val now = Instant.parse("2026-11-15T12:00:00Z")

    @Test fun everyEvidenceItemHasHttpsSourceQuoteAndIsNotDemo() {
        catalog.apps.forEach { app ->
            assertFalse(app.isDemo)
            app.evidence.forEach {
                assertFalse(it.isDemo)
                assertTrue("${it.id} url", it.sourceUrl.startsWith("https://"))
                assertTrue("${it.id} quote", !it.quote.isNullOrBlank())
                assertTrue("${it.id} claim", it.claim.isNotBlank() && it.publisher.isNotBlank())
                assertFalse("${it.id} must not be checked in the future", it.checkedAt.isAfter(LocalDate.parse("2026-11-15")))
                it.publishedAt?.let { p -> assertFalse("${it.id} published in the future", p.isAfter(LocalDate.parse("2026-11-15"))) }
            }
        }
    }

    @Test fun idsAreUniqueAndAllReferencesResolve() {
        catalog.apps.forEach { app ->
            val ids = app.evidence.map { it.id }
            assertEquals(ids.toSet().size, ids.size)
            app.dimensions.forEach { d ->
                assertTrue(ids.containsAll(d.evidenceIds)); d.mitigations.forEach { m -> assertTrue(ids.containsAll(m.evidenceIds)); assertEquals(d.dimension, m.dimension) }
            }
        }
    }

    @Test fun incidentsNeverClaimResolvedWithoutASourceStatement() {
        // Statuses come from the research files; RESOLVED must be backed by a stated response.
        catalog.apps.flatMap { it.evidence }.filter { it.status == EvidenceStatus.RESOLVED }.forEach { assertFalse("${it.id} needs a response", it.response.isNullOrBlank() && it.claim.isBlank()) }
    }

    @Test fun incidentClaimsAlwaysCarryAnIncidentStatus() {
        val incidents = setOf(com.hackathon.parentalcontrols.domain.evidence.ClaimType.BREACH, com.hackathon.parentalcontrols.domain.evidence.ClaimType.VULNERABILITY,
            com.hackathon.parentalcontrols.domain.evidence.ClaimType.REGULATORY_ACTION, com.hackathon.parentalcontrols.domain.evidence.ClaimType.ALLEGATION)
        catalog.apps.flatMap { it.evidence }.forEach {
            if (it.claimType in incidents) assertNotEquals("${it.id} incident without status", EvidenceStatus.NOT_APPLICABLE, it.status)
            else assertEquals("${it.id} non-incident must be NOT_APPLICABLE", EvidenceStatus.NOT_APPLICABLE, it.status)
            if (it.status == EvidenceStatus.RESOLVED) assertFalse("${it.id} RESOLVED needs a stated response", it.response.isNullOrBlank())
        }
    }

    @Test fun onlyFullyEvidencedAppsAreScored() {
        val e = ScoreEngine()
        val scored = catalog.apps.filter { e.baseline(it, AgeBand.AGE_13_15, now).score != null }.map { it.identity.displayName }.toSet()
        assertEquals(setOf("TikTok", "Roblox", "Instagram", "Discord", "Duolingo", "YouTube", "YouTube Kids", "Snapchat", "Spotify", "Netflix", "Clash Royale", "Minecraft", "Pinterest", "Signal", "Reddit", "X", "Pokémon GO", "BeReal"), scored)
        // Missing dimensions never produce a number.
        listOf("WhatsApp", "Telegram", "Candy Crush Saga", "Google Classroom", "Among Us", "Kahoot!", "Subway Surfers", "Zoom").forEach { n ->
            assertNull(n, e.baseline(catalog.apps.first { it.identity.displayName == n }, AgeBand.AGE_13_15, now).score)
        }
    }

    @Test fun thinEvidenceKeepsConfidenceBelowHigh() {
        val e = ScoreEngine()
        catalog.apps.forEach { app -> AgeBand.entries.forEach { a ->
            val r = e.baseline(app, a, now)
            if (r.score != null) assertTrue("${app.identity.displayName}/$a", r.confidence.level.ordinal < 2)
        } }
    }

    @Test fun incompleteCoverageIsNeverHighConfidence() {
        val e = ScoreEngine()
        catalog.apps.filter { e.baseline(it, AgeBand.AGE_13_15, now).score == null }.forEach {
            assertNotEquals(it.identity.displayName, "HIGH", e.baseline(it, AgeBand.AGE_13_15, now).confidence.level.name)
        }
    }

    @Test fun ageSpecificMitigationsDoNotLeakToOtherAgeBands() {
        val tiktok = catalog.apps.first { it.identity.displayName == "TikTok" }
        val e = ScoreEngine()
        val stranger = { a: AgeBand -> e.baseline(tiktok, a, now).dimensionResults.first { it.dimension.name == "STRANGER_CONTACT" } }
        assertTrue(stranger(AgeBand.AGE_13_15).mitigationEffectiveness > 0.0)
        assertEquals(0.0, stranger(AgeBand.AGE_16_17).mitigationEffectiveness, 0.0)   // under-16 DM rule does not apply to 16-17
        assertTrue(stranger(AgeBand.AGE_16_17).rejectedMitigations.any { it.reason.contains("age band") })
    }

    @Test fun underageProfileIsFlaggedForMinimumAge() {
        val tiktok = catalog.apps.first { it.identity.displayName == "TikTok" }
        val flags = ScoreEngine().baseline(tiktok, AgeBand.UNDER_13, now).flags.map { it.type.name }
        assertTrue("BELOW_MINIMUM_AGE" in flags)
    }
}
