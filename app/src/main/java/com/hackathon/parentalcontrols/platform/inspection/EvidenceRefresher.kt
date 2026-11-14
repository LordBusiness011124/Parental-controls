package com.hackathon.parentalcontrols.platform.inspection

import com.hackathon.parentalcontrols.domain.alerts.AlertRepository
import com.hackathon.parentalcontrols.domain.alerts.AlertType
import com.hackathon.parentalcontrols.domain.evidence.CuratedEvidenceProvider
import com.hackathon.parentalcontrols.domain.evidence.Evidence
import java.security.MessageDigest

/**
 * Refreshes bundled curated evidence and alerts when an app's evidence changed since last seen.
 * Periodic work is delayed by the OS; this cannot provide instant breach notifications.
 */
class EvidenceRefresher(
    private val provider: CuratedEvidenceProvider,
    private val alerts: AlertRepository,
    private val lastSeen: suspend () -> Map<String, String>,
    private val saveSeen: suspend (Map<String, String>) -> Unit,
) {
    suspend fun refresh(): List<Long> {
        val seen = lastSeen()
        val catalog = provider.catalog()
        val now = catalog.apps.associate { it.identity.packageName to hash(it.evidence) }
        val created = mutableListOf<Long>()
        if (seen.isNotEmpty()) for (app in catalog.apps) {
            val h = now.getValue(app.identity.packageName)
            if (seen[app.identity.packageName] != null && seen[app.identity.packageName] != h) {
                alerts.raise(app.identity.packageName, "evidence:${h.take(12)}", AlertType.EVIDENCE_UPDATED,
                    "Evidence for ${app.identity.displayName} changed. Review its report; your earlier decision has not been changed.", app.isDemo)?.let(created::add)
            }
        }
        saveSeen(now)
        return created
    }

    private fun hash(ev: List<Evidence>) = MessageDigest.getInstance("SHA-256").digest(
        ev.sortedBy { it.id }.joinToString("\n") { "${it.id}|${it.claim}|${it.status}|${it.checkedAt}" }.toByteArray()).joinToString("") { "%02x".format(it) }
}
