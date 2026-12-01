package com.team0.queuecare.ui.setup

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.team0.queuecare.domain.Department
import com.team0.queuecare.domain.EtaCalculator
import com.team0.queuecare.domain.Priority
import com.team0.queuecare.domain.QueueSnapshot
import com.team0.queuecare.domain.TokenStatus
import com.team0.queuecare.platform.BrowserBridge
import com.team0.queuecare.state.QueueStore
import com.team0.queuecare.theme.QueueCareTheme
import com.team0.queuecare.theme.StatusColorPair
import com.team0.queuecare.ui.components.PillBadge
import com.team0.queuecare.ui.components.TokenCodeText
import kotlin.math.roundToInt

@Composable
fun SetupSummaryHeader(
    snapshot: QueueSnapshot,
    modifier: Modifier = Modifier,
) {
    val semantic = QueueCareTheme.semanticColors
    val activeCount = snapshot.departments.count { it.isActive }
    val pausedCount = snapshot.departments.size - activeCount
    val waitingCount = snapshot.tokens.count { it.status == TokenStatus.WAITING }
    val calledCount = snapshot.tokens.count { it.status == TokenStatus.CALLED }
    val skippedCount = snapshot.tokens.count { it.status == TokenStatus.SKIPPED }

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, semantic.cardBorder),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "OPD Department Setup & Live Controls",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Configure OPD counters, consult durations, and live simulation. Changes sync immediately across all open tabs.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = semantic.subtleText,
                    )
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PillBadge(
                    text = "$activeCount ACTIVE DEPTS",
                    colors = semantic.called,
                )
                if (pausedCount > 0) {
                    PillBadge(
                        text = "$pausedCount PAUSED",
                        colors = semantic.done,
                    )
                }
                PillBadge(
                    text = "$waitingCount WAITING",
                    colors = semantic.waiting,
                )
                PillBadge(
                    text = "$calledCount SERVING",
                    colors = semantic.normal,
                )
                if (skippedCount > 0) {
                    PillBadge(
                        text = "$skippedCount SKIPPED",
                        colors = semantic.skipped,
                    )
                }
                PillBadge(
                    text = if (snapshot.simulationEnabled) {
                        "SIM ON (${snapshot.simulationSpeedMultiplier}X)"
                    } else {
                        "SIM OFF"
                    },
                    colors = if (snapshot.simulationEnabled) semantic.called else semantic.done,
                )
                PillBadge(
                    text = "SYNC v${snapshot.version}",
                    colors = semantic.elderly,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SimulationControlCard(
    snapshot: QueueSnapshot,
    onToggleSimulation: (enabled: Boolean, speed: Int) -> Unit,
    onSeedCrowd: () -> Unit,
    onRequestResetAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = QueueCareTheme.semanticColors
    val activeDeptsCount = snapshot.departments.count { it.isActive }
    val speedOptions = listOf(
        1 to "Normal (1x)",
        2 to "Brisk (2x)",
        3 to "Fast (3x)",
        5 to "Turbo (5x)",
    )
    val intervalSeconds = when (snapshot.simulationSpeedMultiplier.coerceIn(1, 5)) {
        1 -> "7.0s"
        2 -> "3.5s"
        3 -> "2.3s"
        4 -> "1.8s"
        else -> "1.5s"
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, semantic.cardBorder),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Simulation & Demo Controls",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = if (snapshot.simulationEnabled) {
                            "Auto-issuing & calling tokens every ~$intervalSeconds"
                        } else {
                            "Enable to simulate live OPD arrivals and consult completions"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = semantic.subtleText,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PillBadge(
                        text = if (snapshot.simulationEnabled) "ON" else "OFF",
                        colors = if (snapshot.simulationEnabled) semantic.called else semantic.done,
                    )
                    Switch(
                        checked = snapshot.simulationEnabled,
                        onCheckedChange = { enabled ->
                            onToggleSimulation(enabled, snapshot.simulationSpeedMultiplier)
                        },
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Simulation Speed",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    speedOptions.forEach { (multiplier, label) ->
                        FilterChip(
                            selected = snapshot.simulationSpeedMultiplier == multiplier,
                            onClick = {
                                onToggleSimulation(snapshot.simulationEnabled, multiplier)
                            },
                            label = {
                                Text(
                                    text = label,
                                    fontWeight = if (snapshot.simulationSpeedMultiplier == multiplier) {
                                        FontWeight.Bold
                                    } else {
                                        FontWeight.Medium
                                    },
                                )
                            },
                        )
                    }
                }
            }

            HorizontalDivider(color = semantic.cardBorder.copy(alpha = 0.6f))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Demo Data Presets",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                FilledTonalButton(
                    onClick = onSeedCrowd,
                    enabled = activeDeptsCount > 0,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = if (activeDeptsCount > 0) {
                            "Seed Busy OPD Crowd (+${activeDeptsCount * 3} Mixed Tokens)"
                        } else {
                            "Seed Busy OPD Crowd (Activate a Dept First)"
                        },
                        fontWeight = FontWeight.SemiBold,
                    )
                }
                OutlinedButton(
                    onClick = onRequestResetAll,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                ) {
                    Text(
                        text = "Reset All Demo Data",
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                border = BorderStroke(1.dp, semantic.cardBorder.copy(alpha = 0.7f)),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = "Multi-Tab Sync Status",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "Channel: ${QueueStore.BROADCAST_CHANNEL}  •  Version: v${snapshot.version}",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = semantic.subtleText,
                    )
                    Text(
                        text = "Last sync: ${BrowserBridge.formatClockTime(snapshot.updatedAtEpochMs)}  •  Tab: ${QueueStore.tabId.takeLast(9)}",
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                        color = semantic.subtleText,
                    )
                }
            }
        }
    }
}

@Composable
fun AddDepartmentCard(
    existingDepartments: List<Department>,
    onAddDepartment: (name: String, codePrefix: String, counterName: String, avgConsultMinutes: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = QueueCareTheme.semanticColors
    var name by remember { mutableStateOf("") }
    var prefix by remember { mutableStateOf("") }
    var counter by remember { mutableStateOf("") }
    var avgMinutes by remember { mutableStateOf(8f) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val cleanPrefix = prefix.trim().uppercase()
    val duplicatePrefix = cleanPrefix.isNotEmpty() &&
        existingDepartments.any { it.codePrefix.equals(cleanPrefix, ignoreCase = true) }

    fun submit() {
        val trimmedName = name.trim()
        val trimmedPrefix = prefix.trim().uppercase().filter { it.isLetterOrDigit() }.take(4)
        val trimmedCounter = counter.trim()
        when {
            trimmedName.isEmpty() -> errorText = "Enter a department name (e.g., Dermatology)."
            trimmedPrefix.length < 2 -> errorText = "Prefix must be 2–4 characters (e.g., DRM)."
            else -> {
                onAddDepartment(
                    trimmedName,
                    trimmedPrefix,
                    trimmedCounter.ifEmpty { "Room ${101 + existingDepartments.size}" },
                    avgMinutes.roundToInt().coerceIn(2, 30),
                )
                name = ""
                prefix = ""
                counter = ""
                avgMinutes = 8f
                errorText = null
            }
        }
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, semantic.cardBorder),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Add New OPD Department",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "New departments appear immediately on Patient, Staff, and Display Board views.",
                    style = MaterialTheme.typography.bodySmall,
                    color = semantic.subtleText,
                )
            }

            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    errorText = null
                },
                label = { Text("Department Name") },
                placeholder = { Text("e.g., Dermatology") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Next,
                ),
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = prefix,
                    onValueChange = { raw ->
                        prefix = raw.uppercase().filter { it.isLetterOrDigit() }.take(4)
                        errorText = null
                    },
                    label = { Text("Prefix (2–4)") },
                    placeholder = { Text("DRM") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters,
                        imeAction = ImeAction.Next,
                    ),
                    modifier = Modifier.weight(0.9f),
                )
                OutlinedTextField(
                    value = counter,
                    onValueChange = {
                        counter = it
                        errorText = null
                    },
                    label = { Text("Counter / Room") },
                    placeholder = { Text("Room 208") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Done,
                    ),
                    keyboardActions = KeyboardActions(onDone = { submit() }),
                    modifier = Modifier.weight(1.3f),
                )
            }

            if (duplicatePrefix) {
                Text(
                    text = "Warning: Prefix \"$cleanPrefix\" is already used by another department.",
                    style = MaterialTheme.typography.bodySmall,
                    color = semantic.skipped.content,
                )
            }

            ConsultTimeControl(
                minutes = avgMinutes.roundToInt().coerceIn(2, 30),
                sliderValue = avgMinutes,
                onSliderChange = { avgMinutes = it },
                onStepChange = { avgMinutes = it.coerceIn(2, 30).toFloat() },
                subtleTextColor = semantic.subtleText,
            )

            if (errorText != null) {
                Text(
                    text = errorText!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    fontWeight = FontWeight.Medium,
                )
            }

            Button(
                onClick = ::submit,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Add Department", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DepartmentSetupCard(
    department: Department,
    snapshot: QueueSnapshot,
    totalDepartments: Int,
    onUpdateDepartment: (Department) -> Unit,
    onRequestClearQueue: () -> Unit,
    onRequestDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = QueueCareTheme.semanticColors
    val waitingTokens = remember(snapshot.tokens, department.id) {
        EtaCalculator.orderedWaitingForDepartment(snapshot.tokens, department.id)
    }
    val skippedTokens = remember(snapshot.tokens, department.id) {
        EtaCalculator.skippedForDepartment(snapshot.tokens, department.id)
    }
    val calledToken = remember(snapshot.tokens, department.id) {
        EtaCalculator.currentlyCalledForDepartment(snapshot.tokens, department.id)
    }
    val emergencyWaiting = waitingTokens.count { it.priority == Priority.EMERGENCY }

    var editedName by remember(department.id, department.name) { mutableStateOf(department.name) }
    var editedPrefix by remember(department.id, department.codePrefix) { mutableStateOf(department.codePrefix) }
    var editedCounter by remember(department.id, department.counterName) { mutableStateOf(department.counterName) }
    var sliderMinutes by remember(department.id, department.avgConsultMinutes) {
        mutableStateOf(department.avgConsultMinutes.coerceIn(2, 30).toFloat())
    }
    var detailError by remember(department.id) { mutableStateOf<String?>(null) }

    val cleanEditedName = editedName.trim()
    val cleanEditedPrefix = editedPrefix.trim().uppercase().filter { it.isLetterOrDigit() }.take(4)
    val cleanEditedCounter = editedCounter.trim()
    val hasPendingTextEdits = (cleanEditedName != department.name) ||
        (cleanEditedPrefix != department.codePrefix) ||
        (cleanEditedCounter != department.counterName)

    fun saveTextEdits() {
        when {
            cleanEditedName.isEmpty() -> detailError = "Department name cannot be empty."
            cleanEditedPrefix.length < 2 -> detailError = "Prefix must be 2–4 characters."
            cleanEditedCounter.isEmpty() -> detailError = "Counter / Room cannot be empty."
            else -> {
                detailError = null
                onUpdateDepartment(
                    department.copy(
                        name = cleanEditedName,
                        codePrefix = cleanEditedPrefix,
                        counterName = cleanEditedCounter,
                    ),
                )
            }
        }
    }

    val clearableCount = waitingTokens.size + skippedTokens.size
    val canDelete = totalDepartments > 1
    val nextWaitingEta = waitingTokens.firstOrNull()?.estimatedWaitMinutes
    val tailEta = waitingTokens.lastOrNull()?.estimatedWaitMinutes

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (department.isActive) {
                MaterialTheme.colorScheme.surface
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
            },
        ),
        border = BorderStroke(
            width = if (department.isActive) 1.dp else 1.dp,
            color = if (department.isActive) semantic.cardBorder else semantic.done.border,
        ),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Top bar: Code prefix, Name, Active Switch
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (department.isActive) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            semantic.done.container
                        },
                        border = BorderStroke(
                            1.dp,
                            if (department.isActive) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                            } else {
                                semantic.done.border
                            },
                        ),
                    ) {
                        TokenCodeText(
                            code = department.codePrefix,
                            fontSize = 18.sp,
                            color = if (department.isActive) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                semantic.done.content
                            },
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = department.name,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "${department.counterName}  •  Next token #${department.nextSequence.toString().padStart(3, '0')}",
                            style = MaterialTheme.typography.bodySmall,
                            color = semantic.subtleText,
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PillBadge(
                        text = if (department.isActive) "ACTIVE" else "PAUSED",
                        colors = if (department.isActive) semantic.called else semantic.done,
                    )
                    Switch(
                        checked = department.isActive,
                        onCheckedChange = { active ->
                            onUpdateDepartment(department.copy(isActive = active))
                        },
                    )
                }
            }

            // Live department queue badges
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                PillBadge(
                    text = if (calledToken != null) "SERVING ${calledToken.code}" else "COUNTER IDLE",
                    colors = if (calledToken != null) semantic.called else semantic.done,
                )
                PillBadge(
                    text = "${waitingTokens.size} WAITING",
                    colors = semantic.waiting,
                )
                if (emergencyWaiting > 0) {
                    PillBadge(
                        text = "$emergencyWaiting EMERGENCY",
                        colors = semantic.emergency,
                    )
                }
                if (skippedTokens.isNotEmpty()) {
                    PillBadge(
                        text = "${skippedTokens.size} SKIPPED",
                        colors = semantic.skipped,
                    )
                }
                if (nextWaitingEta != null) {
                    val rangeText = if (tailEta != null && tailEta > nextWaitingEta) {
                        "ETA ~$nextWaitingEta–$tailEta MIN"
                    } else {
                        "NEXT ETA ~$nextWaitingEta MIN"
                    }
                    PillBadge(
                        text = rangeText,
                        colors = StatusColorPair(
                            container = MaterialTheme.colorScheme.secondaryContainer,
                            content = MaterialTheme.colorScheme.onSecondaryContainer,
                            border = MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f),
                        ),
                    )
                }
            }

            // Instant Avg Consult Time Control (recomputes ETAs across all tabs immediately)
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, semantic.cardBorder.copy(alpha = 0.7f)),
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                    ConsultTimeControl(
                        minutes = department.avgConsultMinutes,
                        sliderValue = sliderMinutes,
                        onSliderChange = { raw ->
                            sliderMinutes = raw
                            val rounded = raw.roundToInt().coerceIn(2, 30)
                            if (rounded != department.avgConsultMinutes) {
                                onUpdateDepartment(department.copy(avgConsultMinutes = rounded))
                            }
                        },
                        onStepChange = { target ->
                            val clamped = target.coerceIn(2, 30)
                            sliderMinutes = clamped.toFloat()
                            if (clamped != department.avgConsultMinutes) {
                                onUpdateDepartment(department.copy(avgConsultMinutes = clamped))
                            }
                        },
                        subtleTextColor = semantic.subtleText,
                    )
                }
            }

            // Editable Name / Prefix / Counter fields (responsive for mobile & desktop)
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                if (maxWidth >= 520.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = editedName,
                            onValueChange = {
                                editedName = it
                                detailError = null
                            },
                            label = { Text("Department Name") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Next,
                            ),
                            modifier = Modifier.weight(1.4f),
                        )
                        OutlinedTextField(
                            value = editedPrefix,
                            onValueChange = { raw ->
                                editedPrefix = raw.uppercase().filter { it.isLetterOrDigit() }.take(4)
                                detailError = null
                            },
                            label = { Text("Prefix") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Characters,
                                imeAction = ImeAction.Next,
                            ),
                            modifier = Modifier.weight(0.75f),
                        )
                        OutlinedTextField(
                            value = editedCounter,
                            onValueChange = {
                                editedCounter = it
                                detailError = null
                            },
                            label = { Text("Counter / Room") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Done,
                            ),
                            keyboardActions = KeyboardActions(onDone = { saveTextEdits() }),
                            modifier = Modifier.weight(1.1f),
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = editedName,
                            onValueChange = {
                                editedName = it
                                detailError = null
                            },
                            label = { Text("Department Name") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Words,
                                imeAction = ImeAction.Next,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedTextField(
                                value = editedPrefix,
                                onValueChange = { raw ->
                                    editedPrefix = raw.uppercase().filter { it.isLetterOrDigit() }.take(4)
                                    detailError = null
                                },
                                label = { Text("Prefix") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Characters,
                                    imeAction = ImeAction.Next,
                                ),
                                modifier = Modifier.weight(0.85f),
                            )
                            OutlinedTextField(
                                value = editedCounter,
                                onValueChange = {
                                    editedCounter = it
                                    detailError = null
                                },
                                label = { Text("Counter / Room") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Words,
                                    imeAction = ImeAction.Done,
                                ),
                                keyboardActions = KeyboardActions(onDone = { saveTextEdits() }),
                                modifier = Modifier.weight(1.35f),
                            )
                        }
                    }
                }
            }

            if (detailError != null) {
                Text(
                    text = detailError!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }

            // Footer Actions
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (hasPendingTextEdits) {
                    Button(onClick = ::saveTextEdits) {
                        Text("Save Details", fontWeight = FontWeight.Bold)
                    }
                    TextButton(
                        onClick = {
                            editedName = department.name
                            editedPrefix = department.codePrefix
                            editedCounter = department.counterName
                            detailError = null
                        },
                    ) {
                        Text("Discard")
                    }
                }

                Spacer(modifier = Modifier.weight(1f, fill = false))

                OutlinedButton(
                    onClick = onRequestClearQueue,
                    enabled = clearableCount > 0,
                ) {
                    Text("Clear Queue ($clearableCount)")
                }

                OutlinedButton(
                    onClick = onRequestDelete,
                    enabled = canDelete,
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error,
                    ),
                    border = BorderStroke(
                        1.dp,
                        if (canDelete) {
                            MaterialTheme.colorScheme.error.copy(alpha = 0.6f)
                        } else {
                            semantic.cardBorder
                        },
                    ),
                ) {
                    Text(if (canDelete) "Delete Dept" else "Keep 1+ Dept")
                }
            }
        }
    }
}

@Composable
private fun ConsultTimeControl(
    minutes: Int,
    sliderValue: Float,
    onSliderChange: (Float) -> Unit,
    onStepChange: (Int) -> Unit,
    subtleTextColor: androidx.compose.ui.graphics.Color,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    text = "Avg Consult Time",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = "Adjusting immediately recalculates waiting ETAs",
                    style = MaterialTheme.typography.bodySmall,
                    color = subtleTextColor,
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                OutlinedButton(
                    onClick = { onStepChange(minutes - 1) },
                    enabled = minutes > 2,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    modifier = Modifier.height(34.dp),
                ) {
                    Text("−", fontWeight = FontWeight.Bold)
                }
                Text(
                    text = "$minutes min",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.ExtraBold,
                    fontFamily = FontFamily.Monospace,
                    color = MaterialTheme.colorScheme.primary,
                )
                OutlinedButton(
                    onClick = { onStepChange(minutes + 1) },
                    enabled = minutes < 30,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    modifier = Modifier.height(34.dp),
                ) {
                    Text("+", fontWeight = FontWeight.Bold)
                }
            }
        }

        Slider(
            value = sliderValue.coerceIn(2f, 30f),
            onValueChange = onSliderChange,
            valueRange = 2f..30f,
            steps = 27,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "2 min (Fast)",
                style = MaterialTheme.typography.labelSmall,
                color = subtleTextColor,
            )
            Text(
                text = "15 min",
                style = MaterialTheme.typography.labelSmall,
                color = subtleTextColor,
            )
            Text(
                text = "30 min (Long)",
                style = MaterialTheme.typography.labelSmall,
                color = subtleTextColor,
            )
        }
    }
}
