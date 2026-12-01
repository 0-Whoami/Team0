package com.team0.queuecare.domain

object EtaCalculator {

    val waitingComparator: Comparator<Token> = Comparator { a, b ->
        val priorityCmp = a.priority.rank.compareTo(b.priority.rank)
        if (priorityCmp != 0) return@Comparator priorityCmp
        val timeCmp = a.createdAtEpochMs.compareTo(b.createdAtEpochMs)
        if (timeCmp != 0) return@Comparator timeCmp
        a.id.compareTo(b.id)
    }

    fun orderedWaitingForDepartment(tokens: List<Token>, departmentId: String): List<Token> =
        tokens
            .filter { it.departmentId == departmentId && it.status == TokenStatus.WAITING }
            .sortedWith(waitingComparator)

    fun currentlyCalledForDepartment(tokens: List<Token>, departmentId: String): Token? =
        tokens
            .filter { it.departmentId == departmentId && it.status == TokenStatus.CALLED }
            .maxByOrNull { it.calledAtEpochMs ?: it.createdAtEpochMs }

    fun skippedForDepartment(tokens: List<Token>, departmentId: String): List<Token> =
        tokens
            .filter { it.departmentId == departmentId && it.status == TokenStatus.SKIPPED }
            .sortedByDescending { it.calledAtEpochMs ?: it.createdAtEpochMs }

    fun recomputeAll(
        departments: List<Department>,
        tokens: List<Token>,
        nowEpochMs: Long,
    ): List<Token> {
        val deptMap = departments.associateBy { it.id }
        val waitingPositionMap = HashMap<String, Pair<Int, Int>>()

        for (dept in departments) {
            val consultMin = dept.avgConsultMinutes.coerceAtLeast(1)
            val activeToken = currentlyCalledForDepartment(tokens, dept.id)
            val servingOffsetMin = if (activeToken != null) {
                val calledAt = activeToken.calledAtEpochMs ?: nowEpochMs
                val elapsedMin = ((nowEpochMs - calledAt).coerceAtLeast(0L) / 60_000L).toInt()
                (consultMin - elapsedMin).coerceAtLeast(1)
            } else {
                0
            }

            val waiting = orderedWaitingForDepartment(tokens, dept.id)
            waiting.forEachIndexed { index, token ->
                val position = index + 1
                val eta = servingOffsetMin + (index * consultMin)
                waitingPositionMap[token.id] = position to eta
            }
        }

        return tokens.map { token ->
            if (token.status == TokenStatus.WAITING && deptMap.containsKey(token.departmentId)) {
                val posAndEta = waitingPositionMap[token.id]
                token.copy(
                    queuePosition = posAndEta?.first,
                    estimatedWaitMinutes = posAndEta?.second,
                )
            } else {
                token.copy(
                    queuePosition = null,
                    estimatedWaitMinutes = null,
                )
            }
        }
    }
}
