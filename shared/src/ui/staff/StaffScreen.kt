package com.team0.queuecare.ui.staff

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.team0.queuecare.domain.BoardThemeMode
import com.team0.queuecare.domain.EtaCalculator
import com.team0.queuecare.domain.QueueAction
import com.team0.queuecare.domain.QueueEngine
import com.team0.queuecare.domain.QueueSnapshot
import com.team0.queuecare.domain.Token
import com.team0.queuecare.domain.TokenStatus
import com.team0.queuecare.i18n.LocalAppStrings
import com.team0.queuecare.theme.QueueCareTheme
import com.team0.queuecare.ui.components.ConfirmActionDialog
import com.team0.queuecare.ui.components.HospitalFooter
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.seconds

private enum class NarrowQueueTab {
    WAITING,
    SKIPPED,
    DONE,
}

@Composable
fun StaffScreen(
    snapshot: QueueSnapshot,
    nowEpochMs: Long,
    themeMode: BoardThemeMode,
    onSelectTheme: (BoardThemeMode) -> Unit,
    onDispatch: (QueueAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalAppStrings.current
    val departments = snapshot.departments
    var selectedDeptId by remember {
        mutableStateOf(
            departments.firstOrNull { it.isActive }?.id
                ?: departments.firstOrNull()?.id.orEmpty(),
        )
    }
    val selectedDept = departments.firstOrNull { it.id == selectedDeptId }
        ?: departments.firstOrNull { it.isActive }
        ?: departments.firstOrNull()

    LaunchedEffect(departments, selectedDept?.id) {
        if (selectedDept != null && selectedDept.id != selectedDeptId) {
            selectedDeptId = selectedDept.id
        }
    }

    var searchQuery by remember { mutableStateOf("") }
    var secondaryTab by remember { mutableStateOf(SecondaryQueueTab.SKIPPED) }
    var narrowTab by remember { mutableStateOf(NarrowQueueTab.WAITING) }

    var pendingSkipToken by remember { mutableStateOf<Token?>(null) }
    var showClearQueueConfirm by remember { mutableStateOf(false) }
    var showQuickIssueDialog by remember { mutableStateOf(false) }
    var showShortcutsDialog by remember { mutableStateOf(false) }

    var isSearchFocused by remember { mutableStateOf(false) }
    var isDialogFieldFocused by remember { mutableStateOf(false) }
    val isTextInputFocused = isSearchFocused || isDialogFieldFocused

    var feedbackBanner by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(feedbackBanner) {
        if (feedbackBanner != null) {
            delay(4.seconds)
            feedbackBanner = null
        }
    }

    val calledToken = selectedDept?.let {
        EtaCalculator.currentlyCalledForDepartment(snapshot.tokens, it.id)
    }
    val waitingTokens = selectedDept?.let {
        EtaCalculator.orderedWaitingForDepartment(snapshot.tokens, it.id)
    }.orEmpty()
    val skippedTokens = selectedDept?.let {
        EtaCalculator.skippedForDepartment(snapshot.tokens, it.id)
    }.orEmpty()
    val doneTokens = selectedDept?.let { dept ->
        snapshot.tokens
            .filter { it.departmentId == dept.id && it.status == TokenStatus.DONE }
            .sortedByDescending { it.completedAtEpochMs ?: it.createdAtEpochMs }
    }.orEmpty()

    val hasBlockingDialogOpen = pendingSkipToken != null ||
        showClearQueueConfirm ||
        showQuickIssueDialog ||
        showShortcutsDialog

    val rootFocusRequester = remember { FocusRequester() }

    LaunchedEffect(hasBlockingDialogOpen, isTextInputFocused) {
        if (!hasBlockingDialogOpen && !isTextInputFocused) {
            runCatching { rootFocusRequester.requestFocus() }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .focusRequester(rootFocusRequester)
            .focusable()
            .onPreviewKeyEvent { event ->
                val action = StaffShortcutResolver.fromKeyEvent(
                    event = event,
                    isTextInputFocused = isTextInputFocused,
                    hasBlockingDialogOpen = hasBlockingDialogOpen,
                ) ?: return@onPreviewKeyEvent false

                when (action) {
                    StaffShortcutAction.CallNext -> {
                        if (selectedDept != null && selectedDept.isActive && waitingTokens.isNotEmpty()) {
                            onDispatch(QueueAction.CallNext(selectedDept.id))
                        }
                        true
                    }
                    StaffShortcutAction.MarkDone -> {
                        if (calledToken != null) {
                            onDispatch(QueueAction.MarkDone(calledToken.id))
                        }
                        true
                    }
                    StaffShortcutAction.RecallCurrent -> {
                        if (calledToken != null) {
                            onDispatch(QueueAction.RecallToken(calledToken.id))
                        }
                        true
                    }
                    StaffShortcutAction.RequestSkipCurrent -> {
                        if (calledToken != null) {
                            pendingSkipToken = calledToken
                        }
                        true
                    }
                    is StaffShortcutAction.SelectDepartmentIndex -> {
                        departments.getOrNull(action.index)?.let { targetDept ->
                            selectedDeptId = targetDept.id
                            searchQuery = ""
                        }
                        true
                    }
                    StaffShortcutAction.ToggleShortcutsHelp -> {
                        if (!showQuickIssueDialog && pendingSkipToken == null && !showClearQueueConfirm) {
                            showShortcutsDialog = !showShortcutsDialog
                            true
                        } else {
                            false
                        }
                    }
                    StaffShortcutAction.DismissModal -> {
                        pendingSkipToken = null
                        showClearQueueConfirm = false
                        showQuickIssueDialog = false
                        showShortcutsDialog = false
                        isDialogFieldFocused = false
                        true
                    }
                }
            },
    ) {
        if (selectedDept == null) {
            Box(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = strings.noActiveDepartmentsPatient,
                    style = MaterialTheme.typography.titleMedium,
                    color = QueueCareTheme.semanticColors.subtleText,
                )
            }
        } else {
            BoxWithConstraints(
                modifier = Modifier.fillMaxSize(),
            ) {
                val isWideDesktop = maxWidth >= 920.dp
                val isDualQueuePanels = maxWidth >= 1120.dp
                val viewportHeight = maxHeight
                val useBoundedColumnHeights = isWideDesktop && maxHeight >= 640.dp

                val workspaceContent: @Composable (Modifier) -> Unit = { workspaceModifier ->
                    Column(
                        modifier = workspaceModifier,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        WorkspaceHeader(
                            department = selectedDept,
                            nowEpochMs = nowEpochMs,
                            themeMode = themeMode,
                            onSelectTheme = onSelectTheme,
                            canClearQueue = waitingTokens.isNotEmpty() || skippedTokens.isNotEmpty(),
                            onOpenQuickIssue = { showQuickIssueDialog = true },
                            onRequestClearQueue = { showClearQueueConfirm = true },
                            onOpenShortcuts = { showShortcutsDialog = true },
                        )

                        AnimatedVisibility(
                            visible = feedbackBanner != null,
                            enter = fadeIn(tween(180)) + expandVertically(),
                            exit = fadeOut(tween(150)) + shrinkVertically(),
                        ) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                color = QueueCareTheme.semanticColors.called.container,
                                border = BorderStroke(1.dp, QueueCareTheme.semanticColors.called.border),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = feedbackBanner.orEmpty(),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = QueueCareTheme.semanticColors.called.content,
                                    )
                                    TextButton(onClick = { feedbackBanner = null }) {
                                        Text(strings.dismiss)
                                    }
                                }
                            }
                        }

                        NowServingCard(
                            department = selectedDept,
                            calledToken = calledToken,
                            nextWaitingToken = waitingTokens.firstOrNull(),
                            nowEpochMs = nowEpochMs,
                            onCallNext = { onDispatch(QueueAction.CallNext(selectedDept.id)) },
                            onMarkDone = { tokenId -> onDispatch(QueueAction.MarkDone(tokenId)) },
                            onRecall = { tokenId -> onDispatch(QueueAction.RecallToken(tokenId)) },
                            onRequestSkip = { token -> pendingSkipToken = token },
                        )

                        val queueContainerModifier = if (useBoundedColumnHeights) {
                            Modifier.weight(1f).fillMaxWidth()
                        } else {
                            Modifier.fillMaxWidth().heightIn(min = 340.dp, max = 460.dp)
                        }

                        if (isDualQueuePanels) {
                            Row(
                                modifier = queueContainerModifier,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                WaitingQueuePanel(
                                    waitingTokens = waitingTokens,
                                    searchQuery = searchQuery,
                                    nowEpochMs = nowEpochMs,
                                    onSearchQueryChange = { searchQuery = it },
                                    onSearchFocusChanged = { isSearchFocused = it },
                                    onRequestSkipToken = { token -> pendingSkipToken = token },
                                    modifier = Modifier.weight(0.58f).fillMaxHeight(),
                                )
                                SkippedAndDonePanel(
                                    skippedTokens = skippedTokens,
                                    doneTokens = doneTokens,
                                    selectedTab = secondaryTab,
                                    onSelectTab = { secondaryTab = it },
                                    onRequeueToken = { tokenId -> onDispatch(QueueAction.RequeueToken(tokenId)) },
                                    onRecallToken = { tokenId -> onDispatch(QueueAction.RecallToken(tokenId)) },
                                    modifier = Modifier.weight(0.42f).fillMaxHeight(),
                                )
                            }
                        } else {
                            Column(
                                modifier = queueContainerModifier,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                NarrowQueueTabStrip(
                                    waitingCount = waitingTokens.size,
                                    skippedCount = skippedTokens.size,
                                    doneCount = doneTokens.size,
                                    selectedTab = narrowTab,
                                    onSelectTab = { narrowTab = it },
                                )
                                AnimatedContent(
                                    targetState = narrowTab,
                                    modifier = Modifier.weight(1f).fillMaxWidth(),
                                    transitionSpec = {
                                        fadeIn(tween(160)) togetherWith fadeOut(tween(120))
                                    },
                                    label = "narrow_queue_tab",
                                ) { tab ->
                                    when (tab) {
                                        NarrowQueueTab.WAITING -> WaitingQueuePanel(
                                            waitingTokens = waitingTokens,
                                            searchQuery = searchQuery,
                                            nowEpochMs = nowEpochMs,
                                            onSearchQueryChange = { searchQuery = it },
                                            onSearchFocusChanged = { isSearchFocused = it },
                                            onRequestSkipToken = { token -> pendingSkipToken = token },
                                        )
                                        NarrowQueueTab.SKIPPED -> SkippedAndDonePanel(
                                            skippedTokens = skippedTokens,
                                            doneTokens = doneTokens,
                                            selectedTab = SecondaryQueueTab.SKIPPED,
                                            onSelectTab = { secTab ->
                                                narrowTab = if (secTab == SecondaryQueueTab.SKIPPED) {
                                                    NarrowQueueTab.SKIPPED
                                                } else {
                                                    NarrowQueueTab.DONE
                                                }
                                            },
                                            onRequeueToken = { tokenId -> onDispatch(QueueAction.RequeueToken(tokenId)) },
                                            onRecallToken = { tokenId -> onDispatch(QueueAction.RecallToken(tokenId)) },
                                        )
                                        NarrowQueueTab.DONE -> SkippedAndDonePanel(
                                            skippedTokens = skippedTokens,
                                            doneTokens = doneTokens,
                                            selectedTab = SecondaryQueueTab.DONE,
                                            onSelectTab = { secTab ->
                                                narrowTab = if (secTab == SecondaryQueueTab.SKIPPED) {
                                                    NarrowQueueTab.SKIPPED
                                                } else {
                                                    NarrowQueueTab.DONE
                                                }
                                            },
                                            onRequeueToken = { tokenId -> onDispatch(QueueAction.RequeueToken(tokenId)) },
                                            onRecallToken = { tokenId -> onDispatch(QueueAction.RecallToken(tokenId)) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .heightIn(min = viewportHeight),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    if (useBoundedColumnHeights) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(viewportHeight)
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                        ) {
                            DepartmentRail(
                                departments = departments,
                                tokens = snapshot.tokens,
                                selectedDepartmentId = selectedDept.id,
                                onSelectDepartment = { deptId ->
                                    selectedDeptId = deptId
                                    searchQuery = ""
                                },
                                modifier = Modifier.width(280.dp),
                            )
                            workspaceContent(Modifier.weight(1f).fillMaxHeight())
                        }
                    } else if (isWideDesktop) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            DepartmentRail(
                                departments = departments,
                                tokens = snapshot.tokens,
                                selectedDepartmentId = selectedDept.id,
                                onSelectDepartment = { deptId ->
                                    selectedDeptId = deptId
                                    searchQuery = ""
                                },
                                modifier = Modifier.width(280.dp).heightIn(min = 520.dp, max = 680.dp),
                            )
                            workspaceContent(Modifier.weight(1f))
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            DepartmentCompactStrip(
                                departments = departments,
                                tokens = snapshot.tokens,
                                selectedDepartmentId = selectedDept.id,
                                onSelectDepartment = { deptId ->
                                    selectedDeptId = deptId
                                    searchQuery = ""
                                },
                            )
                            workspaceContent(Modifier.fillMaxWidth())
                        }
                    }

                    HospitalFooter()
                }
            }
        }

        pendingSkipToken?.let { tokenToSkip ->
            ConfirmActionDialog(
                title = strings.staffSkipDialogTitle(tokenToSkip.code),
                message = strings.staffSkipDialogMsg(tokenToSkip.patientLabel.ifBlank { strings.walkInPatient }),
                confirmLabel = strings.staffSkipBtn,
                isDestructive = true,
                onConfirm = {
                    onDispatch(QueueAction.SkipToken(tokenToSkip.id))
                    pendingSkipToken = null
                },
                onDismiss = { pendingSkipToken = null },
            )
        }

        if (showClearQueueConfirm && selectedDept != null) {
            ConfirmActionDialog(
                title = strings.staffClearDialogTitle(strings.departmentName(selectedDept)),
                message = strings.staffClearDialogMsg(
                    waitingTokens.size,
                    skippedTokens.size,
                    strings.departmentName(selectedDept),
                ),
                confirmLabel = strings.staffClearQueueBtn,
                isDestructive = true,
                onConfirm = {
                    onDispatch(QueueAction.ClearDepartmentQueue(selectedDept.id))
                    showClearQueueConfirm = false
                },
                onDismiss = { showClearQueueConfirm = false },
            )
        }

        if (showQuickIssueDialog && selectedDept != null) {
            QuickIssueTokenDialog(
                departments = departments,
                initialDepartmentId = selectedDept.id,
                onTextFocusChanged = { isDialogFieldFocused = it },
                onIssue = { deptId, priority, label ->
                    val targetDept = departments.firstOrNull { it.id == deptId }
                    val expectedCode = targetDept?.let {
                        QueueEngine.formatTokenCode(it.codePrefix, it.nextSequence)
                    }
                    onDispatch(
                        QueueAction.IssueToken(
                            departmentId = deptId,
                            priority = priority,
                            patientLabel = label,
                        ),
                    )
                    selectedDeptId = deptId
                    showQuickIssueDialog = false
                    isDialogFieldFocused = false
                    if (expectedCode != null) {
                        feedbackBanner = strings.staffIssuedFeedback(
                            expectedCode,
                            strings.priorityLabel(priority),
                            strings.departmentName(targetDept),
                        )
                    }
                },
                onDismiss = {
                    showQuickIssueDialog = false
                    isDialogFieldFocused = false
                },
            )
        }

        if (showShortcutsDialog) {
            ShortcutsLegendDialog(
                onDismiss = { showShortcutsDialog = false },
            )
        }
    }
}

@Composable
private fun NarrowQueueTabStrip(
    waitingCount: Int,
    skippedCount: Int,
    doneCount: Int,
    selectedTab: NarrowQueueTab,
    onSelectTab: (NarrowQueueTab) -> Unit,
) {
    val semantic = QueueCareTheme.semanticColors
    val strings = LocalAppStrings.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        val items = listOf(
            NarrowQueueTab.WAITING to strings.staffWaitingTab(waitingCount),
            NarrowQueueTab.SKIPPED to strings.staffSkippedTab(skippedCount),
            NarrowQueueTab.DONE to strings.staffCompletedTab(doneCount),
        )
        items.forEach { (tab, label) ->
            val selected = selectedTab == tab
            val tabBg by animateColorAsState(
                targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                animationSpec = tween(160),
                label = "narrow_tab_bg_${tab.name}",
            )
            val tabBorder by animateColorAsState(
                targetValue = if (selected) MaterialTheme.colorScheme.primary else semantic.cardBorder,
                animationSpec = tween(160),
                label = "narrow_tab_border_${tab.name}",
            )
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(38.dp)
                    .clickable { onSelectTab(tab) },
                shape = RoundedCornerShape(9.dp),
                color = tabBg,
                border = BorderStroke(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = tabBorder,
                ),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else semantic.subtleText,
                    )
                }
            }
        }
    }
}
