package com.hackathon.parentalcontrols.domain.scoring

import com.hackathon.parentalcontrols.domain.evidence.CatalogApp
import com.hackathon.parentalcontrols.domain.evidence.DimensionInput
import com.hackathon.parentalcontrols.domain.evidence.Evidence
import com.hackathon.parentalcontrols.domain.evidence.EvidenceStatus
import com.hackathon.parentalcontrols.domain.evidence.Mitigation
import com.hackathon.parentalcontrols.domain.evidence.SourceTier
import com.hackathon.parentalcontrols.domain.profile.AgeBand
import java.security.MessageDigest
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit

/**
 * Pure and deterministic: same app, age band, rubric and instant always give the same Assessment.
 * No AI input ever reaches this class. The result is an explainable product heuristic, not a
 * probability of harm or a security certification.
 *
 *   Residual = inherent × (1 − mitigation)        mitigation per dimension is capped at [MAX_MITIGATION]
 *   Score    = round(100 − Σ weight × residual / 5), clamped 0–100; null unless all six dimensions are adequate
 */
class ScoreEngine(private val rubric: Rubric = Rubric.V1) {

    fun baseline(app: CatalogApp, age: AgeBand, now: Instant): Assessment =
        assess(app, age, now, AssessmentKind.BASELINE)

    /** What-if including recommended-but-unverified settings. Never replaces the baseline. */
    fun scenario(app: CatalogApp, age: AgeBand, now: Instant): Assessment {
        val base = baseline(app, age, now)
        val s = assess(app, age, now, AssessmentKind.SCENARIO)
        val changed = Dimension.entries.filter { d ->
            base.dimensionResults.first { it.dimension == d }.mitigationEffectiveness !=
                s.dimensionResults.first { it.dimension == d }.mitigationEffectiveness
        }.toSet()
        val assumptions = app.dimensions.flatMap { it.mitigations }
            .filter { !it.verificationState.creditedInBaseline && it.dimension in changed }
            .map { "${it.verificationState.label}: ${it.explanation}" }
        return s.copy(scenarioAssumptions = assumptions, scenarioDimensions = changed)
    }

    private fun assess(app: CatalogApp, age: AgeBand, now: Instant, kind: AssessmentKind): Assessment {
        val evidenceById = app.evidence.associateBy { it.id }
        val results = Dimension.entries.map { d ->
            dimensionResult(d, app.dimensions.firstOrNull { it.dimension == d }, evidenceById, age, kind)
        }
        val score = if (results.all { it.adequate }) {
            val lost = results.sumOf { it.pointsLost!! }
            Math.floor(100.0 - lost + 0.5).toInt().coerceIn(0, 100)
        } else null

        val usedIds = results.flatMap { it.evidenceIds }.distinct().sorted()
        val today = now.atZone(ZoneOffset.UTC).toLocalDate()
        return Assessment(
            id = "${app.identity.packageName}:${age.name}:${kind.name}:${rubric.version}",
            packageName = app.identity.packageName,
            ageBand = age,
            kind = kind,
            dimensionResults = results,
            score = score,
            label = score?.let(::label),
            confidence = confidence(results, usedIds.mapNotNull(evidenceById::get), today).let { c ->
                if (!app.provisional) c else c.copy(level = ConfidenceLevel.LOW,
                    reasons = c.reasons + "Provisional rating: an AI chose the severity inputs from the cited quotes; no person has reviewed them.")
            },
            evidenceIds = usedIds,
            rubricVersion = rubric.version,
            evidenceHash = hash(app.evidence),
            generatedAt = now,
            flags = (if (app.provisional) listOf(Flag(FlagType.PROVISIONAL_RATING,
                "Provisional rating. An AI chose the severity inputs from verified quotes; the score engine only did the arithmetic. It has not been reviewed by a person.")) else emptyList()) +
                flags(app, age, evidenceById.values, today),
        )
    }

    private fun dimensionResult(
        d: Dimension, input: DimensionInput?, evidence: Map<String, Evidence>, age: AgeBand, kind: AssessmentKind,
    ): DimensionResult {
        fun insufficient(reason: String) = DimensionResult(
            d, false, reason, null, emptyList(), null, 0.0, emptyList(), emptyList(), null, null, input?.evidenceIds.orEmpty(),
        )
        if (input == null) return insufficient("No assessment for this dimension. Missing evidence is unknown, not safe.")
        if (input.baseSeverity !in 0.0..MAX_SEVERITY) return insufficient("Severity outside 0–5.")
        val resolved = input.evidenceIds.mapNotNull(evidence::get)
        if (resolved.size != input.evidenceIds.size) return insufficient("References evidence that does not exist.")
        if (resolved.none { it.sourceTier != SourceTier.ANECDOTE }) return insufficient("No non-anecdotal source.")

        val rules = rubric.applicable(d, input.traits, age)
        val inherent = (input.baseSeverity + rules.sumOf { it.delta }).coerceIn(0.0, MAX_SEVERITY)

        val credited = mutableListOf<Mitigation>()
        val rejected = mutableListOf<RejectedMitigation>()
        for (m in input.mitigations) {
            val reason = mitigationRejection(m, d, evidence, kind, age)
            if (reason == null) credited += m else rejected += RejectedMitigation(m.id, reason)
        }
        val effectiveness = credited.sumOf { it.effectiveness }.coerceIn(0.0, MAX_MITIGATION)
        val residual = inherent * (1 - effectiveness)
        return DimensionResult(
            d, true, null, input.baseSeverity, rules, inherent, effectiveness, credited.map { it.id }, rejected,
            residual, d.weight * residual / MAX_SEVERITY,
            (input.evidenceIds + credited.flatMap { it.evidenceIds }).distinct(),
        )
    }

    private fun mitigationRejection(m: Mitigation, d: Dimension, ev: Map<String, Evidence>, kind: AssessmentKind, age: AgeBand): String? = when {
        m.dimension != d -> "Applies to a different dimension; cannot offset this one."
        !m.applicable -> "Not applicable to this app/age."
        m.ageBands != null && age !in m.ageBands -> "Does not apply to the ${age.label} age band."
        m.effectiveness !in 0.0..MAX_MITIGATION -> "Effectiveness outside 0–$MAX_MITIGATION."
        m.explanation.isBlank() -> "Missing explanation."
        m.evidenceIds.isEmpty() || m.evidenceIds.any { it !in ev } -> "Missing or unknown evidence ID."
        kind == AssessmentKind.BASELINE && !m.verificationState.creditedInBaseline ->
            "Recommended setting not verified; excluded from baseline."
        else -> null
    }

    private fun confidence(results: List<DimensionResult>, used: List<Evidence>, today: LocalDate): Confidence {
        val reasons = mutableListOf<String>()
        val coverage = results.count { it.adequate } / results.size.toDouble()
        if (coverage < 1.0) reasons += "Only ${results.count { it.adequate }} of ${results.size} dimensions have adequate evidence."
        if (used.isEmpty()) return Confidence(ConfidenceLevel.LOW, 0.0, reasons + "No usable evidence.")
        val quality = used.map { it.sourceTier.quality }.average()
        val freshness = used.map { freshnessFactor(it, today) }.average()
        val disputed = used.count { it.status == EvidenceStatus.DISPUTED }
        val penalty = (1.0 - 0.1 * disputed).coerceAtLeast(0.5)
        if (quality < 0.7) reasons += "Source quality is mixed or low."
        if (freshness < 0.8) reasons += "Some evidence is stale (checked over 180 days ago)."
        if (disputed > 0) reasons += "$disputed piece(s) of evidence are disputed."
        val adequate = results.filter { it.adequate }
        val thin = adequate.count { it.evidenceIds.size < 2 }
        val depth = if (adequate.isEmpty()) 1.0 else 1.0 - 0.25 * thin / adequate.size
        if (thin > 0) reasons += "$thin dimension(s) rest on a single source."
        val value = coverage * quality * freshness * penalty * depth
        var level = when { value >= 0.85 -> ConfidenceLevel.HIGH; value >= 0.45 -> ConfidenceLevel.MEDIUM; else -> ConfidenceLevel.LOW }
        // Unassessed dimensions can never coexist with HIGH confidence.
        if (coverage < 1.0 && level == ConfidenceLevel.HIGH) level = ConfidenceLevel.MEDIUM
        reasons += "Absence of reported incidents is not proof of good security."
        return Confidence(level, value, reasons)
    }

    private fun freshnessFactor(e: Evidence, today: LocalDate): Double {
        val days = ChronoUnit.DAYS.between(e.checkedAt, today)
        return when { days <= 180 -> 1.0; days <= 365 -> 0.6; else -> 0.3 }
    }

    private fun flags(app: CatalogApp, age: AgeBand, evidence: Collection<Evidence>, today: LocalDate): List<Flag> {
        val out = mutableListOf<Flag>()
        app.minimumAge?.let { min ->
            if (min > age.oldest) out += Flag(FlagType.BELOW_MINIMUM_AGE,
                "This app's minimum age is $min. A ${age.label} profile is below it. Do not bypass the minimum age.")
            else if (min > age.youngest) out += Flag(FlagType.PARTLY_BELOW_MINIMUM_AGE,
                "This app's minimum age is $min. Part of the ${age.label} band is below it; check the child's actual age.")
        }
        evidence.filter { it.claimType.isIncident && it.status == EvidenceStatus.UNRESOLVED }.forEach {
            out += Flag(FlagType.UNRESOLVED_INCIDENT, "Unresolved ${it.claimType.label.lowercase()}: ${it.claim}", it.id)
        }
        evidence.filter { it.status == EvidenceStatus.DISPUTED }.forEach {
            out += Flag(FlagType.DISPUTED_EVIDENCE, "Disputed: ${it.claim}", it.id)
        }
        if (evidence.any { ChronoUnit.DAYS.between(it.checkedAt, today) > 180 }) {
            out += Flag(FlagType.STALE_EVIDENCE, "Some evidence was last checked over 180 days ago.")
        }
        return out
    }

    private fun hash(evidence: List<Evidence>): String {
        val canonical = evidence.sortedBy { it.id }.joinToString("\n") {
            listOf(it.id, it.claim, it.sourceUrl, it.checkedAt, it.status).joinToString("|")
        }
        return MessageDigest.getInstance("SHA-256").digest(canonical.toByteArray()).joinToString("") { "%02x".format(it) }
    }

    companion object {
        const val MAX_SEVERITY = 5.0
        /** Prototype design choice; requires later validation. */
        const val MAX_MITIGATION = 0.6

        /** Unvalidated UX conventions, not risk thresholds. */
        fun label(score: Int) = when {
            score >= 80 -> "Lower assessed risk"
            score >= 60 -> "Some concerns"
            score >= 40 -> "Substantial concerns"
            else -> "High assessed risk"
        }

        /** Every score change must be explainable: lists what moved. */
        fun explainChange(old: Assessment, new: Assessment): List<String> {
            val out = mutableListOf<String>()
            if (old.rubricVersion != new.rubricVersion) out += "Rubric changed: ${old.rubricVersion} → ${new.rubricVersion}."
            if (old.ageBand != new.ageBand) out += "Age band changed: ${old.ageBand.label} → ${new.ageBand.label}."
            if (old.evidenceHash != new.evidenceHash) out += "Evidence snapshot changed."
            for (d in Dimension.entries) {
                val a = old.dimensionResults.first { it.dimension == d }
                val b = new.dimensionResults.first { it.dimension == d }
                if (a.residualSeverity != b.residualSeverity || a.adequate != b.adequate) {
                    out += "${d.label}: residual ${a.residualSeverity?.let { "%.2f".format(it) } ?: "unknown"} → ${b.residualSeverity?.let { "%.2f".format(it) } ?: "unknown"}."
                }
            }
            if (old.score != new.score) out += "Score ${old.score ?: "n/a"} → ${new.score ?: "n/a"}."
            return out
        }
    }
}
