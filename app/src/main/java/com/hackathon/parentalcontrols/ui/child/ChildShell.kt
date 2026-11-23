package com.hackathon.parentalcontrols.ui.child

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.getValue
import com.hackathon.parentalcontrols.domain.research.toCatalogApp
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.hackathon.parentalcontrols.AppContainer
import com.hackathon.parentalcontrols.data.auth.PinResult
import com.hackathon.parentalcontrols.domain.evidence.Catalog
import com.hackathon.parentalcontrols.domain.profile.ChildProfile

@Composable
fun ChildShell(
    profile: ChildProfile,
    container: AppContainer,
    verifyPin: suspend (String) -> PinResult,
    onParentUnlocked: () -> Unit,
) {
    val nav = rememberNavController()
    val catalog by produceState<Catalog?>(null) { value = container.evidenceProvider.catalog() }
    val shared by SharedLinks.pending.collectAsState()
    LaunchedEffect(shared) {
        shared?.let { nav.navigate("child/app/$it"); SharedLinks.consume() }
    }
    NavHost(nav, startDestination = "child/home") {
        composable("child/home") {
            ChildHomeScreen(profile, catalog, container, verifyPin, onParentUnlocked,
                onOpenApp = { nav.navigate("child/app/$it") })
        }
        composable("child/app/{pkg}", arguments = listOf(navArgument("pkg") { type = NavType.StringType })) { e ->
            val pkg = e.arguments?.getString("pkg").orEmpty()
            ChildAppPage(profile, pkg, catalog, container, onBack = { nav.popBackStack() })
        }
    }
}
