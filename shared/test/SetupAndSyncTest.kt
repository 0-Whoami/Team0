package com.team0.queuecare

import com.team0.queuecare.domain.EtaCalculator
import com.team0.queuecare.domain.Priority
import com.team0.queuecare.domain.QueueAction
import com.team0.queuecare.domain.QueueEngine
import com.team0.queuecare.domain.QueueJsonCodec
import com.team0.queuecare.domain.QueueSnapshot
import com.team0.queuecare.domain.SyncEnvelope
import com.team0.queuecare.domain.TokenStatus
import com.team0.queuecare.state.SeedData
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SetupAndSyncTest {

    private fun reduce(snapshot: QueueSnapshot, action: QueueAction, nowMs: Long) = QueueEngine.reduce(
        current = snapshot,
        action = action,
        nowEpochMs = nowMs,
        defaultSeedProvider = SeedData::initialSnapshot,
        crowdSeedTokensProvider = SeedData::generateCrowdTokens,
    )

    @Test
    fun `add department normalizes prefix clamps consult time and ignores blank input`() {
        val initial = SeedData.initialSnapshot(1_000_000L)
        val added = reduce(
            initial,
            QueueAction.AddDepartment(
                name = "  Dermatology  ",
                codePrefix = " dermx ",
                counterName = "",
                avgConsultMinutes = 90,
            ),
            1_001_000L,
        ).snapshot

        assertEquals(initial.departments.size + 1, added.departments.size)
        val newDept = added.departments.last()
        assertEquals("Dermatology", newDept.name)
        assertEquals("DERM", newDept.codePrefix)
        assertEquals("Counter 1", newDept.counterName)
        assertEquals(60, newDept.avgConsultMinutes)
        assertTrue(newDept.isActive)

        val ignored = reduce(
            added,
            QueueAction.AddDepartment(
                name = "   ",
                codePrefix = "SKN",
                counterName = "Room 10",
                avgConsultMinutes = 10,
            ),
            1_002_000L,
        ).snapshot
        assertEquals(added.version, ignored.version)
        assertEquals(added.departments.size, ignored.departments.size)
    }

    @Test
    fun `pausing department blocks new tokens while preserving existing queue`() {
        var snap = SeedData.initialSnapshot(1_000_000L)
        val med = snap.departments.first { it.id == "dept-med" }
        val waitingBefore = EtaCalculator.orderedWaitingForDepartment(snap.tokens, med.id).size

        snap = reduce(
            snap,
            QueueAction.UpdateDepartment(
                departmentId = med.id,
                name = med.name,
                codePrefix = med.codePrefix,
                counterName = "Room 199",
                avgConsultMinutes = 15,
                isActive = false,
            ),
            1_005_000L,
        ).snapshot

        val updatedMed = snap.departments.first { it.id == "dept-med" }
        assertFalse(updatedMed.isActive)
        assertEquals("Room 199", updatedMed.counterName)
        assertEquals(waitingBefore, EtaCalculator.orderedWaitingForDepartment(snap.tokens, med.id).size)

        val issueResult = reduce(
            snap,
            QueueAction.IssueToken(
                departmentId = med.id,
                priority = Priority.EMERGENCY,
                patientLabel = "Blocked Walk-in",
            ),
            1_006_000L,
        )
        assertNull(issueResult.issuedToken)
        assertEquals(snap.version, issueResult.snapshot.version)
    }

    @Test
    fun `clear department queue removes waiting and skipped tokens but keeps serving and done`() {
        val initial = SeedData.initialSnapshot(1_000_000L)
        val cleared = reduce(
            initial,
            QueueAction.ClearDepartmentQueue("dept-med"),
            1_010_000L,
        ).snapshot

        val medTokens = cleared.tokens.filter { it.departmentId == "dept-med" }
        assertTrue(medTokens.none { it.status == TokenStatus.WAITING || it.status == TokenStatus.SKIPPED })
        assertTrue(medTokens.any { it.status == TokenStatus.CALLED })
        assertTrue(medTokens.any { it.status == TokenStatus.DONE })
        assertTrue(cleared.tokens.any { it.departmentId == "dept-ped" && it.status == TokenStatus.WAITING })
    }

    @Test
    fun `delete department removes tokens and announcement and blocks deleting last department`() {
        var snap = SeedData.initialSnapshot(1_000_000L)
        // Seed announcement belongs to dept-med
        assertEquals("dept-med", snap.latestAnnouncement?.departmentId)

        snap = reduce(snap, QueueAction.DeleteDepartment("dept-med"), 1_010_000L).snapshot
        assertNull(snap.departments.firstOrNull { it.id == "dept-med" })
        assertTrue(snap.tokens.none { it.departmentId == "dept-med" })
        assertNull(snap.latestAnnouncement)

        // Delete until only 1 department remains
        while (snap.departments.size > 1) {
            val targetId = snap.departments.last().id
            snap = reduce(snap, QueueAction.DeleteDepartment(targetId), 1_020_000L).snapshot
        }
        assertEquals(1, snap.departments.size)

        val lastId = snap.departments.single().id
        val guarded = reduce(snap, QueueAction.DeleteDepartment(lastId), 1_030_000L).snapshot
        assertEquals(1, guarded.departments.size)
        assertEquals(snap.version, guarded.version)
    }

    @Test
    fun `simulation controls seed crowd and reset all data preserve monotonic version`() {
        var snap = SeedData.initialSnapshot(1_000_000L)

        snap = reduce(snap, QueueAction.SetSimulation(enabled = true, speedMultiplier = 9), 1_001_000L).snapshot
        assertTrue(snap.simulationEnabled)
        assertEquals(5, snap.simulationSpeedMultiplier)

        // Pause ENT so crowd seeding skips it
        val ent = snap.departments.first { it.id == "dept-ent" }
        snap = reduce(
            snap,
            QueueAction.UpdateDepartment(
                departmentId = ent.id,
                name = ent.name,
                codePrefix = ent.codePrefix,
                counterName = ent.counterName,
                avgConsultMinutes = ent.avgConsultMinutes,
                isActive = false,
            ),
            1_002_000L,
        ).snapshot

        val tokenCountBeforeCrowd = snap.tokens.size
        val entWaitBeforeCrowd = EtaCalculator.orderedWaitingForDepartment(snap.tokens, ent.id).size
        snap = reduce(snap, QueueAction.SeedDemoCrowd, 1_003_000L).snapshot
        // 4 active depts * 3 tokens each = 12 tokens added
        assertEquals(tokenCountBeforeCrowd + 12, snap.tokens.size)
        assertEquals(entWaitBeforeCrowd, EtaCalculator.orderedWaitingForDepartment(snap.tokens, ent.id).size)

        val versionBeforeReset = snap.version
        snap = reduce(snap, QueueAction.ResetAllData, 1_004_000L).snapshot
        assertEquals(versionBeforeReset + 1, snap.version)
        assertFalse(snap.simulationEnabled)
        assertEquals(1, snap.simulationSpeedMultiplier)
        assertEquals(5, snap.departments.size)
        assertTrue(snap.departments.all { it.isActive })
    }

    @Test
    fun `sync envelope handles special characters and rejects malformed json safely`() {
        var snap = SeedData.initialSnapshot(1_700_000_000_000L)
        snap = reduce(
            snap,
            QueueAction.IssueToken(
                departmentId = "dept-med",
                priority = Priority.EMERGENCY,
                patientLabel = "Rama \"Test\"\nLine2",
            ),
            1_700_000_001_000L,
        ).snapshot
        snap = reduce(snap, QueueAction.SetSimulation(enabled = true, speedMultiplier = 3), 1_700_000_002_000L).snapshot

        val encoded = QueueJsonCodec.encodeEnvelope(SyncEnvelope(senderTabId = "tab-qa-1", snapshot = snap))
        val decoded = QueueJsonCodec.decodeEnvelope(encoded)
        assertNotNull(decoded)
        assertTrue(decoded.snapshot.simulationEnabled)
        assertEquals(3, decoded.snapshot.simulationSpeedMultiplier)
        assertEquals("Rama \"Test\"\nLine2", decoded.snapshot.tokens.last().patientLabel)

        assertNull(QueueJsonCodec.decodeEnvelope("{broken json"))
        assertNull(QueueJsonCodec.decodeSnapshot("not json at all"))
        assertNull(QueueJsonCodec.decodeEnvelope("""{"senderTabId":"t1","snapshot":{}}"""))
    }
}
