package com.hackathon.parentalcontrols.ui.child

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Hand-off of a validated shared package ID from the share receiver to Child mode navigation. */
object SharedLinks {
    private val _pending = MutableStateFlow<String?>(null)
    val pending: StateFlow<String?> = _pending
    fun offer(pkg: String) { _pending.value = pkg }
    fun consume() { _pending.value = null }
}
