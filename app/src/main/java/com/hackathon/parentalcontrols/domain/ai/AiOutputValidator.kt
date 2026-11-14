package com.hackathon.parentalcontrols.domain.ai

import kotlinx.serialization.json.Json

sealed interface Validation {
    data class Ok(val payload: AiExplanationPayload) : Validation
    data class Rejected(val reason: String) : Validation
}

/** Rejects malformed, oversized or unsupported output. Nothing unvalidated reaches the UI. */
object AiOutputValidator {
    const val MAX_SUMMARY = 700
    const val MAX_CLAIM = 350
    const val MAX_ITEMS = 6
    const val MAX_RAW = 8_000
    private val json = Json { ignoreUnknownKeys = false; isLenient = false }

    fun validate(raw: String, allowedEvidenceIds: Set<String>): Validation {
        if (raw.length > MAX_RAW) return Validation.Rejected("Output too long")
        val payload = try {
            json.decodeFromString(AiExplanationPayload.serializer(), stripFence(raw))
        } catch (e: Exception) {
            return Validation.Rejected("Malformed output")
        }
        if (payload.summary.isBlank() || payload.summary.length > MAX_SUMMARY) return Validation.Rejected("Bad summary")
        if (payload.disclaimer.isBlank()) return Validation.Rejected("Missing disclaimer")
        if (payload.risks.size > MAX_ITEMS || payload.mitigations.size > MAX_ITEMS || payload.unknowns.size > MAX_ITEMS) return Validation.Rejected("Too many items")
        if (payload.unknowns.any { it.isBlank() || it.length > MAX_CLAIM }) return Validation.Rejected("Bad unknown")
        for (c in payload.risks + payload.mitigations) {
            if (c.text.isBlank() || c.text.length > MAX_CLAIM) return Validation.Rejected("Bad claim text")
            if (c.evidenceIds.isEmpty()) return Validation.Rejected("Claim without evidence")
            val bad = c.evidenceIds.firstOrNull { it !in allowedEvidenceIds }
            if (bad != null) return Validation.Rejected("Unknown evidence ID: $bad")
        }
        return Validation.Ok(payload)
    }

    private fun stripFence(raw: String): String =
        raw.trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
}
