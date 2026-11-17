package com.hackathon.parentalcontrols.ui.child

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import com.hackathon.parentalcontrols.AppContainer
import com.hackathon.parentalcontrols.domain.evidence.Catalog
import com.hackathon.parentalcontrols.domain.profile.ChildProfile
import com.hackathon.parentalcontrols.domain.requests.PackageInput
import com.hackathon.parentalcontrols.domain.requests.RequestStatus
import com.hackathon.parentalcontrols.domain.requests.SubmitResult
import kotlinx.coroutines.launch

/**
 * What a child sees for one app: identity, the safety rating and details (full report), and a request button.
 * Reviewed apps open instantly. For other apps, if a parent has switched AI on, the child can start a check
 * that reads public pages and produces a PROVISIONAL rating (labeled as such). Approval stays with the parent.
 */
@Composable
fun ChildAppPage(profile: ChildProfile, pkg: String, catalog: Catalog?, container: AppContainer, onOpenReport: () -> Unit, onBack: () -> Unit) {
    val requests = container.requestRepository
    val curated = catalog?.find(pkg)
    val saved by container.autoResearchRepository.observe(pkg).collectAsState(null)
    val aiOn by container.aiSettings.enabled.collectAsState(false)
    val mine by requests.observeRequests(profile.id).collectAsState(emptyList())
    val policies by requests.observePolicies(profile.id).collectAsState(emptyList())
    val existing = mine.firstOrNull { it.packageName == pkg }
    val policy = policies.firstOrNull { it.packageName == pkg }
    var reason by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var researching by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val uri = LocalUriHandler.current

    val hasRating = curated != null || saved?.dimensions?.isNotEmpty() == true
    val title = curated?.identity?.displayName ?: saved?.appNameGuess?.takeIf { it.isNotBlank() } ?: pkg

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        TextButton(onClick = onBack) { Text("‹ Back") }
        Text(title, style = MaterialTheme.typography.headlineSmall)
        if (curated != null) {
            Text("${curated.category} · from ${curated.identity.developer}")
            curated.minimumAge?.let { Text("The app says it is for ages $it and up.") }
            if (curated.isDemo) Text("FICTIONAL DEMO APP.", style = MaterialTheme.typography.labelLarge)
        } else {
            Text("Not in the reviewed list yet.")
            if (saved != null) Text("The AI guessed this is “${saved!!.appNameGuess.ifBlank { "an unknown app" }}” from the app ID $pkg. Check that it is the right app.", style = MaterialTheme.typography.bodySmall)
            if (PackageInput.isPackageName(pkg)) TextButton(onClick = { uri.openUri("https://play.google.com/store/apps/details?id=$pkg") }) { Text("Open on Google Play to check") }
        }

        if (hasRating) Button(onClick = onOpenReport, modifier = Modifier.fillMaxWidth()) { Text("See safety rating and details") }
        else if (curated == null) {
            if (saved != null) Text(saved!!.ratingNote ?: "We read some pages but did not find enough for a rating.", style = MaterialTheme.typography.bodySmall)
            saved?.suggestedUrls?.filter { it.startsWith("https://") }?.takeIf { saved?.evidence.isNullOrEmpty() }?.take(3)?.forEach { u -> TextButton(onClick = { uri.openUri(u) }) { Text("Read: ${u.removePrefix("https://").take(50)}") } }
            if (saved != null) Text("A parent can run this check again.", style = MaterialTheme.typography.bodySmall)
            else if (container.aiProvider.isConfigured && aiOn) {
                OutlinedButton(enabled = !researching, modifier = Modifier.fillMaxWidth(), onClick = {
                    researching = true; message = null
                    scope.launch {
                        if (!container.childAiBudget.tryConsume()) { researching = false; message = "You have used today's app checks. Ask a parent."; return@launch }
                        val out = container.researchService.research(pkg)
                        out.research?.let { container.autoResearchRepository.save(it) }
                        message = out.message ?: out.research?.ratingNote?.takeIf { it.isNotBlank() && out.research.dimensions.isEmpty() }
                        researching = false
                        if (out.research?.dimensions?.isNotEmpty() == true) onOpenReport()
                    }
                }) { Text(if (researching) "Checking this app… this can take a minute or two" else "Check this app") }
                Text("This reads public pages and gives a provisional rating. It can be wrong.", style = MaterialTheme.typography.bodySmall)
            } else Text("A parent can switch on AI checking to rate apps that are not in the list.", style = MaterialTheme.typography.bodySmall)
            message?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        }

        when {
            policy != null -> Text("Your parent's decision: ${policy.describe()}. Approval is permission only; it does not install the app.")
            existing?.status == RequestStatus.PENDING -> Text("You already asked about this app. Waiting for a parent.")
        }

        if (existing?.status != RequestStatus.PENDING) {
            OutlinedTextField(reason, { reason = it.take(300) }, label = { Text("Why do you want it? (optional)") }, modifier = Modifier.fillMaxWidth())
            Button(enabled = !busy, modifier = Modifier.fillMaxWidth(), onClick = {
                busy = true
                scope.launch {
                    val r = requests.submit(profile.id, pkg, reason)
                    busy = false
                    if (r is SubmitResult.Created || r is SubmitResult.AlreadyPending) onBack()
                }
            }) { Text(if (existing == null) "Ask a parent" else "Ask again") }
        }
    }
}
