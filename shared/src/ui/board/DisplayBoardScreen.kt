package com.team0.queuecare.ui.board

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.team0.queuecare.domain.BoardThemeMode
import com.team0.queuecare.domain.Department
import com.team0.queuecare.domain.EtaCalculator
import com.team0.queuecare.domain.QueueSnapshot
import com.team0.queuecare.domain.TokenStatus
import com.team0.queuecare.platform.BrowserBridge
import kotlinx.coroutines.delay

@Composable
fun DisplayBoardScreen(
    snapshot: QueueSnapshot,
    nowEpochMs: Long,
    themeMode: BoardThemeMode,
    onSelectTheme: (BoardThemeMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val speechSupported = remember { BrowserBridge.isSpeechSupported() }
    val fullscreenSupported = remember { BrowserBridge.isFullscreenSupported() }

    var ttsEnabled by remember { mutableStateOf(true) }
    var audioUnlocked by remember { mutableStateOf(false) }
    var autoScrollEnabled by remember { mutableStateOf(true) }
    var isFullscreen by remember { mutableStateOf(BrowserBridge.isFullscreen()) }

    val latestAnnouncement = snapshot.latestAnnouncement
    var lastProcessedEventId by remember { mutableStateOf(latestAnnouncement?.eventId) }
    var isFlashing by remember {
        val recent = latestAnnouncement != null && (nowEpochMs - latestAnnouncement.triggeredAtEpochMs) in 0L..6000L
        mutableStateOf(recent)
    }

    // Trigger flash + Web Speech API TTS whenever a new call/recall announcement arrives
    LaunchedEffect(latestAnnouncement?.eventId) {
        val ann = latestAnnouncement ?: return@LaunchedEffect
        if (ann.eventId == lastProcessedEventId) return@LaunchedEffect
        lastProcessedEventId = ann.eventId

        isFlashing = true
        if (ttsEnabled && speechSupported) {
            BrowserBridge.speakText(BoardAnnouncementHelper.formatTtsAnnouncement(ann))
        }
        delay(5500L)
        if (lastProcessedEventId == ann.eventId) {
            isFlashing = false
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            BrowserBridge.stopSpeech()
        }
    }

    val activeDepts = remember(snapshot.departments) {
        snapshot.departments.filter { it.isActive }
    }
    val upcomingItems = remember(snapshot.departments, snapshot.tokens) {
        BoardAnnouncementHelper.upcomingQueueItems(snapshot.departments, snapshot.tokens)
    }
    val totalWaiting = remember(snapshot.tokens) {
        snapshot.tokens.count { it.status == TokenStatus.WAITING }
    }

    Column(modifier = modifier.fillMaxSize()) {
        BoardHeaderBar(
            clockText = BrowserBridge.formatClockTime(nowEpochMs),
            activeDeptCount = activeDepts.size,
            totalWaitingCount = totalWaiting,
            simulationEnabled = snapshot.simulationEnabled,
            themeMode = themeMode,
            ttsEnabled = ttsEnabled,
            ttsSupported = speechSupported,
            audioUnlocked = audioUnlocked,
            hasLastAnnouncement = latestAnnouncement != null,
            isFullscreen = isFullscreen,
            fullscreenSupported = fullscreenSupported,
            onSelectTheme = onSelectTheme,
            onToggleTts = {
                if (!audioUnlocked && ttsEnabled) {
                    audioUnlocked = true
                    val spoken = latestAnnouncement?.let { BoardAnnouncementHelper.formatTtsAnnouncement(it) }
                        ?: "QueueCare audio announcements enabled."
                    BrowserBridge.speakText(spoken)
                } else {
                    ttsEnabled = !ttsEnabled
                    if (ttsEnabled) {
                        audioUnlocked = true
                    } else {
                        BrowserBridge.stopSpeech()
                    }
                }
            },
            onReplayAnnouncement = {
                if (latestAnnouncement != null) {
                    audioUnlocked = true
                    ttsEnabled = true
                    isFlashing = true
                    BrowserBridge.speakText(BoardAnnouncementHelper.formatTtsAnnouncement(latestAnnouncement))
                }
            },
            onToggleFullscreen = {
                BrowserBridge.toggleFullscreen()
                isFullscreen = !isFullscreen
            },
        )

        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            val isWideTvLayout = maxWidth >= 900.dp
            val tokenFontSize = when {
                maxWidth >= 1400.dp -> 60.sp
                maxWidth >= 1000.dp -> 48.sp
                else -> 38.sp
            }

            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                FlashingCallAlertBanner(
                    announcement = latestAnnouncement,
                    isFlashing = isFlashing,
                )

                if (isWideTvLayout) {
                    Row(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        NowServingGrid(
                            departments = activeDepts,
                            snapshot = snapshot,
                            nowEpochMs = nowEpochMs,
                            flashingTokenId = if (isFlashing) latestAnnouncement?.tokenId else null,
                            tokenFontSize = tokenFontSize,
                            modifier = Modifier.weight(0.58f).fillMaxHeight(),
                        )

                        AutoScrollingUpcomingPanel(
                            upcomingItems = upcomingItems,
                            autoScrollEnabled = autoScrollEnabled,
                            onToggleAutoScroll = { autoScrollEnabled = !autoScrollEnabled },
                            modifier = Modifier.weight(0.42f).fillMaxHeight(),
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        NowServingColumnCompact(
                            departments = activeDepts,
                            snapshot = snapshot,
                            nowEpochMs = nowEpochMs,
                            flashingTokenId = if (isFlashing) latestAnnouncement?.tokenId else null,
                            tokenFontSize = tokenFontSize,
                        )

                        AutoScrollingUpcomingPanel(
                            upcomingItems = upcomingItems,
                            autoScrollEnabled = autoScrollEnabled,
                            onToggleAutoScroll = { autoScrollEnabled = !autoScrollEnabled },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 340.dp, max = 520.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun NowServingGrid(
    departments: List<Department>,
    snapshot: QueueSnapshot,
    nowEpochMs: Long,
    flashingTokenId: String?,
    tokenFontSize: androidx.compose.ui.unit.TextUnit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "NOW SERVING",
            fontSize = 18.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.sp,
            color = MaterialTheme.colorScheme.onBackground,
        )

        if (departments.isEmpty()) {
            Text(
                text = "No active departments configured.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            return
        }

        val rows = departments.chunked(2)
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            rows.forEach { rowDepts ->
                Row(
                    modifier = Modifier.fillMaxWidth().heightIn(min = 165.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    rowDepts.forEach { dept ->
                        val called = EtaCalculator.currentlyCalledForDepartment(snapshot.tokens, dept.id)
                        val waitingCount = EtaCalculator.orderedWaitingForDepartment(snapshot.tokens, dept.id).size
                        NowServingDepartmentCard(
                            department = dept,
                            calledToken = called,
                            waitingCount = waitingCount,
                            nowEpochMs = nowEpochMs,
                            isHighlighted = called != null && called.id == flashingTokenId,
                            tokenFontSize = tokenFontSize,
                            modifier = Modifier.weight(1f).height(175.dp),
                        )
                    }
                    if (rowDepts.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun NowServingColumnCompact(
    departments: List<Department>,
    snapshot: QueueSnapshot,
    nowEpochMs: Long,
    flashingTokenId: String?,
    tokenFontSize: androidx.compose.ui.unit.TextUnit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "NOW SERVING",
            fontSize = 16.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.sp,
            color = MaterialTheme.colorScheme.onBackground,
        )
        departments.forEach { dept ->
            val called = EtaCalculator.currentlyCalledForDepartment(snapshot.tokens, dept.id)
            val waitingCount = EtaCalculator.orderedWaitingForDepartment(snapshot.tokens, dept.id).size
            NowServingDepartmentCard(
                department = dept,
                calledToken = called,
                waitingCount = waitingCount,
                nowEpochMs = nowEpochMs,
                isHighlighted = called != null && called.id == flashingTokenId,
                tokenFontSize = tokenFontSize,
                modifier = Modifier.fillMaxWidth().height(155.dp),
            )
        }
    }
}
