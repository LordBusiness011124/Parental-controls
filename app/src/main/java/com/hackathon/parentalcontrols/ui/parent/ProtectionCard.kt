package com.hackathon.parentalcontrols.ui.parent

import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.hackathon.parentalcontrols.AppContainer
import com.hackathon.parentalcontrols.platform.enforcement.EnforcementState
import com.hackathon.parentalcontrols.ui.setup.ProtectionAction
import com.hackathon.parentalcontrols.ui.setup.ProtectionState
import com.hackathon.parentalcontrols.ui.setup.ProtectionStatus

/**
 * Health check cadence: the service flag updates immediately when the service unbinds or is killed;
 * Settings-derived state (usage access, notifications, enabled-but-stopped) refreshes each time this
 * screen resumes. The 5-second service tick also updates the clock warning.
 */
@Composable
fun ProtectionCard(container: AppContainer) {
    val ctx = LocalContext.current
    val connected by EnforcementState.connected.collectAsState()
    val clockWarning by EnforcementState.clockWarning.collectAsState()
    var refresh by remember { mutableIntStateOf(0) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val obs = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) refresh++ }
        lifecycle.addObserver(obs); onDispose { lifecycle.removeObserver(obs) }
    }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { refresh++ }
    val items = remember(connected, refresh) { ProtectionStatus.compute(ctx, connected, container.usageStatsReader) }

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Protection status", style = MaterialTheme.typography.titleMedium)
            items.forEach { item ->
                Text("${item.name}: ${if (item.state == ProtectionState.ACTIVE) "✓ " else "✗ "}${item.state.label}", style = MaterialTheme.typography.titleSmall)
                Text(item.purpose, style = MaterialTheme.typography.bodySmall)
                item.action?.let { a ->
                    OutlinedButton(onClick = {
                        when (a) {
                            ProtectionAction.OPEN_ACCESSIBILITY_SETTINGS -> ctx.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                            ProtectionAction.OPEN_USAGE_SETTINGS -> ctx.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                            ProtectionAction.REQUEST_NOTIFICATIONS -> notifLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }) { Text("Open settings") }
                }
            }
            clockWarning?.let { Text("⚠ $it") }
            Text("Blocking is best effort. It can be disabled, bypassed by reboot, safe mode or uninstall, and is not tamper-proof. Time is measured, not enforced by Android.", style = MaterialTheme.typography.bodySmall)
        }
    }
}
