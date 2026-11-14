package com.hackathon.parentalcontrols.platform.enforcement

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Process-wide live status of the enforcement service, read by the protection status UI. */
object EnforcementState {
    private val _connected = MutableStateFlow(false)
    val connected: StateFlow<Boolean> = _connected.asStateFlow()

    private val _clockWarning = MutableStateFlow<String?>(null)
    val clockWarning: StateFlow<String?> = _clockWarning.asStateFlow()

    fun setConnected(v: Boolean) { _connected.value = v }
    fun setClockWarning(msg: String?) { _clockWarning.value = msg }
}
