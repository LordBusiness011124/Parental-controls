package com.hackathon.parentalcontrols.ui.parent

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.hackathon.parentalcontrols.AppContainer
import com.hackathon.parentalcontrols.domain.enforcement.NewApps
import com.hackathon.parentalcontrols.domain.evidence.Catalog
import com.hackathon.parentalcontrols.domain.policies.PolicyDecision
import com.hackathon.parentalcontrols.domain.profile.AgeBand
import com.hackathon.parentalcontrols.domain.profile.ChildProfile
import com.hackathon.parentalcontrols.domain.profile.InstalledApp
import com.hackathon.parentalcontrols.domain.requests.PackageInput
import kotlinx.coroutines.launch

/**
 * The parent's home. Three tabs instead of one long page: Home (what needs a decision), Apps (decisions in
 * effect and app look-up) and Family (children, protection and settings).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ParentDashboard(
    profile: ChildProfile, catalog: Catalog?, container: AppContainer,
    onOpenRequest: (Long) -> Unit, onOpenReport: (String) -> Unit, onOpenInstalled: () -> Unit, onSwitchToChild: () -> Unit,
) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val repo = container.requestRepository
    val pendingState by repo.observePending(profile.id).collectAsState(null)
    val pending = pendingState.orEmpty()
    val policies by repo.observePolicies(profile.id).collectAsState(emptyList())
    val researched by container.autoResearchRepository.observeAll().collectAsState(emptyList())
    val installed by produceState<List<InstalledApp>?>(null, policies) { value = container.inspector.launchableApps() }
    val ownPackage = LocalContext.current.packageName
    val newApps = installed?.let { NewApps.pending(it, policies, ownPackage) }.orEmpty()
    val alertsState by container.alertRepository.observeAll().collectAsState(null)
    val unread = alertsState.orEmpty().count { it.acknowledgedAt == null }
    fun nameOf(pkg: String) = catalog?.find(pkg)?.identity?.displayName
        ?: researched.firstOrNull { it.packageName == pkg }?.appNameGuess?.takeIf { it.isNotBlank() }
        ?: if (catalog == null) "…" else pkg   // not the raw package id while the catalog is still loading

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest) {
                val badge = pending.size + newApps.size + unread
                NavigationBarItem(selected = tab == 0, onClick = { tab = 0 }, icon = { Text(if (badge > 0) "●" else "○") }, label = { Text(if (badge > 0) "Home ($badge)" else "Home") })
                NavigationBarItem(selected = tab == 1, onClick = { tab = 1 }, icon = { Text("▤") }, label = { Text("Apps") })
                NavigationBarItem(selected = tab == 2, onClick = { tab = 2 }, icon = { Text("☺") }, label = { Text("Family") })
            }
        },
    ) { inner ->
        Column(
            Modifier.padding(inner).fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text(profile.nickname, style = MaterialTheme.typography.headlineSmall)
                    Text("Age ${profile.ageBand.label} · parent view", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                FilledTonalButton(onClick = onSwitchToChild) { Text("Child mode") }
            }
            when (tab) {
                0 -> HomeTab(profile, container, catalog, pending, newApps, ::nameOf, onOpenRequest, onOpenReport)
                1 -> AppsTab(container, catalog, policies, ::nameOf, onOpenReport)
                else -> FamilyTab(profile, container, onOpenInstalled)
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) = Text(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 4.dp))

@Composable
private fun Hint(text: String) = Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HomeTab(
    profile: ChildProfile, container: AppContainer, catalog: Catalog?,
    pending: List<com.hackathon.parentalcontrols.domain.requests.AppRequest>, newApps: List<InstalledApp>,
    nameOf: (String) -> String, onOpenRequest: (Long) -> Unit, onOpenReport: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val alerts by container.alertRepository.observeAll().collectAsState(emptyList())
    var showAll by remember { mutableStateOf(false) }

    SectionTitle("Waiting for you")
    if (pending.isEmpty() && newApps.isEmpty()) {
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text("You're all caught up", style = MaterialTheme.typography.titleSmall)
                Hint("No requests or new apps are waiting for a decision.")
            }
        }
    }
    pending.forEach { r ->
        Card(Modifier.fillMaxWidth().clickable { onOpenRequest(r.id) }) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(nameOf(r.packageName), style = MaterialTheme.typography.titleSmall)
                    if (r.reason.isNotBlank()) Hint("“${r.reason}”") else Hint("Asked to use this app")
                }
                Text("Review ›", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
            }
        }
    }
    NewAppsList(profile, newApps, container, onReview = onOpenReport)

    if (alerts.isNotEmpty()) {
        val unread = alerts.count { it.acknowledgedAt == null }
        SectionTitle(if (unread > 0) "Alerts ($unread new)" else "Alerts")
        (if (showAll) alerts else alerts.take(3)).forEach { a ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${a.type.label} · ${a.statusLabel}${if (a.isDemo) " · DEMO" else ""}", style = MaterialTheme.typography.titleSmall)
                    Text(a.message, style = MaterialTheme.typography.bodyMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (catalog?.find(a.packageName) != null) OutlinedButton(onClick = { onOpenReport(a.packageName) }) { Text("Review") }
                        if (a.acknowledgedAt == null) OutlinedButton(onClick = { scope.launch { container.alertRepository.acknowledge(a.id) } }) { Text("Acknowledge") }
                        if (a.resolvedAt == null) OutlinedButton(onClick = { scope.launch { container.alertRepository.resolve(a.id) } }) { Text("Resolve") }
                    }
                }
            }
        }
        if (alerts.size > 3) TextButton(onClick = { showAll = !showAll }) { Text(if (showAll) "Show fewer" else "Show all ${alerts.size}") }
        Hint("Alerts are local to this phone. Periodic checks are delayed by Android and are not instant breach notices.")
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppsTab(
    container: AppContainer, catalog: Catalog?, policies: List<com.hackathon.parentalcontrols.domain.policies.AppPolicy>,
    nameOf: (String) -> String, onOpenReport: (String) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val repo = container.requestRepository
    val usage by container.usageDao.observeDay(container.todayKey()).collectAsState(emptyList())

    SectionTitle("Decisions in effect")
    if (policies.isEmpty()) Hint("No decisions yet. When your child asks for an app, your decision shows up here.")
    policies.forEach { p ->
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Column {
                    Text(nameOf(p.packageName), style = MaterialTheme.typography.titleSmall)
                    Hint("${p.describe()} · used today ${"%.0f".format((usage.firstOrNull { it.packageName == p.packageName }?.durationMillis ?: 0L) / 60_000.0)} min")
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onOpenReport(p.packageName) }) { Text("Safety report") }
                    if (p.decision != PolicyDecision.DENIED) OutlinedButton(onClick = {
                        scope.launch { repo.changePolicy(p.childId, p.packageName, PolicyDecision.DENIED, null, null) }
                    }) { Text("Block") }
                }
            }
        }
    }

    SectionTitle("Look up an app")
    var query by remember { mutableStateOf("") }
    var resolving by remember { mutableStateOf(false) }
    var lookupError by remember { mutableStateOf<String?>(null) }
    val aiEnabled by container.aiSettings.enabled.collectAsState(false)
    val uri = LocalUriHandler.current
    OutlinedTextField(
        value = query, onValueChange = { query = it.take(500); lookupError = null },
        label = { Text("App name, Play Store link or app ID") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
    )
    val parsed = remember(query) { PackageInput.parse(query) }
    val matches = remember(catalog, query) { if (query.trim().length >= 2) catalog?.search(query).orEmpty() else emptyList() }
    if (parsed is PackageInput.Valid) {
        FilledTonalButton(onClick = { onOpenReport(parsed.packageName) }, modifier = Modifier.fillMaxWidth()) {
            Text(if (catalog?.find(parsed.packageName) != null) "Open report" else "Look up ${parsed.packageName}")
        }
    }
    if (query.trim().length >= 2 && matches.isEmpty() && parsed is PackageInput.Invalid) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (container.aiProvider.isConfigured && aiEnabled) {
                OutlinedButton(enabled = !resolving, onClick = {
                    resolving = true; lookupError = null
                    scope.launch {
                        val out = container.researchService.resolvePackage(query)
                        resolving = false
                        if (out.packageName != null) onOpenReport(out.packageName) else lookupError = out.message
                    }
                }) { Text(if (resolving) "Finding app…" else "Find with AI") }
            }
            OutlinedButton(onClick = { uri.openUri("https://play.google.com/store/search?q=${android.net.Uri.encode(query.trim())}&c=apps") }) { Text("Search Play Store") }
        }
    }
    lookupError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
    matches.forEach { app ->
        Card(Modifier.fillMaxWidth().clickable { onOpenReport(app.identity.packageName) }) {
            Column(Modifier.padding(16.dp)) {
                Text(app.identity.displayName, style = MaterialTheme.typography.titleSmall)
                Hint(app.category)
            }
        }
    }
    Hint("${catalog?.let { "Reviewed apps: catalog revision ${it.revision}." } ?: "Loading the reviewed apps…"} Any other app can be researched on request.")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FamilyTab(profile: ChildProfile, container: AppContainer, onOpenInstalled: () -> Unit) {
    val scope = rememberCoroutineScope()
    val children by container.profileRepository.observeAll().collectAsState(emptyList())
    var adding by remember { mutableStateOf(false) }
    var checkMsg by remember { mutableStateOf<String?>(null) }

    SectionTitle("Children")
    children.forEach { c ->
        Card(Modifier.fillMaxWidth()) {
            Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(c.nickname, style = MaterialTheme.typography.titleSmall)
                    Hint("Age ${c.ageBand.label}${if (c.id == profile.id) " · using this phone now" else ""}")
                }
                if (c.id != profile.id) OutlinedButton(onClick = { scope.launch { container.profileRepository.setActive(c.id) } }) { Text("Switch to") }
            }
        }
    }
    OutlinedButton(onClick = { adding = true }, modifier = Modifier.fillMaxWidth()) { Text("Add a child") }
    Hint("One child uses the phone at a time. Switching changes whose decisions apply. App time is counted per app for the whole phone.")

    SectionTitle("Protection")
    ProtectionCard(container)
    StrictModeToggle(container)
    TamperProtectionCard()

    SectionTitle("AI")
    OnDeviceAiCard(container)
    AiTransparencyCard()
    // Only in debug builds that were built with Firebase configured (not the keyless offline APK).
    if (com.hackathon.parentalcontrols.BuildConfig.DEBUG && com.hackathon.parentalcontrols.BuildConfig.FIREBASE_PROJECT_ID.isNotEmpty()) DebugTokenCard()

    SectionTitle("Tools")
    OutlinedButton(onClick = onOpenInstalled, modifier = Modifier.fillMaxWidth()) { Text("Installed apps and permissions") }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = { scope.launch { checkMsg = "Found ${container.checkForAlerts()} new item(s)." } }) { Text("Check for alerts") }
        OutlinedButton(onClick = { scope.launch { checkMsg = if (container.simulateDemoAdvisory()) "Demo advisory added." else "Demo advisory already added." } }) { Text("Demo advisory") }
    }
    checkMsg?.let { Hint(it) }

    if (adding) AddChildDialog(
        onDismiss = { adding = false },
        onAdd = { name, band -> scope.launch { container.profileRepository.createProfile(name, band) }; adding = false },
    )
}

@Composable
private fun AddChildDialog(onDismiss: () -> Unit, onAdd: (String, AgeBand) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var band by rememberSaveable { mutableStateOf(AgeBand.AGE_13_15) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add a child") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it.take(30) }, label = { Text("Nickname") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Text("Age band (no birth date is stored)", style = MaterialTheme.typography.bodySmall)
                Column(Modifier.selectableGroup()) {
                    AgeBand.entries.forEach { b ->
                        Row(
                            Modifier.fillMaxWidth().selectable(selected = b == band, role = Role.RadioButton, onClick = { band = b }).padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) { RadioButton(selected = b == band, onClick = null); Text(b.label, Modifier.padding(start = 12.dp)) }
                    }
                }
            }
        },
        confirmButton = { TextButton(enabled = name.isNotBlank(), onClick = { onAdd(name.trim(), band) }) { Text("Add") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
