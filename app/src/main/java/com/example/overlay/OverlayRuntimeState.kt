package com.example.overlay

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class OverlayServiceStatus(
    val isRunning: Boolean = false,
    val lastError: String? = null,
)

object OverlayRuntimeState {
    private val _status = MutableStateFlow(OverlayServiceStatus())
    val status: StateFlow<OverlayServiceStatus> = _status.asStateFlow()

    fun setRunning(running: Boolean, error: String? = null) {
        _status.update {
            it.copy(isRunning = running, lastError = error)
        }
    }

    fun clearError() {
        _status.update { it.copy(lastError = null) }
    }
}
