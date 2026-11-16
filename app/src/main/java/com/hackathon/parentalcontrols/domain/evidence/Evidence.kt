package com.hackathon.parentalcontrols.domain.evidence

import com.hackathon.parentalcontrols.domain.scoring.Dimension
import com.hackathon.parentalcontrols.domain.scoring.Trait
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import java.time.LocalDate

object LocalDateSerializer : KSerializer<LocalDate> {
    override val descriptor = PrimitiveSerialDescriptor("LocalDate", PrimitiveKind.STRING)
    override fun serialize(encoder: Encoder, value: LocalDate) = encoder.encodeString(value.toString())
    override fun deserialize(decoder: Decoder): LocalDate = LocalDate.parse(decoder.decodeString())
}

enum class ClaimType(val label: String, val isIncident: Boolean) {
    BREACH("Breach", true),
    VULNERABILITY("Vulnerability", true),
    REGULATORY_ACTION("Regulatory action", true),
    ALLEGATION("Allegation", true),
    PRIVACY_PRACTICE("Privacy practice", false),
    SAFETY_FEATURE("Safety feature", false),
    CONTENT_POLICY("Content policy", false),
    MONETIZATION("Monetization", false),
    ENGAGEMENT_DESIGN("Engagement design", false),
    MINIMUM_AGE("Minimum age", false),
}

/** Higher tiers contribute more to confidence. An anecdote can never make a dimension "adequate". */
enum class SourceTier(val label: String, val quality: Double) {
    REGULATOR("Regulator publication", 1.0),
    OFFICIAL_ADVISORY("Official advisory", 1.0),
    DEVELOPER_DOC("Developer documentation", 0.8),
    ATTRIBUTED_DISCLOSURE("Attributed disclosure", 0.7),
    NEWS_REPORT("News report", 0.5),
    /** Auto-researched pages whose publisher/identity has not been reviewed by a person. */
    UNREVIEWED("Unreviewed source", 0.4),
    ANECDOTE("Anecdote", 0.2),
}

enum class EvidenceStatus(val label: String) {
    RESOLVED("Resolved"), UNRESOLVED("Unresolved"), DISPUTED("Disputed"), UNKNOWN("Unknown"), NOT_APPLICABLE("n/a"),
}

@Serializable
data class Evidence(
    val id: String,
    val packageName: String,
    val claimType: ClaimType,
    /** The exact claim the source supports. Never a paraphrase that goes further than the source. */
    val claim: String,
    val sourceUrl: String,
    val sourceTitle: String,
    val publisher: String,
    val sourceTier: SourceTier,
    /** Null when the source shows no date; never invented. */
    @Serializable(LocalDateSerializer::class) val publishedAt: LocalDate? = null,
    @Serializable(LocalDateSerializer::class) val checkedAt: LocalDate,
    /** Incidents: when it happened, distinct from publication. */
    @Serializable(LocalDateSerializer::class) val eventDate: LocalDate? = null,
    val affectedVersions: String? = null,
    val response: String? = null,
    val status: EvidenceStatus = EvidenceStatus.NOT_APPLICABLE,
    val isDemo: Boolean = false,
    /** Exact text copied from the source that supports [claim]; machine-checked against the page when curated. */
    val quote: String? = null,
    /** Which dimension this claim bears on (null for minimum-age claims and older curated items). */
    val dimension: Dimension? = null,
)

enum class VerificationState(val label: String, val creditedInBaseline: Boolean) {
    /** Protection the app ships enabled by default; supported by a cited source. */
    APP_DEFAULT_ON("Offered by the app, on by default", true),
    /** A setting the family must turn on; no way to confirm it on this device. */
    RECOMMENDED_NOT_VERIFIED("Recommended; not verified on this device", false),
}

@Serializable
data class Mitigation(
    val id: String,
    val dimension: Dimension,
    val evidenceIds: List<String>,
    /** 0.0–[com.hackathon.parentalcontrols.domain.scoring.ScoreEngine.MAX_MITIGATION] per dimension in total. */
    val effectiveness: Double,
    val applicable: Boolean = true,
    val verificationState: VerificationState,
    val explanation: String,
    /** Null = applies to every age band. */
    val ageBands: Set<com.hackathon.parentalcontrols.domain.profile.AgeBand>? = null,
)

@Serializable
data class DimensionInput(
    val dimension: Dimension,
    /** Evidence-supported inherent severity before age rules, 0–5. */
    val baseSeverity: Double,
    val traits: Set<Trait> = emptySet(),
    val evidenceIds: List<String>,
    val concern: String,
    val remainingRisk: String,
    val parentAction: String,
    val mitigations: List<Mitigation> = emptyList(),
)

@Serializable
data class ReviewQuote(
    val attribution: String,
    @Serializable(LocalDateSerializer::class) val date: LocalDate,
    val url: String,
    val text: String,
)

/** Consumer sentiment only. Kept apart from security evidence; never generates ratings. */
@Serializable
data class ReviewTheme(val theme: String, val quotes: List<ReviewQuote>)

@Serializable
data class AppIdentity(val packageName: String, val developer: String, val displayName: String, val storeUrl: String)

@Serializable
data class CatalogApp(
    val identity: AppIdentity,
    val category: String,
    val minimumAge: Int? = null,
    val isDemo: Boolean = false,
    val evidence: List<Evidence>,
    val dimensions: List<DimensionInput>,
    val reviewThemes: List<ReviewTheme> = emptyList(),
    /** Provenance of severity numbers, shown on the report. */
    val assessmentNote: String? = null,
    /** True when an AI chose the severity inputs from verified quotes. The score is labeled provisional and confidence is capped. */
    val provisional: Boolean = false,
)

@Serializable
data class Catalog(val revision: String, val apps: List<CatalogApp>) {
    fun find(packageName: String) = apps.firstOrNull { it.identity.packageName == packageName }

    fun search(query: String): List<CatalogApp> {
        val q = query.trim().lowercase()
        return if (q.isEmpty()) apps else apps.filter {
            q in it.identity.displayName.lowercase() || q in it.identity.packageName.lowercase() || q in it.category.lowercase()
        }
    }
}

/** MVP scores come only from this provider. */
interface CuratedEvidenceProvider {
    suspend fun catalog(): Catalog
}
