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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.hackathon.parentalcontrols.AppContainer
import com.hackathon.parentalcontrols.domain.enforcement.NewApps
import com.hackathon.parentalcontrols.domain.policies.PolicyDecision
import com.hackathon.parentalcontrols.domain.profile.ChildProfile
import com.hackathon.parentalcontrols.domain.profile.InstalledApp
import kotlinx.coroutines.launch

/**
 * Strict mode and the list of apps the child has installed that no parent has decided about.
 * Strict mode blocks those apps (through the accessibility service, so it is best-effort) until the parent allows or blocks them.
 * It cannot stop an install, and system apps are never affected.
 */
@Composable
fun NewAppsCard(profile: ChildProfile, container: AppContainer, onReview: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    val strict by container.strictMode.enabled.collectAsState(false)
    val policies by container.requestRepository.observePolicies(profile.id).collectAsState(emptyList())
    val installed by produceState<List<InstalledApp>?>(null, policies) { value = container.inspector.launchableApps() }
    val ownPackage = LocalContext.current.packageName
    val pending = installed?.let { NewApps.pending(it, policies, ownPackage) }

    Text("New apps (${pending?.size ?: "…"})", style = MaterialTheme.typography.titleMedium)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Switch(checked = strict, onCheckedChange = { on -> scope.launch { container.strictMode.setEnabled(on) } })
        Text("Strict mode: block apps the child installs until I decide", Modifier.weight(1f))
    }
    Text(
        "With strict mode on, a new app is blocked until you allow or block it here. System apps are never blocked. " +
            "This cannot stop an install and works only while the accessibility service is on (best-effort). You also get a notification when an app is installed.",
        style = MaterialTheme.typography.bodySmall,
    )
    when {
        pending == null -> Text("Looking for new apps…", style = MaterialTheme.typography.bodySmall)
        pending.isEmpty() -> Text("No new apps waiting for a decision.", style = MaterialTheme.typography.bodySmall)
        else -> pending.forEach { app ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(app.label, style = MaterialTheme.typography.titleSmall)
                    Text(app.packageName, style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { onReview(app.packageName) }) { Text("Safety review") }
                        OutlinedButton(onClick = { scope.launch { container.requestRepository.changePolicy(profile.id, app.packageName, PolicyDecision.APPROVED, null, null) } }) { Text("Allow") }
                        OutlinedButton(onClick = { scope.launch { container.requestRepository.changePolicy(profile.id, app.packageName, PolicyDecision.DENIED, null, null) } }) { Text("Block") }
                    }
                }
            }
        }
    }
}
