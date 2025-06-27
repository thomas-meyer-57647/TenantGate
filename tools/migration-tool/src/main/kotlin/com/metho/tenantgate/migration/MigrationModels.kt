package com.metho.tenantgate.migration

enum class MigrationStatus {
    READY,
    MANUAL_REVIEW_REQUIRED
}

data class LegacyUserRecord(
    val legacyUserId: String,
    val tenantId: String?,
    val sourceSystem: String,
    val username: String?,
    val email: String?,
    val displayName: String?,
    val department: String?,
    val riskLevel: String?,
    val legacyRoles: Set<String> = emptySet(),
    val legacyPermissions: Set<String> = emptySet(),
    val status: String = "ACTIVE"
)

data class TargetUserDraft(
    val tenantId: String,
    val username: String,
    val email: String?,
    val displayName: String?,
    val department: String,
    val riskLevel: String,
    val roles: Set<String>,
    val permissions: Set<String>,
    val migrationStatus: MigrationStatus
)

data class RoleMapping(
    val legacyRole: String,
    val targetRoles: Set<String>,
    val permissions: Set<String>
)

data class MigrationStep(
    val tenantId: String,
    val legacyUserId: String,
    val username: String?,
    val sourceSystem: String,
    val migrationStatus: MigrationStatus,
    val unmappedLegacyRoles: List<String>,
    val targetRoles: List<String>,
    val permissions: List<String>
)

data class MigrationReport(
    val dryRun: Boolean,
    val processed: Int,
    val ready: Int,
    val manualReviewRequired: Int,
    val steps: List<MigrationStep>
)

