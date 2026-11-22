package com.hackathon.parentalcontrols.domain.ai

import com.hackathon.parentalcontrols.domain.evidence.Evidence
import com.hackathon.parentalcontrols.domain.profile.AgeBand
import kotlinx.serialization.Serializable

/**
 * Everything the model may see. By construction it holds only a package identity, an age band and
 * public curated evidence: no child name, request text, usage history or device identifiers.
 */
data class AiRequest(
    val packageName: String,
    val displayName: String,
    val ageBand: AgeBand,
    val evidence: List<Evidence>,
    val rubricVersion: String,
    val evidenceHash: String,
)

@Serializable
data class AiClaim(val text: String, val evidenceIds: List<String>)

/** Wire format the model must return. Validated by [AiOutputValidator] before anything is shown. */
@Serializable
data class AiExplanationPayload(
    val summary: String,
    val risks: List<AiClaim>,
    val mitigations: List<AiClaim>,
    val unknowns: List<String>,
    val disclaimer: String,
)

enum class ExplanationSource(val label: String) {
    AI("AI-generated"),
    OFFLINE("Generated offline from curated data (no AI)"),
}

data class Explanation(
    val payload: AiExplanationPayload,
    val source: ExplanationSource,
    val generatedAtMillis: Long,
    val modelVersion: String?,
    val location: ModelLocation = ModelLocation.CLOUD,
)

/** Explains supplied evidence only. It has no way to approve, edit a policy, touch a score or enforce. */
interface AiExplanationProvider {
    val modelVersion: String
    /** True only when Firebase config and a model name are present. */
    val isConfigured: Boolean
    /** Returns the model's raw JSON text. Network/quota failures throw. */
    /** [grounded] lets the model use web search (Firebase Google Search grounding). */
    suspend fun generate(prompt: String, system: String, grounded: Boolean = false): String

    /**
     * Hybrid inference (Firebase AI Logic PREFER_ON_DEVICE): runs on the phone's Gemini Nano when the
     * device supports it, and falls back to the cloud model otherwise. The result says where it ran.
     * Used for features that handle a child's own words so they stay on the device when possible.
     */
    suspend fun generateLocalFirst(prompt: String, system: String): LocalFirstResult =
        LocalFirstResult(generate(prompt, system), ModelLocation.CLOUD)

    /** State of the on-device model (Gemini Nano via AICore). */
    suspend fun onDeviceStatus(): OnDeviceState = OnDeviceState.UNSUPPORTED

    /** Starts the on-device model download if it is downloadable; no-op otherwise. */
    suspend fun prepareOnDevice() {}
}

enum class ModelLocation { ON_DEVICE, CLOUD }
data class LocalFirstResult(val text: String, val location: ModelLocation)
enum class OnDeviceState { UNSUPPORTED, DOWNLOADABLE, DOWNLOADING, AVAILABLE }
