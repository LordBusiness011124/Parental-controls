package com.hackathon.parentalcontrols.ui.parent

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.hackathon.parentalcontrols.AppContainer
import com.hackathon.parentalcontrols.domain.evidence.Catalog
import com.hackathon.parentalcontrols.domain.policies.PolicyDecision
import com.hackathon.parentalcontrols.domain.profile.ChildProfile
import com.hackathon.parentalcontrols.ui.reports.ReportScreen
import kotlinx.coroutines.launch

/** Only ever composed while the session is in PARENT mode (see AppRoot); no deep links reach it. */
@Composable
fun ParentShell(profile: ChildProfile, container: AppContainer, onSwitchToChild: () -> Unit) {
    val nav = rememberNavController()
    val catalog by produceState<Catalog?>(null) { value = container.evidenceProvider.catalog() }
    NavHost(nav, startDestination = "parent/dashboard") {
        composable("parent/dashboard") {
            ParentDashboard(profile, catalog, container, onOpenRequest = { nav.navigate("parent/request/$it") },
                onOpenReport = { nav.navigate("parent/report/$it") }, onOpenInstalled = { nav.navigate("parent/installed") }, onSwitchToChild = onSwitchToChild)
        }
        composable("parent/report/{pkg}", arguments = listOf(navArgument("pkg") { type = NavType.StringType })) { e ->
            val app = catalog?.find(e.arguments?.getString("pkg").orEmpty())
            if (app == null) Text("Loading…", Modifier.padding(24.dp))
            else ReportScreen(app, profile.ageBand, container, onBack = { nav.popBackStack() })
        }
        composable("parent/installed") { InstalledAppsScreen(profile, container, onBack = { nav.popBackStack() }) }
        composable("parent/request/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) { e ->
            RequestScreen(profile, e.arguments!!.getLong("id"), catalog, container,
                onOpenReport = { nav.navigate("parent/report/$it") }, onDone = { nav.popBackStack() })
        }
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun ParentDashboard(
    profile: ChildProfile, catalog: Catalog?, container: AppContainer,
    onOpenRequest: (Long) -> Unit, onOpenReport: (String) -> Unit, onOpenInstalled: () -> Unit, onSwitchToChild: () -> Unit,
) {
    val repo = container.requestRepository
    val pendingState by repo.observePending(profile.id).collectAsState(null)
    val pending = pendingState.orEmpty()
    val policies by repo.observePolicies(profile.id).collectAsState(emptyList())
    val usage by container.usageDao.observeDay(container.todayKey()).collectAsState(emptyList())
    val alertsState by container.alertRepository.observeAll().collectAsState(null)
    val alerts = alertsState.orEmpty()
    var checkMsg by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    fun nameOf(pkg: String) = catalog?.find(pkg)?.identity?.displayName ?: "$pkg (not reviewed)"

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("Parent dashboard", style = MaterialTheme.typography.headlineSmall)
        Text("Child: ${profile.nickname} · age ${profile.ageBand.label}")

        ProtectionCard(container)
        OutlinedButton(onClick = onOpenInstalled, modifier = Modifier.fillMaxWidth()) { Text("Installed apps and permissions") }

        Text("Alerts (${alerts.count { it.acknowledgedAt == null }} new)", style = MaterialTheme.typography.titleMedium)
        Text("Local alerts show on this shared device. Periodic checks are delayed by Android and are not instant breach notices. Nothing here changes a decision automatically.", style = MaterialTheme.typography.bodySmall)
        if (alertsState == null) Text("Loading…") else if (alerts.isEmpty()) Text("No alerts.")
        alerts.forEach { a ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${a.type.label} · ${a.statusLabel}${if (a.isDemo) " · DEMO" else ""}", style = MaterialTheme.typography.titleSmall)
                    Text(a.message)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (catalog?.find(a.packageName) != null) OutlinedButton(onClick = { onOpenReport(a.packageName) }) { Text("Review") }
                        if (a.acknowledgedAt == null) OutlinedButton(onClick = { scope.launch { container.alertRepository.acknowledge(a.id) } }) { Text("Acknowledge") }
                        if (a.resolvedAt == null) OutlinedButton(onClick = { scope.launch { container.alertRepository.resolve(a.id) } }) { Text("Resolve") }
                    }
                }
            }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { scope.launch { checkMsg = "Found ${container.checkForAlerts()} new item(s)." } }) { Text("Check now") }
            OutlinedButton(onClick = { scope.launch { checkMsg = if (container.simulateDemoAdvisory()) "Demo advisory added." else "Demo advisory already added." } }) { Text("Simulate advisory (DEMO)") }
        }
        checkMsg?.let { Text(it, style = MaterialTheme.typography.bodySmall) }

        Text("Pending requests (${pending.size})", style = MaterialTheme.typography.titleMedium)
        if (pendingState == null) Text("Loading…") else if (pending.isEmpty()) Text("Nothing is waiting for you.")
        pending.forEach { r ->
            Card(Modifier.fillMaxWidth().clickable { onOpenRequest(r.id) }) {
                Column(Modifier.padding(14.dp)) {
                    Text(nameOf(r.packageName), style = MaterialTheme.typography.titleSmall)
                    if (r.reason.isNotBlank()) Text("“${r.reason}”")
                    Text("Tap to review", style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        Text("Decisions in effect", style = MaterialTheme.typography.titleMedium)
        if (policies.isEmpty()) Text("None yet.")
        policies.forEach { p ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(nameOf(p.packageName), style = MaterialTheme.typography.titleSmall)
                    Text("${p.describe()} (revision ${p.revision})")
                    Text("Used today: ${"%.1f".format((usage.firstOrNull { it.packageName == p.packageName }?.durationMillis ?: 0L) / 60_000.0)} min", style = MaterialTheme.typography.bodySmall)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (catalog?.find(p.packageName) != null) OutlinedButton(onClick = { onOpenReport(p.packageName) }) { Text("Report") }
                        if (p.decision != PolicyDecision.DENIED) OutlinedButton(onClick = {
                            scope.launch { repo.changePolicy(p.childId, p.packageName, PolicyDecision.DENIED, null, null) }
                        }) { Text("Revoke") }
                    }
                }
            }
        }

        Text("App safety reports", style = MaterialTheme.typography.titleMedium)
        Text("Catalog revision ${catalog?.revision ?: "loading"}. Real apps were researched from cited sources (see each report); apps marked FICTIONAL DEMO are not real.", style = MaterialTheme.typography.bodySmall)
        catalog?.apps?.forEach { app ->
            Card(Modifier.fillMaxWidth().clickable { onOpenReport(app.identity.packageName) }) {
                Column(Modifier.padding(14.dp)) {
                    Text(app.identity.displayName, style = MaterialTheme.typography.titleSmall)
                    Text(app.category, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        Button(onClick = onSwitchToChild, modifier = Modifier.fillMaxWidth()) { Text("Switch to Child mode") }
    }
}
