package com.hackathon.parentalcontrols.ui.parent

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import java.io.File

/**
 * Debug builds that have Firebase configured only: shows this device's App Check debug token so it can be registered in the
 * Firebase console (App Check > Manage debug tokens) without needing logcat. It is a secret for this device; hide it when recording.
 */
@Composable
fun DebugTokenCard() {
    val context = LocalContext.current
    var token by remember { mutableStateOf(readDebugToken(context)) }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("App Check debug token", style = MaterialTheme.typography.titleSmall)
            Text(
                "Debug builds only. Register this token in the Firebase console (App Check > Manage debug tokens) so AI works on this device. It is a secret: do not share it or leave it on screen while recording.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val t = token
            if (t == null) Text("No token yet. Use an AI feature once (Apps tab > Look up an app), then tap Refresh.", style = MaterialTheme.typography.bodyMedium)
            else SelectionContainer { Text(t, style = MaterialTheme.typography.bodyMedium, fontFamily = FontFamily.Monospace) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { token = readDebugToken(context) }) { Text("Refresh") }
                if (t != null) OutlinedButton(onClick = {
                    (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText("App Check debug token", t))
                }) { Text("Copy") }
            }
        }
    }
}

private fun readDebugToken(context: Context): String? {
    val dir = File(context.applicationInfo.dataDir, "shared_prefs")
    val file = dir.listFiles { _, name -> name.startsWith("com.google.firebase.appcheck.debug.store.") && name.endsWith(".xml") }?.firstOrNull() ?: return null
    return context.getSharedPreferences(file.name.removeSuffix(".xml"), Context.MODE_PRIVATE)
        .getString("com.google.firebase.appcheck.debug.DEBUG_SECRET", null)
}
