package com.team0.queuecare.ui.setup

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
import com.team0.queuecare.domain.QueueAction
import com.team0.queuecare.domain.QueueSnapshot

@Composable
fun SetupScreen(
    snapshot: QueueSnapshot,
    onDispatch: (QueueAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Department Setup & Simulation (Track D Placeholder)",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )
        Text("Departments configured: ${snapshot.departments.size} | Simulation: ${snapshot.simulationEnabled}")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = {
                    onDispatch(QueueAction.SetSimulation(!snapshot.simulationEnabled, 2))
                },
            ) {
                Text(if (snapshot.simulationEnabled) "Pause Simulation" else "Start Simulation")
            }
            Button(onClick = { onDispatch(QueueAction.SeedDemoCrowd) }) {
                Text("Seed Crowd")
            }
        }
    }
}
