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
    /** Provisional severity inputs proposed by the AI and validated by [ProvisionalValidator]; empty if none. */
    val dimensions: List<com.hackathon.parentalcontrols.domain.evidence.DimensionInput> = emptyList(),
    val ratingNote: String? = null,
    /** Pages the app actually fetched and showed the AI (url and size), so a parent can see what a result is based on. */
    val pagesRead: List<String> = emptyList(),
    /** Official-looking pages the AI proposed that the app could reach, for a person to read directly (e.g. JavaScript-only pages). */
    val suggestedUrls: List<String> = emptyList(),
)

data class ResearchOutcome(val research: AutoResearch?, val message: String?)

@Serializable
data class ResolvePackagePayload(val packageName: String = "", val appName: String = "")

data class ResolvePackageOutcome(val packageName: String?, val appName: String?, val message: String?, val location: com.hackathon.parentalcontrols.domain.ai.ModelLocation? = null)

/** Turns saved research into a catalog-shaped app so the normal report and ScoreEngine can render it. */
fun AutoResearch.toCatalogApp(): com.hackathon.parentalcontrols.domain.evidence.CatalogApp =
    com.hackathon.parentalcontrols.domain.evidence.CatalogApp(
        identity = com.hackathon.parentalcontrols.domain.evidence.AppIdentity(packageName, developerGuess.ifBlank { "unknown developer" },
            appNameGuess.ifBlank { packageName }, "https://play.google.com/store/apps/details?id=$packageName"),
        category = "Not yet reviewed", minimumAge = null, isDemo = false, evidence = evidence, dimensions = dimensions, provisional = true,
        assessmentNote = "PROVISIONAL, NOT REVIEWED. This app is not in the reviewed list. The AI guessed its identity from the package ID, read public pages, and kept only quotes found word-for-word; it then proposed severity inputs. A person has not checked any of it.",
    )
