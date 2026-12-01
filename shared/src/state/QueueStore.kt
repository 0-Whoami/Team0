package com.team0.queuecare.state

import com.team0.queuecare.domain.AppLanguage
import com.team0.queuecare.domain.AppPreferences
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
    const val PREFS_BROADCAST_CHANNEL = "queuecare_prefs_sync_v1"
    const val SNAPSHOT_STORAGE_KEY = "queuecare_opd_snapshot_v1"
    const val MY_TOKEN_STORAGE_KEY = "queuecare_my_token_id_v1"
    const val MY_TOKEN_IDS_STORAGE_KEY = "queuecare_my_token_ids_v1"
    const val THEME_STORAGE_KEY = "queuecare_board_theme_v1"
    const val STAFF_THEME_STORAGE_KEY = "queuecare_staff_theme_v1"
    const val PATIENT_THEME_STORAGE_KEY = "queuecare_patient_theme_v1"
    const val LANGUAGE_STORAGE_KEY = "queuecare_app_language_v1"
    const val TTS_ENABLED_STORAGE_KEY = "queuecare_tts_enabled_v1"
    const val PATIENT_TTS_ENABLED_STORAGE_KEY = "queuecare_patient_tts_enabled_v1"

    private const val MAX_STACKED_TOKENS = 12

    val tabId: String = "tab-${BrowserBridge.currentEpochMillis()}-${Random.nextInt(1000, 9999)}"

    private val _snapshot = MutableStateFlow(loadInitialSnapshot())
    val snapshot: StateFlow<QueueSnapshot> = _snapshot.asStateFlow()

    private val _preferences = MutableStateFlow(loadInitialPreferences())
    val preferences: StateFlow<AppPreferences> = _preferences.asStateFlow()

    private val _myTokenIds = MutableStateFlow(loadInitialTokenIds())
    val myTokenIds: StateFlow<List<String>> = _myTokenIds.asStateFlow()

    private val _nowEpochMs = MutableStateFlow(BrowserBridge.currentEpochMillis())
    val nowEpochMs: StateFlow<Long> = _nowEpochMs.asStateFlow()

    private var unsubscribeBroadcast: (() -> Unit)? = null
    private var unsubscribePrefsBroadcast: (() -> Unit)? = null

    init {
        ensureBroadcastSubscription()
    }

    fun ensureBroadcastSubscription() {
        if (unsubscribeBroadcast == null) {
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
        if (unsubscribePrefsBroadcast == null) {
            unsubscribePrefsBroadcast = BrowserBridge.subscribeBroadcast(PREFS_BROADCAST_CHANNEL) { raw ->
                val parts = raw.split('|')
                if (parts.size < 5) return@subscribeBroadcast
                val sender = parts[0]
                if (sender == tabId) return@subscribeBroadcast
                val incoming = if (parts.size >= 8) {
                    val boardTheme = BoardThemeMode.entries.firstOrNull { it.name == parts[1] } ?: return@subscribeBroadcast
                    val staffTheme = BoardThemeMode.entries.firstOrNull { it.name == parts[2] } ?: return@subscribeBroadcast
                    val patientTheme = BoardThemeMode.entries.firstOrNull { it.name == parts[3] } ?: return@subscribeBroadcast
                    val lang = AppLanguage.entries.firstOrNull { it.name == parts[4] } ?: return@subscribeBroadcast
                    val tts = parts[5].toBooleanStrictOrNull() ?: true
                    val patientTts = parts[6].toBooleanStrictOrNull() ?: true
                    val updatedAt = parts[7].toLongOrNull() ?: 0L
                    AppPreferences(
                        boardThemeMode = boardTheme,
                        staffThemeMode = staffTheme,
                        patientThemeMode = patientTheme,
                        language = lang,
                        ttsEnabled = tts,
                        patientTtsEnabled = patientTts,
                        updatedAtEpochMs = updatedAt,
                    )
                } else {
                    val theme = BoardThemeMode.entries.firstOrNull { it.name == parts[1] } ?: return@subscribeBroadcast
                    val lang = AppLanguage.entries.firstOrNull { it.name == parts[2] } ?: return@subscribeBroadcast
                    val tts = parts[3].toBooleanStrictOrNull() ?: true
                    val updatedAt = parts[4].toLongOrNull() ?: 0L
                    _preferences.value.copy(
                        boardThemeMode = theme,
                        language = lang,
                        ttsEnabled = tts,
                        updatedAtEpochMs = updatedAt,
                    )
                }
                _preferences.value = incoming
                persistPreferencesLocal(incoming)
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

    fun addMyTokenId(tokenId: String) {
        val cleaned = tokenId.trim()
        if (cleaned.isEmpty()) return
        val updated = (listOf(cleaned) + _myTokenIds.value.filter { it != cleaned }).take(MAX_STACKED_TOKENS)
        setMyTokenIds(updated)
    }

    fun removeMyTokenId(tokenId: String) {
        val updated = _myTokenIds.value.filter { it != tokenId }
        setMyTokenIds(updated)
    }

    fun clearMyTokenIds() {
        setMyTokenIds(emptyList())
    }

    private fun setMyTokenIds(ids: List<String>) {
        _myTokenIds.value = ids
        if (ids.isEmpty()) {
            BrowserBridge.removeLocalStorage(MY_TOKEN_IDS_STORAGE_KEY)
            BrowserBridge.removeLocalStorage(MY_TOKEN_STORAGE_KEY)
        } else {
            BrowserBridge.setLocalStorage(MY_TOKEN_IDS_STORAGE_KEY, ids.joinToString("|"))
            BrowserBridge.setLocalStorage(MY_TOKEN_STORAGE_KEY, ids.first())
        }
    }

    fun setBoardThemeMode(mode: BoardThemeMode) {
        updatePreferences(_preferences.value.copy(boardThemeMode = mode))
    }

    fun setStaffThemeMode(mode: BoardThemeMode) {
        updatePreferences(_preferences.value.copy(staffThemeMode = mode))
    }

    fun setPatientThemeMode(mode: BoardThemeMode) {
        updatePreferences(_preferences.value.copy(patientThemeMode = mode))
    }

    fun setLanguage(language: AppLanguage) {
        updatePreferences(_preferences.value.copy(language = language))
    }

    fun setTtsEnabled(enabled: Boolean) {
        updatePreferences(_preferences.value.copy(ttsEnabled = enabled))
    }

    fun setPatientTtsEnabled(enabled: Boolean) {
        updatePreferences(_preferences.value.copy(patientTtsEnabled = enabled))
    }

    private fun updatePreferences(newPrefs: AppPreferences) {
        val stamped = newPrefs.copy(updatedAtEpochMs = BrowserBridge.currentEpochMillis())
        _preferences.value = stamped
        persistPreferencesLocal(stamped)
        val payload = listOf(
            tabId,
            stamped.boardThemeMode.name,
            stamped.staffThemeMode.name,
            stamped.patientThemeMode.name,
            stamped.language.name,
            stamped.ttsEnabled.toString(),
            stamped.patientTtsEnabled.toString(),
            stamped.updatedAtEpochMs.toString(),
        ).joinToString("|")
        BrowserBridge.postBroadcast(PREFS_BROADCAST_CHANNEL, payload)
    }

    private fun persistPreferencesLocal(prefs: AppPreferences) {
        BrowserBridge.setLocalStorage(THEME_STORAGE_KEY, prefs.boardThemeMode.name)
        BrowserBridge.setLocalStorage(STAFF_THEME_STORAGE_KEY, prefs.staffThemeMode.name)
        BrowserBridge.setLocalStorage(PATIENT_THEME_STORAGE_KEY, prefs.patientThemeMode.name)
        BrowserBridge.setLocalStorage(LANGUAGE_STORAGE_KEY, prefs.language.name)
        BrowserBridge.setLocalStorage(TTS_ENABLED_STORAGE_KEY, prefs.ttsEnabled.toString())
        BrowserBridge.setLocalStorage(PATIENT_TTS_ENABLED_STORAGE_KEY, prefs.patientTtsEnabled.toString())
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

    private fun loadInitialPreferences(): AppPreferences {
        val boardTheme = BrowserBridge.getLocalStorage(THEME_STORAGE_KEY)
            ?.let { raw -> BoardThemeMode.entries.firstOrNull { it.name == raw } }
            ?: BoardThemeMode.CALM_MEDICAL
        val staffTheme = BrowserBridge.getLocalStorage(STAFF_THEME_STORAGE_KEY)
            ?.let { raw -> BoardThemeMode.entries.firstOrNull { it.name == raw } }
            ?: BoardThemeMode.CALM_MEDICAL
        val patientTheme = BrowserBridge.getLocalStorage(PATIENT_THEME_STORAGE_KEY)
            ?.let { raw -> BoardThemeMode.entries.firstOrNull { it.name == raw } }
            ?: BoardThemeMode.CALM_MEDICAL
        val language = BrowserBridge.getLocalStorage(LANGUAGE_STORAGE_KEY)
            ?.let { raw -> AppLanguage.entries.firstOrNull { it.name == raw } }
            ?: AppLanguage.EN
        val tts = BrowserBridge.getLocalStorage(TTS_ENABLED_STORAGE_KEY)
            ?.toBooleanStrictOrNull()
            ?: true
        val patientTts = BrowserBridge.getLocalStorage(PATIENT_TTS_ENABLED_STORAGE_KEY)
            ?.toBooleanStrictOrNull()
            ?: true
        return AppPreferences(
            boardThemeMode = boardTheme,
            staffThemeMode = staffTheme,
            patientThemeMode = patientTheme,
            language = language,
            ttsEnabled = tts,
            patientTtsEnabled = patientTts,
            updatedAtEpochMs = 0L,
        )
    }

    private fun loadInitialTokenIds(): List<String> {
        val multi = BrowserBridge.getLocalStorage(MY_TOKEN_IDS_STORAGE_KEY)
            ?.split('|')
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?.distinct()
            .orEmpty()
        if (multi.isNotEmpty()) return multi.take(MAX_STACKED_TOKENS)

        val legacySingle = BrowserBridge.getLocalStorage(MY_TOKEN_STORAGE_KEY)?.trim()
        return if (!legacySingle.isNullOrEmpty()) listOf(legacySingle) else emptyList()
    }
}
