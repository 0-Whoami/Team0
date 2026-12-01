package com.team0.queuecare.ui.patient

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.team0.queuecare.domain.Department
import com.team0.queuecare.domain.QueueAction
import com.team0.queuecare.domain.Token
import com.team0.queuecare.domain.TokenStatus
import com.team0.queuecare.i18n.LocalAppStrings
import com.team0.queuecare.platform.BrowserBridge
import com.team0.queuecare.theme.QueueCareTheme
import com.team0.queuecare.ui.components.PriorityBadge
import com.team0.queuecare.ui.components.StatusBadge
import com.team0.queuecare.ui.components.TokenCodeText

private class PhysicalTicketShape(
    private val cornerRadius: Dp = 16.dp,
    private val notchRadius: Dp = 10.dp,
    private val notchFractionY: Float = 0.34f,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        val cornerPx = with(density) { cornerRadius.toPx() }
        val notchPx = with(density) { notchRadius.toPx() }
        val notchY = (size.height * notchFractionY).coerceIn(cornerPx + notchPx, size.height - cornerPx - notchPx)

        val outer = Path().apply {
            addRoundRect(
                RoundRect(
                    rect = Rect(0f, 0f, size.width, size.height),
                    cornerRadius = CornerRadius(cornerPx, cornerPx),
                ),
            )
        }
        val cutouts = Path().apply {
            addOval(Rect(Offset(-notchPx, notchY - notchPx), Size(notchPx * 2, notchPx * 2)))
            addOval(Rect(Offset(size.width - notchPx, notchY - notchPx), Size(notchPx * 2, notchPx * 2)))
        }
        val result = Path.combine(PathOperation.Difference, outer, cutouts)
        return Outline.Generic(result)
    }
}

@Composable
internal fun PhysicalTokenCard(
    token: Token,
    department: Department?,
    currentlyServingInDept: Token?,
    onDispatch: (QueueAction) -> Unit,
    onRequestCancel: () -> Unit,
    onRemoveFromStack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = QueueCareTheme.semanticColors
    val strings = LocalAppStrings.current
    val statusColors = semantic.forStatus(token.status)

    val isCalled = token.status == TokenStatus.CALLED
    val pulseTransition = rememberInfiniteTransition(label = "ticket_pulse_${token.id}")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(750),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "ticket_pulse_alpha",
    )

    val ticketShape = PhysicalTicketShape()
    val borderColor by animateColorAsState(
        targetValue = if (isCalled) statusColors.border.copy(alpha = pulseAlpha) else statusColors.border.copy(alpha = 0.7f),
        label = "ticket_border",
    )

    val deptDisplayName = department?.let { strings.departmentName(it) } ?: "OPD"
    val counterDisplay = department?.let { strings.counterLabel(it.counterName) } ?: ""

    Box(
        modifier = modifier
            .fillMaxWidth()
            .shadow(elevation = if (isCalled) 6.dp else 2.dp, shape = ticketShape, clip = false)
            .clip(ticketShape)
            .background(MaterialTheme.colorScheme.surface),
    ) {
        // Left vertical colored ticket stripe
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(end = 0.dp),
        ) {
            Box(
                modifier = Modifier
                    .width(7.dp)
                    .matchParentSize()
                    .align(Alignment.CenterStart)
                    .background(borderColor),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(animationSpec = tween(220))
                .padding(start = 18.dp, end = 16.dp, top = 12.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // UPPER TICKET STUB: Hospital OPD Pass + Dept + Status + Remove button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.opdTokenPassStamp,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.9.sp,
                        color = semantic.subtleText,
                    )
                    Text(
                        text = buildString {
                            append(deptDisplayName)
                            if (counterDisplay.isNotBlank()) {
                                append("  •  ")
                                append(counterDisplay)
                            }
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    StatusBadge(status = token.status)
                    if (token.status != TokenStatus.WAITING) {
                        Surface(
                            modifier = Modifier
                                .size(26.dp)
                                .clickable(onClick = onRemoveFromStack),
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "×",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }

            // PERFORATED TEAR LINE
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp),
            ) {
                drawLine(
                    color = semantic.cardBorder,
                    start = Offset(0f, size.height / 2f),
                    end = Offset(size.width, size.height / 2f),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
                )
            }

            // LOWER MAIN TICKET BODY: Big Token Stamp + Live Info
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    val tokenCodeColor by animateColorAsState(
                        targetValue = if (isCalled) statusColors.content else MaterialTheme.colorScheme.onSurface,
                        animationSpec = tween(200),
                        label = "token_code_color",
                    )
                    TokenCodeText(
                        code = token.code,
                        fontSize = 36.sp,
                        color = tokenCodeColor,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        PriorityBadge(priority = token.priority)
                        if (token.recallCount > 0) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = semantic.callAlertBannerBg,
                            ) {
                                Text(
                                    text = "×${token.recallCount}",
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = semantic.callAlertBannerFg,
                                )
                            }
                        }
                    }
                    val metaLine = buildString {
                        if (token.patientLabel.isNotBlank()) {
                            append(token.patientLabel)
                            append("  •  ")
                        }
                        append(BrowserBridge.formatClockTime(token.createdAtEpochMs))
                    }
                    Text(
                        text = metaLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = semantic.subtleText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                // Right-side Live Ticket Telemetry Stamp
                AnimatedContent(
                    targetState = token.status,
                    transitionSpec = {
                        fadeIn(tween(200)) togetherWith fadeOut(tween(140))
                    },
                    label = "ticket_telemetry_status",
                ) { status ->
                    when (status) {
                        TokenStatus.WAITING -> {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = statusColors.container.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, statusColors.border.copy(alpha = 0.7f)),
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalAlignment = Alignment.End,
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = strings.queuePositionLabel,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.5.sp,
                                        color = statusColors.content.copy(alpha = 0.8f),
                                    )
                                    AnimatedContent(
                                        targetState = token.queuePosition,
                                        transitionSpec = {
                                            (slideInVertically(tween(200)) { -it / 3 } + fadeIn(tween(180))) togetherWith
                                                (slideOutVertically(tween(140)) { it / 3 } + fadeOut(tween(120)))
                                        },
                                        label = "ticket_queue_pos",
                                    ) { pos ->
                                        Text(
                                            text = PatientHelpers.formatPositionText(pos, status, strings),
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 22.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = statusColors.content,
                                        )
                                    }
                                    Text(
                                        text = PatientHelpers.formatEtaText(
                                            estimatedWaitMinutes = token.estimatedWaitMinutes,
                                            status = status,
                                            queuePosition = token.queuePosition,
                                            strings = strings,
                                        ),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    val pos = token.queuePosition
                                    if (pos != null) {
                                        val ahead = (pos - 1).coerceAtLeast(0)
                                        Text(
                                            text = if (ahead == 0) strings.youAreNext else strings.aheadCount(ahead),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = semantic.subtleText,
                                        )
                                    }
                                }
                            }
                        }

                        TokenStatus.CALLED -> {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = semantic.called.container,
                                border = BorderStroke(1.5.dp, semantic.called.border),
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalAlignment = Alignment.End,
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    Text(
                                        text = strings.atCounterPos,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = semantic.called.content,
                                    )
                                    if (counterDisplay.isNotBlank()) {
                                        Text(
                                            text = counterDisplay,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = semantic.called.content,
                                        )
                                    }
                                }
                            }
                        }

                        TokenStatus.SKIPPED -> {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = semantic.skipped.container,
                                border = BorderStroke(1.dp, semantic.skipped.border),
                            ) {
                                Text(
                                    text = strings.statusSkipped,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = semantic.skipped.content,
                                )
                            }
                        }

                        TokenStatus.DONE -> {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = semantic.done.container,
                                border = BorderStroke(1.dp, semantic.done.border),
                            ) {
                                Text(
                                    text = strings.statusDone,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = semantic.done.content,
                                )
                            }
                        }
                    }
                }
            }

            // Live Ticker / Context Action Strip at Ticket Footer
            AnimatedContent(
                targetState = token.status,
                transitionSpec = {
                    fadeIn(tween(200)) togetherWith fadeOut(tween(140))
                },
                label = "ticket_footer_status",
            ) { status ->
                when (status) {
                TokenStatus.WAITING -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            if (token.queuePosition == 1) {
                                Text(
                                    text = strings.upNextBanner,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            if (currentlyServingInDept != null) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                ) {
                                    Text(
                                        text = "${strings.nowServingShort}: ${currentlyServingInDept.code}",
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = semantic.called.content,
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        OutlinedButton(
                            onClick = onRequestCancel,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.7f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.error,
                            ),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier.height(34.dp),
                        ) {
                            Text(
                                text = strings.cancelTicketBtn,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }

                TokenStatus.CALLED -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = semantic.callAlertBannerBg.copy(alpha = 0.85f + 0.15f * pulseAlpha),
                        border = BorderStroke(1.dp, semantic.called.border),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = strings.proceedNowBanner(counterDisplay.ifBlank { deptDisplayName }),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                color = semantic.callAlertBannerFg,
                                modifier = Modifier.weight(1f),
                            )
                            if (BrowserBridge.isSpeechSupported()) {
                                Spacer(modifier = Modifier.width(8.dp))
                                OutlinedButton(
                                    onClick = {
                                        BrowserBridge.speakText(
                                            text = PatientHelpers.buildCallAnnouncementSpeech(token, department, strings.language),
                                            langTag = strings.language.localeTag,
                                        )
                                    },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.height(32.dp),
                                ) {
                                    Text(
                                        text = strings.hearCallBtn,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = semantic.callAlertBannerFg,
                                    )
                                }
                            }
                        }
                    }
                }

                TokenStatus.SKIPPED -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = strings.skippedBannerMsg,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = semantic.skipped.content,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = { onDispatch(QueueAction.RequeueToken(token.id)) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = semantic.skipped.border,
                                contentColor = MaterialTheme.colorScheme.surface,
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            modifier = Modifier.height(36.dp),
                        ) {
                            Text(
                                text = strings.requeueTokenBtn,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }

                TokenStatus.DONE -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = strings.consultationDoneNote,
                            style = MaterialTheme.typography.bodySmall,
                            color = semantic.subtleText,
                        )
                        OutlinedButton(
                            onClick = onRemoveFromStack,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier.height(32.dp),
                        ) {
                            Text(strings.removeTokenBtn, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
            }
        }
    }
}
