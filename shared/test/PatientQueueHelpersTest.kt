package com.team0.queuecare

import com.team0.queuecare.domain.Department
import com.team0.queuecare.domain.Priority
import com.team0.queuecare.domain.Token
import com.team0.queuecare.domain.TokenStatus
import com.team0.queuecare.state.SeedData
import com.team0.queuecare.ui.patient.PatientHelpers
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class PatientQueueHelpersTest {

    @Test
    fun `summarizeActiveDepartments excludes inactive departments and counts waiting`() {
        val base = SeedData.initialSnapshot(1_000_000L)
        val withInactive = base.copy(
            departments = base.departments.map {
                if (it.id == "dept-car") it.copy(isActive = false) else it
            },
        )

        val summaries = PatientHelpers.summarizeActiveDepartments(withInactive)
        assertEquals(4, summaries.size)
        assertNull(summaries.firstOrNull { it.department.id == "dept-car" })

        val medSummary = summaries.first { it.department.id == "dept-med" }
        assertEquals(3, medSummary.waitingCount)
        assertEquals("MED-002", medSummary.currentlyCalledCode)
    }

    @Test
    fun `findTokenByLookupCode matches exact, lowercase, hash-prefixed, and hyphenless codes`() {
        val snapshot = SeedData.initialSnapshot(1_000_000L)

        assertEquals("MED-004", PatientHelpers.findTokenByLookupCode(snapshot.tokens, "MED-004")?.code)
        assertEquals("MED-004", PatientHelpers.findTokenByLookupCode(snapshot.tokens, " med-004 ")?.code)
        assertEquals("MED-004", PatientHelpers.findTokenByLookupCode(snapshot.tokens, "#med-004")?.code)
        assertEquals("MED-004", PatientHelpers.findTokenByLookupCode(snapshot.tokens, "med004")?.code)

        assertNull(PatientHelpers.findTokenByLookupCode(snapshot.tokens, ""))
        assertNull(PatientHelpers.findTokenByLookupCode(snapshot.tokens, "XYZ-999"))
    }

    @Test
    fun `resolveStackedTokens orders CALLED then WAITING then SKIPPED then DONE and drops missing`() {
        val tokens = listOf(
            Token("t-done", "MED-001", "dept-med", "", Priority.NORMAL, TokenStatus.DONE, 100L),
            Token("t-wait", "MED-003", "dept-med", "", Priority.NORMAL, TokenStatus.WAITING, 200L),
            Token("t-skip", "MED-002", "dept-med", "", Priority.NORMAL, TokenStatus.SKIPPED, 150L),
            Token("t-call", "PED-001", "dept-ped", "", Priority.EMERGENCY, TokenStatus.CALLED, 300L),
        )

        val stacked = PatientHelpers.resolveStackedTokens(
            tokens = tokens,
            myTokenIds = listOf("t-done", "missing-id", "t-wait", "t-skip", "t-call"),
        )

        assertEquals(
            listOf("t-call", "t-wait", "t-skip", "t-done"),
            stacked.map { it.id },
        )
    }

    @Test
    fun `formatEtaText and formatPositionText reflect all token lifecycle states`() {
        assertEquals("Up next (< 1 min)", PatientHelpers.formatEtaText(0, TokenStatus.WAITING, 1))
        assertEquals("~1 min", PatientHelpers.formatEtaText(1, TokenStatus.WAITING, 2))
        assertEquals("~12 mins", PatientHelpers.formatEtaText(12, TokenStatus.WAITING, 3))
        assertEquals("Now serving", PatientHelpers.formatEtaText(null, TokenStatus.CALLED, null))
        assertEquals("Paused (Skipped)", PatientHelpers.formatEtaText(null, TokenStatus.SKIPPED, null))
        assertEquals("Completed", PatientHelpers.formatEtaText(null, TokenStatus.DONE, null))

        assertEquals("#2", PatientHelpers.formatPositionText(2, TokenStatus.WAITING))
        assertEquals("At Counter", PatientHelpers.formatPositionText(null, TokenStatus.CALLED))
        assertEquals("Skipped", PatientHelpers.formatPositionText(null, TokenStatus.SKIPPED))
        assertEquals("Done", PatientHelpers.formatPositionText(null, TokenStatus.DONE))
    }

    @Test
    fun `buildCallAnnouncementSpeech spaces token characters cleanly`() {
        val dept = Department(
            id = "dept-med",
            name = "General Medicine",
            codePrefix = "MED",
            counterName = "Room 101",
            avgConsultMinutes = 6,
        )
        val token = Token(
            id = "t1",
            code = "MED-014",
            departmentId = "dept-med",
            patientLabel = "",
            priority = Priority.NORMAL,
            status = TokenStatus.CALLED,
            createdAtEpochMs = 1000L,
        )

        val speech = PatientHelpers.buildCallAnnouncementSpeech(token, dept)
        assertNotNull(speech)
        assertEquals(
            "Token M E D 0 1 4, please proceed to General Medicine, Room 101.",
            speech,
        )
    }
}
