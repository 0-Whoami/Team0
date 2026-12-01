package com.team0.queuecare.ui.board

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColor
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material3.FilterChip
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
import com.team0.queuecare.domain.BoardThemeMode
import com.team0.queuecare.domain.CallAnnouncement
import com.team0.queuecare.domain.Department
import com.team0.queuecare.domain.Priority
import com.team0.queuecare.domain.Token
import com.team0.queuecare.platform.TimeFormatters
import com.team0.queuecare.theme.QueueCareTheme
import com.team0.queuecare.ui.components.PriorityBadge
import com.team0.queuecare.ui.components.TokenCodeText
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

@Composable
internal fun BoardHeaderBar(
    clockText: String,
    activeDeptCount: Int,
    totalWaitingCount: Int,
    simulationEnabled: Boolean,
    themeMode: BoardThemeMode,
    ttsEnabled: Boolean,
    ttsSupported: Boolean,
    audioUnlocked: Boolean,
    hasLastAnnouncement: Boolean,
    isFullscreen: Boolean,
    fullscreenSupported: Boolean,
    onSelectTheme: (BoardThemeMode) -> Unit,
    onToggleTts: () -> Unit,
    onReplayAnnouncement: () -> Unit,
    onToggleFullscreen: () -> Unit,
) {
    val semantic = QueueCareTheme.semanticColors
    Surface(
        color = semantic.boardSurfaceElevated,
        tonalElevation = 2.dp,
        border = BorderStroke(1.dp, semantic.cardBorder),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Live pulse indicator + Title
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                LivePulseDot(
                    color = if (simulationEnabled) MaterialTheme.colorScheme.tertiary else semantic.called.border,
                )
                Column {
                    Text(
                        text = "GOVT. HOSPITAL OPD — LIVE TOKEN BOARD",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.8.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "$activeDeptCount Active OPDs • $totalWaitingCount Patients Waiting",
                        style = MaterialTheme.typography.bodySmall,
                        color = semantic.subtleText,
                        fontWeight = FontWeight.Medium,
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            // Theme preset pills
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                BoardThemeMode.entries.forEach { mode ->
                    FilterChip(
                        selected = themeMode == mode,
                        onClick = { onSelectTheme(mode) },
                        label = {
                            Text(
                                text = mode.label,
                                fontSize = 12.sp,
                                fontWeight = if (themeMode == mode) FontWeight.Bold else FontWeight.Medium,
                            )
                        },
                    )
                }
            }

            // TTS controls
            if (ttsSupported) {
                FilledTonalButton(
                    onClick = onToggleTts,
                    colors = if (ttsEnabled && audioUnlocked) {
                        ButtonDefaults.filledTonalButtonColors(
                            containerColor = semantic.called.container,
                            contentColor = semantic.called.content,
                        )
                    } else if (ttsEnabled) {
                        ButtonDefaults.filledTonalButtonColors(
                            containerColor = semantic.callAlertBannerBg,
                            contentColor = semantic.callAlertBannerFg,
                        )
                    } else {
                        ButtonDefaults.filledTonalButtonColors()
                    },
                ) {
                    val label = when {
                        !ttsEnabled -> "Voice: OFF"
                        !audioUnlocked -> "Enable Voice Audio"
                        else -> "Voice: ON"
                    }
                    Text(label, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }

                if (hasLastAnnouncement) {
                    OutlinedButton(onClick = onReplayAnnouncement) {
                        Text("Announce Again", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            if (fullscreenSupported) {
                OutlinedButton(onClick = onToggleFullscreen) {
                    Text(
                        text = if (isFullscreen) "Exit Fullscreen" else "TV Fullscreen",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            Spacer(modifier = Modifier.weight(1f, fill = false))

            // Large tabular digital clock for 10ft visibility
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
            ) {
                Text(
                    text = clockText,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 20.sp,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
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
                            text = if (announcement.isRecall) "RECALL ALERT" else "NOW CALLING",
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            color = animatedBg,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp,
                            letterSpacing = 1.sp,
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
                        text = announcement.departmentName,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = fgColor,
                    )
                    Text(
                        text = "PROCEED TO ${announcement.counterName.uppercase()}",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = fgColor.copy(alpha = 0.9f),
                    )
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
    val containerColor = when {
        isHighlighted -> semantic.called.container
        hasActiveToken -> semantic.boardSurfaceElevated
        else -> semantic.boardSurfaceElevated.copy(alpha = 0.85f)
    }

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
            // Top Row: Department Name + Counter Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = department.name.uppercase(),
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.6.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "$waitingCount waiting • ~${department.avgConsultMinutes}m/patient",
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
                        text = department.counterName.uppercase(),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Center: Oversized 10-ft readable Token Number
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                if (calledToken != null) {
                    TokenCodeText(
                        code = calledToken.code,
                        fontSize = tokenFontSize,
                        color = if (calledToken.priority == Priority.EMERGENCY) {
                            semantic.emergency.content
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                    )
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        PriorityBadge(priority = calledToken.priority)
                        val calledAt = calledToken.calledAtEpochMs ?: nowEpochMs
                        Text(
                            text = "Elapsed ${TimeFormatters.formatElapsedMinSec(calledAt, nowEpochMs)}",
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
                        text = if (waitingCount > 0) "READY FOR NEXT" else "NO QUEUE",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = semantic.subtleText,
                    )
                }
            }

            // Bottom subtle patient label if present
            if (calledToken != null && calledToken.patientLabel.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = calledToken.patientLabel,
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

@Composable
internal fun AutoScrollingUpcomingPanel(
    upcomingItems: List<BoardUpcomingItem>,
    autoScrollEnabled: Boolean,
    onToggleAutoScroll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = QueueCareTheme.semanticColors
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
                Column {
                    Text(
                        text = "UPCOMING QUEUE",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.8.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "${upcomingItems.size} waiting • sorted by priority & ETA",
                        fontSize = 13.sp,
                        color = semantic.subtleText,
                    )
                }

                FilterChip(
                    selected = autoScrollEnabled,
                    onClick = onToggleAutoScroll,
                    label = {
                        Text(
                            text = if (autoScrollEnabled) "Auto-Scroll: ON" else "Auto-Scroll: PAUSED",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    },
                )
            }

            HorizontalDivider(color = semantic.cardBorder)

            if (upcomingItems.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "No patients currently waiting.\nUse Patient View or Seed Crowd to add tokens.",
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
                        UpcomingTokenRow(item = item)
                    }
                }
            }
        }
    }
}

@Composable
private fun UpcomingTokenRow(item: BoardUpcomingItem) {
    val semantic = QueueCareTheme.semanticColors
    val token = item.token
    val isEmergency = token.priority == Priority.EMERGENCY
    val rowBg = if (isEmergency) semantic.emergency.container.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
    val rowBorder = if (isEmergency) semantic.emergency.border else semantic.cardBorder

    Surface(
        modifier = Modifier.fillMaxWidth(),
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
                        text = "${item.departmentName} • ${item.counterName}",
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
                        0 -> "NEXT"
                        else -> "~${eta}m"
                    },
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (eta == 0) semantic.called.content else MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = "Pos #${token.queuePosition ?: "-"}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = semantic.subtleText,
                )
            }
        }
    }
}
