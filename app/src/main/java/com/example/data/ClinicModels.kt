package com.example.data

enum class TokenStatus(val wire: String) {
    WAITING("waiting"),
    CALLED("called"),
    DONE("done"),
    CANCELLED("cancelled");

    companion object {
        fun fromWire(value: String?): TokenStatus =
            entries.firstOrNull { it.wire.equals(value, ignoreCase = true) } ?: WAITING
    }
}

enum class TokenPriority(val wire: String) {
    NORMAL("normal"),
    URGENT("urgent");

    companion object {
        fun fromWire(value: String?): TokenPriority =
            entries.firstOrNull { it.wire.equals(value, ignoreCase = true) } ?: NORMAL
    }
}

enum class ReportStatus(val wire: String) {
    PENDING("pending"),
    PROCESSING("processing"),
    READY("ready"),
    DELIVERED("delivered");

    fun nextStatus(): ReportStatus = when (this) {
        PENDING -> PROCESSING
        PROCESSING -> READY
        READY -> DELIVERED
        DELIVERED -> DELIVERED
    }

    companion object {
        fun fromWire(value: String?): ReportStatus =
            entries.firstOrNull { it.wire.equals(value, ignoreCase = true) } ?: PENDING
    }
}

enum class AppLanguage(val code: String, val displayLabel: String) {
    EN("en", "English"),
    BN("bn", "বাংলা");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: EN
    }
}

data class ClinicToken(
    val id: Long,
    val number: String,
    val patientName: String,
    val age: String = "",
    val phone: String = "",
    val department: String = "General",
    val doctor: String = "",
    val status: TokenStatus = TokenStatus.WAITING,
    val priority: TokenPriority = TokenPriority.NORMAL,
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

data class ClinicReport(
    val id: Int,
    val patientName: String,
    val phone: String = "",
    val testName: String,
    val tokenRef: String = "",
    val status: ReportStatus = ReportStatus.PENDING,
    val resultSummary: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

data class ClinicServerPayload(
    val ver: Int,
    val tokens: List<ClinicToken>,
    val reports: List<ClinicReport>,
    val rid: Int,
)

sealed interface SyncState {
    data object Idle : SyncState
    data object Syncing : SyncState
    data class Success(val ver: Int, val syncedAt: Long, val message: String) : SyncState
    data class ConflictResolved(val ver: Int, val syncedAt: Long) : SyncState
    data class Error(val message: String, val code: Int? = null) : SyncState
}

object ClinicDepartments {
    val defaults = listOf(
        "General",
        "Medicine",
        "Pediatrics",
        "Cardiology",
        "Gynecology",
        "Orthopedics",
        "Dental",
        "Lab",
    )

    val commonTests = listOf(
        "CBC Blood Test",
        "Blood Sugar (Fasting / PP)",
        "HbA1c",
        "Lipid Profile",
        "Urine R/E",
        "X-Ray Chest",
        "ECG",
        "Ultrasound (USG)",
        "Thyroid (TSH)",
        "Liver Function (LFT)",
        "Kidney Function (RFT)",
        "Dengue NS1 / IgM",
    )
}
