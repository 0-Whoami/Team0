package com.team0.queuecare.ui.staff

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.team0.queuecare.domain.Department
import com.team0.queuecare.domain.Priority
import com.team0.queuecare.i18n.LocalAppStrings
import com.team0.queuecare.theme.QueueCareTheme
import com.team0.queuecare.ui.components.QueueFilterChip

@Composable
fun QuickIssueTokenDialog(
    departments: List<Department>,
    initialDepartmentId: String,
    onTextFocusChanged: (Boolean) -> Unit,
    onIssue: (departmentId: String, priority: Priority, patientLabel: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val activeDepts = remember(departments) { departments.filter { it.isActive } }
    var selectedDeptId by remember(activeDepts, initialDepartmentId) {
        val initial = activeDepts.firstOrNull { it.id == initialDepartmentId }?.id
            ?: activeDepts.firstOrNull()?.id.orEmpty()
        mutableStateOf(initial)
    }
    var selectedPriority by remember { mutableStateOf(Priority.NORMAL) }
    var patientLabel by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = strings.staffQuickIssueTitle,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = strings.staffQuickIssueSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = QueueCareTheme.semanticColors.subtleText,
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                if (activeDepts.isEmpty()) {
                    Text(
                        text = strings.noActiveDepartmentsPatient,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = strings.selectDepartmentLabel,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            activeDepts.forEach { dept ->
                                QueueFilterChip(
                                    selected = selectedDeptId == dept.id,
                                    onClick = { selectedDeptId = dept.id },
                                    label = "${dept.codePrefix} · ${strings.departmentName(dept)}",
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = strings.priorityLabel,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            listOf(Priority.NORMAL, Priority.ELDERLY, Priority.EMERGENCY).forEach { priority ->
                                val colors = QueueCareTheme.semanticColors.forPriority(priority)
                                val isSelected = selectedPriority == priority
                                val cardBg by animateColorAsState(
                                    targetValue = if (isSelected) colors.container else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    animationSpec = tween(150),
                                    label = "dialog_priority_bg_${priority.name}",
                                )
                                val cardBorder by animateColorAsState(
                                    targetValue = if (isSelected) colors.border else MaterialTheme.colorScheme.outline,
                                    animationSpec = tween(150),
                                    label = "dialog_priority_border_${priority.name}",
                                )
                                Surface(
                                    onClick = { selectedPriority = priority },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp),
                                    color = cardBg,
                                    border = BorderStroke(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = cardBorder,
                                    ),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(
                                            text = priority.shortCode,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (isSelected) colors.content else MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = strings.priorityLabel(priority),
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1,
                                            color = if (isSelected) colors.content else QueueCareTheme.semanticColors.subtleText,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    OutlinedTextField(
                        value = patientLabel,
                        onValueChange = { patientLabel = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .onFocusChanged { onTextFocusChanged(it.isFocused) },
                        label = { Text(strings.patientNameOptionalLabel) },
                        placeholder = { Text(strings.patientNameHint) },
                        singleLine = true,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = activeDepts.isNotEmpty() && selectedDeptId.isNotBlank(),
                onClick = {
                    onTextFocusChanged(false)
                    onIssue(selectedDeptId, selectedPriority, patientLabel.trim())
                },
            ) {
                Text(strings.staffIssueTokenBtn)
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    onTextFocusChanged(false)
                    onDismiss()
                },
            ) {
                Text(strings.cancel)
            }
        },
    )
}

@Composable
fun ShortcutsLegendDialog(
    onDismiss: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val shortcuts = listOf(
        "N" to strings.staffCallNextBtn("..."),
        "D" to strings.staffMarkDoneBtn,
        "R" to strings.staffRecallBtn,
        "S" to strings.staffSkipBtn,
        "1 – 9" to strings.staffOpdDepartments,
        "?" to strings.staffShortcutsBtn,
        "Esc" to strings.cancel,
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = strings.staffShortcutsTitle,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = strings.staffShortcutsNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = QueueCareTheme.semanticColors.subtleText,
                )
                HorizontalDivider()
                shortcuts.forEach { (keyLabel, description) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        ) {
                            Text(
                                text = keyLabel,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = description,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) {
                Text(strings.gotIt)
            }
        },
    )
}
