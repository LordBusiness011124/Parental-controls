package com.hackathon.parentalcontrols.ui.reports

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.hackathon.parentalcontrols.domain.evidence.CatalogApp
import com.hackathon.parentalcontrols.domain.evidence.ClaimType
import com.hackathon.parentalcontrols.domain.evidence.Evidence
import com.hackathon.parentalcontrols.domain.evidence.VerificationState
import com.hackathon.parentalcontrols.domain.profile.AgeBand
import com.hackathon.parentalcontrols.domain.scoring.Assessment
import com.hackathon.parentalcontrols.domain.scoring.DimensionResult
import com.hackathon.parentalcontrols.domain.scoring.ScoreEngine
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val timeFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm z").withZone(ZoneId.systemDefault())

@Composable
fun ReportScreen(app: CatalogApp, age: AgeBand, container: com.hackathon.parentalcontrols.AppContainer, childView: Boolean = false, onBack: () -> Unit) {
    val engine = container.scoreEngine
    val now = remember { Instant.now() }
    val baseline = remember(app, age) { engine.baseline(app, age, now) }
    val scenario = remember(app, age) { engine.scenario(app, age, now) }
    var showScenario by remember { mutableStateOf(false) }
    val evidenceById = remember(app) { app.evidence.associateBy { it.id } }
    val uri = LocalUriHandler.current

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        TextButton(onClick = onBack) { Text("‹ Back") }
        Text(app.identity.displayName, style = MaterialTheme.typography.headlineSmall)
        if (app.isDemo) Banner("FICTIONAL DEMO DATA. This app and its sources do not exist. Do not rely on it.")
        else app.assessmentNote?.let { Banner(it) }
        Text("${app.category} · developer ${app.identity.developer} · assessed for ages ${age.label}")

        ScoreHeader(baseline)
        baseline.flags.forEach { Banner("⚠ ${it.message}") }

        TopRisks(baseline)

        val strengths = app.dimensions.flatMap { it.mitigations }.filter { it.id in baseline.dimensionResults.flatMap { r -> r.creditedMitigationIds } }
        if (strengths.isNotEmpty()) {
            Section("Strengths (offered by the app)")
            strengths.forEach { Text("• ${it.explanation}") }
        }

        Section("Risk details")
        baseline.dimensionResults.forEach { r -> RiskCard(app, r, evidenceById, uri::openUri) }

        Section("Incident timeline")
        val incidents = app.evidence.filter { it.claimType.isIncident }.sortedByDescending { it.eventDate ?: it.publishedAt ?: java.time.LocalDate.MIN }
        if (incidents.isEmpty()) Text("No incidents in the sources checked. This is not proof of good security.")
        incidents.forEach { IncidentRow(it, uri::openUri) }

        Section("Permission findings")
        Text("Not available before installation. Before install, permission claims would come from dated curated evidence; none is recorded for this app. Requested, granted and used permissions are different facts.")

        Section("Review themes (consumer sentiment, not security evidence)")
        if (app.reviewThemes.isEmpty()) Text("No curated reviews.")
        app.reviewThemes.forEach { t ->
            Text(t.theme, style = MaterialTheme.typography.titleSmall)
            t.quotes.forEach { q ->
                Text("“${q.text}” — ${q.attribution}, ${q.date}")
                TextButton(onClick = { uri.openUri(q.url) }) { Text("Source") }
            }
        }

        if (!childView) {
            ExplanationSection(app, baseline, container)

            FreshnessSection(app, container)
        }

        Section("Recommended actions")
        baseline.dimensionResults.mapNotNull { r -> app.dimensions.firstOrNull { it.dimension == r.dimension }?.parentAction }.forEach { Text("• $it") }

        if (!childView) {
            Section("What if the recommended settings were applied?")
            Row2(showScenario) { showScenario = it }
            if (showScenario) ScenarioCard(baseline, scenario)
        }

        Section("How this was calculated")
        Text("Rubric ${baseline.rubricVersion} · evidence snapshot ${baseline.evidenceHash.take(12)} · calculated ${timeFmt.format(baseline.generatedAt)}")
        Text("The score is an explainable product heuristic, not a probability of harm or a security certification. It never approves an app automatically. Mitigation credit is capped at ${(ScoreEngine.MAX_MITIGATION * 100).toInt()}% per dimension; that cap is an unvalidated design choice.", style = MaterialTheme.typography.bodySmall)
    }
}

@Composable internal fun Section(t: String) {
    HorizontalDivider()
    Text(t, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
}

@Composable private fun Banner(t: String) {
    Card(Modifier.fillMaxWidth()) { Text(t, Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium) }
}

@Composable private fun Row2(on: Boolean, set: (Boolean) -> Unit) {
    androidx.compose.foundation.layout.Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
        Switch(checked = on, onCheckedChange = set)
        Text("Show conditional scenario", Modifier.padding(start = 12.dp))
    }
}

@Composable private fun ScoreHeader(a: Assessment) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            if (a.score != null) {
                Text("Safety score: ${a.score} / 100 — ${a.label}", style = MaterialTheme.typography.titleLarge)
            } else {
                Text("Insufficient evidence — no score", style = MaterialTheme.typography.titleLarge)
                a.dimensionResults.filter { !it.adequate }.forEach { Text("• ${it.dimension.label}: ${it.insufficiencyReason}") }
            }
            Text("Confidence: ${a.confidence.level.label} (${"%.2f".format(a.confidence.value)})")
            a.confidence.reasons.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
            Text("Evidence last checked: ${a.evidenceIds.size} items", style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable private fun TopRisks(a: Assessment) {
    val top = a.dimensionResults.filter { it.adequate }.sortedByDescending { it.pointsLost }.take(3)
    if (top.isEmpty()) return
    Section("Three main remaining risks")
    top.forEachIndexed { i, r -> Text("${i + 1}. ${r.dimension.label} (residual ${"%.1f".format(r.residualSeverity)} of 5)") }
}

@Composable private fun RiskCard(app: CatalogApp, r: DimensionResult, ev: Map<String, Evidence>, open: (String) -> Unit) {
    val input = app.dimensions.firstOrNull { it.dimension == r.dimension }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("${r.dimension.label} (weight ${r.dimension.weight})", style = MaterialTheme.typography.titleSmall)
            if (!r.adequate || input == null) { Text("Insufficient evidence: ${r.insufficiencyReason}"); return@Column }
            Text("Concern: ${input.concern}")
            Text("Severity: base ${r.baseSeverity} → ${"%.1f".format(r.inherentSeverity)} for this age; mitigation ${"%.0f".format(r.mitigationEffectiveness * 100)}%; residual ${"%.2f".format(r.residualSeverity)}")
            r.appliedRules.forEach { Text("Age relevance — ${it.explanation} (${it.name}, ${if (it.delta >= 0) "+" else ""}${it.delta})", style = MaterialTheme.typography.bodySmall) }
            if (r.appliedRules.isEmpty()) Text("Age relevance: no age-specific rule applies.", style = MaterialTheme.typography.bodySmall)
            input.mitigations.forEach { m ->
                val credited = m.id in r.creditedMitigationIds
                Text("Protection (${m.verificationState.label}${if (credited) ", credited" else ", not credited in baseline"}): ${m.explanation}", style = MaterialTheme.typography.bodySmall)
            }
            Text("Remaining risk: ${input.remainingRisk}")
            Text("Parent action: ${input.parentAction}")
            Text("Evidence:", style = MaterialTheme.typography.labelMedium)
            r.evidenceIds.mapNotNull(ev::get).forEach { e ->
                Text("• [${e.sourceTier.label}] ${e.claim}", style = MaterialTheme.typography.bodySmall)
                e.quote?.let { q -> Text("Source text: “$q”", style = MaterialTheme.typography.bodySmall) }
                TextButton(onClick = { open(e.sourceUrl) }) { Text("${e.publisher}: ${e.sourceTitle} (checked ${e.checkedAt})") }
            }
        }
    }
}

@Composable private fun IncidentRow(e: Evidence, open: (String) -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("${e.claimType.label} · status: ${e.status.label}", style = MaterialTheme.typography.titleSmall)
            Text(e.claim)
            Text("Event: ${e.eventDate ?: "unknown"} · published ${e.publishedAt ?: "date not shown by source"} · versions: ${e.affectedVersions ?: "unknown"}", style = MaterialTheme.typography.bodySmall)
            e.response?.let { Text("Response: $it", style = MaterialTheme.typography.bodySmall) }
            if (e.claimType == ClaimType.ALLEGATION) Text("An allegation is not a confirmed incident.", style = MaterialTheme.typography.bodySmall)
            TextButton(onClick = { open(e.sourceUrl) }) { Text("${e.publisher}: ${e.sourceTitle}") }
        }
    }
}

@Composable private fun ScenarioCard(base: Assessment, s: Assessment) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Conditional scenario — not the baseline", style = MaterialTheme.typography.titleSmall)
            Text("Baseline stays ${base.score?.toString() ?: "insufficient evidence"}. Scenario: ${s.score?.toString() ?: "insufficient evidence"}. Only these dimensions change: ${s.scenarioDimensions.joinToString { it.label }.ifEmpty { "none" }}.")
            Text("Assumptions (${VerificationState.RECOMMENDED_NOT_VERIFIED.label}):")
            s.scenarioAssumptions.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
            Text("A daily time limit does not remove privacy or stranger-contact risks.", style = MaterialTheme.typography.bodySmall)
        }
    }
}
