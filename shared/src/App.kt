package com.team0.queuecare

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.team0.queuecare.domain.AppRoute
import com.team0.queuecare.domain.BoardThemeMode
import com.team0.queuecare.platform.BrowserBridge
import com.team0.queuecare.state.LiveSimulator
import com.team0.queuecare.state.QueueStore
import com.team0.queuecare.theme.QueueCareTheme
import com.team0.queuecare.ui.board.DisplayBoardScreen
import com.team0.queuecare.ui.patient.PatientScreen
import com.team0.queuecare.ui.setup.SetupScreen
import com.team0.queuecare.ui.staff.StaffScreen
import kotlinx.coroutines.delay
import org.jetbrains.compose.reload.DevelopmentEntryPoint

@Composable
@Preview
@DevelopmentEntryPoint
fun App() {
    val snapshot by QueueStore.snapshot.collectAsState()
    val themeMode by QueueStore.themeMode.collectAsState()
    val myTokenId by QueueStore.myTokenId.collectAsState()
    val nowEpochMs by QueueStore.nowEpochMs.collectAsState()

    var currentRoute by remember {
        val initialHash = BrowserBridge.currentHash()
        val resolved = AppRoute.fromHash(initialHash)
        if (initialHash.isBlank()) {
            BrowserBridge.setHash(resolved.hash)
        }
        mutableStateOf(resolved)
    }

    DisposableEffect(Unit) {
        QueueStore.ensureBroadcastSubscription()
        val unsubHash = BrowserBridge.subscribeHashChange { newHash ->
            currentRoute = AppRoute.fromHash(newHash)
        }
        onDispose { unsubHash() }
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1000L)
            QueueStore.tickClock()
        }
    }

    LaunchedEffect(Unit) {
        LiveSimulator.runLoop()
    }

    val effectiveTheme = if (currentRoute == AppRoute.BOARD) {
        themeMode
    } else if (themeMode == BoardThemeMode.DARK_BOARD) {
        BoardThemeMode.CALM_MEDICAL
    } else {
        themeMode
    }

    QueueCareTheme(mode = effectiveTheme) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                TopNavBar(
                    currentRoute = currentRoute,
                    themeMode = themeMode,
                    simulationEnabled = snapshot.simulationEnabled,
                    onNavigate = { route ->
                        currentRoute = route
                        BrowserBridge.setHash(route.hash)
                    },
                    onOpenBoardTab = {
                        BrowserBridge.openHashInNewTab(AppRoute.BOARD.hash)
                    },
                    onCycleTheme = {
                        val all = BoardThemeMode.entries
                        val next = all[(all.indexOf(themeMode) + 1) % all.size]
                        QueueStore.setThemeMode(next)
                    },
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    when (currentRoute) {
                        AppRoute.PATIENT -> PatientScreen(
                            snapshot = snapshot,
                            myTokenId = myTokenId,
                            onSetMyTokenId = QueueStore::setMyTokenId,
                            onDispatch = { QueueStore.dispatch(it) },
                        )
                        AppRoute.STAFF -> StaffScreen(
                            snapshot = snapshot,
                            nowEpochMs = nowEpochMs,
                            onDispatch = { QueueStore.dispatch(it) },
                        )
                        AppRoute.BOARD -> DisplayBoardScreen(
                            snapshot = snapshot,
                            nowEpochMs = nowEpochMs,
                            themeMode = themeMode,
                            onSelectTheme = QueueStore::setThemeMode,
                        )
                        AppRoute.SETUP -> SetupScreen(
                            snapshot = snapshot,
                            onDispatch = { QueueStore.dispatch(it) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TopNavBar(
    currentRoute: AppRoute,
    themeMode: BoardThemeMode,
    simulationEnabled: Boolean,
    onNavigate: (AppRoute) -> Unit,
    onOpenBoardTab: () -> Unit,
    onCycleTheme: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "QueueCare OPD",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.primary,
            )
            if (simulationEnabled) {
                Surface(
                    color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.15f),
                    shape = MaterialTheme.shapes.small,
                ) {
                    Text(
                        text = "LIVE SIM",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.tertiary,
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))

            AppRoute.entries.forEach { route ->
                FilterChip(
                    selected = currentRoute == route,
                    onClick = { onNavigate(route) },
                    label = {
                        Text(
                            text = route.label,
                            fontWeight = if (currentRoute == route) FontWeight.Bold else FontWeight.Medium,
                        )
                    },
                )
            }

            Spacer(modifier = Modifier.weight(1f, fill = false))

            OutlinedButton(onClick = onCycleTheme) {
                Text("Theme: ${themeMode.label}")
            }

            if (currentRoute != AppRoute.BOARD) {
                FilledTonalButton(
                    onClick = onOpenBoardTab,
                    colors = ButtonDefaults.filledTonalButtonColors(),
                ) {
                    Text("Open Board Tab")
                }
            }
        }
    }
}
