package com.team0.queuecare.ui.board

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColor
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.team0.queuecare.domain.BoardDisplayMode
import com.team0.queuecare.domain.CallAnnouncement
import com.team0.queuecare.domain.Department
import com.team0.queuecare.domain.Priority
import com.team0.queuecare.domain.Token
import com.team0.queuecare.i18n.LocalAppStrings
import com.team0.queuecare.platform.TimeFormatters
import com.team0.queuecare.theme.QueueCareTheme
import com.team0.queuecare.ui.components.PriorityBadge
import com.team0.queuecare.ui.components.QueueFilterChip
import com.team0.queuecare.ui.components.TokenCodeText
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun BoardHeaderBar(
    clockText: String,
    activeDeptCount: Int,
    totalWaitingCount: Int,
    simulationEnabled: Boolean,
    boardMode: BoardDisplayMode,
    selectedDepartmentLabel: String?,
    onSelectBoardMode: (BoardDisplayMode) -> Unit,
    ttsEnabledInSetup: Boolean,
    ttsSupported: Boolean,
    audioUnlocked: Boolean,
    hasLastAnnouncement: Boolean,
    isFullscreen: Boolean,
    fullscreenSupported: Boolean,
    onUnlockAudio: () -> Unit,
    onReplayAnnouncement: () -> Unit,
    onToggleFullscreen: () -> Unit,
) {
    val semantic = QueueCareTheme.semanticColors
    val strings = LocalAppStrings.current
    Surface(
        color = semantic.boardSurfaceElevated,
        tonalElevation = 2.dp,
        border = BorderStroke(1.dp, semantic.cardBorder),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val isWideBoardBar = maxWidth >= 880.dp

            val titleBlock: @Composable (Modifier) -> Unit = { titleMod ->
                Row(
                    modifier = titleMod,
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    LivePulseDot(
                        color = if (simulationEnabled) MaterialTheme.colorScheme.tertiary else semantic.called.border,
                    )
                    Column {
                        Text(
                            text = strings.boardHeaderTitle,
                            style = if (isWideBoardBar) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.5.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = buildString {
                                if (selectedDepartmentLabel != null) {
                                    append(selectedDepartmentLabel)
                                    append(" • ")
                                }
                                append(strings.boardHeaderSubtitle(activeDeptCount, totalWaitingCount))
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = semantic.subtleText,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }

            val clockPill: @Composable () -> Unit = {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                ) {
                    Text(
                        text = clockText,
                        modifier = Modifier.padding(horizontal = if (isWideBoardBar) 14.dp else 10.dp, vertical = 6.dp),
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = if (isWideBoardBar) 19.sp else 14.sp,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }

            val controlButtons: @Composable () -> Unit = {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // Mode Switcher: All Departments vs Department-Wise
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, semantic.cardBorder),
                    ) {
                        Row(
                            modifier = Modifier.padding(3.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            val modes = listOf(
                                BoardDisplayMode.ALL_DEPARTMENTS to strings.boardModeAllDepts,
                                BoardDisplayMode.DEPARTMENT_WISE to strings.boardModeDeptWise,
                            )
                            modes.forEach { (mode, label) ->
                                val selected = boardMode == mode
                                val pillBg by animateColorAsState(
                                    targetValue = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                    animationSpec = tween(160),
                                    label = "board_mode_bg_${mode.name}",
                                )
                                val pillFg by animateColorAsState(
                                    targetValue = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    animationSpec = tween(160),
                                    label = "board_mode_fg_${mode.name}",
                                )
                                Surface(
                                    onClick = { onSelectBoardMode(mode) },
                                    shape = RoundedCornerShape(999.dp),
                                    color = pillBg,
                                ) {
                                    Text(
                                        text = label,
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = pillFg,
                                    )
                                }
                            }
                        }
                    }

                    if (ttsSupported) {
                        if (ttsEnabledInSetup && !audioUnlocked) {
                            FilledTonalButton(
                                onClick = onUnlockAudio,
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = semantic.callAlertBannerBg,
                                    contentColor = semantic.callAlertBannerFg,
                                ),
                            ) {
                                Text(strings.tapEnableAudio, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        } else if (ttsEnabledInSetup && hasLastAnnouncement) {
                            OutlinedButton(onClick = onReplayAnnouncement) {
                                Text(strings.replayAudio, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }

                    if (fullscreenSupported) {
                        OutlinedButton(onClick = onToggleFullscreen) {
                            Text(
                                text = strings.tvFullscreen,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }

            if (isFullscreen || isWideBoardBar) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    titleBlock(if (isFullscreen) Modifier.weight(1f) else Modifier)
                    if (!isFullscreen) {
                        Spacer(modifier = Modifier.width(4.dp))
                        controlButtons()
                        Spacer(modifier = Modifier.weight(1f))
                    }
                    clockPill()
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        titleBlock(Modifier.weight(1f))
                        Spacer(modifier = Modifier.width(8.dp))
                        clockPill()
                    }
                    controlButtons()
                }
            }
        }
    }
}

@Composable
internal fun DepartmentSelectorBar(
    departments: List<Department>,
    selectedDepartmentId: String?,
    waitingCountByDept: Map<String, Int>,
    onSelectDepartment: (String) -> Unit,
) {
    val semantic = QueueCareTheme.semanticColors
    val strings = LocalAppStrings.current
    Surface(
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, semantic.cardBorder.copy(alpha = 0.6f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = strings.boardSelectDeptLabel,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = semantic.subtleText,
            )
            departments.forEach { dept ->
                val waiting = waitingCountByDept[dept.id] ?: 0
                val selected = dept.id == selectedDepartmentId
                QueueFilterChip(
                    selected = selected,
                    onClick = { onSelectDepartment(dept.id) },
                    label = "${strings.departmentName(dept)} ($waiting)",
                )
            }
        }
    }
}

@Composable
private fun LivePulseDot(color: Color) {
    val transition = rememberInfiniteTransition(label = "live_dot")
    val alpha by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(900),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "live_dot_alpha",
    )
    Box(
        modifier = Modifier
            .size(12.dp)
            .alpha(alpha)
            .clip(CircleShape)
            .background(color),
    )
}

@Composable
internal fun FlashingCallAlertBanner(
    announcement: CallAnnouncement?,
    isFlashing: Boolean,
) {
    val semantic = QueueCareTheme.semanticColors
    val strings = LocalAppStrings.current
    AnimatedVisibility(
        visible = isFlashing && announcement != null,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
    ) {
        if (announcement == null) return@AnimatedVisibility
        val isEmergency = announcement.priority == Priority.EMERGENCY
        val baseBg = if (isEmergency) semantic.emergency.container else semantic.callAlertBannerBg
        val altBg = if (isEmergency) semantic.emergency.border else MaterialTheme.colorScheme.primaryContainer
        val fgColor = if (isEmergency) semantic.emergency.content else semantic.callAlertBannerFg

        val transition = rememberInfiniteTransition(label = "call_flash")
        val animatedBg by transition.animateColor(
            initialValue = baseBg,
            targetValue = altBg,
            animationSpec = infiniteRepeatable(
                animation = tween(420),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "flash_bg",
        )

        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = animatedBg,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(3.dp, if (isEmergency) semantic.emergency.border else MaterialTheme.colorScheme.primary),
            shadowElevation = 6.dp,
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val isCompactBanner = maxWidth < 640.dp
                if (isCompactBanner) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Surface(
                                color = fgColor,
                                shape = RoundedCornerShape(8.dp),
                            ) {
                                Text(
                                    text = if (announcement.isRecall) strings.recallAlertBadge else strings.nowCallingBadge,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    color = animatedBg,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 12.sp,
                                    letterSpacing = 0.6.sp,
                                )
                            }
                            PriorityBadge(priority = announcement.priority)
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            TokenCodeText(
                                code = announcement.tokenCode,
                                fontSize = 30.sp,
                                color = fgColor,
                            )
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = strings.departmentName(announcement.departmentId, announcement.departmentName),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = fgColor,
                                )
                                Text(
                                    text = strings.proceedToCounter(strings.counterLabel(announcement.counterName)),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = fgColor.copy(alpha = 0.9f),
                                )
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            Surface(
                                color = fgColor,
                                shape = RoundedCornerShape(8.dp),
                            ) {
                                Text(
                                    text = if (announcement.isRecall) strings.recallAlertBadge else strings.nowCallingBadge,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    color = animatedBg,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.sp,
                                    letterSpacing = 0.8.sp,
                                )
                            }

                            TokenCodeText(
                                code = announcement.tokenCode,
                                fontSize = 44.sp,
                                color = fgColor,
                            )

                            PriorityBadge(priority = announcement.priority)
                        }

                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = strings.departmentName(announcement.departmentId, announcement.departmentName),
                                fontSize = 24.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = fgColor,
                            )
                            Text(
                                text = strings.proceedToCounter(strings.counterLabel(announcement.counterName)),
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = fgColor.copy(alpha = 0.9f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun NowServingDepartmentCard(
    department: Department,
    calledToken: Token?,
    waitingCount: Int,
    nowEpochMs: Long,
    isHighlighted: Boolean,
    tokenFontSize: TextUnit,
    modifier: Modifier = Modifier,
) {
    val semantic = QueueCareTheme.semanticColors
    val strings = LocalAppStrings.current
    val transition = rememberInfiniteTransition(label = "card_flash_${department.id}")
    val flashAlpha by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0.45f,
        animationSpec = infiniteRepeatable(
            animation = tween(450),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "card_flash_alpha",
    )

    val hasActiveToken = calledToken != null
    val borderColor = when {
        isHighlighted && calledToken?.priority == Priority.EMERGENCY -> semantic.emergency.border.copy(alpha = flashAlpha)
        isHighlighted -> semantic.called.border.copy(alpha = flashAlpha)
        hasActiveToken -> semantic.called.border
        else -> semantic.cardBorder
    }
    val borderWidth = if (isHighlighted) 4.dp else if (hasActiveToken) 2.dp else 1.dp
    val containerColor by animateColorAsState(
        targetValue = when {
            isHighlighted -> semantic.called.container
            hasActiveToken -> semantic.boardSurfaceElevated
            else -> semantic.boardSurfaceElevated.copy(alpha = 0.85f)
        },
        animationSpec = tween(220),
        label = "board_card_bg_${department.id}",
    )

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = containerColor,
        border = BorderStroke(borderWidth, borderColor),
        shadowElevation = if (hasActiveToken) 3.dp else 0.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(18.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.departmentName(department).uppercase(),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.5.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "$waitingCount ${strings.waitingShort} • ${strings.minPerPatientShort(department.avgConsultMinutes)}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = semantic.subtleText,
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Text(
                        text = strings.counterLabel(department.counterName).uppercase(),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            AnimatedContent(
                targetState = calledToken?.id,
                transitionSpec = {
                    (fadeIn(tween(220)) + scaleIn(initialScale = 0.94f, animationSpec = tween(220))) togetherWith
                        fadeOut(tween(140))
                },
                label = "board_token_display_${department.id}",
            ) { activeId ->
                val displayToken = if (activeId == calledToken?.id) calledToken else null
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        if (displayToken != null) {
                            TokenCodeText(
                                code = displayToken.code,
                                fontSize = tokenFontSize,
                                color = if (displayToken.priority == Priority.EMERGENCY) {
                                    semantic.emergency.content
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                            )
                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                PriorityBadge(priority = displayToken.priority)
                                val calledAt = displayToken.calledAtEpochMs ?: nowEpochMs
                                Text(
                                    text = "${strings.elapsedLabel} ${TimeFormatters.formatElapsedMinSec(calledAt, nowEpochMs)}",
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = semantic.subtleText,
                                )
                            }
                        } else {
                            Text(
                                text = "---",
                                fontFamily = FontFamily.Monospace,
                                fontSize = tokenFontSize,
                                fontWeight = FontWeight.Bold,
                                color = semantic.subtleText.copy(alpha = 0.5f),
                            )
                            Text(
                                text = if (waitingCount > 0) strings.readyForNext else strings.noQueue,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = semantic.subtleText,
                            )
                        }
                    }

                    if (displayToken != null && displayToken.patientLabel.isNotBlank()) {
                        Text(
                            text = displayToken.patientLabel,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun AutoScrollingUpcomingPanel(
    upcomingItems: List<BoardUpcomingItem>,
    emptyMessage: String,
    autoScrollEnabled: Boolean,
    showControls: Boolean = true,
    onToggleAutoScroll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = QueueCareTheme.semanticColors
    val strings = LocalAppStrings.current
    val listState = rememberLazyListState()

    LaunchedEffect(autoScrollEnabled, upcomingItems.size) {
        if (!autoScrollEnabled || upcomingItems.size <= 1) return@LaunchedEffect
        while (true) {
            delay(2200.milliseconds)
            if (listState.isScrollInProgress) continue
            val layoutInfo = listState.layoutInfo
            val lastVisibleIndex = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            val total = layoutInfo.totalItemsCount
            if (total <= 1) continue

            if (lastVisibleIndex < total - 1 || listState.canScrollForward) {
                val nextIndex = (listState.firstVisibleItemIndex + 1).coerceAtMost(total - 1)
                listState.animateScrollToItem(nextIndex)
            } else {
                delay(1800.milliseconds)
                listState.animateScrollToItem(0)
            }
        }
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = semantic.boardSurfaceElevated,
        border = BorderStroke(1.dp, semantic.cardBorder),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.upcomingQueueHeading,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.6.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = strings.upcomingQueueSub(upcomingItems.size),
                        fontSize = 13.sp,
                        color = semantic.subtleText,
                    )
                }

                if (showControls) {
                    Spacer(modifier = Modifier.width(8.dp))
                    QueueFilterChip(
                        selected = autoScrollEnabled,
                        onClick = onToggleAutoScroll,
                        label = if (autoScrollEnabled) strings.autoScrollOn else strings.autoScrollPaused,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            HorizontalDivider(color = semantic.cardBorder)

            if (upcomingItems.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = emptyMessage,
                        color = semantic.subtleText,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium,
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(
                        items = upcomingItems,
                        key = { it.token.id },
                    ) { item ->
                        UpcomingTokenRow(
                            item = item,
                            modifier = Modifier.animateItem(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun UpcomingTokenRow(
    item: BoardUpcomingItem,
    modifier: Modifier = Modifier,
) {
    val semantic = QueueCareTheme.semanticColors
    val strings = LocalAppStrings.current
    val token = item.token
    val isEmergency = token.priority == Priority.EMERGENCY
    val rowBg = if (isEmergency) {
        semantic.emergency.container.copy(alpha = 0.45f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    }
    val rowBorder = if (isEmergency) semantic.emergency.border else semantic.cardBorder

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = rowBg,
        border = BorderStroke(if (isEmergency) 2.dp else 1.dp, rowBorder),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.weight(1f),
            ) {
                TokenCodeText(
                    code = token.code,
                    fontSize = 26.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Column {
                    Text(
                        text = "${strings.departmentName(item.departmentId, item.departmentName)} • ${strings.counterLabel(item.counterName)}",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        PriorityBadge(priority = token.priority, compact = true)
                        if (token.patientLabel.isNotBlank()) {
                            Text(
                                text = token.patientLabel,
                                fontSize = 13.sp,
                                color = semantic.subtleText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(horizontalAlignment = Alignment.End) {
                val eta = token.estimatedWaitMinutes
                Text(
                    text = when (eta) {
                        null -> "--"
                        0 -> strings.nextBadge
                        else -> "~${eta}m"
                    },
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (eta == 0) semantic.called.content else MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = strings.posPrefix(token.queuePosition ?: 0),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = semantic.subtleText,
                )
            }
        }
    }
}

@Composable
internal fun DepartmentMetricStrip(
    waitingCount: Int,
    avgConsultMinutes: Int,
    skippedCount: Int,
    doneCount: Int,
    modifier: Modifier = Modifier,
) {
    val semantic = QueueCareTheme.semanticColors
    val strings = LocalAppStrings.current
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val isCompactGrid = maxWidth < 520.dp
        if (isCompactGrid) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    BoardStatTile(
                        label = strings.deptStatsWaiting,
                        value = waitingCount.toString(),
                        accentColor = semantic.waiting.content,
                        containerColor = semantic.waiting.container.copy(alpha = 0.55f),
                        borderColor = semantic.waiting.border,
                        modifier = Modifier.weight(1f),
                    )
                    BoardStatTile(
                        label = strings.deptStatsConsult,
                        value = "${avgConsultMinutes}m",
                        accentColor = MaterialTheme.colorScheme.primary,
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                        borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    BoardStatTile(
                        label = strings.deptStatsSkipped,
                        value = skippedCount.toString(),
                        accentColor = semantic.skipped.content,
                        containerColor = semantic.skipped.container.copy(alpha = 0.5f),
                        borderColor = semantic.skipped.border,
                        modifier = Modifier.weight(1f),
                    )
                    BoardStatTile(
                        label = strings.deptStatsServed,
                        value = doneCount.toString(),
                        accentColor = semantic.done.content,
                        containerColor = semantic.done.container.copy(alpha = 0.6f),
                        borderColor = semantic.done.border,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                BoardStatTile(
                    label = strings.deptStatsWaiting,
                    value = waitingCount.toString(),
                    accentColor = semantic.waiting.content,
                    containerColor = semantic.waiting.container.copy(alpha = 0.55f),
                    borderColor = semantic.waiting.border,
                    modifier = Modifier.weight(1f),
                )
                BoardStatTile(
                    label = strings.deptStatsConsult,
                    value = "${avgConsultMinutes}m",
                    accentColor = MaterialTheme.colorScheme.primary,
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                    modifier = Modifier.weight(1f),
                )
                BoardStatTile(
                    label = strings.deptStatsSkipped,
                    value = skippedCount.toString(),
                    accentColor = semantic.skipped.content,
                    containerColor = semantic.skipped.container.copy(alpha = 0.5f),
                    borderColor = semantic.skipped.border,
                    modifier = Modifier.weight(1f),
                )
                BoardStatTile(
                    label = strings.deptStatsServed,
                    value = doneCount.toString(),
                    accentColor = semantic.done.content,
                    containerColor = semantic.done.container.copy(alpha = 0.6f),
                    borderColor = semantic.done.border,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun BoardStatTile(
    label: String,
    value: String,
    accentColor: Color,
    containerColor: Color,
    borderColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.6.sp,
                color = accentColor.copy(alpha = 0.85f),
            )
            Text(
                text = value,
                fontSize = 24.sp,
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.ExtraBold,
                color = accentColor,
            )
        }
    }
}
