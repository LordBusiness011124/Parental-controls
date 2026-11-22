package com.hackathon.parentalcontrols.domain.ai

/** The AI backend said the (free) quota is used up. Retrying would only waste it. */
class QuotaExceededException(message: String? = null) : Exception(message)

fun interface AiBudget {
    /** True if one more real AI call is allowed today; consumes one unit when it returns true. */
    suspend fun tryConsume(): Boolean
}

object UnlimitedBudget : AiBudget { override suspend fun tryConsume() = true }

/**
 * Keeps the app inside a free tier: a daily call budget plus a cooldown after the backend reports
 * quota exhaustion. Cache hits never reach it. Nothing in the app calls AI in the background; AI runs
 * only when a parent turns it on and presses a button.
 */
class AiGuard(
    private val budget: AiBudget = UnlimitedBudget,
    private val clock: () -> Long = System::currentTimeMillis,
    private val cooldownMillis: Long = 15 * 60_000L,
    /** Spacing between calls keeps a multi-call research run under the free tier's 15 requests/minute. */
    private val minIntervalMillis: Long = 4_500L,
) {
    private var cooldownUntil = 0L
    private var lastCallAt = 0L

    /** Null if a call may proceed; otherwise a parent-readable reason. */
    suspend fun acquire(): String? {
        if (clock() < cooldownUntil) return "The free AI quota was reached. Try again in a few minutes"
        if (!budget.tryConsume()) return "Today's AI limit was reached (this keeps usage inside the free tier)"
        val wait = lastCallAt + minIntervalMillis - clock()
        if (lastCallAt > 0 && wait in 1..minIntervalMillis) kotlinx.coroutines.delay(wait)
        lastCallAt = clock()
        return null
    }

    fun onQuotaExceeded() { cooldownUntil = clock() + cooldownMillis }
}
