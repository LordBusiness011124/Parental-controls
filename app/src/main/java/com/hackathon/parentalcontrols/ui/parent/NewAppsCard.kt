package com.hackathon.parentalcontrols.ui.parent

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.hackathon.parentalcontrols.AppContainer
import com.hackathon.parentalcontrols.domain.policies.PolicyDecision
import com.hackathon.parentalcontrols.domain.profile.ChildProfile
import com.hackathon.parentalcontrols.domain.profile.InstalledApp
import kotlinx.coroutines.launch

/**
 * Strict mode blocks apps the child installed until the parent allows or blocks them (through the accessibility
 * service, so it is best-effort). It cannot stop an install, and system apps are never affected.
 */
@Composable
fun StrictModeToggle(container: AppContainer) {
    val scope = rememberCoroutineScope()
    val strict by container.strictMode.enabled.collectAsState(false)
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(Modifier.weight(1f)) {
                    Text("Strict mode", style = MaterialTheme.typography.titleSmall)
                    Text("Block apps the child installs until you decide", style = MaterialTheme.typography.bodyMedium)
                }
                Switch(checked = strict, onCheckedChange = { on -> scope.launch { container.strictMode.setEnabled(on) } })
            }
            Text(
                "System apps are never blocked. This cannot stop an install and works only while the accessibility service is on. " +
                    "You get a notification when an app is installed.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** Apps the child installed that no parent has decided about yet. Shows nothing when there are none. */
@Composable
fun NewAppsList(profile: ChildProfile, apps: List<InstalledApp>, container: AppContainer, onReview: (String) -> Unit) {
    if (apps.isEmpty()) return
    val scope = rememberCoroutineScope()
    Text("New apps (${apps.size})", style = MaterialTheme.typography.titleMedium)
    apps.forEach { app ->
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Column {
                    Text(app.label, style = MaterialTheme.typography.titleSmall)
                    Text("Installed on this phone. Waiting for your decision.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilledTonalButton(onClick = { scope.launch { container.requestRepository.changePolicy(profile.id, app.packageName, PolicyDecision.APPROVED, null, null) } }) { Text("Allow") }
                    OutlinedButton(onClick = { scope.launch { container.requestRepository.changePolicy(profile.id, app.packageName, PolicyDecision.DENIED, null, null) } }) { Text("Block") }
                    OutlinedButton(onClick = { onReview(app.packageName) }) { Text("Safety review") }
                }
            }
        }
    }
}
