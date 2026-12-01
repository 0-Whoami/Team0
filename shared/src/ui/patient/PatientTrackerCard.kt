package com.team0.queuecare.ui.patient

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.team0.queuecare.domain.Department
import com.team0.queuecare.domain.QueueAction
import com.team0.queuecare.domain.Token
import com.team0.queuecare.domain.TokenStatus
import com.team0.queuecare.platform.BrowserBridge
import com.team0.queuecare.theme.QueueCareTheme
import com.team0.queuecare.ui.components.PriorityBadge
import com.team0.queuecare.ui.components.StatusBadge
import com.team0.queuecare.ui.components.TokenCodeText

@Composable
internal fun ActiveTokenTrackerCard(
    token: Token,
    department: Department?,
    currentlyServingInDept: Token?,
    voiceAlertEnabled: Boolean,
    onToggleVoiceAlert: (Boolean) -> Unit,
    onDispatch: (QueueAction) -> Unit,
    onStopTracking: () -> Unit,
    onBookAnother: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = QueueCareTheme.semanticColors
    val statusColors = semantic.forStatus(token.status)

    val speechSupported = BrowserBridge.isSpeechSupported()
    LaunchedEffect(token.id, token.status, token.recallCount, voiceAlertEnabled) {
        if (voiceAlertEnabled && speechSupported && (token.status == TokenStatus.CALLED)) {
            BrowserBridge.speakText(PatientHelpers.buildCallAnnouncementSpeech(token, department))
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "called_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 750),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "called_pulse_alpha",
    )

    val cardBorderColor by animateColorAsState(
        targetValue = if (token.status == TokenStatus.CALLED) {
            statusColors.border.copy(alpha = pulseAlpha)
        } else {
            statusColors.border
        },
        label = "tracker_border",
    )

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = if (token.status == TokenStatus.CALLED) 2.5.dp else 1.5.dp,
            color = cardBorderColor,
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column {
                    Text(
                        text = "MY ACTIVE OPD TOKEN",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        color = semantic.subtleText,
                    )
                    Text(
                        text = "Issued ${BrowserBridge.formatClockTime(token.createdAtEpochMs)} • Saved on this device",
                        style = MaterialTheme.typography.bodySmall,
                        color = semantic.subtleText,
                    )
                }
                TextButton(onClick = onStopTracking) {
                    Text("Clear")
                }
            }

            TokenEdgeBanner(
                token = token,
                department = department,
                pulseAlpha = pulseAlpha,
                onRequeue = { onDispatch(QueueAction.RequeueToken(token.id)) },
                onClearAndBookNew = {
                    onStopTracking()
                    onBookAnother()
                },
            )

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = statusColors.container.copy(alpha = 0.5f),
                border = BorderStroke(1.dp, statusColors.border.copy(alpha = 0.65f)),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    TokenCodeText(
                        code = token.code,
                        fontSize = 44.sp,
                        color = statusColors.content,
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        StatusBadge(status = token.status)
                        PriorityBadge(priority = token.priority)
                        if (token.recallCount > 0) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = semantic.callAlertBannerBg,
                            ) {
                                Text(
                                    text = "RECALLED ×${token.recallCount}",
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = semantic.callAlertBannerFg,
                                )
                            }
                        }
                    }

                    Text(
                        text = buildString {
                            append(department?.name ?: "OPD Department")
                            val room = department?.counterName
                            if (!room.isNullOrBlank()) {
                                append("  •  ")
                                append(room)
                            }
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                    )

                    if (token.patientLabel.isNotBlank()) {
                        Text(
                            text = "Patient: ${token.patientLabel}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = semantic.subtleText,
                        )
                    }
                }
            }

            if (token.status == TokenStatus.WAITING) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    MetricBox(
                        label = "QUEUE POSITION",
                        value = PatientHelpers.formatPositionText(token.queuePosition, token.status),
                        subtext = token.queuePosition?.let { pos ->
                            val ahead = (pos - 1).coerceAtLeast(0)
                            if (ahead == 0) "You are next in line" else "$ahead patient(s) ahead"
                        } ?: "Calculating...",
                        modifier = Modifier.weight(1f),
                    )
                    MetricBox(
                        label = "ESTIMATED WAIT",
                        value = PatientHelpers.formatEtaText(
                            estimatedWaitMinutes = token.estimatedWaitMinutes,
                            status = token.status,
                            queuePosition = token.queuePosition,
                        ),
                        subtext = department?.let { "~${it.avgConsultMinutes} min / patient" } ?: "Live ETA",
                        modifier = Modifier.weight(1f),
                    )
                }

                if (currentlyServingInDept != null) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "Currently serving in ${department?.name ?: "dept"}:",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            TokenCodeText(
                                code = currentlyServingInDept.code,
                                fontSize = 16.sp,
                                color = semantic.called.content,
                            )
                        }
                    }
                }
            }

            TokenProgressStepper(status = token.status)

            HorizontalDivider(color = semantic.cardBorder.copy(alpha = 0.6f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                if (speechSupported) {
                    FilterChip(
                        selected = voiceAlertEnabled,
                        onClick = { onToggleVoiceAlert(!voiceAlertEnabled) },
                        label = {
                            Text(
                                text = if (voiceAlertEnabled) "Voice Alert: ON" else "Voice Alert: OFF",
                                style = MaterialTheme.typography.labelMedium,
                            )
                        },
                    )
                } else {
                    Spacer(modifier = Modifier.height(1.dp))
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (speechSupported && token.status == TokenStatus.CALLED) {
                        OutlinedButton(
                            onClick = {
                                BrowserBridge.speakText(
                                    PatientHelpers.buildCallAnnouncementSpeech(token, department),
                                )
                            },
                        ) {
                            Text("Hear Call")
                        }
                    }
                    OutlinedButton(onClick = onBookAnother) {
                        Text("Book Another")
                    }
                }
            }
        }
    }
}

@Composable
private fun TokenEdgeBanner(
    token: Token,
    department: Department?,
    pulseAlpha: Float,
    onRequeue: () -> Unit,
    onClearAndBookNew: () -> Unit,
) {
    val semantic = QueueCareTheme.semanticColors
    when (token.status) {
        TokenStatus.CALLED -> {
            val room = department?.counterName ?: "OPD Counter"
            val deptName = department?.name ?: "OPD"
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = semantic.callAlertBannerBg.copy(alpha = 0.85f + 0.15f * pulseAlpha),
                border = BorderStroke(1.5.dp, semantic.called.border),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "YOUR TOKEN IS CALLED — PROCEED NOW",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = semantic.callAlertBannerFg,
                    )
                    Text(
                        text = "Please go directly to $deptName at $room.",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = semantic.callAlertBannerFg,
                    )
                }
            }
        }

        TokenStatus.SKIPPED -> {
            val skippedColors = semantic.skipped
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = skippedColors.container,
                border = BorderStroke(1.5.dp, skippedColors.border),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "You were marked skipped (No-Show)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = skippedColors.content,
                    )
                    Text(
                        text = "Still at the hospital? Tap below to re-enter the waiting queue with your token.",
                        style = MaterialTheme.typography.bodySmall,
                        color = skippedColors.content,
                    )
                    Button(
                        onClick = onRequeue,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = skippedColors.border,
                            contentColor = Color.White,
                        ),
                    ) {
                        Text(
                            text = "Re-Queue My Token",
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }

        TokenStatus.DONE -> {
            val doneColors = semantic.done
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = doneColors.container,
                border = BorderStroke(1.dp, doneColors.border),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Consultation Completed",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = doneColors.content,
                    )
                    Text(
                        text = "Your OPD visit for ${token.code} is marked Done.",
                        style = MaterialTheme.typography.bodySmall,
                        color = doneColors.content,
                    )
                    Button(
                        onClick = onClearAndBookNew,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Get New OPD Token")
                    }
                }
            }
        }

        TokenStatus.WAITING -> {
            val waitingColors = semantic.waiting
            val isNext = token.queuePosition == 1
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = waitingColors.container.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, waitingColors.border),
            ) {
                Text(
                    text = if (isNext) {
                        "Get ready — you are #1 in queue for ${department?.counterName ?: "the counter"}."
                    } else {
                        "Stay near the waiting hall. This screen updates automatically in real time."
                    },
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = if (isNext) FontWeight.Bold else FontWeight.Medium,
                    color = waitingColors.content,
                )
            }
        }
    }
}

@Composable
private fun MetricBox(
    label: String,
    value: String,
    subtext: String,
    modifier: Modifier = Modifier,
) {
    val semantic = QueueCareTheme.semanticColors
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        border = BorderStroke(1.dp, semantic.cardBorder),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.5.sp,
                color = semantic.subtleText,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = subtext,
                style = MaterialTheme.typography.bodySmall,
                color = semantic.subtleText,
            )
        }
    }
}

@Composable
private fun TokenProgressStepper(status: TokenStatus) {
    val semantic = QueueCareTheme.semanticColors
    val steps = TrackerStep.entries
    val activeIdx = PatientHelpers.activeStepIndex(status)
    val isSkipped = status == TokenStatus.SKIPPED

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            steps.forEachIndexed { index, _ ->
                val isCompleted = when {
                    status == TokenStatus.DONE -> true
                    isSkipped -> index < 2
                    else -> index < activeIdx
                }
                val isCurrent = !isCompleted && index == activeIdx

                val dotColor = when {
                    isSkipped && index == 2 -> semantic.skipped.border
                    isCompleted -> semantic.called.border
                    isCurrent && status == TokenStatus.CALLED -> semantic.called.border
                    isCurrent -> MaterialTheme.colorScheme.primary
                    else -> semantic.cardBorder
                }

                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(dotColor),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isCompleted) {
                        CheckmarkGlyph(color = Color.White)
                    } else {
                        Text(
                            text = if (isSkipped && index == 2) "!" else (index + 1).toString(),
                            color = if (isCurrent || (isSkipped && index == 2)) Color.White else semantic.subtleText,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                if (index < steps.lastIndex) {
                    val lineDone = when {
                        status == TokenStatus.DONE -> true
                        isSkipped -> index < 1
                        else -> index < activeIdx
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(3.dp)
                            .background(
                                if (lineDone) semantic.called.border else semantic.cardBorder,
                            ),
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            steps.forEachIndexed { index, step ->
                val label = if (isSkipped && index == 2) "Skipped" else step.label
                val highlighted = when {
                    isSkipped && index == 2 -> true
                    status == TokenStatus.DONE -> index == 3
                    else -> index <= activeIdx
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Normal,
                    color = when {
                        isSkipped && index == 2 -> semantic.skipped.content
                        highlighted -> MaterialTheme.colorScheme.onSurface
                        else -> semantic.subtleText
                    },
                )
            }
        }
    }
}

@Composable
private fun CheckmarkGlyph(color: Color) {
    Canvas(modifier = Modifier.size(12.dp)) {
        val w = size.width
        val h = size.height
        drawLine(
            color = color,
            start = Offset(w * 0.18f, h * 0.52f),
            end = Offset(w * 0.42f, h * 0.76f),
            strokeWidth = 2.2.dp.toPx(),
            cap = StrokeCap.Round,
        )
        drawLine(
            color = color,
            start = Offset(w * 0.42f, h * 0.76f),
            end = Offset(w * 0.84f, h * 0.24f),
            strokeWidth = 2.2.dp.toPx(),
            cap = StrokeCap.Round,
        )
    }
}
