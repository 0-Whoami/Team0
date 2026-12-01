package com.team0.queuecare.theme

import androidx.compose.ui.graphics.Color
import com.team0.queuecare.domain.Priority
import com.team0.queuecare.domain.TokenStatus

data class StatusColorPair(
    val container: Color,
    val content: Color,
    val border: Color,
)

data class QueueSemanticColors(
    val waiting: StatusColorPair,
    val called: StatusColorPair,
    val done: StatusColorPair,
    val skipped: StatusColorPair,
    val emergency: StatusColorPair,
    val elderly: StatusColorPair,
    val normal: StatusColorPair,
    val callAlertBannerBg: Color,
    val callAlertBannerFg: Color,
    val boardSurfaceElevated: Color,
    val subtleText: Color,
    val cardBorder: Color,
) {
    fun forStatus(status: TokenStatus): StatusColorPair = when (status) {
        TokenStatus.WAITING -> waiting
        TokenStatus.CALLED -> called
        TokenStatus.DONE -> done
        TokenStatus.SKIPPED -> skipped
    }

    fun forPriority(priority: Priority): StatusColorPair = when (priority) {
        Priority.EMERGENCY -> emergency
        Priority.ELDERLY -> elderly
        Priority.NORMAL -> normal
    }
}

val LightSemanticColors = QueueSemanticColors(
    waiting = StatusColorPair(
        container = Color(0xFFE0F2FE),
        content = Color(0xFF075985),
        border = Color(0xFF7DD3FC),
    ),
    called = StatusColorPair(
        container = Color(0xFFDCFCE7),
        content = Color(0xFF14532D),
        border = Color(0xFF22C55E),
    ),
    done = StatusColorPair(
        container = Color(0xFFF1F5F9),
        content = Color(0xFF475569),
        border = Color(0xFFCBD5E1),
    ),
    skipped = StatusColorPair(
        container = Color(0xFFFFEDD5),
        content = Color(0xFF9A3412),
        border = Color(0xFFFB923C),
    ),
    emergency = StatusColorPair(
        container = Color(0xFFFEE2E2),
        content = Color(0xFF991B1B),
        border = Color(0xFFEF4444),
    ),
    elderly = StatusColorPair(
        container = Color(0xFFEDE9FE),
        content = Color(0xFF5B21B6),
        border = Color(0xFFA78BFA),
    ),
    normal = StatusColorPair(
        container = Color(0xFFE0F2FE),
        content = Color(0xFF0369A1),
        border = Color(0xFF93C5FD),
    ),
    callAlertBannerBg = Color(0xFFFEF3C7),
    callAlertBannerFg = Color(0xFF78350F),
    boardSurfaceElevated = Color(0xFFFFFFFF),
    subtleText = Color(0xFF475569),
    cardBorder = Color(0xFFCBD5E1),
)

val HighContrastSemanticColors = QueueSemanticColors(
    waiting = StatusColorPair(
        container = Color(0xFFDBEAFE),
        content = Color(0xFF001D4A),
        border = Color(0xFF0047AB),
    ),
    called = StatusColorPair(
        container = Color(0xFFBBF7D0),
        content = Color(0xFF052E16),
        border = Color(0xFF15803D),
    ),
    done = StatusColorPair(
        container = Color(0xFFE2E8F0),
        content = Color(0xFF0F172A),
        border = Color(0xFF475569),
    ),
    skipped = StatusColorPair(
        container = Color(0xFFFED7AA),
        content = Color(0xFF431407),
        border = Color(0xFFC2410C),
    ),
    emergency = StatusColorPair(
        container = Color(0xFFFECACA),
        content = Color(0xFF450A0A),
        border = Color(0xFFB91C1C),
    ),
    elderly = StatusColorPair(
        container = Color(0xFFDDD6FE),
        content = Color(0xFF2E1065),
        border = Color(0xFF6D28D9),
    ),
    normal = StatusColorPair(
        container = Color(0xFFE0F2FE),
        content = Color(0xFF082F49),
        border = Color(0xFF0369A1),
    ),
    callAlertBannerBg = Color(0xFFFACC15),
    callAlertBannerFg = Color(0xFF000000),
    boardSurfaceElevated = Color(0xFFFFFFFF),
    subtleText = Color(0xFF1E293B),
    cardBorder = Color(0xFF0F172A),
)

val DarkBoardSemanticColors = QueueSemanticColors(
    waiting = StatusColorPair(
        container = Color(0xFF0C2D48),
        content = Color(0xFF7DD3FC),
        border = Color(0xFF0284C7),
    ),
    called = StatusColorPair(
        container = Color(0xFF064E3B),
        content = Color(0xFF6EE7B7),
        border = Color(0xFF10B981),
    ),
    done = StatusColorPair(
        container = Color(0xFF1E293B),
        content = Color(0xFF94A3B8),
        border = Color(0xFF334155),
    ),
    skipped = StatusColorPair(
        container = Color(0xFF431407),
        content = Color(0xFFFDBA74),
        border = Color(0xFFEA580C),
    ),
    emergency = StatusColorPair(
        container = Color(0xFF450A0A),
        content = Color(0xFFFCA5A5),
        border = Color(0xFFEF4444),
    ),
    elderly = StatusColorPair(
        container = Color(0xFF2E1065),
        content = Color(0xFFC4B5FD),
        border = Color(0xFF8B5CF6),
    ),
    normal = StatusColorPair(
        container = Color(0xFF0F2942),
        content = Color(0xFF93C5FD),
        border = Color(0xFF3B82F6),
    ),
    callAlertBannerBg = Color(0xFFF59E0B),
    callAlertBannerFg = Color(0xFF0F172A),
    boardSurfaceElevated = Color(0xFF132038),
    subtleText = Color(0xFF94A3B8),
    cardBorder = Color(0xFF263859),
)
