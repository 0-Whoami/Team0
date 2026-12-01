package com.team0.queuecare.ui.patient

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.team0.queuecare.domain.AppLanguage
import com.team0.queuecare.domain.AppPreferences
import com.team0.queuecare.domain.BoardThemeMode
import com.team0.queuecare.domain.EtaCalculator
import com.team0.queuecare.domain.Priority
import com.team0.queuecare.domain.QueueAction
import com.team0.queuecare.domain.QueueSnapshot
import com.team0.queuecare.domain.Token
import com.team0.queuecare.domain.TokenStatus
import com.team0.queuecare.i18n.LocalAppStrings
import com.team0.queuecare.i18n.SpeechLocalizer
import com.team0.queuecare.platform.BrowserBridge
import com.team0.queuecare.theme.QueueCareTheme
import com.team0.queuecare.ui.components.ConfirmActionDialog
import com.team0.queuecare.ui.components.HospitalFooter
import com.team0.queuecare.ui.components.QueueFilterChip
import com.team0.queuecare.ui.components.ThemeDropdownSelector
import kotlinx.coroutines.launch
import kotlin.random.Random

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PatientScreen(
    snapshot: QueueSnapshot,
    myTokenIds: List<String>,
    preferences: AppPreferences,
    onAddMyTokenId: (String) -> Unit,
    onRemoveMyTokenId: (String) -> Unit,
    onSelectTheme: (BoardThemeMode) -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onTogglePatientTts: (Boolean) -> Unit,
    onDispatch: (QueueAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val semantic = QueueCareTheme.semanticColors
    val strings = LocalAppStrings.current
    val scrollState = rememberScrollState()
    val coroutineScope = rememberCoroutineScope()
    val speechSupported = remember { BrowserBridge.isSpeechSupported() }

    val deptSummaries = remember(snapshot) {
        PatientHelpers.summarizeActiveDepartments(snapshot)
    }
    val stackedTokens = remember(snapshot.tokens, myTokenIds) {
        PatientHelpers.resolveStackedTokens(snapshot.tokens, myTokenIds)
    }
    val departmentsById = remember(snapshot.departments) {
        snapshot.departments.associateBy { it.id }
    }

    var selectedDeptId by rememberSaveable { mutableStateOf<String?>(null) }
    val resolvedDeptId = remember(deptSummaries, selectedDeptId) {
        deptSummaries.firstOrNull { it.department.id == selectedDeptId }?.department?.id
            ?: deptSummaries.firstOrNull()?.department?.id
    }

    var selectedPriority by rememberSaveable { mutableStateOf(Priority.NORMAL) }
    var patientLabel by rememberSaveable { mutableStateOf("") }
    var pendingCancelToken by remember { mutableStateOf<Token?>(null) }

    // Auto-announce when one of this patient's tokens is called (if Patient Voice Alerts enabled)
    val latestAnnouncement = snapshot.latestAnnouncement
    var lastAnnouncedEventId by remember { mutableStateOf(latestAnnouncement?.eventId) }

    LaunchedEffect(latestAnnouncement?.eventId) {
        val ann = latestAnnouncement ?: return@LaunchedEffect
        if (ann.eventId == lastAnnouncedEventId) return@LaunchedEffect
        lastAnnouncedEventId = ann.eventId

        if (preferences.patientTtsEnabled && speechSupported && ann.tokenId in myTokenIds) {
            BrowserBridge.speakText(
                text = SpeechLocalizer.formatAnnouncement(ann, preferences.language),
                langTag = preferences.language.localeTag,
            )
        }
    }

    LaunchedEffect(preferences.patientTtsEnabled) {
        if (!preferences.patientTtsEnabled) {
            BrowserBridge.stopSpeech()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            BrowserBridge.stopSpeech()
        }
    }

    val totalWaiting = remember(deptSummaries) { deptSummaries.sumOf { it.waitingCount } }

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val viewportHeight = maxHeight
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .heightIn(min = viewportHeight),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                contentAlignment = Alignment.TopCenter,
            ) {
                Column(
                    modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // Simplified Header + Quick Language Switcher
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = strings.patientTitle,
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = strings.patientSubtitleStats(deptSummaries.size, totalWaiting),
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = semantic.subtleText,
                            )
                        }

                        // Compact 3-language switcher for patients (EN / বাং / हिं)
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, semantic.cardBorder),
                        ) {
                            Row(
                                modifier = Modifier.padding(3.dp),
                                horizontalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                AppLanguage.entries.forEach { lang ->
                                    val selected = strings.language == lang
                                    val langBg by animateColorAsState(
                                        targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                        animationSpec = tween(150),
                                        label = "lang_bg_${lang.name}",
                                    )
                                    val langFg by animateColorAsState(
                                        targetValue = if (selected) MaterialTheme.colorScheme.onPrimary else semantic.subtleText,
                                        animationSpec = tween(150),
                                        label = "lang_fg_${lang.name}",
                                    )
                                    Surface(
                                        onClick = { onSelectLanguage(lang) },
                                        shape = RoundedCornerShape(999.dp),
                                        color = langBg,
                                    ) {
                                        Text(
                                            text = lang.shortCode,
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = langFg,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Compact Patient Controls: Theme Dropdown + Voice Call Alerts
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, semantic.cardBorder.copy(alpha = 0.7f)),
                    ) {
                        FlowRow(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ThemeDropdownSelector(
                                selectedTheme = preferences.patientThemeMode,
                                onSelectTheme = onSelectTheme,
                                label = strings.patientThemeLabel,
                                compact = true,
                            )

                            if (speechSupported) {
                                QueueFilterChip(
                                    selected = preferences.patientTtsEnabled,
                                    onClick = {
                                        val nextEnabled = !preferences.patientTtsEnabled
                                        onTogglePatientTts(nextEnabled)
                                        if (nextEnabled) {
                                            val activeCalled = stackedTokens.firstOrNull { it.status == TokenStatus.CALLED }
                                            val text = if (activeCalled != null) {
                                                SpeechLocalizer.formatTokenSpeech(
                                                    token = activeCalled,
                                                    department = departmentsById[activeCalled.departmentId],
                                                    language = preferences.language,
                                                )
                                            } else {
                                                SpeechLocalizer.sampleTestSpeech(preferences.language)
                                            }
                                            BrowserBridge.speakText(text, langTag = preferences.language.localeTag)
                                        }
                                    },
                                    label = "${strings.patientVoiceLabel}: ${
                                        if (preferences.patientTtsEnabled) strings.patientVoiceOn else strings.patientVoiceOff
                                    }",
                                    fontSize = 12.sp,
                                )
                            }
                        }
                    }

                    // Stack of Physical Tokens for this user
                    AnimatedVisibility(
                        visible = stackedTokens.isNotEmpty(),
                        enter = fadeIn(tween(200)) + expandVertically(),
                        exit = fadeOut(tween(150)) + shrinkVertically(),
                    ) {
                        Column(
                            modifier = Modifier.animateContentSize(animationSpec = tween(220)),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = strings.myTokensHeading(stackedTokens.size),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.5.sp,
                                color = semantic.subtleText,
                            )

                            stackedTokens.forEach { token ->
                                androidx.compose.runtime.key(token.id) {
                                    val dept = departmentsById[token.departmentId]
                                    val currentlyServing = EtaCalculator.currentlyCalledForDepartment(
                                        snapshot.tokens,
                                        token.departmentId,
                                    )
                                    PhysicalTokenCard(
                                        token = token,
                                        department = dept,
                                        currentlyServingInDept = currentlyServing,
                                        onDispatch = onDispatch,
                                        onRequestCancel = { pendingCancelToken = token },
                                        onRemoveFromStack = { onRemoveMyTokenId(token.id) },
                                    )
                                }
                            }
                        }
                    }

                    // Simplified Get Token Form
                    GetTokenCard(
                        departments = deptSummaries,
                        selectedDepartmentId = resolvedDeptId,
                        onSelectDepartment = { selectedDeptId = it },
                        selectedPriority = selectedPriority,
                        onSelectPriority = { selectedPriority = it },
                        patientLabel = patientLabel,
                        onPatientLabelChange = { patientLabel = it },
                        isSecondaryForm = stackedTokens.isNotEmpty(),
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
                            onAddMyTokenId(generatedId)
                            patientLabel = ""
                            coroutineScope.launch {
                                scrollState.animateScrollTo(0)
                            }
                        },
                    )

                    // Compact Track Existing Token bar
                    TrackByCodeCard(
                        tokens = snapshot.tokens,
                        onAddTrackedTokenId = { foundId ->
                            onAddMyTokenId(foundId)
                            coroutineScope.launch {
                                scrollState.animateScrollTo(0)
                            }
                        },
                    )
                }
            }

            HospitalFooter()
        }
    }

    pendingCancelToken?.let { tokenToCancel ->
        val deptName = departmentsById[tokenToCancel.departmentId]
            ?.let { strings.departmentName(it) }
            ?: "OPD"
        val posText = PatientHelpers.formatPositionText(
            queuePosition = tokenToCancel.queuePosition,
            status = tokenToCancel.status,
            strings = strings,
        )
        ConfirmActionDialog(
            title = strings.cancelTicketWarningTitle(tokenToCancel.code),
            message = strings.cancelTicketWarningMsg(deptName, posText),
            confirmLabel = strings.confirmCancelTicketBtn,
            isDestructive = true,
            onConfirm = {
                onDispatch(QueueAction.CancelToken(tokenToCancel.id))
                onRemoveMyTokenId(tokenToCancel.id)
                pendingCancelToken = null
            },
            onDismiss = { pendingCancelToken = null },
        )
    }
}
