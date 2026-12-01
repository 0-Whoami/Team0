package com.team0.queuecare.ui.patient

import com.team0.queuecare.domain.Department
import com.team0.queuecare.domain.EtaCalculator
import com.team0.queuecare.domain.QueueSnapshot
import com.team0.queuecare.domain.Token
import com.team0.queuecare.domain.TokenStatus

internal data class DepartmentWaitSummary(
    val department: Department,
    val waitingCount: Int,
    val currentlyCalledCode: String?,
)

internal enum class TrackerStep(val label: String) {
    ISSUED("Issued"),
    WAITING("Waiting"),
    CALLED("Called"),
    DONE("Done"),
}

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

    fun formatPositionText(
        queuePosition: Int?,
        status: TokenStatus,
    ): String = when (status) {
        TokenStatus.WAITING -> queuePosition?.let { "#$it" } ?: "--"
        TokenStatus.CALLED -> "At Counter"
        TokenStatus.SKIPPED -> "Skipped"
        TokenStatus.DONE -> "Done"
    }

    fun activeStepIndex(status: TokenStatus): Int = when (status) {
        TokenStatus.WAITING -> 1
        TokenStatus.CALLED -> 2
        TokenStatus.DONE -> 3
        TokenStatus.SKIPPED -> 2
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
}
