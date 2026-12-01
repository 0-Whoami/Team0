package com.team0.queuecare.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.team0.queuecare.domain.BoardThemeMode
import com.team0.queuecare.domain.Priority
import com.team0.queuecare.domain.TokenStatus
import com.team0.queuecare.i18n.LocalAppStrings
import com.team0.queuecare.theme.QueueCareTheme
import com.team0.queuecare.theme.StatusColorPair

@Composable
fun QueueFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 13.sp,
    fontWeight: FontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
) {
    val semantic = QueueCareTheme.semanticColors
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()

    val containerColor by animateColorAsState(
        targetValue = when {
            selected -> MaterialTheme.colorScheme.primaryContainer
            isHovered -> MaterialTheme.colorScheme.surfaceContainerHigh
            else -> MaterialTheme.colorScheme.surface
        },
        animationSpec = tween(150),
        label = "chip_bg",
    )
    val borderColor by animateColorAsState(
        targetValue = when {
            selected -> MaterialTheme.colorScheme.primary
            isHovered -> MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
            else -> semantic.cardBorder
        },
        animationSpec = tween(150),
        label = "chip_border",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        animationSpec = tween(150),
        label = "chip_content",
    )

    Surface(
        selected = selected,
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = containerColor,
        contentColor = contentColor,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        border = BorderStroke(if (selected) 1.5.dp else 1.dp, borderColor),
        interactionSource = interactionSource,
    ) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            fontSize = fontSize,
            fontWeight = fontWeight,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun ThemeDropdownSelector(
    selectedTheme: BoardThemeMode,
    onSelectTheme: (BoardThemeMode) -> Unit,
    label: String? = null,
    compact: Boolean = false,
    fillWidth: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val semantic = QueueCareTheme.semanticColors
    val strings = LocalAppStrings.current
    var expanded by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()

    val triggerBg by animateColorAsState(
        targetValue = when {
            expanded -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            isHovered -> MaterialTheme.colorScheme.surfaceContainerHigh
            else -> MaterialTheme.colorScheme.surfaceContainerLow
        },
        label = "theme_dropdown_bg",
    )
    val triggerBorder by animateColorAsState(
        targetValue = if (expanded || isHovered) {
            MaterialTheme.colorScheme.primary
        } else {
            semantic.cardBorder
        },
        label = "theme_dropdown_border",
    )

    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(160),
        label = "theme_dropdown_chevron",
    )

    val dropdownBox: @Composable (Modifier) -> Unit = { boxModifier ->
        Box(modifier = boxModifier) {
            Surface(
                onClick = { expanded = true },
                modifier = if (fillWidth) Modifier.fillMaxWidth() else Modifier,
                shape = RoundedCornerShape(10.dp),
                color = triggerBg,
                contentColor = MaterialTheme.colorScheme.onSurface,
                tonalElevation = 0.dp,
                shadowElevation = 0.dp,
                border = BorderStroke(1.dp, triggerBorder),
                interactionSource = interactionSource,
            ) {
                Row(
                    modifier = Modifier.padding(
                        horizontal = if (compact) 10.dp else 12.dp,
                        vertical = if (compact) 6.dp else 9.dp,
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ThemeModeSwatch(mode = selectedTheme)
                    Text(
                        text = strings.themeLabel(selectedTheme),
                        fontSize = if (compact) 12.sp else 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = if (fillWidth) Modifier.weight(1f) else Modifier,
                    )
                    Text(
                        text = "▾",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.rotate(chevronRotation),
                    )
                }
            }

            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                shape = RoundedCornerShape(12.dp),
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 0.dp,
                shadowElevation = 6.dp,
                border = BorderStroke(1.dp, semantic.cardBorder),
            ) {
                BoardThemeMode.entries.forEach { mode ->
                    val isSelected = mode == selectedTheme
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = strings.themeLabel(mode),
                                fontSize = 13.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                            )
                        },
                        leadingIcon = {
                            ThemeModeSwatch(mode = mode)
                        },
                        trailingIcon = if (isSelected) {
                            {
                                Text(
                                    text = "✓",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        } else {
                            null
                        },
                        colors = MenuDefaults.itemColors(
                            textColor = MaterialTheme.colorScheme.onSurface,
                        ),
                        modifier = Modifier.background(
                            if (isSelected) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            } else {
                                Color.Transparent
                            },
                        ),
                        onClick = {
                            expanded = false
                            if (mode != selectedTheme) {
                                onSelectTheme(mode)
                            }
                        },
                    )
                }
            }
        }
    }

    if (label == null) {
        dropdownBox(modifier)
    } else if (compact) {
        Row(
            modifier = modifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "$label:",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = semantic.subtleText,
            )
            dropdownBox(Modifier)
        }
    } else {
        Column(
            modifier = modifier,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            dropdownBox(if (fillWidth) Modifier.fillMaxWidth() else Modifier)
        }
    }
}

@Composable
private fun ThemeModeSwatch(mode: BoardThemeMode) {
    val (bg, accent) = when (mode) {
        BoardThemeMode.CALM_MEDICAL -> Color(0xFFD6EEF8) to Color(0xFF0B6E99)
        BoardThemeMode.HIGH_CONTRAST -> Color(0xFFFFFFFF) to Color(0xFF0047AB)
        BoardThemeMode.DARK_BOARD -> Color(0xFF09111E) to Color(0xFF38BDF8)
    }
    Box(
        modifier = Modifier
            .size(16.dp)
            .clip(CircleShape)
            .background(bg)
            .border(2.dp, accent, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(accent),
        )
    }
}

@Composable
fun StatusBadge(
    status: TokenStatus,
    modifier: Modifier = Modifier,
) {
    val semantic = QueueCareTheme.semanticColors
    val strings = LocalAppStrings.current
    val pair = semantic.forStatus(status)
    PillBadge(
        text = strings.statusLabel(status).uppercase(),
        colors = pair,
        modifier = modifier,
    )
}

@Composable
fun PriorityBadge(
    priority: Priority,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val semantic = QueueCareTheme.semanticColors
    val strings = LocalAppStrings.current
    val pair = semantic.forPriority(priority)
    PillBadge(
        text = if (compact) priority.shortCode else strings.priorityLabel(priority).uppercase(),
        colors = pair,
        modifier = modifier,
    )
}

@Composable
fun PillBadge(
    text: String,
    colors: StatusColorPair,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = colors.container,
        border = BorderStroke(1.dp, colors.border),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Text(
                text = text,
                color = colors.content,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.4.sp,
            )
        }
    }
}

@Composable
fun TokenCodeText(
    code: String,
    fontSize: TextUnit = 24.sp,
    color: Color = MaterialTheme.colorScheme.onSurface,
    modifier: Modifier = Modifier,
) {
    Text(
        text = code,
        modifier = modifier,
        color = color,
        fontSize = fontSize,
        fontWeight = FontWeight.ExtraBold,
        fontFamily = FontFamily.Monospace,
        letterSpacing = 1.sp,
    )
}

@Composable
fun ConfirmActionDialog(
    title: String,
    message: String,
    confirmLabel: String,
    isDestructive: Boolean = true,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = LocalAppStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = title,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Text(text = message)
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = if (isDestructive) {
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    )
                } else {
                    ButtonDefaults.buttonColors()
                },
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        },
    )
}
