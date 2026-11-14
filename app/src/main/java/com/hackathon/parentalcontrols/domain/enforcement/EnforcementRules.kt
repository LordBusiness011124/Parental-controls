package com.hackathon.parentalcontrols.domain.enforcement

import com.hackathon.parentalcontrols.domain.policies.AppPolicy
import com.hackathon.parentalcontrols.domain.policies.PolicyDecision

enum class BlockReason { DENIED, LIMIT_REACHED }

sealed interface Verdict {
    data object Allow : Verdict
    data class Block(val reason: BlockReason, val usedMillis: Long, val limitMillis: Long?) : Verdict
}

object EnforcementRules {
    /**
     * Apps with no policy are allowed: this prototype only restricts what a parent decided about,
     * so it cannot lock a child out of the whole phone. Allowlisted packages never reach this.
     */
    fun verdict(policy: AppPolicy?, usedMillis: Long): Verdict = when {
        policy == null -> Verdict.Allow
        policy.decision == PolicyDecision.DENIED -> Verdict.Block(BlockReason.DENIED, usedMillis, null)
        policy.decision == PolicyDecision.APPROVED_WITH_LIMIT -> {
            val limit = policy.dailyLimitMinutes!! * 60_000L
            if (usedMillis >= limit) Verdict.Block(BlockReason.LIMIT_REACHED, usedMillis, limit) else Verdict.Allow
        }
        else -> Verdict.Allow
    }

    fun remainingMillis(policy: AppPolicy?, usedMillis: Long): Long? =
        if (policy?.decision == PolicyDecision.APPROVED_WITH_LIMIT) (policy.dailyLimitMinutes!! * 60_000L - usedMillis).coerceAtLeast(0) else null
}
