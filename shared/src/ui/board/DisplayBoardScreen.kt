package com.team0.queuecare.ui.board

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.team0.queuecare.domain.BoardThemeMode
import com.team0.queuecare.domain.EtaCalculator
import com.team0.queuecare.domain.QueueSnapshot
import com.team0.queuecare.platform.BrowserBridge
import com.team0.queuecare.ui.components.TokenCodeText

@Composable
fun DisplayBoardScreen(
    snapshot: QueueSnapshot,
    nowEpochMs: Long,
    themeMode: BoardThemeMode,
    onSelectTheme: (BoardThemeMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "OPD Waiting-Hall Display Board (Track C Placeholder)",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
        )
        Text("Clock: ${BrowserBridge.formatClockTime(nowEpochMs)} | Theme: ${themeMode.label}")
        snapshot.departments.filter { it.isActive }.forEach { dept ->
            val current = EtaCalculator.currentlyCalledForDepartment(snapshot.tokens, dept.id)
            TokenCodeText(
                code = "${dept.name}: ${current?.code ?: "---"} (${dept.counterName})",
                fontSize = 28.sp,
            )
        }
    }
}
