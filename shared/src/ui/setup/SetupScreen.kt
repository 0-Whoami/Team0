package com.team0.queuecare.ui.setup

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.team0.queuecare.domain.AppLanguage
import com.team0.queuecare.domain.AppPreferences
import com.team0.queuecare.domain.BoardThemeMode
import com.team0.queuecare.domain.Department
import com.team0.queuecare.domain.EtaCalculator
import com.team0.queuecare.domain.QueueAction
import com.team0.queuecare.domain.QueueSnapshot
import com.team0.queuecare.i18n.LocalAppStrings
import com.team0.queuecare.theme.QueueCareTheme
import com.team0.queuecare.ui.components.ConfirmActionDialog
import com.team0.queuecare.ui.components.HospitalFooter
import kotlinx.coroutines.delay

private sealed interface PendingSetupConfirm {
    data class ClearQueue(val department: Department, val tokenCount: Int) : PendingSetupConfirm
    data class DeleteDepartment(val department: Department, val tokenCount: Int) : PendingSetupConfirm
    data object ResetAllData : PendingSetupConfirm
}

@Composable
fun SetupScreen(
    snapshot: QueueSnapshot,
    preferences: AppPreferences,
    onSelectBoardTheme: (BoardThemeMode) -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onToggleTts: (Boolean) -> Unit,
    onDispatch: (QueueAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    var pendingConfirm by remember { mutableStateOf<PendingSetupConfirm?>(null) }
    var feedbackBanner by remember { mutableStateOf<String?>(null) }
    var feedbackTick by remember { mutableStateOf(0) }

    fun showFeedback(message: String) {
        feedbackBanner = message
        feedbackTick++
    }

    LaunchedEffect(feedbackTick) {
        if (feedbackBanner != null) {
            delay(3800L)
            feedbackBanner = null
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWide = maxWidth >= 960.dp
            val viewportHeight = maxHeight

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = viewportHeight),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = if (isWide) 24.dp else 14.dp, vertical = 16.dp),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Column(
                        modifier = Modifier.widthIn(max = 1360.dp).fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        SetupSummaryHeader(snapshot = snapshot)

                        AnimatedVisibility(
                            visible = feedbackBanner != null,
                            enter = fadeIn(tween(180)) + expandVertically(),
                            exit = fadeOut(tween(150)) + shrinkVertically(),
                        ) {
                            val semantic = QueueCareTheme.semanticColors
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.medium,
                                color = semantic.called.container,
                                border = BorderStroke(1.dp, semantic.called.border),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = feedbackBanner.orEmpty(),
                                        color = semantic.called.content,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f),
                                    )
                                    TextButton(onClick = { feedbackBanner = null }) {
                                        Text(strings.dismiss, color = semantic.called.content)
                                    }
                                }
                            }
                        }

                        if (isWide) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(18.dp),
                                verticalAlignment = Alignment.Top,
                            ) {
                                DepartmentsListSection(
                                    snapshot = snapshot,
                                    onUpdateDepartment = { updated ->
                                        onDispatch(
                                            QueueAction.UpdateDepartment(
                                                departmentId = updated.id,
                                                name = updated.name,
                                                codePrefix = updated.codePrefix,
                                                counterName = updated.counterName,
                                                avgConsultMinutes = updated.avgConsultMinutes,
                                                isActive = updated.isActive,
                                            ),
                                        )
                                    },
                                    onRequestClearQueue = { dept, count ->
                                        pendingConfirm = PendingSetupConfirm.ClearQueue(dept, count)
                                    },
                                    onRequestDelete = { dept, count ->
                                        pendingConfirm = PendingSetupConfirm.DeleteDepartment(dept, count)
                                    },
                                    modifier = Modifier.weight(1.45f),
                                )

                                Column(
                                    modifier = Modifier.weight(0.95f),
                                    verticalArrangement = Arrangement.spacedBy(16.dp),
                                ) {
                                    DisplayAndVoiceConfigCard(
                                        preferences = preferences,
                                        onSelectBoardTheme = { mode ->
                                            onSelectBoardTheme(mode)
                                            showFeedback("${strings.setupThemeLabel}: ${strings.themeLabel(mode)}")
                                        },
                                        onSelectLanguage = { lang ->
                                            onSelectLanguage(lang)
                                        },
                                        onToggleTts = onToggleTts,
                                    )

                                    SimulationControlCard(
                                        snapshot = snapshot,
                                        onToggleSimulation = { enabled, speed ->
                                            onDispatch(QueueAction.SetSimulation(enabled, speed))
                                        },
                                        onSeedCrowd = {
                                            val activeCount = snapshot.departments.count { it.isActive }
                                            onDispatch(QueueAction.SeedDemoCrowd)
                                            showFeedback(strings.setupSeedCrowdBtn(activeCount * 3))
                                        },
                                        onRequestResetAll = {
                                            pendingConfirm = PendingSetupConfirm.ResetAllData
                                        },
                                    )

                                    AddDepartmentCard(
                                        existingDepartments = snapshot.departments,
                                        onAddDepartment = { name, prefix, counter, avgMin ->
                                            onDispatch(
                                                QueueAction.AddDepartment(
                                                    name = name,
                                                    codePrefix = prefix,
                                                    counterName = counter,
                                                    avgConsultMinutes = avgMin,
                                                ),
                                            )
                                            showFeedback("$name ($prefix) • $counter")
                                        },
                                    )
                                }
                            }
                        } else {
                            DisplayAndVoiceConfigCard(
                                preferences = preferences,
                                onSelectBoardTheme = { mode ->
                                    onSelectBoardTheme(mode)
                                    showFeedback("${strings.setupThemeLabel}: ${strings.themeLabel(mode)}")
                                },
                                onSelectLanguage = onSelectLanguage,
                                onToggleTts = onToggleTts,
                            )

                            SimulationControlCard(
                                snapshot = snapshot,
                                onToggleSimulation = { enabled, speed ->
                                    onDispatch(QueueAction.SetSimulation(enabled, speed))
                                },
                                onSeedCrowd = {
                                    val activeCount = snapshot.departments.count { it.isActive }
                                    onDispatch(QueueAction.SeedDemoCrowd)
                                    showFeedback(strings.setupSeedCrowdBtn(activeCount * 3))
                                },
                                onRequestResetAll = {
                                    pendingConfirm = PendingSetupConfirm.ResetAllData
                                },
                            )

                            DepartmentsListSection(
                                snapshot = snapshot,
                                onUpdateDepartment = { updated ->
                                    onDispatch(
                                        QueueAction.UpdateDepartment(
                                            departmentId = updated.id,
                                            name = updated.name,
                                            codePrefix = updated.codePrefix,
                                            counterName = updated.counterName,
                                            avgConsultMinutes = updated.avgConsultMinutes,
                                            isActive = updated.isActive,
                                        ),
                                    )
                                },
                                onRequestClearQueue = { dept, count ->
                                    pendingConfirm = PendingSetupConfirm.ClearQueue(dept, count)
                                },
                                onRequestDelete = { dept, count ->
                                    pendingConfirm = PendingSetupConfirm.DeleteDepartment(dept, count)
                                },
                            )

                            AddDepartmentCard(
                                existingDepartments = snapshot.departments,
                                onAddDepartment = { name, prefix, counter, avgMin ->
                                    onDispatch(
                                        QueueAction.AddDepartment(
                                            name = name,
                                            codePrefix = prefix,
                                            counterName = counter,
                                            avgConsultMinutes = avgMin,
                                        ),
                                    )
                                    showFeedback("$name ($prefix) • $counter")
                                },
                            )
                        }
                    }
                }

                HospitalFooter()
            }
        }
    }

    when (val confirm = pendingConfirm) {
        is PendingSetupConfirm.ClearQueue -> {
            val deptName = strings.departmentName(confirm.department)
            ConfirmActionDialog(
                title = strings.staffClearDialogTitle(deptName),
                message = strings.staffClearDialogMsg(confirm.tokenCount, 0, deptName),
                confirmLabel = strings.staffClearQueueBtn,
                isDestructive = true,
                onConfirm = {
                    onDispatch(QueueAction.ClearDepartmentQueue(confirm.department.id))
                    pendingConfirm = null
                },
                onDismiss = { pendingConfirm = null },
            )
        }

        is PendingSetupConfirm.DeleteDepartment -> {
            val deptName = strings.departmentName(confirm.department)
            ConfirmActionDialog(
                title = "$deptName?",
                message = "${strings.setupDeleteDeptBtn}: $deptName (${confirm.department.codePrefix})",
                confirmLabel = strings.setupDeleteDeptBtn,
                isDestructive = true,
                onConfirm = {
                    onDispatch(QueueAction.DeleteDepartment(confirm.department.id))
                    pendingConfirm = null
                },
                onDismiss = { pendingConfirm = null },
            )
        }

        PendingSetupConfirm.ResetAllData -> {
            ConfirmActionDialog(
                title = strings.setupResetDialogTitle,
                message = strings.setupResetDialogMsg,
                confirmLabel = strings.setupResetAllBtn,
                isDestructive = true,
                onConfirm = {
                    onDispatch(QueueAction.ResetAllData)
                    pendingConfirm = null
                },
                onDismiss = { pendingConfirm = null },
            )
        }

        null -> Unit
    }
}

@Composable
private fun DepartmentsListSection(
    snapshot: QueueSnapshot,
    onUpdateDepartment: (Department) -> Unit,
    onRequestClearQueue: (Department, Int) -> Unit,
    onRequestDelete: (Department, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = QueueCareTheme.semanticColors
    val strings = LocalAppStrings.current

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = strings.setupDeptsHeading(snapshot.departments.size),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
            )
            Text(
                text = strings.setupDeptsEtaHint,
                style = MaterialTheme.typography.bodySmall,
                color = semantic.subtleText,
            )
        }

        snapshot.departments.forEach { dept ->
            val waitingCount = EtaCalculator.orderedWaitingForDepartment(snapshot.tokens, dept.id).size
            val skippedCount = EtaCalculator.skippedForDepartment(snapshot.tokens, dept.id).size
            val calledCount = if (EtaCalculator.currentlyCalledForDepartment(snapshot.tokens, dept.id) != null) 1 else 0

            DepartmentSetupCard(
                department = dept,
                snapshot = snapshot,
                totalDepartments = snapshot.departments.size,
                onUpdateDepartment = onUpdateDepartment,
                onRequestClearQueue = {
                    onRequestClearQueue(dept, waitingCount + skippedCount)
                },
                onRequestDelete = {
                    onRequestDelete(dept, waitingCount + skippedCount + calledCount)
                },
            )
        }
    }
}
