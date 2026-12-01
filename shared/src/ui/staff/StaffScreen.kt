package com.team0.queuecare.ui.staff

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.team0.queuecare.domain.EtaCalculator
import com.team0.queuecare.domain.QueueAction
import com.team0.queuecare.domain.QueueSnapshot
import com.team0.queuecare.ui.components.TokenCodeText

@Composable
fun StaffScreen(
    snapshot: QueueSnapshot,
    nowEpochMs: Long,
    onDispatch: (QueueAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val firstDept = snapshot.departments.firstOrNull { it.isActive }
    val called = firstDept?.let { EtaCalculator.currentlyCalledForDepartment(snapshot.tokens, it.id) }
    val waitingCount = firstDept?.let { EtaCalculator.orderedWaitingForDepartment(snapshot.tokens, it.id).size } ?: 0

    Column(
        modifier = modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Staff Console (Track B Placeholder)",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )
        Text("Active Dept: ${firstDept?.name ?: "None"} | Waiting: $waitingCount | Clock ms: $nowEpochMs")
        if (called != null) {
            TokenCodeText(code = "Serving: ${called.code}")
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (firstDept != null) {
                Button(onClick = { onDispatch(QueueAction.CallNext(firstDept.id)) }) {
                    Text("Call Next")
                }
            }
            if (called != null) {
                Button(onClick = { onDispatch(QueueAction.MarkDone(called.id)) }) {
                    Text("Mark Done")
                }
            }
        }
    }
}
