package com.hackathon.parentalcontrols.ui.child

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import com.hackathon.parentalcontrols.AppContainer
import com.hackathon.parentalcontrols.domain.evidence.Catalog
import com.hackathon.parentalcontrols.domain.policies.PolicyDecision
import com.hackathon.parentalcontrols.domain.profile.ChildProfile
import com.hackathon.parentalcontrols.domain.requests.PackageInput
import com.hackathon.parentalcontrols.domain.requests.RequestStatus
import com.hackathon.parentalcontrols.domain.requests.SubmitResult
import kotlinx.coroutines.launch

/**
 * What a child sees for one app: its name and a request button. The safety rating, scores, warnings and any
 * AI research are for the parent only, so nothing here shows or starts them. Approval stays with the parent.
 */
@Composable
fun ChildAppPage(profile: ChildProfile, pkg: String, catalog: Catalog?, container: AppContainer, onBack: () -> Unit) {
    val requests = container.requestRepository
    val curated = catalog?.find(pkg)
    val saved by container.autoResearchRepository.observe(pkg).collectAsState(null)
    val mine by requests.observeRequests(profile.id).collectAsState(emptyList())
    val policies by requests.observePolicies(profile.id).collectAsState(emptyList())
    val existing = mine.firstOrNull { it.packageName == pkg }
    val policy = policies.firstOrNull { it.packageName == pkg }
    var reason by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val uri = LocalUriHandler.current
    val context = LocalContext.current
    val strict by container.strictMode.enabled.collectAsState(false)

    val knownName = curated?.identity?.displayName ?: AppNames.get(pkg) ?: saved?.appNameGuess?.takeIf { it.isNotBlank() }
    val title = knownName ?: pkg

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        TextButton(onClick = onBack) { Text("‹ Back") }
        Text(title, style = MaterialTheme.typography.headlineSmall)
        if (curated != null) {
            Text("${curated.category} · from ${curated.identity.developer}")
            if (curated.isDemo) Text("FICTIONAL DEMO APP.", style = MaterialTheme.typography.labelLarge)
        } else if (PackageInput.isPackageName(pkg)) {
            TextButton(onClick = { uri.openUri("https://play.google.com/store/apps/details?id=$pkg") }) { Text("Open on Google Play to check it is the right app") }
        }
        Text("Your parent will look at a safety review of this app and decide.", style = MaterialTheme.typography.bodySmall)

        when {
            policy != null -> Text("Your parent's decision: ${policy.describe()}.")
            existing?.status == RequestStatus.PENDING -> Text("You already asked about this app. Waiting for a parent.")
        }
        // One tap: tell the parent, then open this app's Google Play page where the child taps Install.
        // (Android does not let one app install another silently, and this app never installs anything itself.)
        // With strict mode on the downloaded app stays locked until a parent approves it; a denied app has no button.
        if (policy?.decision != PolicyDecision.DENIED && curated?.isDemo != true && PackageInput.isPackageName(pkg)) {
            Button(modifier = Modifier.fillMaxWidth(), onClick = {
                scope.launch {
                    if (existing == null && policy == null) {
                        val note = if (curated == null && knownName != null) "(App: $knownName) Downloaded from search" else "Downloaded from search"
                        requests.submit(profile.id, pkg, note.take(300))
                    }
                    try {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                    } catch (e: ActivityNotFoundException) {
                        uri.openUri("https://play.google.com/store/apps/details?id=$pkg")
                    }
                }
            }) { Text("Download on Google Play") }
            Text(
                if (strict) "You can download it now. It stays locked until a parent says yes." else "A parent will be told you asked.",
                style = MaterialTheme.typography.bodySmall,
            )
        }

        if (existing?.status != RequestStatus.PENDING) {
            OutlinedTextField(reason, { reason = it.take(300) }, label = { Text("Why do you want it? (optional)") }, modifier = Modifier.fillMaxWidth())
            Button(enabled = !busy, modifier = Modifier.fillMaxWidth(), onClick = {
                busy = true
                scope.launch {
                    // An app outside the reviewed list is stored by package id only, so put the name the child picked into the note for the parent.
                    val note = if (curated == null && knownName != null) "(App: $knownName) $reason".trim() else reason
                    val r = requests.submit(profile.id, pkg, note.take(300))
                    busy = false
                    if (r is SubmitResult.Created || r is SubmitResult.AlreadyPending) onBack()
                }
            }) { Text(if (existing == null) "Ask a parent" else "Ask again") }
        }
    }
}
