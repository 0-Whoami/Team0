package com.team0.queuecare.ui.patient

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.team0.queuecare.domain.Priority
import com.team0.queuecare.domain.QueueAction
import com.team0.queuecare.domain.QueueSnapshot
import com.team0.queuecare.state.QueueStore
import com.team0.queuecare.ui.components.PriorityBadge
import com.team0.queuecare.ui.components.StatusBadge
import com.team0.queuecare.ui.components.TokenCodeText

@Composable
fun PatientScreen(
    snapshot: QueueSnapshot,
    myTokenId: String?,
    onSetMyTokenId: (String?) -> Unit,
    onDispatch: (QueueAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeDepts = snapshot.departments.filter { it.isActive }
    val myToken = snapshot.tokens.firstOrNull { it.id == myTokenId }

    Box(
        modifier = modifier.fillMaxSize().padding(16.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = "Patient OPD Token Portal (Track A Placeholder)",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )

            if (myToken != null) {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TokenCodeText(code = myToken.code)
                        StatusBadge(status = myToken.status)
                        PriorityBadge(priority = myToken.priority)
                        Text(
                            text = "Position: ${myToken.queuePosition ?: "-"} | ETA: ${myToken.estimatedWaitMinutes?.let { "$it min" } ?: "-"}",
                        )
                    }
                }
            }

            activeDepts.firstOrNull()?.let { firstDept ->
                Button(
                    onClick = {
                        val issued = QueueStore.dispatch(
                            QueueAction.IssueToken(
                                departmentId = firstDept.id,
                                priority = Priority.NORMAL,
                                patientLabel = "Walk-in Patient",
                            ),
                        )
                        if (issued != null) onSetMyTokenId(issued.id)
                    },
                ) {
                    Text("Quick Test Token (${firstDept.name})")
                }
            }
        }
    }
}
