package com.hackathon.parentalcontrols.domain.research

import com.hackathon.parentalcontrols.domain.ai.AiExplanationProvider
import com.hackathon.parentalcontrols.domain.ai.QuotaExceededException
import com.hackathon.parentalcontrols.domain.evidence.*
import com.hackathon.parentalcontrols.domain.profile.AgeBand
import com.hackathon.parentalcontrols.domain.scoring.*
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class ProvisionalValidatorTest {
    private fun ev(id: String, dim: Dimension, quote: String = "This protection is on by default for teens in the app.") =
        Evidence(id, "a.b", ClaimType.SAFETY_FEATURE, "claim $id", "https://example.com/$id", "t", "example.com", SourceTier.UNREVIEWED,
            null, LocalDate.parse("2026-11-16"), quote = quote, dimension = dim)

    private val evidence = listOf(ev("e1", Dimension.PRIVACY), ev("e2", Dimension.STRANGER_CONTACT, "Teens can be messaged only by people they follow."), ev("e3", Dimension.CONTENT))

    private fun dim(name: String, ids: List<String>, sev: Double = 3.0, mits: List<ProvisionalMitigation> = emptyList(), traits: List<String> = emptyList()) =
        ProvisionalDimension(name, sev, traits, ids, "concern.", "remaining.", "action.", mits)

    private fun run(vararg d: ProvisionalDimension) = ProvisionalValidator.validate(ProvisionalPayload(d.toList()), evidence)

    @Test fun acceptsValidAndRoundsSeverityToHalfSteps() {
        val (ok, dropped) = run(dim("PRIVACY", listOf("e1"), 3.3, traits = listOf("LOCATION_SHARING", "NOT_A_TRAIT")))
        assertEquals(1, ok.size); assertTrue(dropped.isEmpty()); assertEquals(3.5, ok.single().baseSeverity, 0.0)
        assertEquals(setOf(Trait.LOCATION_SHARING), ok.single().traits)
    }

    @Test fun dropsUnknownDuplicateOutOfRangeAndMismatchedEvidence() {
        val (ok, dropped) = run(
            dim("WEATHER", listOf("e1")), dim("PRIVACY", listOf("e1")), dim("PRIVACY", listOf("e1")),           // unknown, ok, duplicate
            dim("CONTENT", listOf("e1")),                                                                      // e1 is a PRIVACY item
            dim("SECURITY", listOf("ghost")), dim("STRANGER_CONTACT", listOf("e2"), 9.0),                       // missing id, severity out of range
            dim("SPENDING", emptyList()), dim("ENGAGEMENT", listOf("e3")).copy(concern = ""),
        )
        assertEquals(listOf(Dimension.PRIVACY), ok.map { it.dimension })
        assertEquals("entries beyond one-per-dimension (6) are ignored; the first six yield five drops", 5, dropped.size)
    }

    @Test fun severityAboveFourNeedsACitedIncident() {
        val inc = Evidence("i1", "a.b", ClaimType.BREACH, "c", "https://example.com/i", "t", "example.com", SourceTier.UNREVIEWED, null, LocalDate.parse("2026-11-16"),
            status = EvidenceStatus.UNKNOWN, quote = "q", dimension = Dimension.SECURITY)
        val all = evidence + inc
        val (ok, _) = ProvisionalValidator.validate(ProvisionalPayload(listOf(dim("PRIVACY", listOf("e1"), 5.0), dim("SECURITY", listOf("i1"), 5.0))), all)
        assertEquals(4.0, ok.first { it.dimension == Dimension.PRIVACY }.baseSeverity, 0.0)
        assertEquals(5.0, ok.first { it.dimension == Dimension.SECURITY }.baseSeverity, 0.0)
    }

    @Test fun mitigationCapsStateAndEvidenceRules() {
        val (ok, _) = run(dim("PRIVACY", listOf("e1"), mits = listOf(
            ProvisionalMitigation(listOf("e1"), 0.9, true, "Teens are private by default."),                  // capped, default quote says "default"
            ProvisionalMitigation(listOf("e1"), 0.2, false, "A setting a parent can turn on."),               // not claimed default -> recommended
            ProvisionalMitigation(listOf("ghost"), 0.2, true, "Unknown evidence."),                          // dropped
            ProvisionalMitigation(listOf("e1"), 0.0, true, "Zero effect."),                                  // dropped
            ProvisionalMitigation(listOf("e1"), 0.2, true, "Fourth is beyond the limit.", listOf("UNDER_13", "XX")),
        )))
        val m = ok.single().mitigations
        assertEquals(2, m.size)  // the first three are considered; of those, two survive
        assertEquals(ProvisionalValidator.MAX_MITIGATION, m[0].effectiveness, 0.0)
        assertEquals(VerificationState.APP_DEFAULT_ON, m[0].verificationState)
        assertEquals(VerificationState.RECOMMENDED_NOT_VERIFIED, m[1].verificationState)
    }

    @Test fun defaultClaimWithoutTheWordInTheQuoteIsNotBelieved() {
        val e = listOf(ev("e1", Dimension.PRIVACY, "Teens can choose who sees their profile."))
        val (ok, _) = ProvisionalValidator.validate(ProvisionalPayload(listOf(dim("PRIVACY", listOf("e1"), mits = listOf(ProvisionalMitigation(listOf("e1"), 0.2, true, "Profile visibility.", listOf("AGE_13_15")))))), e)
        assertEquals(VerificationState.RECOMMENDED_NOT_VERIFIED, ok.single().mitigations.single().verificationState)
        assertEquals(setOf(AgeBand.AGE_13_15), ok.single().mitigations.single().ageBands)
    }
}

class ProvisionalEngineTest {
    private fun ev(i: Int, d: Dimension) = Evidence("e$i", "a.b", ClaimType.PRIVACY_PRACTICE, "c", "https://example.com/$i", "t", "example.com", SourceTier.UNREVIEWED, null, LocalDate.parse("2026-11-16"), quote = "q", dimension = d)
    private fun app(provisional: Boolean, dims: Int): CatalogApp {
        val ds = Dimension.entries.take(dims)
        return CatalogApp(AppIdentity("a.b", "dev", "App", "https://example.com"), "cat", null, false, ds.mapIndexed { i, d -> ev(i, d) },
            ds.mapIndexed { i, d -> DimensionInput(d, 3.0, emptySet(), listOf("e$i"), "c", "r", "a") }, provisional = provisional)
    }
    private val now = Instant.parse("2026-11-16T12:00:00Z")

    @Test fun provisionalAppGetsAScoreFlagAndLowConfidenceWhenAllSixDimensionsAreCovered() {
        val a = ScoreEngine().baseline(app(true, 6), AgeBand.AGE_13_15, now)
        assertNotNull(a.score)
        assertTrue(a.flags.any { it.type == FlagType.PROVISIONAL_RATING }); assertEquals(ConfidenceLevel.LOW, a.confidence.level)
    }

    @Test fun reviewedAppIsNotLabeledProvisional() {
        val a = ScoreEngine().baseline(app(false, 6), AgeBand.AGE_13_15, now)
        assertTrue(a.flags.none { it.type == FlagType.PROVISIONAL_RATING })
    }

    @Test fun missingDimensionsStillMeanNoScoreEvenWhenProvisional() = assertNull(ScoreEngine().baseline(app(true, 4), AgeBand.AGE_13_15, now).score)
}

class ProvisionalPipelineTest {
    private class P(val responses: List<suspend () -> String>) : AiExplanationProvider {
        var calls = 0
        override val modelVersion = "m"; override val isConfigured = true
        override suspend fun generate(prompt: String, system: String, grounded: Boolean): String = responses[minOf(calls++, responses.lastIndex)]()
    }
    private val q1 = "We never sell the personal information of our members to advertisers or data brokers."
    private val q2 = "Teens can only be messaged by people they follow and are already connected with on the app."
    private val q3 = "Sensitive content is hidden from teen accounts by default and cannot be switched off easily."
    private val page = "Safety. " + "x ".repeat(1500) + "$q1 $q2 $q3 " + "y ".repeat(100)
    private fun item(src: String, dim: String, claim: String, quote: String) = """{"sourceId":"$src","dimension":"$dim","claimType":"SAFETY_FEATURE","claim":"$claim","quote":"$quote"}"""
    private val discover = """{"appName":"Chatty","developer":"Dev","urls":[{"url":"https://dev.example/safety","why":"w"}]}"""
    private val extract = """{"items":[${item("S1", "PRIVACY", "No selling.", q1)},${item("S1", "STRANGER_CONTACT", "Messages limited.", q2)},${item("S1", "CONTENT", "Hidden by default.", q3)}]}"""
    private val assess = """{"dimensions":[
        {"dimension":"PRIVACY","severity":3,"evidenceIds":["auto-ge.chat-1"],"concern":"c","remainingRisk":"r","parentAction":"a"},
        {"dimension":"STRANGER_CONTACT","severity":3.5,"evidenceIds":["auto-ge.chat-2"],"concern":"c","remainingRisk":"r","parentAction":"a","mitigations":[{"evidenceIds":["auto-ge.chat-2"],"effectiveness":0.2,"onByDefault":false,"explanation":"Limited to followers."}]},
        {"dimension":"CONTENT","severity":3,"evidenceIds":["auto-ge.chat-3"],"concern":"c","remainingRisk":"r","parentAction":"a","mitigations":[{"evidenceIds":["auto-ge.chat-3"],"effectiveness":0.2,"onByDefault":true,"explanation":"Hidden by default."}]}]}"""
    private val fetcher = PageFetcher { FetchResult.Page(it, "Safety", page) }
    private fun svc(p: P) = ResearchService(p, fetcher, today = { LocalDate.parse("2026-11-16") }, clock = { 7L })

    @Test fun researchProducesValidatedDimensionsButNoScoreWithoutAllSix() = runTest {
        val p = P(listOf({ discover }, { extract }, { assess }))
        val r = svc(p).research("ge.chat").research!!
        assertEquals(3, p.calls); assertEquals(3, r.evidence.size); assertEquals(3, r.dimensions.size)
        val app = r.toCatalogApp()
        assertTrue(app.provisional); assertTrue(app.identity.displayName == "Chatty")
        assertNull("only 3 of 6 dimensions covered, so no number", ScoreEngine().baseline(app, AgeBand.AGE_13_15, Instant.now()).score)
        val content = r.dimensions.first { it.dimension == Dimension.CONTENT }.mitigations.single()
        assertEquals(VerificationState.APP_DEFAULT_ON, content.verificationState)   // quote contains "default"
        assertEquals(VerificationState.RECOMMENDED_NOT_VERIFIED, r.dimensions.first { it.dimension == Dimension.STRANGER_CONTACT }.mitigations.single().verificationState)
    }

    @Test fun quotaOrBadRatingKeepsTheVerifiedFindings() = runTest {
        val r = svc(P(listOf({ discover }, { extract }, { throw QuotaExceededException("429") }))).research("ge.chat").research!!
        assertEquals(3, r.evidence.size); assertTrue(r.dimensions.isEmpty()); assertNotNull(r.ratingNote)
        val r2 = svc(P(listOf({ discover }, { extract }, { "not json" }))).research("ge.chat").research!!
        assertEquals(3, r2.evidence.size); assertTrue(r2.dimensions.isEmpty())
    }

    @Test fun aiCannotRateFromEvidenceItDidNotVerifyOrBorrowFromAnotherDimension() = runTest {
        val sneaky = """{"dimensions":[{"dimension":"SECURITY","severity":0,"evidenceIds":["auto-ge.chat-1"],"concern":"c","remainingRisk":"r","parentAction":"a"}]}"""
        val r = svc(P(listOf({ discover }, { extract }, { sneaky }))).research("ge.chat").research!!
        assertTrue("PRIVACY evidence cannot be used to claim SECURITY is fine", r.dimensions.isEmpty())
    }
}
