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
import com.team0.queuecare.domain.AppLanguage
import com.team0.queuecare.domain.AppPreferences
import com.team0.queuecare.domain.BoardThemeMode
import com.team0.queuecare.domain.Department
import com.team0.queuecare.domain.EtaCalculator
import com.team0.queuecare.domain.Priority
import com.team0.queuecare.domain.QueueSnapshot
import com.team0.queuecare.domain.TokenStatus
import com.team0.queuecare.i18n.LocalAppStrings
import com.team0.queuecare.i18n.SpeechLocalizer
import com.team0.queuecare.platform.BrowserBridge
import com.team0.queuecare.state.QueueStore
import com.team0.queuecare.theme.QueueCareTheme
import com.team0.queuecare.ui.components.PillBadge
import com.team0.queuecare.ui.components.TokenCodeText
import kotlin.math.roundToInt

@Composable
fun SetupSummaryHeader(
    snapshot: QueueSnapshot,
    modifier: Modifier = Modifier,
) {
    val semantic = QueueCareTheme.semanticColors
    val strings = LocalAppStrings.current
    val activeCount = snapshot.departments.count { it.isActive }
    val waitingCount = snapshot.tokens.count { it.status == TokenStatus.WAITING }
    val calledCount = snapshot.tokens.count { it.status == TokenStatus.CALLED }

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, semantic.cardBorder),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = strings.setupTitle,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = strings.setupSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = semantic.subtleText,
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PillBadge(text = "$activeCount ${strings.staffActiveLabel.uppercase()}", colors = semantic.called)
                PillBadge(text = "$waitingCount ${strings.staffWaitingLabel.uppercase()}", colors = semantic.waiting)
                PillBadge(text = "$calledCount ${strings.statusCalled.uppercase()}", colors = semantic.normal)
                PillBadge(
                    text = if (snapshot.simulationEnabled) {
                        "${strings.liveSimTag} (${snapshot.simulationSpeedMultiplier}X)"
                    } else {
                        "SIM OFF"
                    },
                    colors = if (snapshot.simulationEnabled) semantic.called else semantic.done,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DisplayAndVoiceConfigCard(
    preferences: AppPreferences,
    onSelectBoardTheme: (BoardThemeMode) -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onToggleTts: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = QueueCareTheme.semanticColors
    val strings = LocalAppStrings.current
    val speechSupported = remember { BrowserBridge.isSpeechSupported() }

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, semantic.cardBorder),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = strings.setupConfigTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = strings.setupConfigSubtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = semantic.subtleText,
                )
            }

            // 1. Display Board Theme selector (Display Board only)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = strings.setupThemeLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    BoardThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = preferences.boardThemeMode == mode,
                            onClick = { onSelectBoardTheme(mode) },
                            label = {
                                Text(
                                    text = strings.themeLabel(mode),
                                    fontWeight = if (preferences.boardThemeMode == mode) FontWeight.Bold else FontWeight.Medium,
                                )
                            },
                        )
                    }
                }
            }

            HorizontalDivider(color = semantic.cardBorder.copy(alpha = 0.55f))

            // 2. Language selector
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = strings.setupLanguageLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    AppLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = preferences.language == lang,
                            onClick = { onSelectLanguage(lang) },
                            label = {
                                Text(
                                    text = lang.nativeName,
                                    fontWeight = if (preferences.language == lang) FontWeight.Bold else FontWeight.Medium,
                                )
                            },
                        )
                    }
                }
            }

            HorizontalDivider(color = semantic.cardBorder.copy(alpha = 0.55f))

            // 3. Voice Announcement Toggle + Test Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = strings.setupVoiceLabel,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = when {
                            !speechSupported -> strings.setupVoiceUnsupported
                            preferences.ttsEnabled -> strings.setupVoiceEnabledDesc
                            else -> strings.setupVoiceDisabledDesc
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = semantic.subtleText,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Switch(
                    checked = preferences.ttsEnabled,
                    enabled = speechSupported,
                    onCheckedChange = { enabled ->
                        onToggleTts(enabled)
                        if (!enabled) BrowserBridge.stopSpeech()
                    },
                )
            }

            if (speechSupported) {
                FilledTonalButton(
                    onClick = {
                        BrowserBridge.speakText(
                            text = SpeechLocalizer.sampleTestSpeech(preferences.language),
                            langTag = preferences.language.localeTag,
                        )
                    },
                    enabled = preferences.ttsEnabled,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "${strings.setupTestVoiceBtn} (${preferences.language.nativeName})",
                        fontWeight = FontWeight.Bold,
                    )
                }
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
    val strings = LocalAppStrings.current
    val activeDeptsCount = snapshot.departments.count { it.isActive }
    val speedOptions = listOf(1, 2, 3, 5)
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
                        text = strings.setupSimTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = if (snapshot.simulationEnabled) {
                            strings.setupSimSubtitleOn(intervalSeconds)
                        } else {
                            strings.setupSimSubtitleOff
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = semantic.subtleText,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Switch(
                    checked = snapshot.simulationEnabled,
                    onCheckedChange = { enabled ->
                        onToggleSimulation(enabled, snapshot.simulationSpeedMultiplier)
                    },
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = strings.setupSimSpeedLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    speedOptions.forEach { multiplier ->
                        FilterChip(
                            selected = snapshot.simulationSpeedMultiplier == multiplier,
                            onClick = {
                                onToggleSimulation(snapshot.simulationEnabled, multiplier)
                            },
                            label = {
                                Text(
                                    text = "${multiplier}x",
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
                    text = strings.setupDemoPresetsLabel,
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
                            strings.setupSeedCrowdBtn(activeDeptsCount * 3)
                        } else {
                            strings.setupSeedCrowdDisabled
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
                        text = strings.setupResetAllBtn,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            Text(
                text = "Sync v${snapshot.version} • ${BrowserBridge.formatClockTime(snapshot.updatedAtEpochMs)} • ${QueueStore.tabId.takeLast(8)}",
                style = MaterialTheme.typography.labelSmall,
                fontFamily = FontFamily.Monospace,
                color = semantic.subtleText,
            )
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
    val strings = LocalAppStrings.current
    var name by remember { mutableStateOf("") }
    var prefix by remember { mutableStateOf("") }
    var counter by remember { mutableStateOf("") }
    var avgMinutes by remember { mutableStateOf(8f) }
    var errorText by remember { mutableStateOf<String?>(null) }

    fun submit() {
        val trimmedName = name.trim()
        val trimmedPrefix = prefix.trim().uppercase().filter { it.isLetterOrDigit() }.take(4)
        val trimmedCounter = counter.trim()
        when {
            trimmedName.isEmpty() -> errorText = "Enter a department name."
            trimmedPrefix.length < 2 -> errorText = "Prefix must be 2–4 characters."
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
                    text = strings.setupAddDeptTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = strings.setupAddDeptSubtitle,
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
                label = { Text(strings.setupDeptNameLabel) },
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
                    label = { Text(strings.setupPrefixLabel) },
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
                    label = { Text(strings.setupCounterLabel) },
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

            ConsultTimeControl(
                label = strings.setupAvgConsultLabel,
                minutes = avgMinutes.roundToInt().coerceIn(2, 30),
                sliderValue = avgMinutes,
                onSliderChange = { avgMinutes = it },
                onStepChange = { avgMinutes = it.coerceIn(2, 30).toFloat() },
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
                Text(strings.setupAddDeptBtn, fontWeight = FontWeight.Bold)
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
    val strings = LocalAppStrings.current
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
            width = 1.dp,
            color = if (department.isActive) semantic.cardBorder else semantic.done.border,
        ),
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
                    ) {
                        TokenCodeText(
                            code = department.codePrefix,
                            fontSize = 17.sp,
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
                            text = strings.departmentName(department),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = buildString {
                                append(strings.counterLabel(department.counterName))
                                append("  •  ")
                                append(if (calledToken != null) "${strings.nowServingShort}: ${calledToken.code}" else strings.staffCounterIdle)
                                append("  •  ${waitingTokens.size} ${strings.waitingShort}")
                                if (emergencyWaiting > 0) append(" ($emergencyWaiting ${Priority.EMERGENCY.shortCode})")
                            },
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
                        text = if (department.isActive) strings.setupActiveSwitchLabel else strings.setupPausedSwitchLabel,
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

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                border = BorderStroke(1.dp, semantic.cardBorder.copy(alpha = 0.65f)),
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                    ConsultTimeControl(
                        label = strings.setupAvgConsultLabel,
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
                    )
                }
            }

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
                            label = { Text(strings.setupDeptNameLabel) },
                            singleLine = true,
                            modifier = Modifier.weight(1.4f),
                        )
                        OutlinedTextField(
                            value = editedPrefix,
                            onValueChange = { raw ->
                                editedPrefix = raw.uppercase().filter { it.isLetterOrDigit() }.take(4)
                                detailError = null
                            },
                            label = { Text(strings.setupPrefixLabel) },
                            singleLine = true,
                            modifier = Modifier.weight(0.75f),
                        )
                        OutlinedTextField(
                            value = editedCounter,
                            onValueChange = {
                                editedCounter = it
                                detailError = null
                            },
                            label = { Text(strings.setupCounterLabel) },
                            singleLine = true,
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
                            label = { Text(strings.setupDeptNameLabel) },
                            singleLine = true,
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
                                label = { Text(strings.setupPrefixLabel) },
                                singleLine = true,
                                modifier = Modifier.weight(0.85f),
                            )
                            OutlinedTextField(
                                value = editedCounter,
                                onValueChange = {
                                    editedCounter = it
                                    detailError = null
                                },
                                label = { Text(strings.setupCounterLabel) },
                                singleLine = true,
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

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (hasPendingTextEdits) {
                    Button(onClick = ::saveTextEdits) {
                        Text(strings.saveDetails, fontWeight = FontWeight.Bold)
                    }
                    TextButton(
                        onClick = {
                            editedName = department.name
                            editedPrefix = department.codePrefix
                            editedCounter = department.counterName
                            detailError = null
                        },
                    ) {
                        Text(strings.discard)
                    }
                }

                Spacer(modifier = Modifier.weight(1f, fill = false))

                OutlinedButton(
                    onClick = onRequestClearQueue,
                    enabled = clearableCount > 0,
                ) {
                    Text(strings.setupClearQueueCountBtn(clearableCount))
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
                    Text(if (canDelete) strings.setupDeleteDeptBtn else strings.setupKeepOneDeptBtn)
                }
            }
        }
    }
}

@Composable
private fun ConsultTimeControl(
    label: String,
    minutes: Int,
    sliderValue: Float,
    onSliderChange: (Float) -> Unit,
    onStepChange: (Int) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
            )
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
    }
}
