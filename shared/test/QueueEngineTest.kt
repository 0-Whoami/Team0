package com.team0.queuecare

import com.team0.queuecare.domain.EtaCalculator
import com.team0.queuecare.domain.Priority
import com.team0.queuecare.domain.QueueAction
import com.team0.queuecare.domain.QueueEngine
import com.team0.queuecare.domain.QueueSnapshot
import com.team0.queuecare.domain.TokenStatus
import com.team0.queuecare.state.SeedData
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class QueueEngineTest {

    private fun emptyDeptSnapshot(nowMs: Long = 1_000_000L): QueueSnapshot {
        val depts = SeedData.defaultDepartments().map { it.copy(nextSequence = 1) }
        return QueueSnapshot(
            version = 1L,
            updatedAtEpochMs = nowMs,
            departments = depts,
            tokens = emptyList(),
        )
    }

    private fun reduce(snapshot: QueueSnapshot, action: QueueAction, nowMs: Long) = QueueEngine.reduce(
        current = snapshot,
        action = action,
        nowEpochMs = nowMs,
        defaultSeedProvider = SeedData::initialSnapshot,
        crowdSeedTokensProvider = SeedData::generateCrowdTokens,
    )

    @Test
    fun `priority ordering places emergency then elderly then normal with FIFO tie-break`() {
        var snap = emptyDeptSnapshot(1000L)
        snap = reduce(snap, QueueAction.IssueToken("dept-med", Priority.NORMAL, "N1"), 1001L).snapshot
        snap = reduce(snap, QueueAction.IssueToken("dept-med", Priority.ELDERLY, "E1"), 1002L).snapshot
        snap = reduce(snap, QueueAction.IssueToken("dept-med", Priority.NORMAL, "N2"), 1003L).snapshot
        snap = reduce(snap, QueueAction.IssueToken("dept-med", Priority.EMERGENCY, "EMG1"), 1004L).snapshot
        snap = reduce(snap, QueueAction.IssueToken("dept-med", Priority.ELDERLY, "E2"), 1005L).snapshot

        val ordered = EtaCalculator.orderedWaitingForDepartment(snap.tokens, "dept-med")
        assertEquals(listOf("EMG1", "E1", "E2", "N1", "N2"), ordered.map { it.patientLabel })
        assertEquals(listOf(1, 2, 3, 4, 5), ordered.map { it.queuePosition })
        // General Medicine avgConsultMinutes = 6, no currently called token -> 0, 6, 12, 18, 24
        assertEquals(listOf(0, 6, 12, 18, 24), ordered.map { it.estimatedWaitMinutes })
    }

    @Test
    fun `full lifecycle token track called done and skipped requeue updates ETAs`() {
        var snap = emptyDeptSnapshot(10_000L)
        val r1 = reduce(snap, QueueAction.IssueToken("dept-ent", Priority.NORMAL, "P1"), 10_001L)
        snap = r1.snapshot
        val t1 = r1.issuedToken!!

        val r2 = reduce(snap, QueueAction.IssueToken("dept-ent", Priority.NORMAL, "P2"), 10_002L)
        snap = r2.snapshot
        val t2 = r2.issuedToken!!

        // Call next -> P1 becomes CALLED; P2 stays position #1 with servingOffset = 5 min (ENT avgConsult = 5)
        snap = reduce(snap, QueueAction.CallNext("dept-ent"), 20_000L).snapshot
        val called1 = snap.tokens.first { it.id == t1.id }
        val waiting2 = snap.tokens.first { it.id == t2.id }
        assertEquals(TokenStatus.CALLED, called1.status)
        assertNull(called1.queuePosition)
        assertEquals(1, waiting2.queuePosition)
        assertEquals(5, waiting2.estimatedWaitMinutes)
        assertNotNull(snap.latestAnnouncement)
        assertEquals(t1.code, snap.latestAnnouncement.tokenCode)

        // Skip P1 -> P1 becomes SKIPPED; P2 ETA drops to 0 since no one is actively serving
        snap = reduce(snap, QueueAction.SkipToken(t1.id), 25_000L).snapshot
        assertEquals(TokenStatus.SKIPPED, snap.tokens.first { it.id == t1.id }.status)
        assertEquals(0, snap.tokens.first { it.id == t2.id }.estimatedWaitMinutes)

        // Re-queue P1 -> P1 returns to WAITING behind P2
        snap = reduce(snap, QueueAction.RequeueToken(t1.id), 30_000L).snapshot
        val orderedAfterRequeue = EtaCalculator.orderedWaitingForDepartment(snap.tokens, "dept-ent")
        assertEquals(listOf(t2.id, t1.id), orderedAfterRequeue.map { it.id })
        assertEquals(listOf(1, 2), orderedAfterRequeue.map { it.queuePosition })

        // Call Next -> P2 CALLED, then Mark Done -> P2 DONE
        snap = reduce(snap, QueueAction.CallNext("dept-ent"), 35_000L).snapshot
        assertEquals(TokenStatus.CALLED, snap.tokens.first { it.id == t2.id }.status)
        snap = reduce(snap, QueueAction.MarkDone(t2.id), 40_000L).snapshot
        assertEquals(TokenStatus.DONE, snap.tokens.first { it.id == t2.id }.status)
        assertEquals(0, snap.tokens.first { it.id == t1.id }.estimatedWaitMinutes)
    }

    @Test
    fun `updating department average consult time recomputes waiting token ETAs`() {
        var snap = emptyDeptSnapshot(1000L)
        snap = reduce(snap, QueueAction.IssueToken("dept-med", Priority.NORMAL, "A"), 1001L).snapshot
        snap = reduce(snap, QueueAction.IssueToken("dept-med", Priority.NORMAL, "B"), 1002L).snapshot
        snap = reduce(snap, QueueAction.CallNext("dept-med"), 1003L).snapshot

        // B is waiting at position #1 behind active consult (default 6 min)
        assertEquals(6, EtaCalculator.orderedWaitingForDepartment(snap.tokens, "dept-med").first().estimatedWaitMinutes)

        // Change avgConsultMinutes from 6 -> 12
        val med = snap.departments.first { it.id == "dept-med" }
        snap = reduce(
            snap,
            QueueAction.UpdateDepartment(
                departmentId = med.id,
                name = med.name,
                codePrefix = med.codePrefix,
                counterName = med.counterName,
                avgConsultMinutes = 12,
                isActive = true,
            ),
            2000L,
        ).snapshot

        val updatedB = EtaCalculator.orderedWaitingForDepartment(snap.tokens, "dept-med").first()
        assertEquals(12, updatedB.estimatedWaitMinutes)
        assertTrue(snap.version > 1L)
    }
}
