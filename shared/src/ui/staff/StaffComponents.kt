package com.team0.queuecare.ui.staff

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.team0.queuecare.domain.BoardThemeMode
import com.team0.queuecare.domain.Department
import com.team0.queuecare.domain.EtaCalculator
import com.team0.queuecare.domain.Priority
import com.team0.queuecare.domain.Token
import com.team0.queuecare.domain.TokenStatus
import com.team0.queuecare.i18n.LocalAppStrings
import com.team0.queuecare.platform.BrowserBridge
import com.team0.queuecare.platform.TimeFormatters
import com.team0.queuecare.theme.QueueCareTheme
import com.team0.queuecare.ui.components.PillBadge
import com.team0.queuecare.ui.components.PriorityBadge
import com.team0.queuecare.ui.components.StatusBadge
import com.team0.queuecare.ui.components.ThemeDropdownSelector
import com.team0.queuecare.ui.components.TokenCodeText

enum class SecondaryQueueTab {
    SKIPPED,
    DONE,
}

@Composable
fun DepartmentRail(
    departments: List<Department>,
    tokens: List<Token>,
    selectedDepartmentId: String,
    onSelectDepartment: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val totalWaiting = tokens.count { it.status == TokenStatus.WAITING }
    val totalDone = tokens.count { it.status == TokenStatus.DONE }
    val activeCounters = departments.count { it.isActive }
    val semantic = QueueCareTheme.semanticColors
    val strings = LocalAppStrings.current

    Surface(
        modifier = modifier.fillMaxHeight(),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        border = BorderStroke(1.dp, semantic.cardBorder.copy(alpha = 0.7f)),
        shape = RoundedCornerShape(14.dp),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = strings.staffOpdDepartments,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.8.sp,
                    color = MaterialTheme.colorScheme.primary,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    MiniStatChip(
                        label = strings.staffActiveLabel,
                        value = "$activeCounters/${departments.size}",
                        modifier = Modifier.weight(1f),
                    )
                    MiniStatChip(
                        label = strings.staffWaitingLabel,
                        value = "$totalWaiting",
                        modifier = Modifier.weight(1f),
                    )
                    MiniStatChip(
                        label = strings.staffServedLabel,
                        value = "$totalDone",
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            HorizontalDivider(color = semantic.cardBorder.copy(alpha = 0.6f))

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(departments.size) { index ->
                    val dept = departments[index]
                    val called = EtaCalculator.currentlyCalledForDepartment(tokens, dept.id)
                    val waitingCount = EtaCalculator.orderedWaitingForDepartment(tokens, dept.id).size
                    val skippedCount = EtaCalculator.skippedForDepartment(tokens, dept.id).size
                    val isSelected = dept.id == selectedDepartmentId

                    DepartmentRailItem(
                        index = index,
                        department = dept,
                        calledToken = called,
                        waitingCount = waitingCount,
                        skippedCount = skippedCount,
                        isSelected = isSelected,
                        onClick = { onSelectDepartment(dept.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniStatChip(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, QueueCareTheme.semanticColors.cardBorder.copy(alpha = 0.6f)),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = QueueCareTheme.semanticColors.subtleText,
            )
        }
    }
}

@Composable
private fun DepartmentRailItem(
    index: Int,
    department: Department,
    calledToken: Token?,
    waitingCount: Int,
    skippedCount: Int,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val semantic = QueueCareTheme.semanticColors
    val strings = LocalAppStrings.current
    val containerColor by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        animationSpec = tween(160),
        label = "rail_item_bg_${department.id}",
    )
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.primary
        } else {
            semantic.cardBorder.copy(alpha = 0.7f)
        },
        animationSpec = tween(160),
        label = "rail_item_border_${department.id}",
    )

    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = BorderStroke(if (isSelected) 2.dp else 1.dp, borderColor),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (index < 9) {
                    KeycapBadge(
                        text = "${index + 1}",
                        highlighted = isSelected,
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.departmentName(department),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "${strings.counterLabel(department.counterName)} · ${strings.minPerPatientShort(department.avgConsultMinutes)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = semantic.subtleText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (!department.isActive) {
                    PillBadge(
                        text = strings.staffPausedBadge,
                        colors = semantic.skipped,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                if (calledToken != null) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = semantic.called.container,
                        border = BorderStroke(1.dp, semantic.called.border),
                    ) {
                        Text(
                            text = "${strings.atCounterPos.uppercase()} ${calledToken.code}",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.sp,
                            color = semantic.called.content,
                        )
                    }
                } else {
                    Text(
                        text = strings.staffCounterIdle,
                        style = MaterialTheme.typography.labelSmall,
                        color = semantic.subtleText,
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (skippedCount > 0) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = semantic.skipped.container,
                        ) {
                            Text(
                                text = "$skippedCount",
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = semantic.skipped.content,
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (waitingCount > 0) semantic.waiting.container else MaterialTheme.colorScheme.surfaceVariant,
                    ) {
                        Text(
                            text = "$waitingCount ${strings.waitingShort}",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (waitingCount > 0) semantic.waiting.content else semantic.subtleText,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DepartmentCompactStrip(
    departments: List<Department>,
    tokens: List<Token>,
    selectedDepartmentId: String,
    onSelectDepartment: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = QueueCareTheme.semanticColors
    val strings = LocalAppStrings.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        departments.forEachIndexed { index, dept ->
            val waitingCount = EtaCalculator.orderedWaitingForDepartment(tokens, dept.id).size
            val called = EtaCalculator.currentlyCalledForDepartment(tokens, dept.id)
            val isSelected = dept.id == selectedDepartmentId
            val stripBg by animateColorAsState(
                targetValue = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                animationSpec = tween(160),
                label = "compact_strip_bg_${dept.id}",
            )
            val stripBorder by animateColorAsState(
                targetValue = if (isSelected) MaterialTheme.colorScheme.primary else semantic.cardBorder,
                animationSpec = tween(160),
                label = "compact_strip_border_${dept.id}",
            )
            Surface(
                onClick = { onSelectDepartment(dept.id) },
                shape = RoundedCornerShape(10.dp),
                color = stripBg,
                border = BorderStroke(
                    width = if (isSelected) 2.dp else 1.dp,
                    color = stripBorder,
                ),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (index < 9) {
                        KeycapBadge(text = "${index + 1}", highlighted = isSelected)
                    }
                    Column {
                        Text(
                            text = strings.departmentName(dept),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "${called?.code ?: strings.staffCounterIdle} · $waitingCount ${strings.waitingShort}",
                            style = MaterialTheme.typography.labelSmall,
                            color = semantic.subtleText,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WorkspaceHeader(
    department: Department,
    nowEpochMs: Long,
    themeMode: BoardThemeMode,
    onSelectTheme: (BoardThemeMode) -> Unit,
    canClearQueue: Boolean,
    onOpenQuickIssue: () -> Unit,
    onRequestClearQueue: () -> Unit,
    onOpenShortcuts: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = QueueCareTheme.semanticColors
    val strings = LocalAppStrings.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, semantic.cardBorder.copy(alpha = 0.7f)),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val isWideHeader = maxWidth >= 640.dp
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = if (isWideHeader) 16.dp else 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                val titleBlock: @Composable (Modifier) -> Unit = { titleMod ->
                    Column(modifier = titleMod) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = strings.departmentName(department),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                            ) {
                                Text(
                                    text = department.codePrefix,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                            if (!department.isActive) {
                                PillBadge(text = strings.staffPausedBadge, colors = semantic.skipped)
                            }
                        }
                        Text(
                            text = "${strings.counterLabel(department.counterName)} · ${strings.minPerPatientShort(department.avgConsultMinutes)} · ${BrowserBridge.formatClockTime(nowEpochMs)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = semantic.subtleText,
                        )
                    }
                }

                val actionButtons: @Composable () -> Unit = {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(onClick = onOpenQuickIssue) {
                            Text(strings.staffWalkInEmergencyBtn)
                        }

                        OutlinedButton(
                            onClick = onRequestClearQueue,
                            enabled = canClearQueue,
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error,
                            ),
                        ) {
                            Text(strings.staffClearQueueBtn)
                        }

                        FilledTonalButton(onClick = onOpenShortcuts) {
                            KeycapBadge(text = "?", highlighted = false)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.staffShortcutsBtn)
                        }
                    }
                }

                if (isWideHeader) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        titleBlock(Modifier.weight(1f))
                        actionButtons()
                    }
                } else {
                    titleBlock(Modifier.fillMaxWidth())
                    actionButtons()
                }

                // Staff-only Theme Dropdown Selector
                ThemeDropdownSelector(
                    selectedTheme = themeMode,
                    onSelectTheme = onSelectTheme,
                    label = strings.staffThemeLabel,
                    compact = true,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NowServingCard(
    department: Department,
    calledToken: Token?,
    nextWaitingToken: Token?,
    nowEpochMs: Long,
    onCallNext: () -> Unit,
    onMarkDone: (String) -> Unit,
    onRecall: (String) -> Unit,
    onRequestSkip: (Token) -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = QueueCareTheme.semanticColors
    val strings = LocalAppStrings.current
    val isServing = calledToken != null
    val cardBorder by animateColorAsState(
        targetValue = if (isServing) semantic.called.border else semantic.cardBorder,
        animationSpec = tween(200),
        label = "staff_now_serving_border",
    )
    val cardBg by animateColorAsState(
        targetValue = if (isServing) semantic.called.container.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surface,
        animationSpec = tween(200),
        label = "staff_now_serving_bg",
    )

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = BorderStroke(if (isServing) 2.dp else 1.dp, cardBorder),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val isCompactCard = maxWidth < 460.dp
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(animationSpec = tween(200))
                    .padding(if (isCompactCard) 14.dp else 18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = strings.staffNowServingAt(strings.counterLabel(department.counterName)),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.6.sp,
                            color = if (isServing) semantic.called.content else semantic.subtleText,
                            modifier = Modifier.align(Alignment.CenterVertically),
                        )
                        if (calledToken != null) {
                            StatusBadge(status = calledToken.status)
                            PriorityBadge(priority = calledToken.priority)
                            if (calledToken.recallCount > 0) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = semantic.callAlertBannerBg,
                                ) {
                                    Text(
                                        text = strings.staffRecalledBadge(calledToken.recallCount),
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = semantic.callAlertBannerFg,
                                    )
                                }
                            }
                        }
                    }

                    if (nextWaitingToken != null) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = semantic.waiting.container,
                            border = BorderStroke(1.dp, semantic.waiting.border),
                        ) {
                            Text(
                                text = strings.staffUpNextChip(nextWaitingToken.code, nextWaitingToken.priority.shortCode),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = semantic.waiting.content,
                            )
                        }
                    }
                }

                AnimatedContent(
                    targetState = calledToken?.id,
                    transitionSpec = {
                        (fadeIn(tween(200)) + slideInVertically(tween(200)) { it / 8 }) togetherWith
                            fadeOut(tween(130))
                    },
                    label = "staff_called_token_transition",
                ) { activeTokenId ->
                    val displayToken = if (activeTokenId == calledToken?.id) calledToken else null
                    if (displayToken != null) {
                        val calledAt = displayToken.calledAtEpochMs ?: displayToken.createdAtEpochMs
                        val elapsedFormatted = TimeFormatters.formatElapsedMinSec(calledAt, nowEpochMs)
                        val elapsedMinutes = ((nowEpochMs - calledAt).coerceAtLeast(0L) / 60_000L).toInt()
                        val isOvertime = elapsedMinutes >= department.avgConsultMinutes

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                TokenCodeText(
                                    code = displayToken.code,
                                    fontSize = if (isCompactCard) 34.sp else 46.sp,
                                    color = semantic.called.content,
                                )
                                Text(
                                    text = displayToken.patientLabel.ifBlank { strings.walkInPatient },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isOvertime) semantic.skipped.container else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    1.dp,
                                    if (isOvertime) semantic.skipped.border else semantic.cardBorder,
                                ),
                            ) {
                                Column(
                                    modifier = Modifier.padding(
                                        horizontal = if (isCompactCard) 12.dp else 16.dp,
                                        vertical = if (isCompactCard) 8.dp else 10.dp,
                                    ),
                                    horizontalAlignment = Alignment.End,
                                ) {
                                    Text(
                                        text = strings.staffConsultElapsed,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isOvertime) semantic.skipped.content else semantic.subtleText,
                                    )
                                    Text(
                                        text = elapsedFormatted,
                                        fontFamily = FontFamily.Monospace,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = if (isCompactCard) 21.sp else 26.sp,
                                        color = if (isOvertime) semantic.skipped.content else MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = strings.staffTargetMin(department.avgConsultMinutes),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isOvertime) semantic.skipped.content else semantic.subtleText,
                                    )
                                }
                            }
                        }
                    } else {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = strings.staffNoTokenCalled(strings.counterLabel(department.counterName)),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                )
                                Text(
                                    text = if (nextWaitingToken != null) {
                                        strings.staffPressNHint(
                                            nextWaitingToken.code,
                                            nextWaitingToken.patientLabel.ifBlank { strings.walkInPatient },
                                        )
                                    } else {
                                        strings.staffWaitingEmptyHint(strings.departmentName(department))
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = semantic.subtleText,
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = semantic.cardBorder.copy(alpha = 0.5f))

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = onCallNext,
                        enabled = nextWaitingToken != null && department.isActive,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    ) {
                        KeycapBadge(text = "N", highlighted = true, onDarkBackground = true)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when {
                                nextWaitingToken == null -> strings.staffQueueEmptyBtn
                                calledToken != null -> strings.staffDoneAndCallBtn(nextWaitingToken.code)
                                else -> strings.staffCallNextBtn(nextWaitingToken.code)
                            },
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    FilledTonalButton(
                        onClick = { calledToken?.let { onMarkDone(it.id) } },
                        enabled = calledToken != null,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = semantic.called.container,
                            contentColor = semantic.called.content,
                        ),
                    ) {
                        KeycapBadge(text = "D", highlighted = false)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.staffMarkDoneBtn, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = { calledToken?.let { onRecall(it.id) } },
                        enabled = calledToken != null,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    ) {
                        KeycapBadge(text = "R", highlighted = false)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.staffRecallBtn, fontWeight = FontWeight.SemiBold)
                    }

                    OutlinedButton(
                        onClick = { calledToken?.let { onRequestSkip(it) } },
                        enabled = calledToken != null,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = semantic.skipped.content,
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (calledToken != null) semantic.skipped.border else semantic.cardBorder.copy(alpha = 0.5f),
                        ),
                    ) {
                        KeycapBadge(text = "S", highlighted = false)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.staffSkipBtn, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
fun WaitingQueuePanel(
    waitingTokens: List<Token>,
    searchQuery: String,
    nowEpochMs: Long,
    onSearchQueryChange: (String) -> Unit,
    onSearchFocusChanged: (Boolean) -> Unit,
    onRequestSkipToken: (Token) -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = QueueCareTheme.semanticColors
    val strings = LocalAppStrings.current
    val filtered = if (searchQuery.isBlank()) {
        waitingTokens
    } else {
        val q = searchQuery.trim().lowercase()
        waitingTokens.filter {
            it.code.lowercase().contains(q) || it.patientLabel.lowercase().contains(q)
        }
    }

    val emgCount = waitingTokens.count { it.priority == Priority.EMERGENCY }
    val eldCount = waitingTokens.count { it.priority == Priority.ELDERLY }
    val nrmCount = waitingTokens.count { it.priority == Priority.NORMAL }

    Surface(
        modifier = modifier.fillMaxSize(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, semantic.cardBorder.copy(alpha = 0.7f)),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Column {
                        Text(
                            text = strings.staffWaitingQueueHeading(waitingTokens.size),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = strings.staffPriorityRuleHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = semantic.subtleText,
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (emgCount > 0) {
                            PillBadge(text = "EMG $emgCount", colors = semantic.emergency)
                        }
                        if (eldCount > 0) {
                            PillBadge(text = "ELD $eldCount", colors = semantic.elderly)
                        }
                        if (nrmCount > 0) {
                            PillBadge(text = "NRM $nrmCount", colors = semantic.normal)
                        }
                    }
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .onFocusChanged { onSearchFocusChanged(it.isFocused) },
                    placeholder = { Text(strings.staffSearchPlaceholder) },
                    singleLine = true,
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            TextButton(onClick = { onSearchQueryChange("") }) {
                                Text(strings.clear)
                            }
                        }
                    },
                )
            }

            HorizontalDivider(color = semantic.cardBorder.copy(alpha = 0.6f))

            if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = if (waitingTokens.isEmpty()) {
                            strings.staffNoWaitingInDept
                        } else {
                            strings.staffNoSearchMatch(searchQuery)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = semantic.subtleText,
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(filtered, key = { it.id }) { token ->
                        WaitingTokenRow(
                            token = token,
                            nowEpochMs = nowEpochMs,
                            onRequestSkip = { onRequestSkipToken(token) },
                            modifier = Modifier.animateItem(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WaitingTokenRow(
    token: Token,
    nowEpochMs: Long,
    onRequestSkip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = QueueCareTheme.semanticColors
    val strings = LocalAppStrings.current
    val waitedMinutes = ((nowEpochMs - token.createdAtEpochMs).coerceAtLeast(0L) / 60_000L).toInt()
    val priorityColors = semantic.forPriority(token.priority)
    val isEmergency = token.priority == Priority.EMERGENCY

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = if (isEmergency) priorityColors.container.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
        border = BorderStroke(
            width = if (isEmergency) 1.5.dp else 1.dp,
            color = if (isEmergency) priorityColors.border else semantic.cardBorder.copy(alpha = 0.65f),
        ),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val isNarrowRow = maxWidth < 430.dp
            val etaText = token.estimatedWaitMinutes?.let {
                if (it == 0) strings.nextBadge else "~${it}m"
            } ?: "-"

            if (isNarrowRow) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, semantic.cardBorder),
                            ) {
                                Text(
                                    text = "#${token.queuePosition ?: "-"}",
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 12.sp,
                                )
                            }
                            TokenCodeText(code = token.code, fontSize = 17.sp)
                            PriorityBadge(priority = token.priority, compact = true)
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = semantic.waiting.container,
                        ) {
                            Text(
                                text = etaText,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = semantic.waiting.content,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "${token.patientLabel.ifBlank { strings.walkInPatient }} · ${strings.staffCheckedInAgo(waitedMinutes)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = semantic.subtleText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            onClick = onRequestSkip,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                            modifier = Modifier.height(32.dp),
                            colors = ButtonDefaults.textButtonColors(contentColor = semantic.skipped.content),
                        ) {
                            Text(strings.staffSkipBtn, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, semantic.cardBorder),
                    ) {
                        Text(
                            text = "#${token.queuePosition ?: "-"}",
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 13.sp,
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            TokenCodeText(code = token.code, fontSize = 18.sp)
                            PriorityBadge(priority = token.priority, compact = true)
                        }
                        Text(
                            text = "${token.patientLabel.ifBlank { strings.walkInPatient }} · ${strings.staffCheckedInAgo(waitedMinutes)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = semantic.subtleText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = semantic.waiting.container,
                    ) {
                        Text(
                            text = etaText,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = semantic.waiting.content,
                        )
                    }

                    TextButton(
                        onClick = onRequestSkip,
                        colors = ButtonDefaults.textButtonColors(contentColor = semantic.skipped.content),
                    ) {
                        Text(strings.staffSkipBtn, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
fun SkippedAndDonePanel(
    skippedTokens: List<Token>,
    doneTokens: List<Token>,
    selectedTab: SecondaryQueueTab,
    onSelectTab: (SecondaryQueueTab) -> Unit,
    onRequeueToken: (String) -> Unit,
    onRecallToken: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = QueueCareTheme.semanticColors
    val strings = LocalAppStrings.current

    Surface(
        modifier = modifier.fillMaxSize(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, semantic.cardBorder.copy(alpha = 0.7f)),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SecondaryTabButton(
                    title = strings.staffSkippedTab(skippedTokens.size),
                    selected = selectedTab == SecondaryQueueTab.SKIPPED,
                    accentColor = semantic.skipped.content,
                    accentContainer = semantic.skipped.container,
                    onClick = { onSelectTab(SecondaryQueueTab.SKIPPED) },
                    modifier = Modifier.weight(1f),
                )
                SecondaryTabButton(
                    title = strings.staffCompletedTab(doneTokens.size),
                    selected = selectedTab == SecondaryQueueTab.DONE,
                    accentColor = semantic.done.content,
                    accentContainer = semantic.done.container,
                    onClick = { onSelectTab(SecondaryQueueTab.DONE) },
                    modifier = Modifier.weight(1f),
                )
            }

            HorizontalDivider(color = semantic.cardBorder.copy(alpha = 0.6f))

            AnimatedContent(
                targetState = selectedTab,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                transitionSpec = {
                    fadeIn(tween(160)) togetherWith fadeOut(tween(120))
                },
                label = "secondary_queue_tab",
            ) { tab ->
                when (tab) {
                    SecondaryQueueTab.SKIPPED -> {
                        if (skippedTokens.isEmpty()) {
                            Box(
                                modifier = Modifier.fillMaxSize().padding(24.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = strings.staffNoSkipped,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = semantic.subtleText,
                                )
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                items(skippedTokens, key = { it.id }) { token ->
                                    SkippedTokenRow(
                                        token = token,
                                        onRequeue = { onRequeueToken(token.id) },
                                        onRecall = { onRecallToken(token.id) },
                                        modifier = Modifier.animateItem(),
                                    )
                                }
                            }
                        }
                    }
                    SecondaryQueueTab.DONE -> {
                        if (doneTokens.isEmpty()) {
                            Box(
                                modifier = Modifier.fillMaxSize().padding(24.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = strings.staffNoCompleted,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = semantic.subtleText,
                                )
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                items(doneTokens, key = { it.id }) { token ->
                                    DoneTokenRow(
                                        token = token,
                                        modifier = Modifier.animateItem(),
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

@Composable
private fun SecondaryTabButton(
    title: String,
    selected: Boolean,
    accentColor: Color,
    accentContainer: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) accentContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
        animationSpec = tween(160),
        label = "sec_tab_bg",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) accentColor.copy(alpha = 0.6f) else QueueCareTheme.semanticColors.cardBorder.copy(alpha = 0.5f),
        animationSpec = tween(160),
        label = "sec_tab_border",
    )
    Surface(
        modifier = modifier
            .height(38.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(9.dp),
        color = bgColor,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = borderColor,
        ),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) accentColor else QueueCareTheme.semanticColors.subtleText,
            )
        }
    }
}

@Composable
private fun SkippedTokenRow(
    token: Token,
    onRequeue: () -> Unit,
    onRecall: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = QueueCareTheme.semanticColors
    val strings = LocalAppStrings.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = semantic.skipped.container.copy(alpha = 0.25f),
        border = BorderStroke(1.dp, semantic.skipped.border.copy(alpha = 0.7f)),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TokenCodeText(code = token.code, fontSize = 18.sp)
                        PriorityBadge(priority = token.priority, compact = true)
                    }
                    Text(
                        text = token.patientLabel.ifBlank { strings.walkInPatient },
                        style = MaterialTheme.typography.bodySmall,
                        color = semantic.subtleText,
                    )
                }
                StatusBadge(status = TokenStatus.SKIPPED)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilledTonalButton(
                    onClick = onRequeue,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                ) {
                    Text(strings.staffRequeueBtn, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onRecall,
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                ) {
                    Text(strings.staffRecallNowBtn, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun DoneTokenRow(
    token: Token,
    modifier: Modifier = Modifier,
) {
    val semantic = QueueCareTheme.semanticColors
    val strings = LocalAppStrings.current
    val consultDurationLabel = if (token.calledAtEpochMs != null && token.completedAtEpochMs != null) {
        TimeFormatters.formatElapsedMinSec(token.calledAtEpochMs, token.completedAtEpochMs)
    } else {
        strings.statusDone
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = semantic.done.container.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, semantic.done.border),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TokenCodeText(code = token.code, fontSize = 17.sp, color = semantic.done.content)
                    PriorityBadge(priority = token.priority, compact = true)
                }
                Text(
                    text = "${token.patientLabel.ifBlank { strings.walkInPatient }} · $consultDurationLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = semantic.subtleText,
                )
            }
            StatusBadge(status = TokenStatus.DONE)
        }
    }
}

@Composable
fun KeycapBadge(
    text: String,
    highlighted: Boolean,
    onDarkBackground: Boolean = false,
) {
    val bg = when {
        onDarkBackground -> MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.2f)
        highlighted -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.surfaceVariant
    }
    val fg = when {
        onDarkBackground -> MaterialTheme.colorScheme.onPrimary
        highlighted -> MaterialTheme.colorScheme.onPrimary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        shape = RoundedCornerShape(5.dp),
        color = bg,
        border = BorderStroke(
            width = 1.dp,
            color = if (onDarkBackground) fg.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
        ),
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            fontFamily = FontFamily.Monospace,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 11.sp,
            color = fg,
        )
    }
}
