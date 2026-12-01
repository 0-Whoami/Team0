package com.team0.queuecare.ui.patient

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.team0.queuecare.domain.EtaCalculator
import com.team0.queuecare.domain.Priority
import com.team0.queuecare.domain.QueueAction
import com.team0.queuecare.domain.QueueSnapshot
import com.team0.queuecare.platform.BrowserBridge
import com.team0.queuecare.theme.QueueCareTheme
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlin.random.Random

@Composable
fun PatientScreen(
    snapshot: QueueSnapshot,
    myTokenId: String?,
    onSetMyTokenId: (String?) -> Unit,
    onDispatch: (QueueAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = QueueCareTheme.semanticColors
    val scrollState = rememberScrollState()
    val coroutineScope = rememberCoroutineScope()

    val deptSummaries = remember(snapshot) {
        PatientHelpers.summarizeActiveDepartments(snapshot)
    }
    val myToken = remember(snapshot.tokens, myTokenId) {
        myTokenId?.let { id -> snapshot.tokens.firstOrNull { it.id == id } }
    }
    val myDepartment = remember(snapshot.departments, myToken?.departmentId) {
        myToken?.departmentId?.let { deptId ->
            snapshot.departments.firstOrNull { it.id == deptId }
        }
    }
    val currentlyServingInMyDept = remember(snapshot.tokens, myToken?.departmentId) {
        myToken?.departmentId?.let { deptId ->
            EtaCalculator.currentlyCalledForDepartment(snapshot.tokens, deptId)
        }
    }

    var selectedDeptId by rememberSaveable { mutableStateOf<String?>(null) }
    val resolvedDeptId = remember(deptSummaries, selectedDeptId) {
        deptSummaries.firstOrNull { it.department.id == selectedDeptId }?.department?.id
            ?: deptSummaries.firstOrNull()?.department?.id
    }

    var selectedPriority by rememberSaveable { mutableStateOf(Priority.NORMAL) }
    var patientLabel by rememberSaveable { mutableStateOf("") }
    var voiceAlertEnabled by rememberSaveable { mutableStateOf(false) }
    var getTokenCardOffsetY by remember { mutableIntStateOf(0) }

    val totalWaiting = remember(deptSummaries) { deptSummaries.sumOf { it.waitingCount } }

    Box(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 16.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Patient OPD Token Portal",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onBackground,
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                ) {
                    Text(
                        text = "${deptSummaries.size} active departments  •  $totalWaiting waiting in queue",
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }

            if (myTokenId != null && myToken == null) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = semantic.skipped.container,
                    border = BorderStroke(1.dp, semantic.skipped.border),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Previously tracked token is no longer active.",
                            modifier = Modifier.weight(1f),
                            style = MaterialTheme.typography.bodySmall,
                            color = semantic.skipped.content,
                        )
                        TextButton(onClick = { onSetMyTokenId(null) }) {
                            Text("Dismiss")
                        }
                    }
                }
            }

            if (myToken != null) {
                ActiveTokenTrackerCard(
                    token = myToken,
                    department = myDepartment,
                    currentlyServingInDept = currentlyServingInMyDept,
                    voiceAlertEnabled = voiceAlertEnabled,
                    onToggleVoiceAlert = { voiceAlertEnabled = it },
                    onDispatch = onDispatch,
                    onStopTracking = { onSetMyTokenId(null) },
                    onBookAnother = {
                        coroutineScope.launch {
                            scrollState.animateScrollTo(getTokenCardOffsetY)
                        }
                    },
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .onGloballyPositioned { coords ->
                        getTokenCardOffsetY = coords.positionInParent().y.roundToInt()
                    },
            ) {
                GetTokenCard(
                    departments = deptSummaries,
                    selectedDepartmentId = resolvedDeptId,
                    onSelectDepartment = { selectedDeptId = it },
                    selectedPriority = selectedPriority,
                    onSelectPriority = { selectedPriority = it },
                    patientLabel = patientLabel,
                    onPatientLabelChange = { patientLabel = it },
                    isSecondaryForm = myToken != null,
                    onIssueToken = {
                        val targetDeptId = resolvedDeptId ?: return@GetTokenCard
                        val generatedId = "pat-${BrowserBridge.currentEpochMillis()}-${Random.nextInt(1000, 9999)}"
                        onDispatch(
                            QueueAction.IssueToken(
                                departmentId = targetDeptId,
                                priority = selectedPriority,
                                patientLabel = patientLabel,
                                tokenId = generatedId,
                            ),
                        )
                        onSetMyTokenId(generatedId)
                        patientLabel = ""
                        coroutineScope.launch {
                            scrollState.animateScrollTo(0)
                        }
                    },
                )
            }

            TrackByCodeCard(
                tokens = snapshot.tokens,
                currentMyTokenId = myTokenId,
                onSelectTokenId = { foundId ->
                    onSetMyTokenId(foundId)
                    coroutineScope.launch {
                        scrollState.animateScrollTo(0)
                    }
                },
            )

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
