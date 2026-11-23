package com.hackathon.parentalcontrols.ui.parent

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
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
import androidx.compose.runtime.setValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.hackathon.parentalcontrols.AppContainer
import com.hackathon.parentalcontrols.domain.evidence.Catalog
import com.hackathon.parentalcontrols.domain.policies.PolicyDecision
import com.hackathon.parentalcontrols.domain.profile.ChildProfile
import com.hackathon.parentalcontrols.domain.requests.PackageInput
import com.hackathon.parentalcontrols.domain.research.toCatalogApp
import com.hackathon.parentalcontrols.ui.reports.ReportScreen
import kotlinx.coroutines.launch

/** Only ever composed while the session is in PARENT mode (see AppRoot); no deep links reach it. */
@Composable
fun ParentShell(profile: ChildProfile, container: AppContainer, onSwitchToChild: () -> Unit) {
    val nav = rememberNavController()
    val catalog by produceState<Catalog?>(null) { value = container.evidenceProvider.catalog() }
    NavHost(nav, startDestination = "parent/dashboard") {
        composable("parent/dashboard") {
            ParentDashboard(profile, catalog, container, onOpenRequest = { nav.navigate("parent/request/$it") },
                onOpenReport = { pkg ->
                    if (catalog?.find(pkg) != null) nav.navigate("parent/report/$pkg")
                    else nav.navigate("parent/lookup/$pkg")
                }, onOpenInstalled = { nav.navigate("parent/installed") }, onSwitchToChild = onSwitchToChild)
        }
        composable("parent/report/{pkg}", arguments = listOf(navArgument("pkg") { type = NavType.StringType })) { e ->
            val pkg = e.arguments?.getString("pkg").orEmpty()
            val saved by container.autoResearchRepository.observe(pkg).collectAsState(null)
            val app = catalog?.find(pkg) ?: saved?.takeIf { it.dimensions.isNotEmpty() }?.toCatalogApp()
            if (app == null) Text("Loading…", Modifier.padding(24.dp))
            else ReportScreen(app, profile.ageBand, container, onBack = { nav.popBackStack() })
        }
        composable("parent/lookup/{pkg}", arguments = listOf(navArgument("pkg") { type = NavType.StringType })) { e ->
            val pkg = e.arguments?.getString("pkg").orEmpty()
            UnreviewedLookupScreen(pkg, profile, container, onOpenReport = { nav.navigate("parent/report/$pkg") }, onBack = { nav.popBackStack() })
        }
        composable("parent/installed") { InstalledAppsScreen(profile, container, onBack = { nav.popBackStack() }) }
        composable("parent/request/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) { e ->
            RequestScreen(profile, e.arguments!!.getLong("id"), catalog, container,
                onOpenReport = { nav.navigate("parent/report/$it") }, onDone = { nav.popBackStack() })
        }
    }
}

@Composable
private fun UnreviewedLookupScreen(pkg: String, profile: ChildProfile, container: AppContainer, onOpenReport: () -> Unit, onBack: () -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        TextButton(onClick = onBack) { Text("‹ Back") }
        Text(pkg, style = MaterialTheme.typography.headlineSmall)
        Text("Checked for ${profile.nickname} (${profile.ageBand.label})")
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Safety report", style = MaterialTheme.typography.titleMedium)
                Text("This app is not in the reviewed list, so there is no score. A missing report does not mean the app is safe.")
            }
        }
        PreliminaryResearchCard(pkg, container, onOpenReport)
    }
}
