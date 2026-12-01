package com.team0.queuecare.state

import com.team0.queuecare.domain.CallAnnouncement
import com.team0.queuecare.domain.Department
import com.team0.queuecare.domain.EtaCalculator
import com.team0.queuecare.domain.Priority
import com.team0.queuecare.domain.QueueEngine
import com.team0.queuecare.domain.QueueSnapshot
import com.team0.queuecare.domain.Token
import com.team0.queuecare.domain.TokenStatus

object SeedData {

    fun defaultDepartments(): List<Department> = listOf(
        Department(
            id = "dept-med",
            name = "General Medicine",
            codePrefix = "MED",
            counterName = "Room 101",
            avgConsultMinutes = 6,
            nextSequence = 7,
            isActive = true,
        ),
        Department(
            id = "dept-ped",
            name = "Pediatrics",
            codePrefix = "PED",
            counterName = "Room 104",
            avgConsultMinutes = 8,
            nextSequence = 5,
            isActive = true,
        ),
        Department(
            id = "dept-ort",
            name = "Orthopedics",
            codePrefix = "ORT",
            counterName = "Room 202",
            avgConsultMinutes = 10,
            nextSequence = 4,
            isActive = true,
        ),
        Department(
            id = "dept-ent",
            name = "ENT",
            codePrefix = "ENT",
            counterName = "Room 205",
            avgConsultMinutes = 5,
            nextSequence = 4,
            isActive = true,
        ),
        Department(
            id = "dept-car",
            name = "Cardiology",
            codePrefix = "CAR",
            counterName = "Room 301",
            avgConsultMinutes = 12,
            nextSequence = 3,
            isActive = true,
        ),
    )

    fun initialSnapshot(nowEpochMs: Long): QueueSnapshot {
        val depts = defaultDepartments()
        val rawTokens = listOf(
            // General Medicine
            Token(
                id = "seed-med-1",
                code = "MED-001",
                departmentId = "dept-med",
                patientLabel = "Ramesh Kumar",
                priority = Priority.NORMAL,
                status = TokenStatus.DONE,
                createdAtEpochMs = nowEpochMs - 25 * 60_000L,
                calledAtEpochMs = nowEpochMs - 18 * 60_000L,
                completedAtEpochMs = nowEpochMs - 12 * 60_000L,
            ),
            Token(
                id = "seed-med-2",
                code = "MED-002",
                departmentId = "dept-med",
                patientLabel = "Savita Devi",
                priority = Priority.ELDERLY,
                status = TokenStatus.CALLED,
                createdAtEpochMs = nowEpochMs - 15 * 60_000L,
                calledAtEpochMs = nowEpochMs - 2 * 60_000L,
            ),
            Token(
                id = "seed-med-3",
                code = "MED-003",
                departmentId = "dept-med",
                patientLabel = "Arjun Verma",
                priority = Priority.NORMAL,
                status = TokenStatus.SKIPPED,
                createdAtEpochMs = nowEpochMs - 14 * 60_000L,
                calledAtEpochMs = nowEpochMs - 6 * 60_000L,
            ),
            Token(
                id = "seed-med-4",
                code = "MED-004",
                departmentId = "dept-med",
                patientLabel = "Meena Bai",
                priority = Priority.ELDERLY,
                status = TokenStatus.WAITING,
                createdAtEpochMs = nowEpochMs - 10 * 60_000L,
            ),
            Token(
                id = "seed-med-5",
                code = "MED-005",
                departmentId = "dept-med",
                patientLabel = "Suresh Yadav",
                priority = Priority.NORMAL,
                status = TokenStatus.WAITING,
                createdAtEpochMs = nowEpochMs - 8 * 60_000L,
            ),
            Token(
                id = "seed-med-6",
                code = "MED-006",
                departmentId = "dept-med",
                patientLabel = "Kiran Sharma",
                priority = Priority.NORMAL,
                status = TokenStatus.WAITING,
                createdAtEpochMs = nowEpochMs - 4 * 60_000L,
            ),
            // Pediatrics
            Token(
                id = "seed-ped-1",
                code = "PED-001",
                departmentId = "dept-ped",
                patientLabel = "Baby Ananya",
                priority = Priority.EMERGENCY,
                status = TokenStatus.CALLED,
                createdAtEpochMs = nowEpochMs - 9 * 60_000L,
                calledAtEpochMs = nowEpochMs - 1 * 60_000L,
            ),
            Token(
                id = "seed-ped-2",
                code = "PED-002",
                departmentId = "dept-ped",
                patientLabel = "Rohan (4 yrs)",
                priority = Priority.NORMAL,
                status = TokenStatus.WAITING,
                createdAtEpochMs = nowEpochMs - 7 * 60_000L,
            ),
            Token(
                id = "seed-ped-3",
                code = "PED-003",
                departmentId = "dept-ped",
                patientLabel = "Diya Singh",
                priority = Priority.NORMAL,
                status = TokenStatus.WAITING,
                createdAtEpochMs = nowEpochMs - 5 * 60_000L,
            ),
            Token(
                id = "seed-ped-4",
                code = "PED-004",
                departmentId = "dept-ped",
                patientLabel = "Kabir Patel",
                priority = Priority.NORMAL,
                status = TokenStatus.WAITING,
                createdAtEpochMs = nowEpochMs - 2 * 60_000L,
            ),
            // Orthopedics
            Token(
                id = "seed-ort-1",
                code = "ORT-001",
                departmentId = "dept-ort",
                patientLabel = "Harish Chandra",
                priority = Priority.ELDERLY,
                status = TokenStatus.CALLED,
                createdAtEpochMs = nowEpochMs - 12 * 60_000L,
                calledAtEpochMs = nowEpochMs - 3 * 60_000L,
            ),
            Token(
                id = "seed-ort-2",
                code = "ORT-002",
                departmentId = "dept-ort",
                patientLabel = "Vikram Joshi",
                priority = Priority.NORMAL,
                status = TokenStatus.WAITING,
                createdAtEpochMs = nowEpochMs - 6 * 60_000L,
            ),
            Token(
                id = "seed-ort-3",
                code = "ORT-003",
                departmentId = "dept-ort",
                patientLabel = "Neha Gupta",
                priority = Priority.NORMAL,
                status = TokenStatus.WAITING,
                createdAtEpochMs = nowEpochMs - 3 * 60_000L,
            ),
            // ENT
            Token(
                id = "seed-ent-1",
                code = "ENT-001",
                departmentId = "dept-ent",
                patientLabel = "Imran Ali",
                priority = Priority.NORMAL,
                status = TokenStatus.CALLED,
                createdAtEpochMs = nowEpochMs - 6 * 60_000L,
                calledAtEpochMs = nowEpochMs - 1 * 60_000L,
            ),
            Token(
                id = "seed-ent-2",
                code = "ENT-002",
                departmentId = "dept-ent",
                patientLabel = "Pooja Nair",
                priority = Priority.NORMAL,
                status = TokenStatus.WAITING,
                createdAtEpochMs = nowEpochMs - 4 * 60_000L,
            ),
            Token(
                id = "seed-ent-3",
                code = "ENT-003",
                departmentId = "dept-ent",
                patientLabel = "Gopal Das",
                priority = Priority.ELDERLY,
                status = TokenStatus.WAITING,
                createdAtEpochMs = nowEpochMs - 2 * 60_000L,
            ),
            // Cardiology
            Token(
                id = "seed-car-1",
                code = "CAR-001",
                departmentId = "dept-car",
                patientLabel = "Mohan Lal",
                priority = Priority.ELDERLY,
                status = TokenStatus.WAITING,
                createdAtEpochMs = nowEpochMs - 5 * 60_000L,
            ),
            Token(
                id = "seed-car-2",
                code = "CAR-002",
                departmentId = "dept-car",
                patientLabel = "Lata Rao",
                priority = Priority.NORMAL,
                status = TokenStatus.WAITING,
                createdAtEpochMs = nowEpochMs - 2 * 60_000L,
            ),
        )

        val computed = EtaCalculator.recomputeAll(depts, rawTokens, nowEpochMs)
        val initialAnnouncement = CallAnnouncement(
            eventId = "seed-call-med-2",
            tokenId = "seed-med-2",
            tokenCode = "MED-002",
            departmentId = "dept-med",
            departmentName = "General Medicine",
            counterName = "Room 101",
            priority = Priority.ELDERLY,
            isRecall = false,
            triggeredAtEpochMs = nowEpochMs - 2 * 60_000L,
        )

        return QueueSnapshot(
            version = 1L,
            updatedAtEpochMs = nowEpochMs,
            departments = depts,
            tokens = computed,
            latestAnnouncement = initialAnnouncement,
            simulationEnabled = false,
            simulationSpeedMultiplier = 1,
        )
    }

    fun generateCrowdTokens(
        departments: List<Department>,
        nowEpochMs: Long,
    ): Pair<List<Department>, List<Token>> {
        val sampleNames = listOf(
            "Asha Devi", "Rajesh Verma", "Sunita Kumari", "Manoj Tiwari",
            "Farhan Khan", "Priya Nair", "Deepak Mehta", "Kamla Bai",
            "Sanjay Mishra", "Kavita Rao", "Nitin Joshi", "Geeta Sharma",
        )
        val priorities = listOf(
            Priority.NORMAL,
            Priority.NORMAL,
            Priority.ELDERLY,
            Priority.NORMAL,
            Priority.EMERGENCY,
            Priority.NORMAL,
        )

        val updatedDepts = ArrayList<Department>(departments.size)
        val newTokens = ArrayList<Token>()
        var idx = 0

        for (dept in departments) {
            if (!dept.isActive) {
                updatedDepts.add(dept)
                continue
            }
            var seq = dept.nextSequence
            repeat(3) { offset ->
                val code = QueueEngine.formatTokenCode(dept.codePrefix, seq)
                val name = sampleNames[idx % sampleNames.size]
                val priority = priorities[idx % priorities.size]
                newTokens.add(
                    Token(
                        id = "crowd-${dept.id}-$seq-$nowEpochMs-$idx",
                        code = code,
                        departmentId = dept.id,
                        patientLabel = name,
                        priority = priority,
                        status = TokenStatus.WAITING,
                        createdAtEpochMs = nowEpochMs + offset.toLong(),
                    ),
                )
                seq++
                idx++
            }
            updatedDepts.add(dept.copy(nextSequence = seq))
        }

        return updatedDepts to newTokens
    }
}
