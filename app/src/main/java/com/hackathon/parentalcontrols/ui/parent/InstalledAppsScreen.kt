package com.hackathon.parentalcontrols.ui.parent

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.hackathon.parentalcontrols.AppContainer
import com.hackathon.parentalcontrols.data.db.PermissionSnapshotEntity
import com.hackathon.parentalcontrols.domain.policies.AppPolicy
import com.hackathon.parentalcontrols.domain.policies.PolicyDecision
import com.hackathon.parentalcontrols.domain.profile.ChildProfile
import com.hackathon.parentalcontrols.domain.profile.InstalledApp
import com.hackathon.parentalcontrols.domain.profile.PermissionChange
import com.hackathon.parentalcontrols.domain.profile.PermissionSnapshot
import kotlinx.coroutines.launch

@Composable
fun InstalledAppsScreen(profile: ChildProfile, container: AppContainer, onBack: () -> Unit) {
    val apps by produceState<List<InstalledApp>?>(null) { value = container.inspector.launchableApps() }
    var selected by remember { mutableStateOf<InstalledApp?>(null) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TextButton(onClick = { if (selected != null) selected = null else onBack() }) { Text("‹ Back") }
        val sel = selected
        if (sel != null) { AppDetail(profile, sel, container); return@Column }
        Text("Installed apps", style = MaterialTheme.typography.headlineSmall)
        Text("Only apps with a launcher icon are visible to this app. Tap one to see its permissions and set a policy.", style = MaterialTheme.typography.bodySmall)
        apps?.forEach { a ->
            Card(Modifier.fillMaxWidth().clickable { selected = a }) {
                Column(Modifier.padding(14.dp)) {
                    Text(a.label, style = MaterialTheme.typography.titleSmall)
                    Text("${a.packageName}${if (a.isSystem) " · system app" else ""}", style = MaterialTheme.typography.bodySmall)
                }
            }
        } ?: Text("Loading…")
    }
}

@Composable
private fun AppDetail(profile: ChildProfile, app: InstalledApp, container: AppContainer) {
    val scope = rememberCoroutineScope()
    val policies by container.requestRepository.observePolicies(profile.id).collectAsState(emptyList())
    val usage by container.usageDao.observeDay(container.todayKey()).collectAsState(emptyList())
    val policy = policies.firstOrNull { it.packageName == app.packageName }
    val usedMin = (usage.firstOrNull { it.packageName == app.packageName }?.durationMillis ?: 0L) / 60_000.0
    var minutes by remember { mutableStateOf("5") }
    val limit = minutes.toIntOrNull()
    val limitOk = limit != null && limit in AppPolicy.MIN_LIMIT..AppPolicy.MAX_LIMIT

    // Inspect once per open: compare against the last stored snapshot, then store the new one.
    var result by remember { mutableStateOf<Pair<PermissionSnapshot?, PermissionChange?>?>(null) }
    LaunchedEffect(app.packageName) {
        val snap = container.inspector.inspect(app.packageName)
        val old = container.usageDao.snapshot(app.packageName)?.let {
            PermissionSnapshot(it.packageName, it.versionCode, it.requestedPermissions.split('\n').filter(String::isNotEmpty).toSet(),
                it.grantedPermissions.split('\n').filter(String::isNotEmpty).toSet(), it.observedAt)
        }
        val change = snap?.let { PermissionChange.diff(old, it) }
        snap?.let {
            container.usageDao.upsertSnapshot(PermissionSnapshotEntity(it.packageName, it.versionCode,
                it.requestedPermissions.sorted().joinToString("\n"), it.grantedPermissions.sorted().joinToString("\n"), it.observedAt))
        }
        result = snap to change
    }

    Text(app.label, style = MaterialTheme.typography.headlineSmall)
    Text("${app.packageName}${app.versionName?.let { " · v$it" } ?: ""}", style = MaterialTheme.typography.bodySmall)
    Text("Current policy: ${policy?.describe() ?: "none (allowed)"}")
    Text("Time used today: ${"%.1f".format(usedMin)} min")

    Text("Policy", style = MaterialTheme.typography.titleMedium)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = { scope.launch { container.requestRepository.changePolicy(profile.id, app.packageName, PolicyDecision.DENIED, null, null) } }) { Text("Block") }
        OutlinedButton(onClick = { scope.launch { container.requestRepository.changePolicy(profile.id, app.packageName, PolicyDecision.APPROVED, null, null) } }) { Text("Allow") }
    }
    OutlinedTextField(minutes, { minutes = it.filter(Char::isDigit).take(3) }, label = { Text("Daily minutes") }, singleLine = true, isError = !limitOk,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
    OutlinedButton(enabled = limitOk, onClick = {
        scope.launch { container.requestRepository.changePolicy(profile.id, app.packageName, PolicyDecision.APPROVED_WITH_LIMIT, limit, null) }
    }) { Text("Set daily limit") }

    Text("Permissions", style = MaterialTheme.typography.titleMedium)
    val (snap, change) = result ?: (null to null)
    if (result == null) Text("Inspecting…")
    else if (snap == null) Text("This app could not be inspected.")
    else {
        Text("Requested, granted and actually used are different facts. A permission being present does not show misuse.", style = MaterialTheme.typography.bodySmall)
        change?.let {
            if (it.isEmpty) Text("No changes since the last inspection.")
            else {
                if (it.versionChanged) Text("The app version changed since the last inspection.")
                it.describe().forEach { line -> Text("• $line") }
            }
        } ?: Text("First inspection: no earlier snapshot to compare with.")
        val sensitive = snap.requestedPermissions.filter { container.inspector.isRuntimeSensitive(it) }.sorted()
        Text("Sensitive (runtime) permissions: ${sensitive.size} of ${snap.requestedPermissions.size} declared")
        sensitive.forEach { p -> Text("• ${p.substringAfterLast('.')} — ${if (p in snap.grantedPermissions) "granted" else "declared, not granted"}", style = MaterialTheme.typography.bodySmall) }
    }
}
