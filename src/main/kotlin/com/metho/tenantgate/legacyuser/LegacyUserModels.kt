package com.metho.tenantgate.legacyuser

enum class LegacyMigrationStatus {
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

data class LegacyUserTarget(
    val tenantId: String,
    val username: String,
    val email: String?,
    val displayName: String?,
    val department: String,
    val riskLevel: String,
    val roles: Set<String>,
    val permissions: Set<String>,
    val migrationStatus: LegacyMigrationStatus
)

data class LegacyRoleMapping(
    val legacyRole: String,
    val targetRoles: Set<String>,
    val permissions: Set<String>,
    val requiresManualReview: Boolean = false
)

data class LegacyRoleResolution(
    val mappings: List<LegacyRoleMapping>,
    val targetRoles: Set<String>,
    val permissions: Set<String>,
    val unmappedRoles: Set<String>,
    val requiresManualReview: Boolean
)

data class LegacyRoleMappingResponse(
    val legacyRole: String,
    val targetRoles: List<String>,
    val permissions: List<String>,
    val requiresManualReview: Boolean
)

data class LegacyUserResponse(
    val legacyUserId: String,
    val tenantId: String,
    val sourceSystem: String,
    val username: String,
    val email: String?,
    val displayName: String?,
    val department: String?,
    val riskLevel: String?,
    val legacyRoles: List<String>,
    val legacyPermissions: List<String>,
    val status: String
)

data class LegacyUserTargetResponse(
    val tenantId: String,
    val username: String,
    val email: String?,
    val displayName: String?,
    val department: String,
    val riskLevel: String,
    val roles: List<String>,
    val permissions: List<String>,
    val migrationStatus: LegacyMigrationStatus
)

data class LegacyUserMappingResponse(
    val source: LegacyUserResponse,
    val target: LegacyUserTargetResponse,
    val roleMappings: List<LegacyRoleMappingResponse>,
    val unmappedLegacyRoles: List<String>
)
