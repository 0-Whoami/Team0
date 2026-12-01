package com.team0.queuecare.domain

data class ReduceResult(
    val snapshot: QueueSnapshot,
    val issuedToken: Token? = null,
)

object QueueEngine {

    fun formatTokenCode(prefix: String, sequence: Int): String {
        val cleanPrefix = prefix.trim().uppercase().ifEmpty { "OPD" }
        val numStr = sequence.toString().padStart(3, '0')
        return "$cleanPrefix-$numStr"
    }

    fun reduce(
        current: QueueSnapshot,
        action: QueueAction,
        nowEpochMs: Long,
        defaultSeedProvider: (Long) -> QueueSnapshot,
        crowdSeedTokensProvider: (List<Department>, Long) -> Pair<List<Department>, List<Token>>,
    ): ReduceResult {
        return when (action) {
            is QueueAction.IssueToken -> handleIssueToken(current, action, nowEpochMs)
            is QueueAction.CallNext -> handleCallNext(current, action.departmentId, nowEpochMs)
            is QueueAction.MarkDone -> handleMarkDone(current, action.tokenId, nowEpochMs)
            is QueueAction.SkipToken -> handleSkipToken(current, action.tokenId, nowEpochMs)
            is QueueAction.RecallToken -> handleRecallToken(current, action.tokenId, nowEpochMs)
            is QueueAction.RequeueToken -> handleRequeueToken(current, action.tokenId, nowEpochMs)
            is QueueAction.CancelToken -> handleCancelToken(current, action.tokenId, nowEpochMs)
            is QueueAction.AddDepartment -> handleAddDepartment(current, action, nowEpochMs)
            is QueueAction.UpdateDepartment -> handleUpdateDepartment(current, action, nowEpochMs)
            is QueueAction.DeleteDepartment -> handleDeleteDepartment(current, action.departmentId, nowEpochMs)
            is QueueAction.ClearDepartmentQueue -> handleClearDepartmentQueue(current, action.departmentId, nowEpochMs)
            is QueueAction.SetSimulation -> ReduceResult(
                snapshot = current.copy(
                    version = current.version + 1,
                    updatedAtEpochMs = nowEpochMs,
                    simulationEnabled = action.enabled,
                    simulationSpeedMultiplier = action.speedMultiplier.coerceIn(1, 5),
                ),
            )
            QueueAction.SeedDemoCrowd -> handleSeedCrowd(current, nowEpochMs, crowdSeedTokensProvider)
            QueueAction.ResetAllData -> {
                val reset = defaultSeedProvider(nowEpochMs)
                ReduceResult(
                    snapshot = reset.copy(
                        version = current.version + 1,
                        updatedAtEpochMs = nowEpochMs,
                        tokens = EtaCalculator.recomputeAll(reset.departments, reset.tokens, nowEpochMs),
                    ),
                )
            }
        }
    }

    private fun handleIssueToken(
        current: QueueSnapshot,
        action: QueueAction.IssueToken,
        nowEpochMs: Long,
    ): ReduceResult {
        val dept = current.departments.firstOrNull { it.id == action.departmentId && it.isActive }
            ?: return ReduceResult(current)

        val seq = dept.nextSequence
        val code = formatTokenCode(dept.codePrefix, seq)
        val tokenId = action.tokenId?.takeIf { it.isNotBlank() }
            ?: "tok-${dept.id}-$seq-$nowEpochMs"

        val newToken = Token(
            id = tokenId,
            code = code,
            departmentId = dept.id,
            patientLabel = action.patientLabel.trim(),
            priority = action.priority,
            status = TokenStatus.WAITING,
            createdAtEpochMs = nowEpochMs,
        )

        val updatedDepts = current.departments.map {
            if (it.id == dept.id) it.copy(nextSequence = seq + 1) else it
        }
        val recomputedTokens = EtaCalculator.recomputeAll(
            departments = updatedDepts,
            tokens = current.tokens + newToken,
            nowEpochMs = nowEpochMs,
        )
        val finalIssued = recomputedTokens.firstOrNull { it.id == tokenId }

        return ReduceResult(
            snapshot = current.copy(
                version = current.version + 1,
                updatedAtEpochMs = nowEpochMs,
                departments = updatedDepts,
                tokens = recomputedTokens,
            ),
            issuedToken = finalIssued,
        )
    }

    private fun handleCallNext(
        current: QueueSnapshot,
        departmentId: String,
        nowEpochMs: Long,
    ): ReduceResult {
        val dept = current.departments.firstOrNull { it.id == departmentId }
            ?: return ReduceResult(current)
        val nextWaiting = EtaCalculator.orderedWaitingForDepartment(current.tokens, departmentId).firstOrNull()
            ?: return ReduceResult(current)

        val activeCalled = EtaCalculator.currentlyCalledForDepartment(current.tokens, departmentId)
        val updatedTokens = current.tokens.map { token ->
            when (token.id) {
                activeCalled?.id -> token.copy(
                    status = TokenStatus.DONE,
                    completedAtEpochMs = nowEpochMs,
                )
                nextWaiting.id -> token.copy(
                    status = TokenStatus.CALLED,
                    calledAtEpochMs = nowEpochMs,
                )
                else -> token
            }
        }

        val recomputed = EtaCalculator.recomputeAll(current.departments, updatedTokens, nowEpochMs)
        val announcement = CallAnnouncement(
            eventId = "call-${nextWaiting.id}-$nowEpochMs-${current.version + 1}",
            tokenId = nextWaiting.id,
            tokenCode = nextWaiting.code,
            departmentId = dept.id,
            departmentName = dept.name,
            counterName = dept.counterName,
            priority = nextWaiting.priority,
            isRecall = false,
            triggeredAtEpochMs = nowEpochMs,
        )

        return ReduceResult(
            snapshot = current.copy(
                version = current.version + 1,
                updatedAtEpochMs = nowEpochMs,
                tokens = recomputed,
                latestAnnouncement = announcement,
            ),
        )
    }

    private fun handleMarkDone(
        current: QueueSnapshot,
        tokenId: String,
        nowEpochMs: Long,
    ): ReduceResult {
        val target = current.tokens.firstOrNull { it.id == tokenId } ?: return ReduceResult(current)
        if (target.status == TokenStatus.DONE) return ReduceResult(current)

        val updatedTokens = current.tokens.map {
            if (it.id == tokenId) {
                it.copy(
                    status = TokenStatus.DONE,
                    completedAtEpochMs = nowEpochMs,
                )
            } else {
                it
            }
        }
        val recomputed = EtaCalculator.recomputeAll(current.departments, updatedTokens, nowEpochMs)
        return ReduceResult(
            snapshot = current.copy(
                version = current.version + 1,
                updatedAtEpochMs = nowEpochMs,
                tokens = recomputed,
            ),
        )
    }

    private fun handleSkipToken(
        current: QueueSnapshot,
        tokenId: String,
        nowEpochMs: Long,
    ): ReduceResult {
        val target = current.tokens.firstOrNull { it.id == tokenId } ?: return ReduceResult(current)
        if (target.status != TokenStatus.CALLED && target.status != TokenStatus.WAITING) {
            return ReduceResult(current)
        }

        val updatedTokens = current.tokens.map {
            if (it.id == tokenId) {
                it.copy(
                    status = TokenStatus.SKIPPED,
                    calledAtEpochMs = it.calledAtEpochMs ?: nowEpochMs,
                )
            } else {
                it
            }
        }
        val recomputed = EtaCalculator.recomputeAll(current.departments, updatedTokens, nowEpochMs)
        return ReduceResult(
            snapshot = current.copy(
                version = current.version + 1,
                updatedAtEpochMs = nowEpochMs,
                tokens = recomputed,
            ),
        )
    }

    private fun handleRecallToken(
        current: QueueSnapshot,
        tokenId: String,
        nowEpochMs: Long,
    ): ReduceResult {
        val target = current.tokens.firstOrNull { it.id == tokenId } ?: return ReduceResult(current)
        if (target.status != TokenStatus.CALLED && target.status != TokenStatus.SKIPPED) {
            return ReduceResult(current)
        }
        val dept = current.departments.firstOrNull { it.id == target.departmentId }
            ?: return ReduceResult(current)

        val otherCalled = if (target.status == TokenStatus.SKIPPED) {
            EtaCalculator.currentlyCalledForDepartment(current.tokens, target.departmentId)
        } else {
            null
        }

        val updatedTokens = current.tokens.map { token ->
            when (token.id) {
                otherCalled?.id -> token.copy(
                    status = TokenStatus.DONE,
                    completedAtEpochMs = nowEpochMs,
                )
                target.id -> token.copy(
                    status = TokenStatus.CALLED,
                    calledAtEpochMs = nowEpochMs,
                    recallCount = token.recallCount + 1,
                )
                else -> token
            }
        }

        val recomputed = EtaCalculator.recomputeAll(current.departments, updatedTokens, nowEpochMs)
        val announcement = CallAnnouncement(
            eventId = "recall-${target.id}-$nowEpochMs-${current.version + 1}",
            tokenId = target.id,
            tokenCode = target.code,
            departmentId = dept.id,
            departmentName = dept.name,
            counterName = dept.counterName,
            priority = target.priority,
            isRecall = true,
            triggeredAtEpochMs = nowEpochMs,
        )

        return ReduceResult(
            snapshot = current.copy(
                version = current.version + 1,
                updatedAtEpochMs = nowEpochMs,
                tokens = recomputed,
                latestAnnouncement = announcement,
            ),
        )
    }

    private fun handleRequeueToken(
        current: QueueSnapshot,
        tokenId: String,
        nowEpochMs: Long,
    ): ReduceResult {
        val target = current.tokens.firstOrNull { it.id == tokenId } ?: return ReduceResult(current)
        if (target.status != TokenStatus.SKIPPED) return ReduceResult(current)

        val updatedTokens = current.tokens.map {
            if (it.id == tokenId) {
                it.copy(
                    status = TokenStatus.WAITING,
                    createdAtEpochMs = nowEpochMs,
                    calledAtEpochMs = null,
                    completedAtEpochMs = null,
                )
            } else {
                it
            }
        }
        val recomputed = EtaCalculator.recomputeAll(current.departments, updatedTokens, nowEpochMs)
        return ReduceResult(
            snapshot = current.copy(
                version = current.version + 1,
                updatedAtEpochMs = nowEpochMs,
                tokens = recomputed,
            ),
        )
    }

    private fun handleCancelToken(
        current: QueueSnapshot,
        tokenId: String,
        nowEpochMs: Long,
    ): ReduceResult {
        val target = current.tokens.firstOrNull { it.id == tokenId } ?: return ReduceResult(current)
        if (target.status != TokenStatus.WAITING) return ReduceResult(current)

        val updatedTokens = current.tokens.filterNot { it.id == tokenId }
        val recomputed = EtaCalculator.recomputeAll(current.departments, updatedTokens, nowEpochMs)
        return ReduceResult(
            snapshot = current.copy(
                version = current.version + 1,
                updatedAtEpochMs = nowEpochMs,
                tokens = recomputed,
            ),
        )
    }

    private fun handleAddDepartment(
        current: QueueSnapshot,
        action: QueueAction.AddDepartment,
        nowEpochMs: Long,
    ): ReduceResult {
        val name = action.name.trim()
        val prefix = action.codePrefix.trim().uppercase().take(4)
        val counter = action.counterName.trim()
        if (name.isEmpty() || prefix.isEmpty()) return ReduceResult(current)

        val newId = "dept-${prefix.lowercase()}-$nowEpochMs"
        val newDept = Department(
            id = newId,
            name = name,
            codePrefix = prefix,
            counterName = counter.ifEmpty { "Counter 1" },
            avgConsultMinutes = action.avgConsultMinutes.coerceIn(1, 60),
            nextSequence = 1,
            isActive = true,
        )
        val updatedDepts = current.departments + newDept
        val recomputed = EtaCalculator.recomputeAll(updatedDepts, current.tokens, nowEpochMs)
        return ReduceResult(
            snapshot = current.copy(
                version = current.version + 1,
                updatedAtEpochMs = nowEpochMs,
                departments = updatedDepts,
                tokens = recomputed,
            ),
        )
    }

    private fun handleUpdateDepartment(
        current: QueueSnapshot,
        action: QueueAction.UpdateDepartment,
        nowEpochMs: Long,
    ): ReduceResult {
        val name = action.name.trim()
        val prefix = action.codePrefix.trim().uppercase().take(4)
        val counter = action.counterName.trim()
        if (name.isEmpty() || prefix.isEmpty()) return ReduceResult(current)

        val updatedDepts = current.departments.map { dept ->
            if (dept.id == action.departmentId) {
                dept.copy(
                    name = name,
                    codePrefix = prefix,
                    counterName = counter.ifEmpty { dept.counterName },
                    avgConsultMinutes = action.avgConsultMinutes.coerceIn(1, 60),
                    isActive = action.isActive,
                )
            } else {
                dept
            }
        }
        val recomputed = EtaCalculator.recomputeAll(updatedDepts, current.tokens, nowEpochMs)
        return ReduceResult(
            snapshot = current.copy(
                version = current.version + 1,
                updatedAtEpochMs = nowEpochMs,
                departments = updatedDepts,
                tokens = recomputed,
            ),
        )
    }

    private fun handleDeleteDepartment(
        current: QueueSnapshot,
        departmentId: String,
        nowEpochMs: Long,
    ): ReduceResult {
        if (current.departments.size <= 1) return ReduceResult(current)
        val updatedDepts = current.departments.filterNot { it.id == departmentId }
        val updatedTokens = current.tokens.filterNot { it.departmentId == departmentId }
        val recomputed = EtaCalculator.recomputeAll(updatedDepts, updatedTokens, nowEpochMs)
        val announcement = current.latestAnnouncement?.takeIf { it.departmentId != departmentId }
        return ReduceResult(
            snapshot = current.copy(
                version = current.version + 1,
                updatedAtEpochMs = nowEpochMs,
                departments = updatedDepts,
                tokens = recomputed,
                latestAnnouncement = announcement,
            ),
        )
    }

    private fun handleClearDepartmentQueue(
        current: QueueSnapshot,
        departmentId: String,
        nowEpochMs: Long,
    ): ReduceResult {
        val updatedTokens = current.tokens.filterNot {
            it.departmentId == departmentId && (it.status == TokenStatus.WAITING || it.status == TokenStatus.SKIPPED)
        }
        val recomputed = EtaCalculator.recomputeAll(current.departments, updatedTokens, nowEpochMs)
        return ReduceResult(
            snapshot = current.copy(
                version = current.version + 1,
                updatedAtEpochMs = nowEpochMs,
                tokens = recomputed,
            ),
        )
    }

    private fun handleSeedCrowd(
        current: QueueSnapshot,
        nowEpochMs: Long,
        crowdSeedTokensProvider: (List<Department>, Long) -> Pair<List<Department>, List<Token>>,
    ): ReduceResult {
        val (updatedDepts, addedTokens) = crowdSeedTokensProvider(current.departments, nowEpochMs)
        val mergedTokens = EtaCalculator.recomputeAll(
            departments = updatedDepts,
            tokens = current.tokens + addedTokens,
            nowEpochMs = nowEpochMs,
        )
        return ReduceResult(
            snapshot = current.copy(
                version = current.version + 1,
                updatedAtEpochMs = nowEpochMs,
                departments = updatedDepts,
                tokens = mergedTokens,
            ),
        )
    }
}
