package com.example.ui.messaging

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

object ScreenCaptureEventBus {
    private val _events = MutableSharedFlow<Long>(extraBufferCapacity = 4)
    val events: SharedFlow<Long> = _events.asSharedFlow()

    fun notifyCaptured(timestampMillis: Long = System.currentTimeMillis()) {
        _events.tryEmit(timestampMillis)
    }
}

fun formatScreenshotNotice(username: String, displayName: String): String {
    val cleanUser = username.trim().removePrefix("@")
    val actor = when {
        cleanUser.isNotBlank() -> "@$cleanUser"
        displayName.trim().isNotBlank() -> displayName.trim()
        else -> "Someone"
    }
    return "$actor took a screenshot."
}
