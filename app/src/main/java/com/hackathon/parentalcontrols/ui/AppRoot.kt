package com.hackathon.parentalcontrols.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.hackathon.parentalcontrols.ui.child.ChildShell
import com.hackathon.parentalcontrols.ui.parent.ParentShell
import com.hackathon.parentalcontrols.ui.session.Mode
import com.hackathon.parentalcontrols.ui.setup.SetupScreen

/**
 * Role gate. Parent content exists in composition only while the in-memory session is PARENT, so
 * relocking (background, inactivity, switch) tears the parent back stack down with it.
 */
@Composable
fun AppRoot(vm: RootViewModel) {
    val state by vm.state.collectAsState()
    val mode by vm.session.mode.collectAsState()

    when (val s = state) {
        RootState.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
        RootState.NeedsSetup -> SetupScreen(error = vm.setupError.collectAsState().value, onComplete = vm::completeSetup)
        is RootState.Ready -> when (mode) {
            Mode.CHILD -> ChildShell(s.profile, vm.container, verifyPin = vm::verifyPin, onParentUnlocked = vm::enterParentMode)
            Mode.PARENT -> ParentShell(s.profile, vm.container, onSwitchToChild = vm.session::enterChildMode)
        }
    }
}
