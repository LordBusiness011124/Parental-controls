package com.hackathon.parentalcontrols.ui.parent

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.hackathon.parentalcontrols.platform.enforcement.ParentalAdminReceiver

/**
 * Turns on device-administrator status, which stops this app being uninstalled until it is switched off again.
 * No policies are requested. Switching it off is a locked Settings page in Child mode and notifies the parent.
 */
@Composable
fun TamperProtectionCard() {
    val context = LocalContext.current
    val dpm = remember { context.getSystemService(DevicePolicyManager::class.java) }
    val admin = remember { ComponentName(context, ParentalAdminReceiver::class.java) }
    var active by remember { mutableStateOf(dpm.isAdminActive(admin)) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { active = dpm.isAdminActive(admin) }
    // The lab build removes the device-admin receiver from the manifest (see app/src/lab); then there is nothing to switch on.
    val declared = remember { runCatching { context.packageManager.getReceiverInfo(admin, 0) }.isSuccess }
    if (!declared) return

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Uninstall protection", style = MaterialTheme.typography.titleSmall)
            if (active) {
                Text("On. This app cannot be uninstalled until protection is switched off, and that page is locked in Child mode.", style = MaterialTheme.typography.bodyMedium)
            } else {
                Text("Off. A child could uninstall this app. Turning this on asks Android for device-administrator status for this app. It requests no extra powers.", style = MaterialTheme.typography.bodyMedium)
                FilledTonalButton(onClick = {
                    launcher.launch(
                        Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
                            .putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, admin)
                            .putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, "Stops Family App Check from being uninstalled without a parent."),
                    )
                }) { Text("Turn on") }
            }
            Text("A determined person can still reset the phone from its hardware keys. Google's Factory Reset Protection (your Google account) is the defence for that.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
