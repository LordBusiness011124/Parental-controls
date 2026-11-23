package com.hackathon.parentalcontrols.ui.child

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.hackathon.parentalcontrols.data.auth.PinResult
import com.hackathon.parentalcontrols.domain.enforcement.EnforcementRules
import com.hackathon.parentalcontrols.domain.evidence.Catalog
import com.hackathon.parentalcontrols.domain.profile.ChildProfile
import com.hackathon.parentalcontrols.domain.requests.PackageInput
import com.hackathon.parentalcontrols.domain.requests.RequestRepository
import com.hackathon.parentalcontrols.domain.research.AppSearchResult
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

@Composable
fun ChildHomeScreen(
    profile: ChildProfile,
    catalog: Catalog?,
    container: com.hackathon.parentalcontrols.AppContainer,
    verifyPin: suspend (String) -> PinResult,
    onParentUnlocked: () -> Unit,
    onOpenApp: (String) -> Unit,
) {
    var showPin by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var pasted by remember { mutableStateOf("") }
    var pasteError by remember { mutableStateOf<String?>(null) }
    var resolving by remember { mutableStateOf(false) }
    var stayedOnPhone by remember { mutableStateOf(false) }
    var storeResults by remember { mutableStateOf<List<AppSearchResult>?>(emptyList()) }   // null = the store search failed
    var searching by remember { mutableStateOf(false) }
    LaunchedEffect(query) {
        storeResults = emptyList()
        val q = query.trim()
        if (q.length < 2) { searching = false; return@LaunchedEffect }
        searching = true
        delay(700)   // wait for the child to stop typing
        storeResults = container.appSearch.search(q)
        searching = false
    }
    val resolveScope = rememberCoroutineScope()
    val aiEnabled by container.aiSettings.enabled.collectAsState(false)
    val context = LocalContext.current
    val uri = LocalUriHandler.current
    val requests = container.requestRepository
    val myRequests by requests.observeRequests(profile.id).collectAsState(emptyList())
    val researched by container.autoResearchRepository.observeAll().collectAsState(emptyList())
    fun nameOf(pkg: String) = catalog?.find(pkg)?.identity?.displayName ?: researched.firstOrNull { it.packageName == pkg }?.appNameGuess?.takeIf { it.isNotBlank() } ?: AppNames.get(pkg) ?: if (catalog == null) "…" else pkg   // not the raw package id while the catalog is still loading
    val policies by requests.observePolicies(profile.id).collectAsState(emptyList())
    val usage by container.usageDao.observeDay(container.todayKey()).collectAsState(emptyList())

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("Hi, ${profile.nickname}", style = MaterialTheme.typography.headlineMedium)
        Text("What app do you want?", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        OutlinedTextField(query, { query = it.take(60) }, label = { Text("Search for an app") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        // No preset list: results appear only once the child has typed something.
        if (query.trim().length >= 2) catalog?.search(query)?.forEach { app ->
            Card(Modifier.fillMaxWidth().clickable { onOpenApp(app.identity.packageName) }) {
                Column(Modifier.padding(14.dp)) {
                    Text(app.identity.displayName, style = MaterialTheme.typography.titleSmall)
                    Text(app.category, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        if (query.trim().length >= 2) {
            Text("From Google Play", style = MaterialTheme.typography.titleSmall)
            val found = storeResults?.filter { catalog?.find(it.packageName) == null }
            when {
                searching -> Text("Searching Google Play…", style = MaterialTheme.typography.bodySmall)
                found == null -> Text("Could not search Google Play right now. Check your connection, or paste a link below.", style = MaterialTheme.typography.bodySmall)
                else -> {
                    found.forEach { r ->
                        Card(Modifier.fillMaxWidth().clickable { AppNames.remember(r.packageName, r.name); onOpenApp(r.packageName) }) {
                            Column(Modifier.padding(14.dp)) {
                                Text(r.name, style = MaterialTheme.typography.titleSmall)
                                r.developer?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                            }
                        }
                    }
                    if (found.isEmpty() && catalog?.search(query).isNullOrEmpty()) Text("No apps found for “${query.trim()}”.", style = MaterialTheme.typography.bodySmall)
                }
            }
            Text("Your search words are sent to Google Play to find apps. Nothing else is.", style = MaterialTheme.typography.bodySmall)
            if (!searching && (storeResults == null || (storeResults?.isEmpty() == true && catalog?.search(query).isNullOrEmpty()))) {
                if (container.aiProvider.isConfigured && aiEnabled) {
                    TextButton(enabled = !resolving, onClick = {
                        resolving = true; pasteError = null
                        resolveScope.launch {
                            if (!container.childAiBudget.tryConsume()) { resolving = false; pasteError = "You have used today's app checks. Ask a parent."; return@launch }
                            val out = container.researchService.resolvePackage(query)
                            resolving = false
                            stayedOnPhone = out.location == com.hackathon.parentalcontrols.domain.ai.ModelLocation.ON_DEVICE
                            if (out.packageName != null) onOpenApp(out.packageName) else pasteError = out.message
                        }
                    }) { Text(if (resolving) "Finding the app…" else "Find “${query.trim()}” with AI") }
                    if (stayedOnPhone) Text("Understood on this phone. Your words were not sent to the internet.", style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        var showPaste by remember { mutableStateOf(false) }
        if (!showPaste) TextButton(onClick = { showPaste = true }) { Text("Have a Play Store link instead?") }
        else Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            pasted, { pasted = it.take(500); pasteError = null }, label = { Text("Play Store link or app ID") },
            singleLine = true, isError = pasteError != null, supportingText = { pasteError?.let { Text(it) } },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri), modifier = Modifier.fillMaxWidth(),
        )
        OutlinedButton(onClick = {
            when (val r = PackageInput.parse(pasted)) {
                is PackageInput.Valid -> onOpenApp(r.packageName)
                is PackageInput.Invalid -> pasteError = r.reason
            }
        }, modifier = Modifier.fillMaxWidth()) { Text("Look up") }
        }

        val limited = policies.filter { it.dailyLimitMinutes != null }
        val blocked = policies.filter { it.decision == com.hackathon.parentalcontrols.domain.policies.PolicyDecision.DENIED }
        if (limited.isNotEmpty() || blocked.isNotEmpty()) {
            Text("Your apps today", style = MaterialTheme.typography.titleMedium)
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    limited.forEach { p ->
                        val used = usage.firstOrNull { it.packageName == p.packageName }?.durationMillis ?: 0L
                        val left = (EnforcementRules.remainingMillis(p, used) ?: 0L) / 60_000
                        Text("${nameOf(p.packageName)}: ${if (left == 0L && used >= p.dailyLimitMinutes!! * 60_000L) "no time left today" else "$left min left"} of ${p.dailyLimitMinutes}")
                    }
                    blocked.forEach { Text("${nameOf(it.packageName)}: not allowed", color = MaterialTheme.colorScheme.onSurfaceVariant) }
                }
            }
        }
        Text("My requests", style = MaterialTheme.typography.titleMedium)
        if (myRequests.isEmpty()) Text("You have not asked for any apps yet.")
        myRequests.forEach { r ->
            val name = nameOf(r.packageName)
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(14.dp)) {
                    Text(name, style = MaterialTheme.typography.titleSmall)
                    Text("Status: ${r.status.label}")
                    r.decisionNote?.let { Text("Parent's note: $it") }
                }
            }
        }
        Text("Approval is permission from your parent. It does not install the app.", style = MaterialTheme.typography.bodySmall)

        // Emergency access is never gated by this app.
        OutlinedButton(
            onClick = { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Open phone dialer (emergency calls)") }

        Text(
            "A parent reviews the apps you ask for and sees app time. This app does not read messages, typing, screens or browsing.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TextButton(onClick = { showPin = true }, modifier = Modifier.fillMaxWidth()) { Text("Parent mode") }
    }

    if (showPin) {
        PinDialog(verifyPin = verifyPin, onDismiss = { showPin = false }, onSuccess = { showPin = false; onParentUnlocked() })
    }
}

@Composable
private fun PinDialog(verifyPin: suspend (String) -> PinResult, onDismiss: () -> Unit, onSuccess: () -> Unit) {
    var pin by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun lockMessage(until: Long) = "Too many attempts. Try again at ${DateFormat.getTimeInstance(DateFormat.MEDIUM).format(Date(until))}."

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Enter parent PIN") },
        text = {
            OutlinedTextField(
                value = pin, onValueChange = { pin = it.filter(Char::isDigit).take(8) }, singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                isError = message != null, supportingText = { message?.let { Text(it) } },
            )
        },
        confirmButton = {
            TextButton(enabled = !busy && pin.length >= 4, onClick = {
                busy = true
                scope.launch {
                    when (val r = verifyPin(pin)) {
                        PinResult.Success -> onSuccess()
                        is PinResult.Locked -> message = lockMessage(r.lockedUntilMillis)
                        is PinResult.Wrong -> message = if (r.lockedUntilMillis > 0) lockMessage(r.lockedUntilMillis) else "Incorrect PIN"
                        PinResult.NotSet -> message = "No PIN is set"
                    }
                    pin = ""
                    busy = false
                }
            }) { Text("Unlock") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
