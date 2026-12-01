package com.team0.queuecare

import com.team0.queuecare.domain.AppLanguage
import com.team0.queuecare.domain.AppRoute
import com.team0.queuecare.domain.CallAnnouncement
import com.team0.queuecare.domain.Priority
import com.team0.queuecare.i18n.SpeechLocalizer
import com.team0.queuecare.i18n.stringsFor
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
    fun `formatTtsAnnouncement generates natural Bengali and Hindi announcements`() {
        val call = CallAnnouncement(
            eventId = "e2",
            tokenId = "t2",
            tokenCode = "MED-014",
            departmentId = "dept-med",
            departmentName = "General Medicine",
            counterName = "Room 101",
            priority = Priority.NORMAL,
            isRecall = false,
            triggeredAtEpochMs = 2000L,
        )

        val bnSpeech = BoardAnnouncementHelper.formatTtsAnnouncement(call, AppLanguage.BN)
        assertTrue(bnSpeech.contains("অনুগ্রহ করে শুনুন"))
        assertTrue(bnSpeech.contains("টোকেন"))
        assertTrue(bnSpeech.contains("জেনারেল মেডিসিন বিভাগ"))
        assertTrue(bnSpeech.contains("রুম নম্বর"))

        val hiSpeech = BoardAnnouncementHelper.formatTtsAnnouncement(call, AppLanguage.HI)
        assertTrue(hiSpeech.contains("कृपया ध्यान दें"))
        assertTrue(hiSpeech.contains("टोकन"))
        assertTrue(hiSpeech.contains("जनरल मेडिसिन विभाग"))
        assertTrue(hiSpeech.contains("कमरा नंबर"))

        val bnEmergency = SpeechLocalizer.formatAnnouncement(call.copy(priority = Priority.EMERGENCY), AppLanguage.BN)
        assertTrue(bnEmergency.contains("জরুরি ঘোষণা"))

        val hiRecall = SpeechLocalizer.formatAnnouncement(call.copy(isRecall = true), AppLanguage.HI)
        assertTrue(hiRecall.contains("पुनः सूचना"))
    }

    @Test
    fun `upcomingQueueItems returns waiting tokens ordered by lowest ETA and supports department filter`() {
        val seed = SeedData.initialSnapshot(1_000_000L)
        val allItems = BoardAnnouncementHelper.upcomingQueueItems(seed.departments, seed.tokens)
        assertTrue(allItems.isNotEmpty())
        val etas = allItems.mapNotNull { it.token.estimatedWaitMinutes }
        assertEquals(etas.sorted(), etas)

        val pedOnly = BoardAnnouncementHelper.upcomingQueueItems(
            departments = seed.departments,
            tokens = seed.tokens,
            departmentIdFilter = "dept-ped",
        )
        assertTrue(pedOnly.isNotEmpty())
        assertTrue(pedOnly.all { it.departmentId == "dept-ped" })
    }

    @Test
    fun `all three languages provide localized strings footer contacts and sample test speeches`() {
        AppLanguage.entries.forEach { lang ->
            val strings = stringsFor(lang)
            assertTrue(strings.patientTitle.isNotBlank())
            assertTrue(strings.boardHeaderTitle.isNotBlank())
            assertTrue(strings.setupConfigTitle.isNotBlank())
            assertTrue(strings.cancelTicketBtn.isNotBlank())
            assertTrue(strings.cancelTicketWarningTitle("MED-001").isNotBlank())
            assertTrue(strings.patientVoiceLabel.isNotBlank())
            assertTrue(strings.staffThemeLabel.isNotBlank())
            assertTrue(strings.footerEmergencyLabel.isNotBlank())
            assertTrue(strings.footerAboutBtn.isNotBlank())
            assertTrue(strings.aboutAppDescription.isNotBlank())
            assertTrue(strings.aboutContacts.isNotEmpty())
            assertTrue(SpeechLocalizer.sampleTestSpeech(lang).isNotBlank())
        }
    }

    @Test
    fun `default home route resolves to patient page`() {
        assertEquals(AppRoute.PATIENT, AppRoute.fromHash(""))
        assertEquals(AppRoute.PATIENT, AppRoute.fromHash("#/"))
        assertEquals(AppRoute.STAFF, AppRoute.fromHash("#/staff"))
    }
}
