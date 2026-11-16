package com.hackathon.parentalcontrols.ui.parent

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.hackathon.parentalcontrols.AppContainer
import com.hackathon.parentalcontrols.domain.evidence.Catalog
import com.hackathon.parentalcontrols.domain.policies.AppPolicy
import com.hackathon.parentalcontrols.domain.policies.PolicyDecision
import com.hackathon.parentalcontrols.domain.profile.ChildProfile
import com.hackathon.parentalcontrols.domain.requests.RequestStatus
import kotlinx.coroutines.launch
import java.time.Instant

@Composable
fun RequestScreen(
    profile: ChildProfile, requestId: Long, catalog: Catalog?, container: AppContainer,
    onOpenReport: (String) -> Unit, onDone: () -> Unit,
) {
    val repo = container.requestRepository
    val all by repo.observeRequests(profile.id).collectAsState(emptyList())
    val request = all.firstOrNull { it.id == requestId }
    val scope = rememberCoroutineScope()
    var choice by remember { mutableStateOf<PolicyDecision?>(null) }
    var minutes by remember { mutableStateOf("30") }
    var note by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    if (request == null) { Text("Loading…", Modifier.padding(24.dp)); return }
    val app = catalog?.find(request.packageName)
    val researched by container.autoResearchRepository.observe(request.packageName).collectAsState(null)
    val assessment = remember(app, profile.ageBand) { app?.let { container.scoreEngine.baseline(it, profile.ageBand, Instant.now()) } }
    val history = all.filter { it.packageName == request.packageName && it.id != request.id }
    val limit = minutes.toIntOrNull()
    val limitOk = choice != PolicyDecision.APPROVED_WITH_LIMIT || limit in AppPolicy.MIN_LIMIT..AppPolicy.MAX_LIMIT

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        TextButton(onClick = onDone) { Text("‹ Back") }
        Text(app?.identity?.displayName ?: researched?.appNameGuess?.takeIf { it.isNotBlank() }?.let { "$it (not reviewed)" } ?: request.packageName, style = MaterialTheme.typography.headlineSmall)
        Text("Requested by ${profile.nickname} (${profile.ageBand.label})")
        Text(if (request.reason.isBlank()) "No reason given." else "Reason: “${request.reason}”")

        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Safety report", style = MaterialTheme.typography.titleMedium)
                when {
                    app == null && researched?.dimensions?.isNotEmpty() == true -> Text("No person has reviewed this app. A provisional, AI-assisted rating is available below. Treat it as a lead, not a verdict, and look the app up yourself before deciding.")
                    app == null -> Text("This app has not been reviewed. There is no score. Look it up yourself before deciding; a missing report does not mean the app is safe.")
                    assessment?.score != null -> Text("Score ${assessment.score}/100 — ${assessment.label}. Confidence ${assessment.confidence.level.label}.")
                    else -> Text("Insufficient evidence — no score.")
                }
                assessment?.flags?.forEach { Text("⚠ ${it.message}") }
                if (app != null) OutlinedButton(onClick = { onOpenReport(request.packageName) }) { Text("Open full report") }
                Text("No decision is made automatically from a score.", style = MaterialTheme.typography.bodySmall)
            }
        }

        if (app == null) PreliminaryResearchCard(request.packageName, container, onOpenReport = { onOpenReport(request.packageName) })

        if (request.status != RequestStatus.PENDING) {
            Text("Decided: ${request.status.label}${request.decisionNote?.let { " — $it" } ?: ""}")
        } else {
            Text("Your decision", style = MaterialTheme.typography.titleMedium)
            Column(Modifier.selectableGroup()) {
                listOf(PolicyDecision.APPROVED, PolicyDecision.APPROVED_WITH_LIMIT, PolicyDecision.DENIED).forEach { d ->
                    Row(
                        Modifier.fillMaxWidth().selectable(selected = choice == d, role = Role.RadioButton, onClick = { choice = d }).padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) { RadioButton(selected = choice == d, onClick = null); Text(d.label, Modifier.padding(start = 12.dp)) }
                }
            }
            if (choice == PolicyDecision.APPROVED_WITH_LIMIT) {
                OutlinedTextField(minutes, { minutes = it.filter(Char::isDigit).take(3) }, label = { Text("Minutes per day (${AppPolicy.MIN_LIMIT}–${AppPolicy.MAX_LIMIT})") },
                    isError = !limitOk, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                Text("A time limit does not reduce privacy or stranger-contact risks. Limits are enforced on a best-effort basis (set up in a later step).", style = MaterialTheme.typography.bodySmall)
            }
            OutlinedTextField(note, { note = it.take(300) }, label = { Text("Note for ${profile.nickname} (optional)") }, modifier = Modifier.fillMaxWidth())
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Button(enabled = choice != null && limitOk && !busy, modifier = Modifier.fillMaxWidth(), onClick = {
                busy = true; error = null
                scope.launch {
                    try {
                        repo.decide(request.id, choice!!, if (choice == PolicyDecision.APPROVED_WITH_LIMIT) limit else null, note,
                            assessment?.let { "${it.id}@${it.evidenceHash.take(12)}" })
                        onDone()
                    } catch (e: IllegalStateException) { error = "This request was already decided."; busy = false }
                }
            }) { Text("Save decision") }
        }

        if (history.isNotEmpty()) {
            Text("Earlier requests for this app", style = MaterialTheme.typography.titleMedium)
            history.forEach { Text("• ${it.status.label}${it.decisionNote?.let { n -> " — $n" } ?: ""}") }
        }
    }
}
