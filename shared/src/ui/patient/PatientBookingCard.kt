package com.team0.queuecare.ui.patient

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.team0.queuecare.domain.Priority
import com.team0.queuecare.theme.QueueCareTheme

@Composable
internal fun GetTokenCard(
    departments: List<DepartmentWaitSummary>,
    selectedDepartmentId: String?,
    onSelectDepartment: (String) -> Unit,
    selectedPriority: Priority,
    onSelectPriority: (Priority) -> Unit,
    patientLabel: String,
    onPatientLabelChange: (String) -> Unit,
    onIssueToken: () -> Unit,
    isSecondaryForm: Boolean,
    modifier: Modifier = Modifier,
) {
    val semantic = QueueCareTheme.semanticColors
    val selectedDeptSummary = departments.firstOrNull { it.department.id == selectedDepartmentId }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, semantic.cardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = if (isSecondaryForm) "Book Another OPD Token" else "Get Your OPD Token",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Choose your OPD department and priority category to receive a live queue number.",
                    style = MaterialTheme.typography.bodySmall,
                    color = semantic.subtleText,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "1. SELECT DEPARTMENT",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp,
                    color = semantic.subtleText,
                )

                if (departments.isEmpty()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = semantic.skipped.container,
                        border = BorderStroke(1.dp, semantic.skipped.border),
                    ) {
                        Text(
                            text = "No active OPD departments right now. Please enable a department in Dept Setup.",
                            modifier = Modifier.padding(14.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = semantic.skipped.content,
                        )
                    }
                } else {
                    val rows = departments.chunked(2)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        rows.forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                pair.forEach { summary ->
                                    DepartmentOptionTile(
                                        summary = summary,
                                        selected = summary.department.id == selectedDepartmentId,
                                        onClick = { onSelectDepartment(summary.department.id) },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                if (pair.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "2. PRIORITY CATEGORY",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp,
                    color = semantic.subtleText,
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PriorityOptionRow(
                        priority = Priority.NORMAL,
                        subtitle = "Standard queue order (FIFO)",
                        selected = selectedPriority == Priority.NORMAL,
                        onClick = { onSelectPriority(Priority.NORMAL) },
                    )
                    PriorityOptionRow(
                        priority = Priority.ELDERLY,
                        subtitle = "Senior citizens (60+), pregnant & differently-abled",
                        selected = selectedPriority == Priority.ELDERLY,
                        onClick = { onSelectPriority(Priority.ELDERLY) },
                    )
                    PriorityOptionRow(
                        priority = Priority.EMERGENCY,
                        subtitle = "Urgent medical attention — jumps to front of queue",
                        selected = selectedPriority == Priority.EMERGENCY,
                        onClick = { onSelectPriority(Priority.EMERGENCY) },
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "3. PATIENT / ATTENDANT NAME (OPTIONAL)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.6.sp,
                    color = semantic.subtleText,
                )
                OutlinedTextField(
                    value = patientLabel,
                    onValueChange = onPatientLabelChange,
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text("e.g. Ramesh Kumar or Ward Note") },
                    trailingIcon = if (patientLabel.isNotEmpty()) {
                        {
                            TextButton(onClick = { onPatientLabelChange("") }) {
                                Text("Clear")
                            }
                        }
                    } else {
                        null
                    },
                )
            }

            val isEmergency = selectedPriority == Priority.EMERGENCY
            val emergencyColors = semantic.emergency
            Button(
                onClick = onIssueToken,
                enabled = selectedDeptSummary != null,
                modifier = Modifier.fillMaxWidth().height(54.dp),
                shape = RoundedCornerShape(14.dp),
                colors = if (isEmergency) {
                    ButtonDefaults.buttonColors(
                        containerColor = emergencyColors.border,
                        contentColor = MaterialTheme.colorScheme.onError,
                    )
                } else {
                    ButtonDefaults.buttonColors()
                },
            ) {
                val ctaLabel = when {
                    selectedDeptSummary == null -> "Select a Department"
                    isEmergency -> "Get Emergency Token (${selectedDeptSummary.department.codePrefix})"
                    else -> "Get OPD Token (${selectedDeptSummary.department.codePrefix})"
                }
                Text(
                    text = ctaLabel,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun DepartmentOptionTile(
    summary: DepartmentWaitSummary,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = QueueCareTheme.semanticColors
    val dept = summary.department
    val containerColor = if (selected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
    }
    val borderColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        semantic.cardBorder
    }

    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        border = BorderStroke(if (selected) 2.dp else 1.dp, borderColor),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                    border = if (selected) null else BorderStroke(1.dp, semantic.cardBorder),
                ) {
                    Text(
                        text = dept.codePrefix,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = FontFamily.Monospace,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                    )
                }
                Text(
                    text = "${summary.waitingCount} waiting",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (selected) MaterialTheme.colorScheme.primary else semantic.subtleText,
                )
            }

            Text(
                text = dept.name,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Text(
                text = buildString {
                    append(dept.counterName)
                    append(" • ~")
                    append(dept.avgConsultMinutes)
                    append("m/pt")
                    if (!summary.currentlyCalledCode.isNullOrBlank()) {
                        append(" • Now: ")
                        append(summary.currentlyCalledCode)
                    }
                },
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = semantic.subtleText,
            )
        }
    }
}

@Composable
private fun PriorityOptionRow(
    priority: Priority,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val semantic = QueueCareTheme.semanticColors
    val pColors = semantic.forPriority(priority)

    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) pColors.container else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) pColors.border else semantic.cardBorder,
        ),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = priority.label,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (selected) pColors.content else MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (selected) pColors.content.copy(alpha = 0.85f) else semantic.subtleText,
                )
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = pColors.container,
                border = BorderStroke(1.dp, pColors.border),
            ) {
                Text(
                    text = priority.shortCode,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = pColors.content,
                )
            }
        }
    }
}
