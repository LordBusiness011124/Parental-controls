package com.hackathon.parentalcontrols.domain.policies

enum class PolicyDecision(val label: String) {
    APPROVED("Approved"),
    APPROVED_WITH_LIMIT("Approved with daily limit"),
    DENIED("Denied"),
}

/** Approval records permission within this app only. It does not install or enforce anything in Play. */
data class AppPolicy(
    val childId: Long,
    val packageName: String,
    val decision: PolicyDecision,
    val dailyLimitMinutes: Int?,
    val revision: Int,
    val updatedAt: Long,
) {
    init {
        require((decision == PolicyDecision.APPROVED_WITH_LIMIT) == (dailyLimitMinutes != null)) { "limit iff approved-with-limit" }
        require(dailyLimitMinutes == null || dailyLimitMinutes in MIN_LIMIT..MAX_LIMIT) { "limit out of range" }
    }

    fun describe() = if (dailyLimitMinutes != null) "${decision.label}: $dailyLimitMinutes min/day" else decision.label

    companion object {
        const val MIN_LIMIT = 1
        const val MAX_LIMIT = 480
    }
}
