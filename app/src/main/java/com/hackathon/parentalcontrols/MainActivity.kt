package com.hackathon.parentalcontrols

import android.content.Intent
import android.os.Bundle
import com.hackathon.parentalcontrols.domain.requests.PackageInput
import com.hackathon.parentalcontrols.ui.child.SharedLinks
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

class MainActivity : ComponentActivity() {
    companion object { const val EXTRA_SHARED_PACKAGE = "shared_package" }

    private val container get() = (application as ParentalApp).container

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        consumeShare(intent)
        container.checkSoon() // recheck on start to cover broadcasts missed while the process was not running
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
            MaterialTheme { Surface(Modifier.fillMaxSize().safeDrawingPadding()) { AppRoot(vm) } }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        consumeShare(intent)
    }

    private fun consumeShare(intent: Intent?) {
        val pkg = intent?.getStringExtra(EXTRA_SHARED_PACKAGE) ?: return
        intent.removeExtra(EXTRA_SHARED_PACKAGE)
        // Re-validate even though the sender is our own activity, and always land in Child mode.
        if (PackageInput.isPackageName(pkg)) { container.session.enterChildMode(); SharedLinks.offer(pkg) }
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
