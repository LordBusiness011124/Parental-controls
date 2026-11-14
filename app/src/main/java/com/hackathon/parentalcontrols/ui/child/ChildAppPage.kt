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
import androidx.compose.ui.unit.dp
import com.hackathon.parentalcontrols.domain.evidence.Catalog
import com.hackathon.parentalcontrols.domain.profile.ChildProfile
import com.hackathon.parentalcontrols.domain.requests.RequestRepository
import com.hackathon.parentalcontrols.domain.requests.RequestStatus
import com.hackathon.parentalcontrols.domain.requests.SubmitResult
import kotlinx.coroutines.launch

@Composable
fun ChildAppPage(profile: ChildProfile, pkg: String, catalog: Catalog?, requests: RequestRepository, onBack: () -> Unit) {
    val app = catalog?.find(pkg)
    val mine by requests.observeRequests(profile.id).collectAsState(emptyList())
    val policies by requests.observePolicies(profile.id).collectAsState(emptyList())
    val existing = mine.firstOrNull { it.packageName == pkg }
    val policy = policies.firstOrNull { it.packageName == pkg }
    var reason by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        TextButton(onClick = onBack) { Text("‹ Back") }
        Text(app?.identity?.displayName ?: pkg, style = MaterialTheme.typography.headlineSmall)
        if (app != null) {
            Text("${app.category} · from ${app.identity.developer}")
            app.minimumAge?.let { Text("The app says it is for ages $it and up.") }
            if (app.isDemo) Text("FICTIONAL DEMO APP.", style = MaterialTheme.typography.labelLarge)
        } else {
            Text("This app is not in the reviewed list yet. A parent will see that it has not been reviewed.")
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
