package com.hackathon.parentalcontrols.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.hackathon.parentalcontrols.AppContainer
import com.hackathon.parentalcontrols.data.auth.PinResult
import com.hackathon.parentalcontrols.domain.profile.AgeBand
import com.hackathon.parentalcontrols.domain.profile.ChildProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface RootState {
    data object Loading : RootState
    data object NeedsSetup : RootState
    data class Ready(val profile: ChildProfile) : RootState
}

class RootViewModel(val container: AppContainer) : ViewModel() {
    private val pinSet = MutableStateFlow<Boolean?>(null)

    init {
        viewModelScope.launch { pinSet.value = container.pinAuthenticator.isPinSet() }
    }

    val state: StateFlow<RootState> = combine(container.profileRepository.observeProfile(), pinSet) { profile, pin ->
        when {
            pin == null -> RootState.Loading
            profile != null && pin -> RootState.Ready(profile)
            else -> RootState.NeedsSetup
        }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, RootState.Loading)

    val session get() = container.session
    val evidenceProvider get() = container.evidenceProvider
    val scoreEngine get() = container.scoreEngine

    /** PIN is written first; a crash in between leaves setup incomplete, never a profile without a PIN. */
    val setupError = MutableStateFlow<String?>(null)

    fun completeSetup(pin: String, nickname: String, ageBand: AgeBand) {
        viewModelScope.launch {
            setupError.value = null
            val auth = container.pinAuthenticator
            if (auth.isPinSet()) {
                // A PIN already exists (e.g. an interrupted setup). It can only be reused, never silently replaced.
                when (val r = auth.verify(pin)) {
                    PinResult.Success -> Unit
                    is PinResult.Locked -> { setupError.value = "Too many attempts. Try again later."; return@launch }
                    else -> { setupError.value = "A parent PIN is already set on this device. Enter that PIN to continue."; return@launch }
                }
            } else {
                auth.setPin(pin)
            }
            pinSet.value = true
            container.profileRepository.createProfile(nickname, ageBand)
        }
    }

    suspend fun verifyPin(pin: String): PinResult = container.pinAuthenticator.verify(pin)

    fun enterParentMode() = container.session.enterParentMode()
}
