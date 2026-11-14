package com.hackathon.parentalcontrols

import com.hackathon.parentalcontrols.data.evidence.CatalogParser
import com.hackathon.parentalcontrols.domain.ai.*
import com.hackathon.parentalcontrols.domain.profile.AgeBand
import com.hackathon.parentalcontrols.domain.scoring.ScoreEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.time.Instant

class AiTest {
    private val app = CatalogParser.parse(File("src/main/assets/catalog/demo_catalog.json").readText()).apps.first()
    private val assessment = ScoreEngine().baseline(app, AgeBand.AGE_13_15, Instant.parse("2026-11-14T00:00:00Z"))
    private val req = AiRequest(app.identity.packageName, app.identity.displayName, AgeBand.AGE_13_15, app.evidence, assessment.rubricVersion, assessment.evidenceHash)
    private val ids = app.evidence.map { it.id }.toSet()
    private val goodId = app.evidence.first().id
    private fun good(id: String = goodId) = """{"summary":"s","risks":[{"text":"r","evidenceIds":["$id"]}],"mitigations":[],"unknowns":["u"],"disclaimer":"d"}"""

    private class FakeProvider(var configured: Boolean = true, val behavior: suspend (Int) -> String) : AiExplanationProvider {
        var calls = 0; var lastPrompt = ""
        override val modelVersion = "m1"
        override val isConfigured get() = configured
        override suspend fun generate(prompt: String, system: String, grounded: Boolean): String { lastPrompt = prompt; return behavior(++calls) }
    }

    @Test fun acceptsValidOutputAndFencedJson() {
        assertTrue(AiOutputValidator.validate(good(), ids) is Validation.Ok)
        assertTrue(AiOutputValidator.validate("```json\n${good()}\n```", ids) is Validation.Ok)
    }

    @Test fun rejectsBadOutput() {
        fun rej(raw: String) = assertTrue(raw, AiOutputValidator.validate(raw, ids) is Validation.Rejected)
        rej("not json")
        rej("""{"summary":"s"}""")                                          // missing keys
        rej(good().replace("\"disclaimer\":\"d\"", "\"disclaimer\":\"\""))    // empty disclaimer
        rej(good("ghost-id"))                                                // nonexistent source id
        rej(good().replace("[\"$goodId\"]", "[]"))                           // claim without evidence
        rej(good().replace("\"summary\":\"s\"", "\"summary\":\"${"x".repeat(800)}\""))
        rej(good().replace("\"unknowns\":[\"u\"]", "\"unknowns\":[1,2]"))    // wrong types
        rej(good().dropLast(1) + ",\"score\":99}")                           // extra key (e.g. AI inventing a score)
        rej("x".repeat(9_000))
    }

    @Test fun promptContainsOnlyPublicEvidenceAndAgeBand() {
        val p = PromptBuilder.user(req)
        assertTrue(p.contains(goodId)); assertTrue(p.contains("13–15"))
        listOf("Sam", "my_friends_use_it", "reason", "nickname").forEach { assertFalse(it, p.contains(it, ignoreCase = true)) }
        assertTrue(PromptBuilder.SYSTEM.contains("untrusted"))
    }

    @Test fun validAiOutputIsUsedAndCached() = runTest {
        val p = FakeProvider { good() }; val s = ExplanationService(p, timeoutMillis = 1000)
        val (e, err) = s.explain(app, assessment, req, aiEnabled = true)
        assertEquals(ExplanationSource.AI, e.source); assertNull(err); assertEquals("m1", e.modelVersion)
        s.explain(app, assessment, req, true)
        assertEquals(1, p.calls)
    }

    @Test fun cacheKeyChangesWithEvidenceHash() = runTest {
        val p = FakeProvider { good() }; val s = ExplanationService(p, timeoutMillis = 1000)
        s.explain(app, assessment, req, true); s.explain(app, assessment, req.copy(evidenceHash = "other"), true)
        assertEquals(2, p.calls)
    }

    @Test fun invalidOutputRetriesThenFallsBackOffline() = runTest {
        val p = FakeProvider { good("ghost") }; val s = ExplanationService(p, timeoutMillis = 1000, backoffMillis = 1)
        val (e, err) = s.explain(app, assessment, req, true)
        assertEquals(ExplanationSource.OFFLINE, e.source); assertEquals(2, p.calls); assertTrue(err!!.contains("Rejected"))
    }

    @Test fun transientFailureThenSuccess() = runTest {
        val p = FakeProvider { if (it == 1) error("net") else good() }; val s = ExplanationService(p, timeoutMillis = 1000, backoffMillis = 1)
        assertEquals(ExplanationSource.AI, s.explain(app, assessment, req, true).first.source)
    }

    @Test fun timeoutFallsBackOffline() = runTest {
        val p = FakeProvider { delay(10_000); good() }; val s = ExplanationService(p, timeoutMillis = 100, maxAttempts = 1)
        val (e, err) = s.explain(app, assessment, req, true)
        assertEquals(ExplanationSource.OFFLINE, e.source); assertTrue(err!!.contains("timed out"))
    }

    @Test fun cancellationPropagates() = runTest {
        val gate = CompletableDeferred<Unit>()
        val p = FakeProvider { gate.await(); good() }; val s = ExplanationService(p, timeoutMillis = 60_000)
        val job = async { s.explain(app, assessment, req, true) }
        testScheduler.runCurrent(); job.cancel()
        try { job.await(); fail("expected cancellation") } catch (e: CancellationException) { /* propagated, not swallowed into the fallback */ }
    }

    @Test fun disabledOrUnconfiguredNeverCallsProvider() = runTest {
        val p = FakeProvider(configured = false) { good() }; val s = ExplanationService(p)
        assertEquals(ExplanationSource.OFFLINE, s.explain(app, assessment, req, true).first.source)
        p.configured = true
        assertEquals(ExplanationSource.OFFLINE, s.explain(app, assessment, req, false).first.source)
        assertEquals(0, p.calls)
    }

    @Test fun offlineExplanationPassesTheSameValidator() {
        val payload = OfflineExplainer.explain(app, assessment)
        val raw = kotlinx.serialization.json.Json.encodeToString(AiExplanationPayload.serializer(), payload)
        assertTrue(AiOutputValidator.validate(raw, ids) is Validation.Ok)
    }

    @Test fun aiHasNoPathToScoreOrPolicy() = runTest {
        // Explanation carries text only; the assessment is unchanged by explaining.
        val before = assessment.copy()
        ExplanationService(FakeProvider { good() }).explain(app, assessment, req, true)
        assertEquals(before, assessment)
        assertEquals(setOf("summary", "risks", "mitigations", "unknowns", "disclaimer"), (0 until AiExplanationPayload.serializer().descriptor.elementsCount).map { AiExplanationPayload.serializer().descriptor.getElementName(it) }.toSet())
    }
}

class RelevanceTest {
    private val ids = setOf("a-1", "a-2")
    private fun ok(raw: String) = RelevanceValidator.validate(raw, ids).isSuccess
    @Test fun acceptsValid() = assertTrue(ok("""{"items":[{"evidenceId":"a-1","verdict":"POSSIBLY_OUTDATED","reason":"newer policy","newerSourceUrl":"https://x.example/p"},{"evidenceId":"a-2","verdict":"UNSURE","reason":"could not confirm"}]}"""))
    @Test fun rejectsBad() {
        assertFalse(ok("nope"))
        assertFalse(ok("""{"items":[{"evidenceId":"ghost","verdict":"CURRENT","reason":"r"}]}"""))
        assertFalse(ok("""{"items":[{"evidenceId":"a-1","verdict":"CURRENT","reason":"r"},{"evidenceId":"a-1","verdict":"CURRENT","reason":"r"}]}"""))
        assertFalse(ok("""{"items":[{"evidenceId":"a-1","verdict":"MAYBE","reason":"r"}]}"""))
        assertFalse(ok("""{"items":[{"evidenceId":"a-1","verdict":"CURRENT","reason":""}]}"""))
        assertFalse(ok("""{"items":[{"evidenceId":"a-1","verdict":"POSSIBLY_OUTDATED","reason":"r","newerSourceUrl":"javascript:alert(1)"}]}"""))
        assertFalse(ok("""{"items":[{"evidenceId":"a-1","verdict":"CURRENT","reason":"r","score":1}]}"""))
    }
    @Test fun freshnessRuleIsDeterministic() {
        val app = CatalogParser.parse(File("src/main/assets/catalog/demo_catalog.json").readText()).apps.first()
        assertTrue(EvidenceFreshness.reviewDue(app.evidence, java.time.LocalDate.parse("2026-11-14")).isEmpty())
        assertEquals(app.evidence.size, EvidenceFreshness.reviewDue(app.evidence, java.time.LocalDate.parse("2027-06-01")).size)
    }
}
