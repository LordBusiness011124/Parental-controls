package com.hackathon.parentalcontrols.domain.scoring

import com.hackathon.parentalcontrols.domain.profile.AgeBand
import java.time.Instant

data class RejectedMitigation(val id: String, val reason: String)

data class DimensionResult(
    val dimension: Dimension,
    val adequate: Boolean,
    val insufficiencyReason: String?,
    val baseSeverity: Double?,
    val appliedRules: List<AgeRule>,
    val inherentSeverity: Double?,
    val mitigationEffectiveness: Double,
    val creditedMitigationIds: List<String>,
    val rejectedMitigations: List<RejectedMitigation>,
    val residualSeverity: Double?,
    /** weight × residual / 5: this dimension's contribution to the point deduction. */
    val pointsLost: Double?,
    val evidenceIds: List<String>,
)

enum class ConfidenceLevel(val label: String) { LOW("Low"), MEDIUM("Medium"), HIGH("High") }

data class Confidence(val level: ConfidenceLevel, val value: Double, val reasons: List<String>)

enum class FlagType { UNRESOLVED_INCIDENT, DISPUTED_EVIDENCE, STALE_EVIDENCE, BELOW_MINIMUM_AGE, PARTLY_BELOW_MINIMUM_AGE, PROVISIONAL_RATING }

/** Shown prominently regardless of total score. */
data class Flag(val type: FlagType, val message: String, val evidenceId: String? = null)

enum class AssessmentKind { BASELINE, SCENARIO }

data class Assessment(
    val id: String,
    val packageName: String,
    val ageBand: AgeBand,
    val kind: AssessmentKind,
    val dimensionResults: List<DimensionResult>,
    /** Null means "Insufficient evidence"; never a guessed number. */
    val score: Int?,
    val label: String?,
    val confidence: Confidence,
    val evidenceIds: List<String>,
    val rubricVersion: String,
    val evidenceHash: String,
    val generatedAt: Instant,
    val flags: List<Flag>,
    /** Scenario only: what was assumed and which dimensions it touches. */
    val scenarioAssumptions: List<String> = emptyList(),
    val scenarioDimensions: Set<Dimension> = emptySet(),
)
