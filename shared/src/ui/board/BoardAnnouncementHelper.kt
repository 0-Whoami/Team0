package com.team0.queuecare.ui.board

import com.team0.queuecare.domain.CallAnnouncement
import com.team0.queuecare.domain.Department
import com.team0.queuecare.domain.Priority
import com.team0.queuecare.domain.Token
import com.team0.queuecare.domain.TokenStatus

data class BoardUpcomingItem(
    val token: Token,
    val departmentName: String,
    val counterName: String,
)

object BoardAnnouncementHelper {

    fun spellTokenForSpeech(tokenCode: String): String =
        tokenCode
            .trim()
            .uppercase()
            .filter { it.isLetterOrDigit() }
            .map { it.toString() }
            .joinToString(" ")

    fun formatTtsAnnouncement(announcement: CallAnnouncement): String {
        val spokenCode = spellTokenForSpeech(announcement.tokenCode)
        val prefix = when {
            announcement.priority == Priority.EMERGENCY -> "Emergency attention. "
            announcement.isRecall -> "Reminder. "
            else -> "Attention please. "
        }
        return "${prefix}Token $spokenCode, please proceed to ${announcement.departmentName}, ${announcement.counterName}."
    }

    fun upcomingQueueItems(
        departments: List<Department>,
        tokens: List<Token>,
    ): List<BoardUpcomingItem> {
        val activeDepts = departments.filter { it.isActive }.associateBy { it.id }
        return tokens
            .asSequence()
            .filter { it.status == TokenStatus.WAITING && activeDepts.containsKey(it.departmentId) }
            .sortedWith(
                Comparator { a, b ->
                    val etaA = a.estimatedWaitMinutes ?: Int.MAX_VALUE
                    val etaB = b.estimatedWaitMinutes ?: Int.MAX_VALUE
                    val etaCmp = etaA.compareTo(etaB)
                    if (etaCmp != 0) return@Comparator etaCmp
                    val prioCmp = a.priority.rank.compareTo(b.priority.rank)
                    if (prioCmp != 0) return@Comparator prioCmp
                    a.createdAtEpochMs.compareTo(b.createdAtEpochMs)
                },
            )
            .map { token ->
                val dept = activeDepts.getValue(token.departmentId)
                BoardUpcomingItem(
                    token = token,
                    departmentName = dept.name,
                    counterName = dept.counterName,
                )
            }
            .toList()
    }
}
