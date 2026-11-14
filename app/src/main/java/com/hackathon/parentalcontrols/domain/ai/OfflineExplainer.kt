package com.hackathon.parentalcontrols.domain.ai

import com.hackathon.parentalcontrols.domain.evidence.CatalogApp
import com.hackathon.parentalcontrols.domain.scoring.Assessment

/** Deterministic fallback built from the same curated data. Always available, fully offline. */
object OfflineExplainer {
    const val DISCLAIMER = "This summary is generated from curated evidence and is not a guarantee of safety or a recommendation to approve or deny."

    fun explain(app: CatalogApp, a: Assessment): AiExplanationPayload {
        val summary = (a.score?.let { "Assessed as '${a.label}' (score $it/100) for ages ${a.ageBand.label}, with ${a.confidence.level.label.lowercase()} confidence." }
            ?: "There is not enough evidence to give a score for ages ${a.ageBand.label}.") +
            " Based on ${a.evidenceIds.size} dated sources."
        val risks = a.dimensionResults.filter { it.adequate }.sortedByDescending { it.pointsLost }.take(3).mapNotNull { r ->
            val input = app.dimensions.firstOrNull { it.dimension == r.dimension } ?: return@mapNotNull null
            AiClaim("${r.dimension.label}: ${input.concern} ${input.remainingRisk}".take(AiOutputValidator.MAX_CLAIM), r.evidenceIds.take(3))
        }
        val mitigations = app.dimensions.flatMap { it.mitigations }.filter { it.id in a.dimensionResults.flatMap { r -> r.creditedMitigationIds } }
            .take(AiOutputValidator.MAX_ITEMS).map { AiClaim(it.explanation.take(AiOutputValidator.MAX_CLAIM), it.evidenceIds) }
        val unknowns = a.dimensionResults.filter { !it.adequate }.map { "${it.dimension.label}: ${it.insufficiencyReason}".take(AiOutputValidator.MAX_CLAIM) } +
            "Absence of reported incidents is not proof of good security."
        return AiExplanationPayload(summary, risks, mitigations, unknowns.take(AiOutputValidator.MAX_ITEMS), DISCLAIMER)
    }
}
