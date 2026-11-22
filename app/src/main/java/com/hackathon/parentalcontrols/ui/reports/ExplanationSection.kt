package com.hackathon.parentalcontrols.ui.reports

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.hackathon.parentalcontrols.AppContainer
import com.hackathon.parentalcontrols.domain.ai.AiRequest
import com.hackathon.parentalcontrols.domain.ai.Explanation
import com.hackathon.parentalcontrols.domain.ai.ExplanationSource
import com.hackathon.parentalcontrols.domain.evidence.CatalogApp
import com.hackathon.parentalcontrols.domain.scoring.Assessment
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

@Composable
fun ExplanationSection(app: CatalogApp, assessment: Assessment, container: AppContainer) {
    val scope = rememberCoroutineScope()
    val service = container.explanationService
    val enabled by container.aiSettings.enabled.collectAsState(false)
    val configured = container.aiProvider.isConfigured
    val request = remember(app, assessment) {
        // Only public evidence + age band leave the device. No child name, request text, usage or device IDs.
        AiRequest(app.identity.packageName, app.identity.displayName, assessment.ageBand, app.evidence, assessment.rubricVersion, assessment.evidenceHash)
    }
    var explanation by remember(app, assessment) { mutableStateOf<Explanation>(service.cached(request) ?: service.offline(app, assessment)) }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }

    Section("Plain-language explanation")
    if (configured) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Switch(checked = enabled, onCheckedChange = { v -> scope.launch { container.aiSettings.setEnabled(v) } })
            Text("Use AI (Gemini via Firebase). Sends only this app's package name, the age band and the public evidence listed above to Google.", Modifier.padding(start = 12.dp), style = MaterialTheme.typography.bodySmall)
        }
        if (enabled) OutlinedButton(enabled = !busy, onClick = {
            busy = true; error = null
            scope.launch {
                val (e, err) = service.explain(app, assessment, request, aiEnabled = true)
                explanation = e; error = err; busy = false
            }
        }) { Text(if (busy) "Generating…" else "Generate AI explanation") }
    } else {
        Text("AI explanations are not configured in this build (no Firebase project). The offline summary below always works.", style = MaterialTheme.typography.bodySmall)
    }
    error?.let { Text(it, color = MaterialTheme.colorScheme.error) }

    val p = explanation.payload
    Card {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("${explanation.source.label}${if (explanation.source == ExplanationSource.AI) (if (explanation.location == com.hackathon.parentalcontrols.domain.ai.ModelLocation.ON_DEVICE) " · on-device Gemini Nano" else explanation.modelVersion?.let { " (cloud: $it)" } ?: "") else ""} · ${DateFormat.getDateTimeInstance().format(Date(explanation.generatedAtMillis))}", style = MaterialTheme.typography.labelMedium)
            if (explanation.source == ExplanationSource.AI) Text("AI text can be wrong. It explains the evidence above; it did not set the score and cannot approve or change anything.", style = MaterialTheme.typography.bodySmall)
            Text(p.summary)
            if (p.risks.isNotEmpty()) Text("Risks", style = MaterialTheme.typography.titleSmall)
            p.risks.forEach { Text("• ${it.text} [${it.evidenceIds.joinToString()}]", style = MaterialTheme.typography.bodySmall) }
            if (p.mitigations.isNotEmpty()) Text("Protections", style = MaterialTheme.typography.titleSmall)
            p.mitigations.forEach { Text("• ${it.text} [${it.evidenceIds.joinToString()}]", style = MaterialTheme.typography.bodySmall) }
            if (p.unknowns.isNotEmpty()) Text("Unknown", style = MaterialTheme.typography.titleSmall)
            p.unknowns.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
            Text(p.disclaimer, style = MaterialTheme.typography.bodySmall)
        }
    }
}
