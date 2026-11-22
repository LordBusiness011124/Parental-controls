package com.hackathon.parentalcontrols.domain.ai

import com.hackathon.parentalcontrols.domain.evidence.CatalogApp
import com.hackathon.parentalcontrols.domain.scoring.Assessment
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeout
import java.security.MessageDigest
import kotlin.coroutines.cancellation.CancellationException

/**
 * Orchestrates explanations: cache by (evidence hash, age band, rubric, model version), timeout,
 * bounded retries, validation, and an always-available offline fallback. The result is text only;
 * the score and any policy are computed/decided elsewhere and are never inputs or outputs here.
 */
class ExplanationService(
    private val provider: AiExplanationProvider,
    private val cache: MutableMap<String, Explanation> = HashMap(),
    private val clock: () -> Long = System::currentTimeMillis,
    private val timeoutMillis: Long = 45_000,
    private val maxAttempts: Int = 2,
    private val backoffMillis: Long = 500,
    private val guard: AiGuard = AiGuard(clock = clock),
) {
    fun offline(app: CatalogApp, a: Assessment) =
        Explanation(OfflineExplainer.explain(app, a), ExplanationSource.OFFLINE, clock(), null)

    fun cached(req: AiRequest): Explanation? = cache[key(req)]

    /** Never throws except for cancellation. Falls back to offline text on any failure. */
    suspend fun explain(app: CatalogApp, assessment: Assessment, req: AiRequest, aiEnabled: Boolean): Pair<Explanation, String?> {
        if (!aiEnabled || !provider.isConfigured) return offline(app, assessment) to null
        cache[key(req)]?.let { return it to null }
        val allowed = req.evidence.map { it.id }.toSet()
        var lastError = "Unknown error"
        repeat(maxAttempts) { attempt ->
            guard.acquire()?.let { return offline(app, assessment) to "$it. Showing the offline summary instead." }
            try {
                // First attempt is hybrid (Gemini Nano on the phone when available); retries go to the cloud model.
                val res = withTimeout(timeoutMillis) {
                    if (attempt == 0) provider.generateLocalFirst(PromptBuilder.user(req), PromptBuilder.SYSTEM)
                    else LocalFirstResult(provider.generate(PromptBuilder.user(req), PromptBuilder.SYSTEM), ModelLocation.CLOUD)
                }
                val raw = res.text
                when (val v = AiOutputValidator.validate(raw, allowed)) {
                    is Validation.Ok -> {
                        val e = Explanation(v.payload, ExplanationSource.AI, clock(), provider.modelVersion, res.location)
                        cache[key(req)] = e
                        return e to null
                    }
                    is Validation.Rejected -> lastError = "Rejected AI output (${v.reason})"
                }
            } catch (e: TimeoutCancellationException) {
                lastError = "The AI service timed out"
            } catch (e: CancellationException) {
                throw e
            } catch (e: QuotaExceededException) {
                guard.onQuotaExceeded()
                return offline(app, assessment) to "The free AI quota was reached. Showing the offline summary instead."
            } catch (e: Exception) {
                lastError = "The AI service is unavailable"
            }
            if (attempt < maxAttempts - 1) delay(backoffMillis)
        }
        return offline(app, assessment) to "$lastError. Showing the offline summary instead."
    }

    private fun key(r: AiRequest): String = MessageDigest.getInstance("SHA-256")
        .digest("${r.evidenceHash}|${r.ageBand}|${r.rubricVersion}|${provider.modelVersion}".toByteArray()).joinToString("") { "%02x".format(it) }
}
