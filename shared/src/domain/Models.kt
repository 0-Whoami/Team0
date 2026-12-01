package com.team0.queuecare.domain

enum class Priority(
    val rank: Int,
    val label: String,
    val shortCode: String,
) {
    EMERGENCY(rank = 0, label = "Emergency", shortCode = "EMG"),
    ELDERLY(rank = 1, label = "Elderly (60+)", shortCode = "ELD"),
    NORMAL(rank = 2, label = "Normal", shortCode = "NRM"),
}

enum class TokenStatus(val label: String) {
    WAITING("Waiting"),
    CALLED("Called"),
    DONE("Done"),
    SKIPPED("Skipped"),
}

enum class BoardThemeMode(val label: String) {
    CALM_MEDICAL("Calm Medical"),
    HIGH_CONTRAST("High Contrast"),
    DARK_BOARD("Dark Board"),
}

enum class AppLanguage(
    val localeTag: String,
    val nativeName: String,
    val shortCode: String,
) {
    EN(localeTag = "en-IN", nativeName = "English", shortCode = "EN"),
    BN(localeTag = "bn-IN", nativeName = "বাংলা", shortCode = "বাং"),
    HI(localeTag = "hi-IN", nativeName = "हिन्दी", shortCode = "हिं"),
}

enum class BoardDisplayMode {
    ALL_DEPARTMENTS,
    DEPARTMENT_WISE,
}

data class AppPreferences(
    val boardThemeMode: BoardThemeMode = BoardThemeMode.CALM_MEDICAL,
    val staffThemeMode: BoardThemeMode = BoardThemeMode.CALM_MEDICAL,
    val patientThemeMode: BoardThemeMode = BoardThemeMode.CALM_MEDICAL,
    val language: AppLanguage = AppLanguage.EN,
    val ttsEnabled: Boolean = true,
    val patientTtsEnabled: Boolean = true,
    val updatedAtEpochMs: Long = 0L,
)

enum class AppRoute(val hash: String, val label: String) {
    PATIENT("#/patient", "Patient"),
    STAFF("#/staff", "Staff"),
    BOARD("#/board", "Display Board"),
    SETUP("#/setup", "Dept Setup");

    companion object {
        fun fromHash(rawHash: String?): AppRoute {
            val normalized = rawHash?.trim()?.lowercase().orEmpty()
            return when {
                normalized.startsWith("#/staff") -> STAFF
                normalized.startsWith("#/board") -> BOARD
                normalized.startsWith("#/setup") -> SETUP
                normalized.startsWith("#/patient") -> PATIENT
                else -> PATIENT
            }
        }
    }
}

data class Department(
    val id: String,
    val name: String,
    val codePrefix: String,
    val counterName: String,
    val avgConsultMinutes: Int,
    val nextSequence: Int = 1,
    val isActive: Boolean = true,
)

data class Token(
    val id: String,
    val code: String,
    val departmentId: String,
    val patientLabel: String,
    val priority: Priority,
    val status: TokenStatus,
    val createdAtEpochMs: Long,
    val calledAtEpochMs: Long? = null,
    val completedAtEpochMs: Long? = null,
    val recallCount: Int = 0,
    val queuePosition: Int? = null,
    val estimatedWaitMinutes: Int? = null,
)

data class CallAnnouncement(
    val eventId: String,
    val tokenId: String,
    val tokenCode: String,
    val departmentId: String,
    val departmentName: String,
    val counterName: String,
    val priority: Priority,
    val isRecall: Boolean,
    val triggeredAtEpochMs: Long,
)

data class QueueSnapshot(
    val version: Long,
    val updatedAtEpochMs: Long,
    val departments: List<Department>,
    val tokens: List<Token>,
    val latestAnnouncement: CallAnnouncement? = null,
    val simulationEnabled: Boolean = false,
    val simulationSpeedMultiplier: Int = 1,
)

sealed interface QueueAction {
    data class IssueToken(
        val departmentId: String,
        val priority: Priority,
        val patientLabel: String = "",
        val tokenId: String? = null,
    ) : QueueAction

    data class CallNext(val departmentId: String) : QueueAction
    data class MarkDone(val tokenId: String) : QueueAction
    data class SkipToken(val tokenId: String) : QueueAction
    data class RecallToken(val tokenId: String) : QueueAction
    data class RequeueToken(val tokenId: String) : QueueAction
    data class CancelToken(val tokenId: String) : QueueAction

    data class AddDepartment(
        val name: String,
        val codePrefix: String,
        val counterName: String,
        val avgConsultMinutes: Int,
    ) : QueueAction

    data class UpdateDepartment(
        val departmentId: String,
        val name: String,
        val codePrefix: String,
        val counterName: String,
        val avgConsultMinutes: Int,
        val isActive: Boolean,
    ) : QueueAction

    data class DeleteDepartment(val departmentId: String) : QueueAction
    data class ClearDepartmentQueue(val departmentId: String) : QueueAction

    data class SetSimulation(
        val enabled: Boolean,
        val speedMultiplier: Int = 1,
    ) : QueueAction

    data object SeedDemoCrowd : QueueAction
    data object ResetAllData : QueueAction
}
