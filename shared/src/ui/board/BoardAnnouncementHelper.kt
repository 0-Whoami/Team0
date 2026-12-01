package com.team0.queuecare.ui.board

import com.team0.queuecare.domain.AppLanguage
import com.team0.queuecare.domain.CallAnnouncement
import com.team0.queuecare.domain.Department
import com.team0.queuecare.domain.Token
import com.team0.queuecare.domain.TokenStatus
import com.team0.queuecare.i18n.SpeechLocalizer

data class BoardUpcomingItem(
    val token: Token,
    val departmentId: String,
    val departmentName: String,
    val counterName: String,
)

object BoardAnnouncementHelper {

    fun spellTokenForSpeech(tokenCode: String): String =
        SpeechLocalizer.spellTokenForSpeech(tokenCode, AppLanguage.EN)

    fun formatTtsAnnouncement(
        announcement: CallAnnouncement,
        language: AppLanguage = AppLanguage.EN,
    ): String = SpeechLocalizer.formatAnnouncement(announcement, language)

    fun upcomingQueueItems(
        departments: List<Department>,
        tokens: List<Token>,
        departmentIdFilter: String? = null,
    ): List<BoardUpcomingItem> {
        val activeDepts = departments
            .filter { it.isActive && (departmentIdFilter == null || it.id == departmentIdFilter) }
            .associateBy { it.id }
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
                    departmentId = dept.id,
                    departmentName = dept.name,
                    counterName = dept.counterName,
                )
            }
            .toList()
    }
}
