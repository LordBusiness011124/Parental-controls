package com.hackathon.parentalcontrols.ui.setup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/** First screen of setup: what the app does and, plainly, what Accessibility access can and cannot do. */
@Composable
fun WelcomeScreen(onContinue: () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("Welcome to Family App Check", style = MaterialTheme.typography.headlineMedium)
        Text(
            "See what is on your child's phone, whether it is safe for their age, and decide before they use it.",
            style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Info("How it works", listOf(
            "Your child asks for an app. You see a safety report with sources, for their age.",
            "You approve it, say no, or set a daily time limit.",
            "You are told when a new app is installed. Strict mode locks new apps until you decide.",
        ))
        Info("Accessibility access, explained", listOf(
            "To block apps and count time, Android needs you to turn on this app's Accessibility service.",
            "It is used only to see which app is in front. It cannot read messages, passwords, typing, or what is on the screen. It cannot tap or type for you, and it sends nothing anywhere.",
        ))
        Info("What it cannot do", listOf(
            "It is best-effort. Someone who knows how can switch it off or reset the phone. You will be notified when protection goes quiet.",
            "It cannot stop an app being installed. For a stronger lock, use it alongside Google Family Link.",
        ))
        Info("AI, in one line", listOf("AI explains reports. It never sets a score or approves anything, and it runs on the phone first when it can."))
        Button(onClick = onContinue, modifier = Modifier.fillMaxWidth()) { Text("Continue to set up") }
    }
}

@Composable
private fun Info(title: String, points: List<String>) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            points.forEach { Text("•  $it", style = MaterialTheme.typography.bodyMedium) }
        }
    }
}
