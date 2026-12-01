package com.team0.queuecare

import com.team0.queuecare.domain.CallAnnouncement
import com.team0.queuecare.domain.Priority
import com.team0.queuecare.state.SeedData
import com.team0.queuecare.ui.board.BoardAnnouncementHelper
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BoardAnnouncementHelperTest {

    @Test
    fun `spellTokenForSpeech spaces out alphanumeric characters for clear TTS`() {
        assertEquals("M E D 0 1 4", BoardAnnouncementHelper.spellTokenForSpeech("MED-014"))
        assertEquals("E N T 0 0 2", BoardAnnouncementHelper.spellTokenForSpeech(" ent-002 "))
    }

    @Test
    fun `formatTtsAnnouncement handles emergency and recall phrasing`() {
        val emergencyCall = CallAnnouncement(
            eventId = "e1",
            tokenId = "t1",
            tokenCode = "PED-001",
            departmentId = "dept-ped",
            departmentName = "Pediatrics",
            counterName = "Room 104",
            priority = Priority.EMERGENCY,
            isRecall = false,
            triggeredAtEpochMs = 1000L,
        )
        val spokenEmergency = BoardAnnouncementHelper.formatTtsAnnouncement(emergencyCall)
        assertTrue(spokenEmergency.startsWith("Emergency attention."))
        assertTrue(spokenEmergency.contains("P E D 0 0 1"))
        assertTrue(spokenEmergency.contains("Pediatrics, Room 104"))

        val recallCall = emergencyCall.copy(priority = Priority.NORMAL, isRecall = true)
        val spokenRecall = BoardAnnouncementHelper.formatTtsAnnouncement(recallCall)
        assertTrue(spokenRecall.startsWith("Reminder."))
    }

    @Test
    fun `upcomingQueueItems returns waiting tokens ordered by lowest ETA first`() {
        val seed = SeedData.initialSnapshot(1_000_000L)
        val items = BoardAnnouncementHelper.upcomingQueueItems(seed.departments, seed.tokens)
        assertTrue(items.isNotEmpty())
        val etas = items.mapNotNull { it.token.estimatedWaitMinutes }
        assertEquals(etas.sorted(), etas)
    }
}
