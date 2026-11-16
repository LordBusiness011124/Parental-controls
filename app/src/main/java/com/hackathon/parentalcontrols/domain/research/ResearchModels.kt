package com.hackathon.parentalcontrols.domain.research

import com.hackathon.parentalcontrols.domain.evidence.Evidence
import kotlinx.serialization.Serializable

/** Stage 1: the model names pages it believes are official. Nothing here is trusted until fetched. */
@Serializable
data class CandidatePage(val url: String, val why: String = "")

@Serializable
data class CandidatePayload(val appName: String = "", val developer: String = "", val urls: List<CandidatePage> = emptyList())

/** Stage 2: claims extracted from page text the app itself fetched. */
@Serializable
data class ExtractedItem(val sourceId: String, val dimension: String, val claimType: String, val claim: String, val quote: String)

@Serializable
data class ExtractionPayload(val items: List<ExtractedItem> = emptyList())

/** Preliminary findings for an app that is not in the curated catalog. Never carries a score. */
@Serializable
data class AutoResearch(
    val packageName: String,
    val appNameGuess: String,
    val developerGuess: String,
    val evidence: List<Evidence>,
    val skipped: List<String>,
    val researchedAtMillis: Long,
    val modelVersion: String,
)

data class ResearchOutcome(val research: AutoResearch?, val message: String?)

@Serializable
data class ResolvePackagePayload(val packageName: String = "", val appName: String = "")

data class ResolvePackageOutcome(val packageName: String?, val appName: String?, val message: String?)
