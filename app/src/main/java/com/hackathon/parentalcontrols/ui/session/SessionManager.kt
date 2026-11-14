package com.hackathon.parentalcontrols.ui.session

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class Mode { CHILD, PARENT }

/**
 * In-memory only. A process restart always lands in Child mode, so parent access can never be
 * restored from persisted state or a restored back stack. Parent mode relocks when the app is
 * backgrounded and after [inactivityTimeoutMillis] without interaction.
 */
class SessionManager(
    private val elapsedRealtime: () -> Long,
    private val inactivityTimeoutMillis: Long = DEFAULT_INACTIVITY_MS,
) {
    private val _mode = MutableStateFlow(Mode.CHILD)
    val mode: StateFlow<Mode> = _mode.asStateFlow()

    private var lastInteraction = 0L

    fun enterParentMode() {
        lastInteraction = elapsedRealtime()
        _mode.value = Mode.PARENT
    }

    fun enterChildMode() {
        _mode.value = Mode.CHILD
    }

    fun onUserInteraction() {
        if (_mode.value == Mode.PARENT) lastInteraction = elapsedRealtime()
    }

    /** Call periodically; relocks if the inactivity window has elapsed. */
    fun checkInactivity() {
        if (_mode.value == Mode.PARENT && elapsedRealtime() - lastInteraction >= inactivityTimeoutMillis) {
            _mode.value = Mode.CHILD
        }
    }

    companion object {
        const val DEFAULT_INACTIVITY_MS = 2 * 60 * 1000L
    }
}
