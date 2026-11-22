package com.hackathon.parentalcontrols.ui.parent

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.hackathon.parentalcontrols.AppContainer
import com.hackathon.parentalcontrols.domain.ai.OnDeviceState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Shows whether Gemini Nano runs on this phone (Firebase AI Logic hybrid) and what that means for privacy. */
@Composable
fun OnDeviceAiCard(container: AppContainer) {
    if (!container.aiProvider.isConfigured) return
    val scope = rememberCoroutineScope()
    var state by remember { mutableStateOf<OnDeviceState?>(null) }
    LaunchedEffect(Unit) {
        while (true) {
            state = container.aiProvider.onDeviceStatus()
            if (state != OnDeviceState.DOWNLOADING) break
            delay(3000)
        }
    }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Private on-device AI", style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
            Text(
                when (state) {
                    null -> "Checking this phone…"
                    OnDeviceState.AVAILABLE -> "Gemini Nano is ready on this phone. What your child types into app search is understood here and does not leave the phone."
                    OnDeviceState.DOWNLOADING -> "Gemini Nano is downloading. Until it finishes, the cloud model is used."
                    OnDeviceState.DOWNLOADABLE -> "This phone can run Gemini Nano but the model is not downloaded yet. Until then the cloud model is used."
                    OnDeviceState.UNSUPPORTED -> "This phone cannot run Gemini Nano, so the cloud model is used. Only an app name (letters and numbers) or public evidence is ever sent."
                },
                style = MaterialTheme.typography.bodySmall,
            )
            Text("Safety scores never use AI. Web research (reading public official pages and extracting quotes) always uses the cloud model, because it needs a large model and long pages.", style = MaterialTheme.typography.bodySmall)
            if (state == OnDeviceState.DOWNLOADABLE) OutlinedButton(onClick = {
                scope.launch { container.aiProvider.prepareOnDevice(); state = container.aiProvider.onDeviceStatus() }
            }) { Text("Download Gemini Nano") }
        }
    }
}
