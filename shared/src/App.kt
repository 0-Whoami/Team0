package com.team0.queuecare

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.team0.queuecare.domain.AppRoute
import com.team0.queuecare.i18n.LocalAppStrings
import com.team0.queuecare.i18n.stringsFor
import com.team0.queuecare.platform.BrowserBridge
import com.team0.queuecare.state.LiveSimulator
import com.team0.queuecare.state.QueueStore
import com.team0.queuecare.theme.QueueCareTheme
import com.team0.queuecare.ui.board.DisplayBoardScreen
import com.team0.queuecare.ui.components.QueueFilterChip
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
    val preferences by QueueStore.preferences.collectAsState()
    val myTokenIds by QueueStore.myTokenIds.collectAsState()
    val nowEpochMs by QueueStore.nowEpochMs.collectAsState()

    var currentRoute by remember {
        val initialHash = BrowserBridge.currentHash()
        val resolved = AppRoute.fromHash(initialHash)
        if (initialHash.isBlank()) {
            BrowserBridge.setHash(resolved.hash)
        }
        mutableStateOf(resolved)
    }

    var isFullscreen by remember { mutableStateOf(BrowserBridge.isFullscreen()) }

    DisposableEffect(Unit) {
        QueueStore.ensureBroadcastSubscription()
        val unsubHash = BrowserBridge.subscribeHashChange { newHash ->
            currentRoute = AppRoute.fromHash(newHash)
        }
        val unsubFullscreen = BrowserBridge.subscribeFullscreenChange { fullscreen ->
            isFullscreen = fullscreen
        }
        onDispose {
            unsubHash()
            unsubFullscreen()
        }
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

    val strings = remember(preferences.language) { stringsFor(preferences.language) }
    val activeThemeMode = when (currentRoute) {
        AppRoute.PATIENT -> preferences.patientThemeMode
        AppRoute.STAFF -> preferences.staffThemeMode
        AppRoute.BOARD -> preferences.boardThemeMode
        AppRoute.SETUP -> preferences.staffThemeMode
    }
    val hideTopNavForBoardFullscreen = currentRoute == AppRoute.BOARD && isFullscreen

    CompositionLocalProvider(LocalAppStrings provides strings) {
        QueueCareTheme(
            mode = activeThemeMode,
            language = preferences.language,
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background,
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    AnimatedVisibility(
                        visible = !hideTopNavForBoardFullscreen,
                        enter = fadeIn(tween(180)) + expandVertically(),
                        exit = fadeOut(tween(150)) + shrinkVertically(),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            TopNavBar(
                                currentRoute = currentRoute,
                                simulationEnabled = snapshot.simulationEnabled,
                                onNavigate = { route ->
                                    currentRoute = route
                                    BrowserBridge.setHash(route.hash)
                                },
                                onOpenPatientTab = {
                                    BrowserBridge.openHashInNewTab(AppRoute.PATIENT.hash)
                                },
                                onOpenBoardTab = {
                                    BrowserBridge.openHashInNewTab(AppRoute.BOARD.hash)
                                },
                            )

                            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
                        }
                    }

                    AnimatedContent(
                        targetState = currentRoute,
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        transitionSpec = {
                            fadeIn(animationSpec = tween(180)) togetherWith fadeOut(animationSpec = tween(120))
                        },
                        label = "route_transition",
                    ) { route ->
                        when (route) {
                            AppRoute.PATIENT -> PatientScreen(
                                snapshot = snapshot,
                                myTokenIds = myTokenIds,
                                preferences = preferences,
                                onAddMyTokenId = QueueStore::addMyTokenId,
                                onRemoveMyTokenId = QueueStore::removeMyTokenId,
                                onSelectTheme = QueueStore::setPatientThemeMode,
                                onSelectLanguage = QueueStore::setLanguage,
                                onTogglePatientTts = QueueStore::setPatientTtsEnabled,
                                onDispatch = { QueueStore.dispatch(it) },
                            )
                            AppRoute.STAFF -> StaffScreen(
                                snapshot = snapshot,
                                nowEpochMs = nowEpochMs,
                                themeMode = preferences.staffThemeMode,
                                onSelectTheme = QueueStore::setStaffThemeMode,
                                onDispatch = { QueueStore.dispatch(it) },
                            )
                            AppRoute.BOARD -> DisplayBoardScreen(
                                snapshot = snapshot,
                                nowEpochMs = nowEpochMs,
                                preferences = preferences,
                                isFullscreen = isFullscreen,
                            )
                            AppRoute.SETUP -> SetupScreen(
                                snapshot = snapshot,
                                preferences = preferences,
                                onSelectBoardTheme = QueueStore::setBoardThemeMode,
                                onSelectLanguage = QueueStore::setLanguage,
                                onToggleTts = QueueStore::setTtsEnabled,
                                onDispatch = { QueueStore.dispatch(it) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TopNavBar(
    currentRoute: AppRoute,
    simulationEnabled: Boolean,
    onNavigate: (AppRoute) -> Unit,
    onOpenPatientTab: () -> Unit,
    onOpenBoardTab: () -> Unit,
) {
    val strings = LocalAppStrings.current
    Surface(
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val isWide = maxWidth >= 820.dp
            if (isWide) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    BrandLogoButton(
                        title = strings.appBrandTitle,
                        simulationEnabled = simulationEnabled,
                        liveSimTag = strings.liveSimTag,
                        onClick = { onNavigate(AppRoute.PATIENT) },
                    )
                    Spacer(modifier = Modifier.width(6.dp))

                    AppRoute.entries.forEach { route ->
                        QueueFilterChip(
                            selected = currentRoute == route,
                            onClick = { onNavigate(route) },
                            label = strings.routeLabel(route),
                        )
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    if (currentRoute == AppRoute.STAFF || currentRoute == AppRoute.SETUP) {
                        OutlinedButton(onClick = onOpenPatientTab) {
                            Text(strings.openPatientTab)
                        }
                    }

                    if (currentRoute != AppRoute.BOARD) {
                        FilledTonalButton(
                            onClick = onOpenBoardTab,
                            colors = ButtonDefaults.filledTonalButtonColors(),
                        ) {
                            Text(strings.openBoardTab)
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        BrandLogoButton(
                            title = strings.appBrandTitle,
                            simulationEnabled = simulationEnabled,
                            liveSimTag = strings.liveSimTag,
                            onClick = { onNavigate(AppRoute.PATIENT) },
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (currentRoute == AppRoute.STAFF || currentRoute == AppRoute.SETUP) {
                                OutlinedButton(
                                    onClick = onOpenPatientTab,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.height(32.dp),
                                ) {
                                    Text(strings.openPatientTab, fontSize = 11.sp)
                                }
                            }
                            if (currentRoute != AppRoute.BOARD) {
                                FilledTonalButton(
                                    onClick = onOpenBoardTab,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.height(32.dp),
                                ) {
                                    Text(strings.openBoardTab, fontSize = 11.sp)
                                }
                            }
                        }
                    }

                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        AppRoute.entries.forEach { route ->
                            QueueFilterChip(
                                selected = currentRoute == route,
                                onClick = { onNavigate(route) },
                                label = strings.routeLabel(route),
                                fontSize = 12.sp,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BrandLogoButton(
    title: String,
    simulationEnabled: Boolean,
    liveSimTag: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            modifier = Modifier.size(26.dp),
            shape = RoundedCornerShape(7.dp),
            color = MaterialTheme.colorScheme.primary,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = "+",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            }
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.primary,
        )
        AnimatedVisibility(
            visible = simulationEnabled,
            enter = fadeIn(tween(180)) + expandHorizontally(),
            exit = fadeOut(tween(140)) + shrinkHorizontally(),
        ) {
            Surface(
                color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.15f),
                shape = MaterialTheme.shapes.small,
            ) {
                Text(
                    text = liveSimTag,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.tertiary,
                )
            }
        }
    }
}
