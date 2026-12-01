package com.team0.queuecare.ui.patient

import com.team0.queuecare.domain.AppLanguage
import com.team0.queuecare.domain.Department
import com.team0.queuecare.domain.EtaCalculator
import com.team0.queuecare.domain.QueueSnapshot
import com.team0.queuecare.domain.Token
import com.team0.queuecare.domain.TokenStatus
import com.team0.queuecare.i18n.AppStrings
import com.team0.queuecare.i18n.SpeechLocalizer

internal data class DepartmentWaitSummary(
    val department: Department,
    val waitingCount: Int,
    val currentlyCalledCode: String?,
)

internal object PatientHelpers {

    fun summarizeActiveDepartments(snapshot: QueueSnapshot): List<DepartmentWaitSummary> =
        snapshot.departments
            .filter { it.isActive }
            .map { dept ->
                val waiting = EtaCalculator.orderedWaitingForDepartment(snapshot.tokens, dept.id)
                val called = EtaCalculator.currentlyCalledForDepartment(snapshot.tokens, dept.id)
                DepartmentWaitSummary(
                    department = dept,
                    waitingCount = waiting.size,
                    currentlyCalledCode = called?.code,
                )
            }

    fun resolveStackedTokens(
        tokens: List<Token>,
        myTokenIds: List<String>,
    ): List<Token> {
        if (myTokenIds.isEmpty()) return emptyList()
        val byId = tokens.associateBy { it.id }
        val userTokens = myTokenIds.mapNotNull { byId[it] }
        return userTokens.sortedWith(
            compareBy<Token> {
                when (it.status) {
                    TokenStatus.CALLED -> 0
                    TokenStatus.WAITING -> 1
                    TokenStatus.SKIPPED -> 2
                    TokenStatus.DONE -> 3
                }
            }.thenBy { myTokenIds.indexOf(it.id) },
        )
    }

    fun findTokenByLookupCode(tokens: List<Token>, rawQuery: String): Token? {
        val cleaned = rawQuery.trim().removePrefix("#").trim().uppercase()
        if (cleaned.isEmpty()) return null

        val exact = tokens.firstOrNull { it.code.uppercase() == cleaned }
        if (exact != null) return exact

        val compactQuery = cleaned.replace("-", "").replace(" ", "")
        if (compactQuery.isEmpty()) return null

        return tokens.firstOrNull {
            it.code.replace("-", "").replace(" ", "").uppercase() == compactQuery
        }
    }

    fun formatEtaText(
        estimatedWaitMinutes: Int?,
        status: TokenStatus,
        queuePosition: Int?,
    ): String = when (status) {
        TokenStatus.WAITING -> {
            when {
                estimatedWaitMinutes == null -> "--"
                (estimatedWaitMinutes <= 0) && (queuePosition == 1) -> "Up next (< 1 min)"
                estimatedWaitMinutes <= 0 -> "< 1 min"
                estimatedWaitMinutes == 1 -> "~1 min"
                else -> "~$estimatedWaitMinutes mins"
            }
        }
        TokenStatus.CALLED -> "Now serving"
        TokenStatus.SKIPPED -> "Paused (Skipped)"
        TokenStatus.DONE -> "Completed"
    }

    fun formatEtaText(
        estimatedWaitMinutes: Int?,
        status: TokenStatus,
        queuePosition: Int?,
        strings: AppStrings,
    ): String = when (status) {
        TokenStatus.WAITING -> {
            when {
                estimatedWaitMinutes == null -> "--"
                (estimatedWaitMinutes <= 0) && (queuePosition == 1) -> strings.upNextEtaText
                estimatedWaitMinutes <= 0 -> strings.lessThanOneMin
                estimatedWaitMinutes == 1 -> strings.oneMinApprox
                else -> strings.minsApprox(estimatedWaitMinutes)
            }
        }
        TokenStatus.CALLED -> strings.nowServingEtaText
        TokenStatus.SKIPPED -> strings.pausedSkippedEtaText
        TokenStatus.DONE -> strings.completedEtaText
    }

    fun formatPositionText(
        queuePosition: Int?,
        status: TokenStatus,
    ): String = when (status) {
        TokenStatus.WAITING -> queuePosition?.let { "#$it" } ?: "--"
        TokenStatus.CALLED -> "At Counter"
        TokenStatus.SKIPPED -> "Skipped"
        TokenStatus.DONE -> "Done"
    }

    fun formatPositionText(
        queuePosition: Int?,
        status: TokenStatus,
        strings: AppStrings,
    ): String = when (status) {
        TokenStatus.WAITING -> queuePosition?.let { "#$it" } ?: "--"
        TokenStatus.CALLED -> strings.atCounterPos
        TokenStatus.SKIPPED -> strings.statusSkipped
        TokenStatus.DONE -> strings.statusDone
    }

    fun buildCallAnnouncementSpeech(token: Token, department: Department?): String {
        val spacedCode = token.code
            .filter { it != '-' && it != ' ' }
            .toCharArray()
            .joinToString(" ")
        val deptName = department?.name ?: "O P D"
        val counter = department?.counterName ?: "the counter"
        return "Token $spacedCode, please proceed to $deptName, $counter."
    }

    fun buildCallAnnouncementSpeech(
        token: Token,
        department: Department?,
        language: AppLanguage,
    ): String = SpeechLocalizer.formatTokenSpeech(token, department, language)
}
