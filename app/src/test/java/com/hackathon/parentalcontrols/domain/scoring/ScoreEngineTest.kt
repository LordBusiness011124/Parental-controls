package com.hackathon.parentalcontrols.domain.scoring

import com.hackathon.parentalcontrols.domain.evidence.*
import com.hackathon.parentalcontrols.domain.profile.AgeBand
import org.junit.Assert.*
import org.junit.Test
import java.time.Instant
import java.time.LocalDate

class ScoreEngineTest {
    private val now = Instant.parse("2026-11-14T12:00:00Z")
    private val pkg = "test.app"
    private val engine = ScoreEngine(Rubric(version = "test", rules = emptyList()))

    private fun ev(id: String, tier: SourceTier = SourceTier.DEVELOPER_DOC, type: ClaimType = ClaimType.PRIVACY_PRACTICE,
                   status: EvidenceStatus = EvidenceStatus.NOT_APPLICABLE, checked: String = "2026-10-01") =
        Evidence(id, pkg, type, "claim $id", "https://example.com/$id", "t", "p", tier,
            LocalDate.parse("2026-01-01"), LocalDate.parse(checked), status = status)

    private fun mit(id: String, d: Dimension, eff: Double, state: VerificationState = VerificationState.APP_DEFAULT_ON,
                    evidence: List<String> = listOf("e"), expl: String = "why") =
        Mitigation(id, d, evidence, eff, true, state, expl)

    private fun input(d: Dimension, sev: Double, mits: List<Mitigation> = emptyList(), traits: Set<Trait> = emptySet()) =
        DimensionInput(d, sev, traits, listOf("e"), "c", "r", "a", mits)

    private fun app(inputs: List<DimensionInput>, evidence: List<Evidence> = listOf(ev("e")), minAge: Int? = null) =
        CatalogApp(AppIdentity(pkg, "dev", "App", "https://example.com"), "cat", minAge, true, evidence, inputs)

    /** The plan's fictional example: severity [3,2,4,3,2,4], mitigation [.5,.5,.25,.5,0,.25] → 62. */
    private val exampleInputs = listOf(
        input(Dimension.PRIVACY, 3.0, listOf(mit("m1", Dimension.PRIVACY, 0.5))),
        input(Dimension.SECURITY, 2.0, listOf(mit("m2", Dimension.SECURITY, 0.5))),
        input(Dimension.STRANGER_CONTACT, 4.0, listOf(mit("m3", Dimension.STRANGER_CONTACT, 0.25))),
        input(Dimension.CONTENT, 3.0, listOf(mit("m4", Dimension.CONTENT, 0.5))),
        input(Dimension.SPENDING, 2.0),
        input(Dimension.ENGAGEMENT, 4.0, listOf(mit("m5", Dimension.ENGAGEMENT, 0.25))),
    )

    @Test fun planWorkedExampleScores62() {
        val a = engine.baseline(app(exampleInputs), AgeBand.AGE_13_15, now)
        assertEquals(listOf(1.5, 1.0, 3.0, 1.5, 2.0, 3.0), a.dimensionResults.map { it.residualSeverity })
        assertEquals(62, a.score)
        assertEquals("Some concerns", a.label)
    }

    @Test fun mitigationCapIs0point6() {
        val inputs = exampleInputs.toMutableList()
        inputs[0] = input(Dimension.PRIVACY, 5.0, listOf(mit("a", Dimension.PRIVACY, 0.5), mit("b", Dimension.PRIVACY, 0.5)))
        val r = engine.baseline(app(inputs), AgeBand.AGE_13_15, now).dimensionResults[0]
        assertEquals(0.6, r.mitigationEffectiveness, 1e-9)
        assertEquals(2.0, r.residualSeverity!!, 1e-9)
    }

    @Test fun mitigationForAnotherDimensionCannotOffset() {
        val inputs = exampleInputs.toMutableList()
        inputs[1] = input(Dimension.SECURITY, 2.0, listOf(mit("x", Dimension.PRIVACY, 0.5)))
        val r = engine.baseline(app(inputs), AgeBand.AGE_13_15, now).dimensionResults[1]
        assertEquals(0.0, r.mitigationEffectiveness, 0.0)
        assertEquals("x", r.rejectedMitigations.single().id)
    }

    @Test fun mitigationWithoutEvidenceOrExplanationIsRejected() {
        val inputs = exampleInputs.toMutableList()
        inputs[0] = input(Dimension.PRIVACY, 3.0, listOf(
            mit("noev", Dimension.PRIVACY, 0.3, evidence = emptyList()),
            mit("badev", Dimension.PRIVACY, 0.3, evidence = listOf("nope")),
            mit("noexpl", Dimension.PRIVACY, 0.3, expl = " "),
        ))
        val r = engine.baseline(app(inputs), AgeBand.AGE_13_15, now).dimensionResults[0]
        assertTrue(r.creditedMitigationIds.isEmpty())
        assertEquals(3, r.rejectedMitigations.size)
    }

    @Test fun missingDimensionMeansNoScoreNotZeroRisk() {
        val a = engine.baseline(app(exampleInputs.drop(1)), AgeBand.AGE_13_15, now)
        assertNull(a.score); assertNull(a.label)
        assertFalse(a.dimensionResults[0].adequate)
        assertNull(a.dimensionResults[0].residualSeverity)
    }

    @Test fun anecdoteOnlyEvidenceIsInadequate() {
        val a = engine.baseline(app(exampleInputs, listOf(ev("e", SourceTier.ANECDOTE))), AgeBand.AGE_13_15, now)
        assertNull(a.score)
    }

    @Test fun unknownEvidenceIdIsInadequate() {
        val inputs = exampleInputs.toMutableList()
        inputs[2] = inputs[2].copy(evidenceIds = listOf("ghost"))
        assertNull(engine.baseline(app(inputs), AgeBand.AGE_13_15, now).score)
    }

    @Test fun ageRubricChangesSeverityWithNamedRules() {
        val real = ScoreEngine(Rubric.V1)
        val inputs = exampleInputs.toMutableList()
        inputs[2] = input(Dimension.STRANGER_CONTACT, 3.0, traits = setOf(Trait.OPEN_STRANGER_MESSAGING))
        val a = app(inputs)
        fun inherent(age: AgeBand) = real.baseline(a, age, now).dimensionResults[2].inherentSeverity
        assertEquals(4.0, inherent(AgeBand.UNDER_13)!!, 1e-9)
        assertEquals(3.5, inherent(AgeBand.AGE_13_15)!!, 1e-9)
        assertEquals(3.0, inherent(AgeBand.AGE_16_17)!!, 1e-9)
        assertEquals("stranger-dm-under13", real.baseline(a, AgeBand.UNDER_13, now).dimensionResults[2].appliedRules.single().name)
    }

    @Test fun inherentSeverityClampedTo5() {
        val real = ScoreEngine(Rubric.V1)
        val inputs = exampleInputs.toMutableList()
        inputs[2] = input(Dimension.STRANGER_CONTACT, 4.8, traits = setOf(Trait.OPEN_STRANGER_MESSAGING, Trait.PUBLIC_PROFILE_DEFAULT))
        assertEquals(5.0, real.baseline(app(inputs), AgeBand.UNDER_13, now).dimensionResults[2].inherentSeverity!!, 0.0)
    }

    @Test fun scoreClampedAndRoundedHalfUp() {
        val worst = Dimension.entries.map { input(it, 5.0) }
        assertEquals(0, engine.baseline(app(worst), AgeBand.AGE_13_15, now).score)
        val best = Dimension.entries.map { input(it, 0.0) }
        assertEquals(100, engine.baseline(app(best), AgeBand.AGE_13_15, now).score)
    }

    @Test fun recommendedSettingExcludedFromBaselineButUsedInScenario() {
        val inputs = exampleInputs.toMutableList()
        inputs[4] = input(Dimension.SPENDING, 2.0, listOf(mit("rec", Dimension.SPENDING, 0.5, VerificationState.RECOMMENDED_NOT_VERIFIED)))
        val a = app(inputs)
        val base = engine.baseline(a, AgeBand.AGE_13_15, now)
        val scen = engine.scenario(a, AgeBand.AGE_13_15, now)
        assertEquals(62, base.score)
        assertTrue(scen.score!! > base.score!!)
        assertEquals(AssessmentKind.SCENARIO, scen.kind)
        assertEquals(setOf(Dimension.SPENDING), scen.scenarioDimensions)
        assertEquals(1, scen.scenarioAssumptions.size)
        assertTrue(base.dimensionResults[4].rejectedMitigations.any { it.id == "rec" })
    }

    @Test fun isDeterministicAndHashTracksEvidence() {
        val a = app(exampleInputs)
        assertEquals(engine.baseline(a, AgeBand.AGE_13_15, now), engine.baseline(a, AgeBand.AGE_13_15, now))
        val changed = a.copy(evidence = listOf(ev("e").copy(status = EvidenceStatus.DISPUTED)))
        assertNotEquals(engine.baseline(a, AgeBand.AGE_13_15, now).evidenceHash, engine.baseline(changed, AgeBand.AGE_13_15, now).evidenceHash)
    }

    @Test fun staleAndDisputedEvidenceLowerConfidence() {
        val fresh = engine.baseline(app(exampleInputs), AgeBand.AGE_13_15, now).confidence
        val stale = engine.baseline(app(exampleInputs, listOf(ev("e", checked = "2025-01-01"))), AgeBand.AGE_13_15, now)
        val disputed = engine.baseline(app(exampleInputs, listOf(ev("e", status = EvidenceStatus.DISPUTED))), AgeBand.AGE_13_15, now)
        assertTrue(stale.confidence.value < fresh.value)
        assertTrue(disputed.confidence.value < fresh.value)
        assertTrue(stale.flags.any { it.type == FlagType.STALE_EVIDENCE })
        assertTrue(disputed.flags.any { it.type == FlagType.DISPUTED_EVIDENCE })
    }

    @Test fun missingCoverageLowersConfidence() {
        val full = engine.baseline(app(exampleInputs), AgeBand.AGE_13_15, now).confidence.value
        val partial = engine.baseline(app(exampleInputs.drop(1)), AgeBand.AGE_13_15, now).confidence.value
        assertTrue(partial < full)
    }

    @Test fun unresolvedIncidentFlaggedRegardlessOfScore() {
        val a = app(exampleInputs.map { it.copy(baseSeverity = 0.0, mitigations = emptyList()) },
            listOf(ev("e", type = ClaimType.VULNERABILITY, status = EvidenceStatus.UNRESOLVED)))
        val r = engine.baseline(a, AgeBand.AGE_13_15, now)
        assertEquals(100, r.score)
        assertTrue(r.flags.any { it.type == FlagType.UNRESOLVED_INCIDENT })
    }

    @Test fun resolvedIncidentIsNotFlaggedAsCurrent() {
        val r = engine.baseline(app(exampleInputs, listOf(ev("e", type = ClaimType.BREACH, status = EvidenceStatus.RESOLVED))), AgeBand.AGE_13_15, now)
        assertTrue(r.flags.none { it.type == FlagType.UNRESOLVED_INCIDENT })
    }

    @Test fun minimumAgeFlags() {
        fun flags(min: Int, age: AgeBand) = engine.baseline(app(exampleInputs, minAge = min), age, now).flags.map { it.type }
        assertTrue(FlagType.BELOW_MINIMUM_AGE in flags(13, AgeBand.UNDER_13))
        assertTrue(FlagType.PARTLY_BELOW_MINIMUM_AGE in flags(14, AgeBand.AGE_13_15))
        assertTrue(flags(13, AgeBand.AGE_13_15).isEmpty())
    }

    @Test fun scoreChangeHasExplanation() {
        val a = engine.baseline(app(exampleInputs), AgeBand.AGE_13_15, now)
        val b = engine.baseline(app(exampleInputs.map { if (it.dimension == Dimension.SPENDING) it.copy(baseSeverity = 4.0) else it }), AgeBand.AGE_13_15, now)
        val why = ScoreEngine.explainChange(a, b)
        assertTrue(why.any { it.contains("Spending") })
        assertTrue(why.any { it.startsWith("Score 62") })
    }

    @Test fun labelBands() {
        assertEquals("Lower assessed risk", ScoreEngine.label(80)); assertEquals("Some concerns", ScoreEngine.label(79))
        assertEquals("Some concerns", ScoreEngine.label(60)); assertEquals("Substantial concerns", ScoreEngine.label(59))
        assertEquals("Substantial concerns", ScoreEngine.label(40)); assertEquals("High assessed risk", ScoreEngine.label(39))
    }
}
