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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.team0.queuecare.domain.Priority
import com.team0.queuecare.i18n.LocalAppStrings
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
    val strings = LocalAppStrings.current
    val selectedDeptSummary = departments.firstOrNull { it.department.id == selectedDepartmentId }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, semantic.cardBorder),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = if (isSecondaryForm) strings.getAnotherTokenHeading else strings.getTokenHeading,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
            )

            // 1. Compact Department Grid
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = strings.selectDepartmentLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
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
                            text = strings.noActiveDepartmentsPatient,
                            modifier = Modifier.padding(12.dp),
                            style = MaterialTheme.typography.bodySmall,
                            color = semantic.skipped.content,
                        )
                    }
                } else {
                    val rows = departments.chunked(2)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        rows.forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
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

            // 2. Single-row Segmented Priority Selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = strings.priorityLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = semantic.subtleText,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(Priority.NORMAL, Priority.ELDERLY, Priority.EMERGENCY).forEach { priority ->
                        val pColors = semantic.forPriority(priority)
                        val selected = selectedPriority == priority
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onSelectPriority(priority) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) pColors.container else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                            border = BorderStroke(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) pColors.border else semantic.cardBorder,
                            ),
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = strings.priorityLabel(priority),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    color = if (selected) pColors.content else MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = priority.shortCode,
                                    fontSize = 10.sp,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) pColors.content.copy(alpha = 0.85f) else semantic.subtleText,
                                )
                            }
                        }
                    }
                }
            }

            // 3. Optional Patient Name + Primary CTA
            OutlinedTextField(
                value = patientLabel,
                onValueChange = onPatientLabelChange,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                label = { Text(strings.patientNameOptionalLabel) },
                placeholder = { Text(strings.patientNameHint) },
                trailingIcon = if (patientLabel.isNotEmpty()) {
                    {
                        TextButton(onClick = { onPatientLabelChange("") }) {
                            Text(strings.clear)
                        }
                    }
                } else {
                    null
                },
            )

            val isEmergency = selectedPriority == Priority.EMERGENCY
            Button(
                onClick = onIssueToken,
                enabled = selectedDeptSummary != null,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(12.dp),
                colors = if (isEmergency) {
                    ButtonDefaults.buttonColors(
                        containerColor = semantic.emergency.border,
                        contentColor = MaterialTheme.colorScheme.onError,
                    )
                } else {
                    ButtonDefaults.buttonColors()
                },
            ) {
                val ctaLabel = when {
                    selectedDeptSummary == null -> strings.selectDepartmentFirst
                    isEmergency -> strings.getEmergencyTokenCta(selectedDeptSummary.department.codePrefix)
                    else -> strings.getTokenCta(selectedDeptSummary.department.codePrefix)
                }
                Text(
                    text = ctaLabel,
                    style = MaterialTheme.typography.titleSmall,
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
    val strings = LocalAppStrings.current
    val dept = summary.department
    val containerColor = if (selected) {
        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
    }
    val borderColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        semantic.cardBorder
    }

    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = containerColor,
        border = BorderStroke(if (selected) 2.dp else 1.dp, borderColor),
    ) {
        Column(
            modifier = Modifier.padding(11.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = dept.codePrefix,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = FontFamily.Monospace,
                    color = if (selected) MaterialTheme.colorScheme.primary else semantic.subtleText,
                )
                Text(
                    text = "${summary.waitingCount} ${strings.waitingShort}",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (selected) MaterialTheme.colorScheme.primary else semantic.subtleText,
                )
            }

            Text(
                text = strings.departmentName(dept),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurface,
            )

            Text(
                text = "${strings.counterLabel(dept.counterName)} • ${strings.minPerPatientShort(dept.avgConsultMinutes)}",
                style = MaterialTheme.typography.bodySmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = semantic.subtleText,
            )
        }
    }
}
