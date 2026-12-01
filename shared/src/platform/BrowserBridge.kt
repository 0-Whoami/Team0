package com.team0.queuecare.platform

expect object BrowserBridge {
    fun currentEpochMillis(): Long
    fun formatClockTime(epochMs: Long): String
    fun getLocalStorage(key: String): String?
    fun setLocalStorage(key: String, value: String)
    fun removeLocalStorage(key: String)
    fun postBroadcast(channelName: String, message: String)
    fun subscribeBroadcast(channelName: String, onMessage: (String) -> Unit): () -> Unit
    fun isSpeechSupported(): Boolean
    fun speakText(text: String, langTag: String = "en-IN", rate: Float = 0.94f)
    fun stopSpeech()
    fun currentHash(): String
    fun setHash(hash: String)
    fun subscribeHashChange(onHash: (String) -> Unit): () -> Unit
    fun openHashInNewTab(hash: String)
    fun isFullscreenSupported(): Boolean
    fun isFullscreen(): Boolean
    fun toggleFullscreen()
    fun subscribeFullscreenChange(onFullscreenChange: (Boolean) -> Unit): () -> Unit
}

object TimeFormatters {
    fun formatElapsedMinSec(fromEpochMs: Long, nowEpochMs: Long): String {
        val totalSeconds = ((nowEpochMs - fromEpochMs).coerceAtLeast(0L) / 1000L).toInt()
        val mins = totalSeconds / 60
        val secs = totalSeconds % 60
        return "${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}"
    }
}
