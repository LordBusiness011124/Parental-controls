package com.hackathon.parentalcontrols.ui.parent

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.hackathon.parentalcontrols.AppContainer
import com.hackathon.parentalcontrols.domain.scoring.Dimension
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

/** Findings for an app that is not in the curated catalog. No score, no recommendation, clearly unreviewed. */
@Composable
fun PreliminaryResearchCard(packageName: String, container: AppContainer, onOpenReport: (() -> Unit)? = null) {
    val scope = rememberCoroutineScope()
    val uri = LocalUriHandler.current
    val saved by container.autoResearchRepository.observe(packageName).collectAsState(null)
    val enabled by container.aiSettings.enabled.collectAsState(false)
    val configured = container.aiProvider.isConfigured
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Preliminary research (unreviewed)", style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
            Text("This app is not in the reviewed list, so there is no score. The AI can suggest official pages, and this app then reads those pages itself. A finding is kept only if its quote appears word-for-word on a page the app fetched.", style = MaterialTheme.typography.bodySmall)

            if (!configured) {
                Text("AI research is not configured in this build.", style = MaterialTheme.typography.bodySmall)
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = enabled, onCheckedChange = { v -> scope.launch { container.aiSettings.setEnabled(v) } })
                    Text("Use AI. Sends to Google only: the app's package ID, the app name a child types into search (letters and numbers only; kept on the phone when Gemini Nano is available), and text from public web pages. Uses 3 of today's free AI calls (150 per day).", Modifier.padding(start = 12.dp), style = MaterialTheme.typography.bodySmall)
                }
                if (enabled) OutlinedButton(enabled = !busy, onClick = {
                    busy = true; message = null
                    scope.launch {
                        val out = container.researchService.research(packageName)
                        out.research?.let { container.autoResearchRepository.save(it) }
                        message = out.message
                        busy = false
                    }
                }) { Text(if (busy) "Researching… this can take a minute or two" else if (saved == null) "Research this app" else "Research again") }
            }
            message?.let { Text(it, color = MaterialTheme.colorScheme.error) }

            saved?.let { r ->
                Text("Researched ${DateFormat.getDateTimeInstance().format(Date(r.researchedAtMillis))} with ${r.modelVersion}. App identity (${r.appNameGuess.ifBlank { "unknown name" }}, ${r.developerGuess.ifBlank { "unknown developer" }}) was guessed by the AI from the package ID and is NOT verified; confirm it is the app you mean.", style = MaterialTheme.typography.bodySmall)
                if (r.dimensions.isNotEmpty() && onOpenReport != null) OutlinedButton(onClick = onOpenReport) { Text("Open provisional rating and details") }
                r.ratingNote?.let { if (r.dimensions.isEmpty()) Text(it, style = MaterialTheme.typography.bodySmall) }
                if (r.evidence.isEmpty()) Text("No claim could be verified. That does not mean the app is safe.")
                Dimension.entries.forEach { d ->
                    val items = r.evidence.filter { it.dimension == d }
                    Text(d.label, style = MaterialTheme.typography.titleSmall, modifier = Modifier.semantics { heading() })
                    if (items.isEmpty()) Text("No verified evidence found.", style = MaterialTheme.typography.bodySmall)
                    items.forEach { e ->
                        Text("• ${e.claim}", style = MaterialTheme.typography.bodyMedium)
                        e.quote?.let { Text("Source text: “$it”", style = MaterialTheme.typography.bodySmall) }
                        TextButton(onClick = { uri.openUri(e.sourceUrl) }) { Text("${e.publisher} — ${e.sourceTitle} (source type not reviewed)") }
                    }
                }
                r.evidence.filter { it.dimension == null }.forEach { e ->
                    Text("• [${e.claimType.label}] ${e.claim}")
                    e.quote?.let { Text("Source text: “$it”", style = MaterialTheme.typography.bodySmall) }
                    TextButton(onClick = { uri.openUri(e.sourceUrl) }) { Text("${e.publisher} (source type not reviewed)") }
                }
                if (r.suggestedUrls.isNotEmpty() && r.evidence.isEmpty()) {
                    Text("Pages the AI suggested, to read yourself:", style = MaterialTheme.typography.bodySmall)
                    r.suggestedUrls.filter { it.startsWith("https://") }.take(5).forEach { u -> TextButton(onClick = { uri.openUri(u) }) { Text(u.removePrefix("https://").take(60)) } }
                }
                if (r.pagesRead.isNotEmpty()) Text("Pages read: ${r.pagesRead.joinToString("; ")}", style = MaterialTheme.typography.bodySmall)
                if (r.skipped.isNotEmpty()) Text("Not used: ${r.skipped.size} suggestion(s) could not be read or verified.", style = MaterialTheme.typography.bodySmall)
                Text("These are leads for you to read, not an assessment. Pages can be wrong or outdated, and a missing finding is not evidence of safety.", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
