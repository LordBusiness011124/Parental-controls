package com.hackathon.parentalcontrols.data.evidence

import com.hackathon.parentalcontrols.domain.profile.AgeBand
import com.hackathon.parentalcontrols.domain.scoring.ScoreEngine
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.time.Instant

class DemoCatalogTest {
    private val catalog = CatalogParser.parse(File("src/main/assets/catalog/demo_catalog.json").readText())
    private val now = Instant.parse("2026-11-14T12:00:00Z")

    @Test fun everyEntryIsLabeledDemoAndLinksAreHttps() {
        catalog.apps.forEach { app ->
            assertTrue(app.isDemo); assertTrue(app.identity.displayName.contains("FICTIONAL"))
            app.evidence.forEach { assertTrue(it.isDemo); assertTrue(it.sourceUrl.startsWith("https://")) }
        }
    }

    @Test fun allReferencedEvidenceIdsExist() {
        catalog.apps.forEach { app ->
            val ids = app.evidence.map { it.id }.toSet()
            assertEquals("duplicate ids in ${app.identity.packageName}", ids.size, app.evidence.size)
            app.dimensions.forEach { d ->
                assertTrue(ids.containsAll(d.evidenceIds)); d.mitigations.forEach { assertTrue(ids.containsAll(it.evidenceIds)) }
            }
        }
    }

    @Test fun completeAppsScoreAndIncompleteAppDoesNot() {
        val e = ScoreEngine()
        val byName = catalog.apps.associateBy { it.identity.packageName.substringAfterLast('.') }
        assertNotNull(e.baseline(byName.getValue("chatterbox"), AgeBand.AGE_13_15, now).score)
        assertNotNull(e.baseline(byName.getValue("blockquest"), AgeBand.AGE_13_15, now).score)
        assertNull(e.baseline(byName.getValue("cliploop"), AgeBand.AGE_13_15, now).score)
    }

    @Test fun scoreVariesByAge() {
        val e = ScoreEngine(); val chat = catalog.apps.first { it.identity.packageName.endsWith("chatterbox") }
        val scores = AgeBand.entries.map { e.baseline(chat, it, now).score!! }
        assertTrue(scores[0] < scores[1] && scores[1] < scores[2])
    }
}
