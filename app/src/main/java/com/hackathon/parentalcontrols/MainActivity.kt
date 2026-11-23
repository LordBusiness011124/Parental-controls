package com.hackathon.parentalcontrols

import android.os.Bundle
import android.view.WindowManager
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.hackathon.parentalcontrols.ui.session.Mode
import android.view.MotionEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hackathon.parentalcontrols.ui.AppRoot
import com.hackathon.parentalcontrols.ui.RootViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val container get() = (application as ParentalApp).container

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Recheck to cover broadcasts missed while the process was not running; off the main thread so launch stays fast.
        container.appScope.launch { container.checkSoon() }
        setContent {
            val vm: RootViewModel = viewModel(factory = object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T = RootViewModel(container) as T
            })
            LaunchedEffect(Unit) {
                while (true) {
                    delay(5_000)
                    container.session.checkInactivity()
                }
            }
            val mode by container.session.mode.collectAsState()
            LaunchedEffect(mode) {
                // Parent screens show reports and decisions; keep them out of screenshots, recents thumbnails and screen sharing in release builds.
                if (!BuildConfig.DEBUG) {
                    if (mode == Mode.PARENT) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE) else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }
            com.hackathon.parentalcontrols.ui.theme.FamilyTheme {
                Surface(Modifier.fillMaxSize().safeDrawingPadding(), color = MaterialTheme.colorScheme.background) { AppRoot(vm) }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        // Rotation/config changes also stop the activity; those must not relock.
        if (!isChangingConfigurations) container.session.enterChildMode()
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        container.session.onUserInteraction()
        return super.dispatchTouchEvent(ev)
    }
}
