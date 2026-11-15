package com.hackathon.parentalcontrols.ui.reports

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import com.hackathon.parentalcontrols.AppContainer
import com.hackathon.parentalcontrols.domain.ai.EvidenceFreshness
import com.hackathon.parentalcontrols.domain.ai.RelevanceItem
import com.hackathon.parentalcontrols.domain.ai.RelevanceService
import com.hackathon.parentalcontrols.domain.ai.RelevanceVerdict
import com.hackathon.parentalcontrols.domain.alerts.AlertType
import com.hackathon.parentalcontrols.domain.evidence.CatalogApp
import kotlinx.coroutines.launch
import java.time.LocalDate

@Composable
fun FreshnessSection(app: CatalogApp, container: AppContainer) {
    val scope = rememberCoroutineScope()
    val uri = LocalUriHandler.current
    val enabled by container.aiSettings.enabled.collectAsState(false)
    val configured = container.aiProvider.isConfigured
    val due = remember(app) { EvidenceFreshness.reviewDue(app.evidence, LocalDate.now()) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var items by remember(app) { mutableStateOf<List<RelevanceItem>?>(null) }

    Section("Is this evidence still current?")
    Text(
        if (due.isEmpty()) "All ${app.evidence.size} sources were checked within ${EvidenceFreshness.REVIEW_AFTER_DAYS} days."
        else "${due.size} of ${app.evidence.size} sources were last checked over ${EvidenceFreshness.REVIEW_AFTER_DAYS} days ago and are due for review.",
        style = MaterialTheme.typography.bodySmall,
    )
    if (configured && enabled) {
        OutlinedButton(enabled = !busy, onClick = {
            busy = true; error = null
            scope.launch {
                RelevanceService(container.aiProvider, guard = container.aiGuard).check(app.identity.displayName, app.identity.packageName, app.evidence)
                    .onSuccess { r ->
                        items = r
                        r.filter { it.verdict == RelevanceVerdict.POSSIBLY_OUTDATED }.forEach {
                            container.alertRepository.raise(app.identity.packageName, "relevance:${it.evidenceId}:${(it.newerSourceUrl ?: "").hashCode()}",
                                AlertType.EVIDENCE_REVIEW_SUGGESTED, "AI suggests evidence ${it.evidenceId} for ${app.identity.displayName} may be outdated: ${it.reason} Unverified; the report and score are unchanged until a human reviews it.")
                        }
                    }
                    .onFailure { error = it.message }
                busy = false
            }
        }) { Text(if (busy) "Checking…" else "Ask AI to check with web search") }
        Text("Sends this app's package name and the public evidence claims to Google. Suggestions are unverified leads; they never change evidence or the score.", style = MaterialTheme.typography.bodySmall)
    } else {
        Text("AI freshness checks need Firebase configuration and AI switched on above. The age-based check always works.", style = MaterialTheme.typography.bodySmall)
    }
    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    items?.let { list ->
        Card {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("AI suggestions (unverified)", style = MaterialTheme.typography.titleSmall)
                if (list.isEmpty()) Text("No suggestions returned.")
                list.forEach {
                    Text("• ${it.evidenceId}: ${it.verdict.name.lowercase().replace('_', ' ')} — ${it.reason}", style = MaterialTheme.typography.bodySmall)
                    it.newerSourceUrl?.let { u -> TextButton(onClick = { uri.openUri(u) }) { Text("Possible newer source") } }
                }
            }
        }
    }
}
