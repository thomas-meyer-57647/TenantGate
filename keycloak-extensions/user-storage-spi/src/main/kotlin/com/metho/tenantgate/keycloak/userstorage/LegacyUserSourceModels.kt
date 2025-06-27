package com.metho.tenantgate.keycloak.userstorage

data class LegacyUserRecord(
    val legacyUserId: String,
    val tenantId: String,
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

data class LegacyUserIdentity(
    val tenantId: String,
    val legacyUserId: String
) {
    fun externalId(): String = "$tenantId|$legacyUserId"

    companion object {
        fun parse(externalId: String): LegacyUserIdentity? {
            val parts = externalId.split("|", limit = 2)
            if (parts.size != 2) {
                return null
            }
            val tenantId = parts[0].trim()
            val legacyUserId = parts[1].trim()
            if (tenantId.isBlank() || legacyUserId.isBlank()) {
                return null
            }
            return LegacyUserIdentity(tenantId, legacyUserId)
        }
    }
}

data class LegacyUserAttributes(
    val tenantId: String,
    val legacyUserId: String,
    val sourceSystem: String,
    val department: String,
    val riskLevel: String,
    val legacyRoles: Set<String>,
    val permissions: Set<String>,
    val migrationStatus: String
)
