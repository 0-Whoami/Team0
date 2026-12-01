package com.team0.queuecare.state

import com.team0.queuecare.domain.BoardThemeMode
import com.team0.queuecare.domain.EtaCalculator
import com.team0.queuecare.domain.QueueAction
import com.team0.queuecare.domain.QueueEngine
import com.team0.queuecare.domain.QueueJsonCodec
import com.team0.queuecare.domain.QueueSnapshot
import com.team0.queuecare.domain.SyncEnvelope
import com.team0.queuecare.domain.Token
import com.team0.queuecare.platform.BrowserBridge
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.random.Random

object QueueStore {
    const val BROADCAST_CHANNEL = "queuecare_opd_sync_v1"
    const val SNAPSHOT_STORAGE_KEY = "queuecare_opd_snapshot_v1"
    const val MY_TOKEN_STORAGE_KEY = "queuecare_my_token_id_v1"
    const val THEME_STORAGE_KEY = "queuecare_board_theme_v1"

    val tabId: String = "tab-${BrowserBridge.currentEpochMillis()}-${Random.nextInt(1000, 9999)}"

    private val _snapshot = MutableStateFlow(loadInitialSnapshot())
    val snapshot: StateFlow<QueueSnapshot> = _snapshot.asStateFlow()

    private val _themeMode = MutableStateFlow(loadInitialTheme())
    val themeMode: StateFlow<BoardThemeMode> = _themeMode.asStateFlow()

    private val _myTokenId = MutableStateFlow(BrowserBridge.getLocalStorage(MY_TOKEN_STORAGE_KEY))
    val myTokenId: StateFlow<String?> = _myTokenId.asStateFlow()

    private val _nowEpochMs = MutableStateFlow(BrowserBridge.currentEpochMillis())
    val nowEpochMs: StateFlow<Long> = _nowEpochMs.asStateFlow()

    private var unsubscribeBroadcast: (() -> Unit)? = null

    init {
        ensureBroadcastSubscription()
    }

    fun ensureBroadcastSubscription() {
        if (unsubscribeBroadcast != null) return
        unsubscribeBroadcast = BrowserBridge.subscribeBroadcast(BROADCAST_CHANNEL) { rawMessage ->
            val envelope = QueueJsonCodec.decodeEnvelope(rawMessage) ?: return@subscribeBroadcast
            if (envelope.senderTabId == tabId) return@subscribeBroadcast

            val current = _snapshot.value
            if (envelope.snapshot.version >= current.version ||
                envelope.snapshot.updatedAtEpochMs > current.updatedAtEpochMs
            ) {
                val nowMs = BrowserBridge.currentEpochMillis()
                _nowEpochMs.value = nowMs
                _snapshot.value = envelope.snapshot.copy(
                    tokens = EtaCalculator.recomputeAll(
                        departments = envelope.snapshot.departments,
                        tokens = envelope.snapshot.tokens,
                        nowEpochMs = nowMs,
                    ),
                )
            }
        }
    }

    fun dispatch(action: QueueAction): Token? {
        val nowMs = BrowserBridge.currentEpochMillis()
        _nowEpochMs.value = nowMs

        val result = QueueEngine.reduce(
            current = _snapshot.value,
            action = action,
            nowEpochMs = nowMs,
            defaultSeedProvider = SeedData::initialSnapshot,
            crowdSeedTokensProvider = SeedData::generateCrowdTokens,
        )

        _snapshot.value = result.snapshot
        persistAndBroadcast(result.snapshot)
        return result.issuedToken
    }

    fun setMyTokenId(tokenId: String?) {
        _myTokenId.value = tokenId
        if (tokenId.isNullOrBlank()) {
            BrowserBridge.removeLocalStorage(MY_TOKEN_STORAGE_KEY)
        } else {
            BrowserBridge.setLocalStorage(MY_TOKEN_STORAGE_KEY, tokenId)
        }
    }

    fun setThemeMode(mode: BoardThemeMode) {
        _themeMode.value = mode
        BrowserBridge.setLocalStorage(THEME_STORAGE_KEY, mode.name)
    }

    fun tickClock() {
        _nowEpochMs.value = BrowserBridge.currentEpochMillis()
    }

    private fun persistAndBroadcast(snapshot: QueueSnapshot) {
        val rawSnapshot = QueueJsonCodec.encodeSnapshot(snapshot)
        BrowserBridge.setLocalStorage(SNAPSHOT_STORAGE_KEY, rawSnapshot)
        val envelopeJson = QueueJsonCodec.encodeEnvelope(
            SyncEnvelope(senderTabId = tabId, snapshot = snapshot),
        )
        BrowserBridge.postBroadcast(BROADCAST_CHANNEL, envelopeJson)
    }

    private fun loadInitialSnapshot(): QueueSnapshot {
        val nowMs = BrowserBridge.currentEpochMillis()
        val stored = BrowserBridge.getLocalStorage(SNAPSHOT_STORAGE_KEY)
        if (!stored.isNullOrBlank()) {
            val decoded = QueueJsonCodec.decodeSnapshot(stored)
            if (decoded != null && decoded.departments.isNotEmpty()) {
                return decoded.copy(
                    tokens = EtaCalculator.recomputeAll(decoded.departments, decoded.tokens, nowMs),
                )
            }
        }
        val seed = SeedData.initialSnapshot(nowMs)
        BrowserBridge.setLocalStorage(SNAPSHOT_STORAGE_KEY, QueueJsonCodec.encodeSnapshot(seed))
        return seed
    }

    private fun loadInitialTheme(): BoardThemeMode {
        val stored = BrowserBridge.getLocalStorage(THEME_STORAGE_KEY)
        return BoardThemeMode.entries.firstOrNull { it.name == stored } ?: BoardThemeMode.CALM_MEDICAL
    }
}
