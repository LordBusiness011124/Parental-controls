package com.hackathon.parentalcontrols.ui.parent

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** A plain statement of what the AI does here and, just as important, what it never does. */
@Composable
fun AiTransparencyCard() {
    var open by rememberSaveable { mutableStateOf(false) }
    Card(Modifier.fillMaxWidth().clickable { open = !open }) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("How this app uses AI", style = MaterialTheme.typography.titleSmall)
                    Text("What it does, and what it never does", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Text(if (open) "Hide" else "Show", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
            }
            if (open) {
                Section("The AI does", listOf(
                    "Explains a safety report in plain language, using only the evidence shown in it.",
                    "Helps find the right app from a name.",
                    "For apps outside the reviewed list, proposes official pages. The app downloads those pages itself and keeps a finding only if its quote appears word for word in the page.",
                ))
                Section("The AI never", listOf(
                    "Sets or changes a safety score. A fixed, tested formula does.",
                    "Approves, denies or limits an app. Only a parent does.",
                    "Sees your child's name, messages, screen or app usage. Only an app ID, public text and an age band are ever sent.",
                    "Acts on its own.",
                ))
                Section("Where it runs", listOf(
                    "On this phone first (Gemini Nano through Firebase AI Logic) when the phone supports it. Each explanation is labelled \"on-device\" or \"cloud\".",
                    "In the cloud when the phone cannot, and always for reading long web pages.",
                ))
                Section("Honest limits", listOf(
                    "AI can be wrong. Provisional ratings say a person has not reviewed them.",
                    "Missing evidence is shown as unknown, never as safe.",
                ))
            }
        }
    }
}

@Composable
private fun Section(title: String, points: List<String>) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        points.forEach { Text("•  $it", style = MaterialTheme.typography.bodyMedium) }
    }
}
