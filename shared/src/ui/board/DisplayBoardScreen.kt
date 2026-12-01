package com.team0.queuecare.ui.board

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.team0.queuecare.domain.AppPreferences
import com.team0.queuecare.domain.BoardDisplayMode
import com.team0.queuecare.domain.Department
import com.team0.queuecare.domain.EtaCalculator
import com.team0.queuecare.domain.QueueSnapshot
import com.team0.queuecare.domain.TokenStatus
import com.team0.queuecare.i18n.LocalAppStrings
import com.team0.queuecare.i18n.SpeechLocalizer
import com.team0.queuecare.platform.BrowserBridge
import com.team0.queuecare.ui.components.HospitalFooter
import kotlinx.coroutines.delay

@Composable
fun DisplayBoardScreen(
    snapshot: QueueSnapshot,
    nowEpochMs: Long,
    preferences: AppPreferences,
    isFullscreen: Boolean = BrowserBridge.isFullscreen(),
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val speechSupported = remember { BrowserBridge.isSpeechSupported() }
    val fullscreenSupported = remember { BrowserBridge.isFullscreenSupported() }

    var audioUnlocked by remember { mutableStateOf(false) }
    var autoScrollEnabled by remember { mutableStateOf(true) }
    var boardMode by rememberSaveable { mutableStateOf(BoardDisplayMode.ALL_DEPARTMENTS) }
    var selectedDeptId by rememberSaveable { mutableStateOf<String?>(null) }

    val activeDepts = remember(snapshot.departments) {
        snapshot.departments.filter { it.isActive }
    }
    val resolvedDept = remember(activeDepts, selectedDeptId) {
        activeDepts.firstOrNull { it.id == selectedDeptId } ?: activeDepts.firstOrNull()
    }

    val latestAnnouncement = snapshot.latestAnnouncement
    var lastProcessedEventId by remember { mutableStateOf(latestAnnouncement?.eventId) }
    var flashTriggerCount by remember {
        val recent = latestAnnouncement != null && (nowEpochMs - latestAnnouncement.triggeredAtEpochMs) in 0L..6000L
        mutableStateOf(if (recent) 1 else 0)
    }
    var isFlashing by remember { mutableStateOf(flashTriggerCount > 0) }

    LaunchedEffect(latestAnnouncement?.eventId) {
        val ann = latestAnnouncement ?: return@LaunchedEffect
        if (ann.eventId == lastProcessedEventId) return@LaunchedEffect
        lastProcessedEventId = ann.eventId

        isFlashing = true
        flashTriggerCount++
        if (preferences.ttsEnabled && speechSupported) {
            BrowserBridge.speakText(
                text = BoardAnnouncementHelper.formatTtsAnnouncement(ann, preferences.language),
                langTag = preferences.language.localeTag,
            )
        }
    }

    LaunchedEffect(preferences.ttsEnabled) {
        if (!preferences.ttsEnabled) {
            BrowserBridge.stopSpeech()
        }
    }

    LaunchedEffect(flashTriggerCount) {
        if (flashTriggerCount > 0 && isFlashing) {
            delay(5500L)
            isFlashing = false
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            BrowserBridge.stopSpeech()
        }
    }

    val upcomingAll = remember(snapshot.departments, snapshot.tokens) {
        BoardAnnouncementHelper.upcomingQueueItems(snapshot.departments, snapshot.tokens)
    }
    val waitingCountByDept = remember(activeDepts, snapshot.tokens) {
        activeDepts.associate { dept ->
            dept.id to EtaCalculator.orderedWaitingForDepartment(snapshot.tokens, dept.id).size
        }
    }
    val totalWaiting = remember(snapshot.tokens) {
        snapshot.tokens.count { it.status == TokenStatus.WAITING }
    }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val viewportHeight = maxHeight
        val isWideTvLayout = maxWidth >= 900.dp

        val boardCore: @Composable (Modifier) -> Unit = { coreModifier ->
            Column(modifier = coreModifier) {
                BoardHeaderBar(
                    clockText = BrowserBridge.formatClockTime(nowEpochMs),
                    activeDeptCount = activeDepts.size,
                    totalWaitingCount = totalWaiting,
                    simulationEnabled = snapshot.simulationEnabled,
                    boardMode = boardMode,
                    selectedDepartmentLabel = if (boardMode == BoardDisplayMode.DEPARTMENT_WISE) {
                        resolvedDept?.let { strings.departmentName(it) }
                    } else {
                        null
                    },
                    onSelectBoardMode = { boardMode = it },
                    ttsEnabledInSetup = preferences.ttsEnabled,
                    ttsSupported = speechSupported,
                    audioUnlocked = audioUnlocked,
                    hasLastAnnouncement = latestAnnouncement != null,
                    isFullscreen = isFullscreen,
                    fullscreenSupported = fullscreenSupported,
                    onUnlockAudio = {
                        audioUnlocked = true
                        val spoken = latestAnnouncement?.let {
                            BoardAnnouncementHelper.formatTtsAnnouncement(it, preferences.language)
                        } ?: SpeechLocalizer.sampleTestSpeech(preferences.language)
                        BrowserBridge.speakText(spoken, langTag = preferences.language.localeTag)
                    },
                    onReplayAnnouncement = {
                        if (latestAnnouncement != null) {
                            audioUnlocked = true
                            isFlashing = true
                            flashTriggerCount++
                            BrowserBridge.speakText(
                                text = BoardAnnouncementHelper.formatTtsAnnouncement(latestAnnouncement, preferences.language),
                                langTag = preferences.language.localeTag,
                            )
                        }
                    },
                    onToggleFullscreen = {
                        BrowserBridge.toggleFullscreen()
                    },
                )

                AnimatedVisibility(
                    visible = !isFullscreen && boardMode == BoardDisplayMode.DEPARTMENT_WISE && activeDepts.isNotEmpty(),
                    enter = fadeIn(tween(180)) + expandVertically(),
                    exit = fadeOut(tween(140)) + shrinkVertically(),
                ) {
                    DepartmentSelectorBar(
                        departments = activeDepts,
                        selectedDepartmentId = resolvedDept?.id,
                        waitingCountByDept = waitingCountByDept,
                        onSelectDepartment = { selectedDeptId = it },
                    )
                }

                BoxWithConstraints(
                    modifier = Modifier
                        .let { if (isWideTvLayout) it.weight(1f) else it }
                        .fillMaxWidth()
                        .padding(16.dp),
                ) {
                    val boardMaxWidth = maxWidth
                    val tokenFontSize = when {
                        boardMaxWidth >= 1400.dp -> 60.sp
                        boardMaxWidth >= 1000.dp -> 48.sp
                        else -> 38.sp
                    }

                    Column(
                        modifier = if (isWideTvLayout) Modifier.fillMaxSize() else Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        val bannerAnnouncement = if (boardMode == BoardDisplayMode.DEPARTMENT_WISE && resolvedDept != null) {
                            latestAnnouncement?.takeIf { it.departmentId == resolvedDept.id }
                        } else {
                            latestAnnouncement
                        }

                        FlashingCallAlertBanner(
                            announcement = bannerAnnouncement,
                            isFlashing = isFlashing,
                        )

                        AnimatedContent(
                            targetState = boardMode,
                            modifier = if (isWideTvLayout) Modifier.weight(1f).fillMaxWidth() else Modifier.fillMaxWidth(),
                            transitionSpec = {
                                fadeIn(tween(180)) togetherWith fadeOut(tween(120))
                            },
                            label = "board_mode_transition",
                        ) { mode ->
                            when (mode) {
                            BoardDisplayMode.ALL_DEPARTMENTS -> {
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
                                            upcomingItems = upcomingAll,
                                            emptyMessage = strings.noPatientsWaitingBoard,
                                            autoScrollEnabled = autoScrollEnabled,
                                            showControls = !isFullscreen,
                                            onToggleAutoScroll = { autoScrollEnabled = !autoScrollEnabled },
                                            modifier = Modifier.weight(0.42f).fillMaxHeight(),
                                        )
                                    }
                                } else {
                                    NowServingColumnCompact(
                                        departments = activeDepts,
                                        snapshot = snapshot,
                                        nowEpochMs = nowEpochMs,
                                        flashingTokenId = if (isFlashing) latestAnnouncement?.tokenId else null,
                                        tokenFontSize = tokenFontSize,
                                    )

                                    AutoScrollingUpcomingPanel(
                                        upcomingItems = upcomingAll,
                                        emptyMessage = strings.noPatientsWaitingBoard,
                                        autoScrollEnabled = autoScrollEnabled,
                                        showControls = !isFullscreen,
                                        onToggleAutoScroll = { autoScrollEnabled = !autoScrollEnabled },
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 340.dp, max = 520.dp),
                                    )
                                }
                            }

                            BoardDisplayMode.DEPARTMENT_WISE -> {
                                if (resolvedDept == null) {
                                    Box(
                                        modifier = Modifier.fillMaxWidth().heightIn(min = 240.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = strings.noActiveDepartmentsPatient,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                } else {
                                    val deptWaiting = remember(snapshot.departments, snapshot.tokens, resolvedDept.id) {
                                        BoardAnnouncementHelper.upcomingQueueItems(
                                            departments = snapshot.departments,
                                            tokens = snapshot.tokens,
                                            departmentIdFilter = resolvedDept.id,
                                        )
                                    }
                                    val deptCalled = remember(snapshot.tokens, resolvedDept.id) {
                                        EtaCalculator.currentlyCalledForDepartment(snapshot.tokens, resolvedDept.id)
                                    }
                                    val deptSkippedCount = remember(snapshot.tokens, resolvedDept.id) {
                                        EtaCalculator.skippedForDepartment(snapshot.tokens, resolvedDept.id).size
                                    }
                                    val deptDoneCount = remember(snapshot.tokens, resolvedDept.id) {
                                        snapshot.tokens.count { it.departmentId == resolvedDept.id && it.status == TokenStatus.DONE }
                                    }

                                    val heroFontSize = when {
                                        boardMaxWidth >= 1400.dp -> 76.sp
                                        boardMaxWidth >= 1000.dp -> 64.sp
                                        else -> 48.sp
                                    }

                                    if (isWideTvLayout) {
                                        Row(
                                            modifier = Modifier.weight(1f).fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                                        ) {
                                            Column(
                                                modifier = Modifier.weight(0.48f).fillMaxHeight(),
                                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                            ) {
                                                Text(
                                                    text = strings.nowServingHeading,
                                                    fontSize = 18.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    letterSpacing = 0.8.sp,
                                                    color = MaterialTheme.colorScheme.onBackground,
                                                )
                                                NowServingDepartmentCard(
                                                    department = resolvedDept,
                                                    calledToken = deptCalled,
                                                    waitingCount = deptWaiting.size,
                                                    nowEpochMs = nowEpochMs,
                                                    isHighlighted = isFlashing && deptCalled != null && deptCalled.id == latestAnnouncement?.tokenId,
                                                    tokenFontSize = heroFontSize,
                                                    modifier = Modifier.weight(1f).fillMaxWidth(),
                                                )
                                                DepartmentMetricStrip(
                                                    waitingCount = deptWaiting.size,
                                                    avgConsultMinutes = resolvedDept.avgConsultMinutes,
                                                    skippedCount = deptSkippedCount,
                                                    doneCount = deptDoneCount,
                                                )
                                            }

                                            AutoScrollingUpcomingPanel(
                                                upcomingItems = deptWaiting,
                                                emptyMessage = strings.noPatientsInDeptBoard,
                                                autoScrollEnabled = autoScrollEnabled,
                                                showControls = !isFullscreen,
                                                onToggleAutoScroll = { autoScrollEnabled = !autoScrollEnabled },
                                                modifier = Modifier.weight(0.52f).fillMaxHeight(),
                                            )
                                        }
                                    } else {
                                        NowServingDepartmentCard(
                                            department = resolvedDept,
                                            calledToken = deptCalled,
                                            waitingCount = deptWaiting.size,
                                            nowEpochMs = nowEpochMs,
                                            isHighlighted = isFlashing && deptCalled != null && deptCalled.id == latestAnnouncement?.tokenId,
                                            tokenFontSize = heroFontSize,
                                            modifier = Modifier.fillMaxWidth().heightIn(min = 190.dp),
                                        )
                                        DepartmentMetricStrip(
                                            waitingCount = deptWaiting.size,
                                            avgConsultMinutes = resolvedDept.avgConsultMinutes,
                                            skippedCount = deptSkippedCount,
                                            doneCount = deptDoneCount,
                                        )
                                        AutoScrollingUpcomingPanel(
                                            upcomingItems = deptWaiting,
                                            emptyMessage = strings.noPatientsInDeptBoard,
                                            autoScrollEnabled = autoScrollEnabled,
                                            showControls = !isFullscreen,
                                            onToggleAutoScroll = { autoScrollEnabled = !autoScrollEnabled },
                                            modifier = Modifier.fillMaxWidth().heightIn(min = 340.dp, max = 520.dp),
                                        )
                                    }
                                }
                            }
                        }
                        }
                    }
                }
            }
        }

        if (isFullscreen) {
            boardCore(Modifier.fillMaxSize())
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = viewportHeight),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                boardCore(
                    if (isWideTvLayout) {
                        Modifier.fillMaxWidth().height(viewportHeight)
                    } else {
                        Modifier.fillMaxWidth()
                    },
                )
                HospitalFooter()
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
    tokenFontSize: TextUnit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = strings.nowServingHeading,
            fontSize = 18.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.8.sp,
            color = MaterialTheme.colorScheme.onBackground,
        )

        if (departments.isEmpty()) {
            Text(
                text = strings.noActiveDepartmentsPatient,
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
                    modifier = Modifier.fillMaxWidth().heightIn(min = 192.dp),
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
                            modifier = Modifier.weight(1f).heightIn(min = 192.dp),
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
    tokenFontSize: TextUnit,
) {
    val strings = LocalAppStrings.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = strings.nowServingHeading,
            fontSize = 16.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.8.sp,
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
                modifier = Modifier.fillMaxWidth().heightIn(min = 168.dp),
            )
        }
    }
}
