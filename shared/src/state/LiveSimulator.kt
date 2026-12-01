package com.team0.queuecare.state

import com.team0.queuecare.domain.EtaCalculator
import com.team0.queuecare.domain.Priority
import com.team0.queuecare.domain.QueueAction
import kotlinx.coroutines.delay
import kotlin.random.Random

object LiveSimulator {

    private val names = listOf(
        "Aarav Sharma", "Meera Devi", "Ritu Verma", "Santosh Kumar",
        "Abdul Rahim", "Lakshmi Nair", "Devendra Singh", "Shalini Gupta",
        "Prakash Joshi", "Anjali Patel", "Kamlesh Yadav", "Nandini Das",
    )

    suspend fun runLoop() {
        while (true) {
            val snap = QueueStore.snapshot.value
            val speed = snap.simulationSpeedMultiplier.coerceIn(1, 5)
            val intervalMs = (7000L / speed).coerceAtLeast(1500L)
            delay(intervalMs)

            val latest = QueueStore.snapshot.value
            if (!latest.simulationEnabled) continue

            val activeDepts = latest.departments.filter { it.isActive }
            if (activeDepts.isEmpty()) continue

            val targetDept = activeDepts[Random.nextInt(activeDepts.size)]
            val waitingCount = EtaCalculator.orderedWaitingForDepartment(latest.tokens, targetDept.id).size
            val calledToken = EtaCalculator.currentlyCalledForDepartment(latest.tokens, targetDept.id)

            val roll = Random.nextInt(100)
            when {
                waitingCount >= 5 && roll < 65 -> {
                    QueueStore.dispatch(QueueAction.CallNext(targetDept.id))
                }
                calledToken != null && waitingCount == 0 && roll < 50 -> {
                    QueueStore.dispatch(QueueAction.MarkDone(calledToken.id))
                }
                waitingCount < 8 && roll < 75 -> {
                    val priority = when (Random.nextInt(100)) {
                        in 0..9 -> Priority.EMERGENCY
                        in 10..34 -> Priority.ELDERLY
                        else -> Priority.NORMAL
                    }
                    val patient = names[Random.nextInt(names.size)]
                    QueueStore.dispatch(
                        QueueAction.IssueToken(
                            departmentId = targetDept.id,
                            priority = priority,
                            patientLabel = patient,
                        ),
                    )
                }
                waitingCount > 0 -> {
                    QueueStore.dispatch(QueueAction.CallNext(targetDept.id))
                }
            }
        }
    }
}
