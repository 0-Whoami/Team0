package com.team0.queuecare.ui.staff

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.FilterChip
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
import com.team0.queuecare.theme.QueueCareTheme

@Composable
fun QuickIssueTokenDialog(
    departments: List<Department>,
    initialDepartmentId: String,
    onTextFocusChanged: (Boolean) -> Unit,
    onIssue: (departmentId: String, priority: Priority, patientLabel: String) -> Unit,
    onDismiss: () -> Unit,
) {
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
                    text = "Quick-Issue Walk-in Token",
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "Issue a normal, elderly, or emergency token directly from reception",
                    style = MaterialTheme.typography.bodySmall,
                    color = QueueCareTheme.semanticColors.subtleText,
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                if (activeDepts.isEmpty()) {
                    Text(
                        text = "No active departments available. Activate a department in Dept Setup.",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "OPD Department",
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
                                FilterChip(
                                    selected = selectedDeptId == dept.id,
                                    onClick = { selectedDeptId = dept.id },
                                    label = {
                                        Text("${dept.codePrefix} · ${dept.name}")
                                    },
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "Priority Tier",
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
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { selectedPriority = priority },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isSelected) colors.container else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                    border = BorderStroke(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) colors.border else MaterialTheme.colorScheme.outline,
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
                                            text = when (priority) {
                                                Priority.NORMAL -> "Standard"
                                                Priority.ELDERLY -> "60+ Senior"
                                                Priority.EMERGENCY -> "Urgent"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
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
                        label = { Text("Patient / Attendant Name (Optional)") },
                        placeholder = { Text("e.g. Ramesh Kumar or Ward Referral") },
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
                Text("Issue Token")
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    onTextFocusChanged(false)
                    onDismiss()
                },
            ) {
                Text("Cancel")
            }
        },
    )
}

@Composable
fun ShortcutsLegendDialog(
    onDismiss: () -> Unit,
) {
    val shortcuts = listOf(
        "N" to "Call Next waiting patient (auto-completes active token)",
        "D" to "Mark currently called patient as Done",
        "R" to "Recall current token (re-triggers TV flash & voice alert)",
        "S" to "Skip current token (opens confirmation dialog)",
        "1 – 9" to "Switch active OPD department in the left rail",
        "?" to "Toggle this keyboard shortcuts legend",
        "Esc" to "Close open modal or confirmation dialog",
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Staff Console Keyboard Shortcuts",
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Shortcuts are disabled automatically while typing in a search or name field.",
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
                Text("Got It")
            }
        },
    )
}
