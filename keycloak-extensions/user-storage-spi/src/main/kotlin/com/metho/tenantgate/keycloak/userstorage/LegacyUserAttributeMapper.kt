package com.metho.tenantgate.keycloak.userstorage

class LegacyUserAttributeMapper {

    fun map(record: LegacyUserRecord): LegacyUserAttributes {
        val roles = record.legacyRoles.map { it.trim() }.filter { it.isNotBlank() }.toSet()
        val permissions = linkedSetOf<String>()
        roles.forEach { role ->
            val mapping = LegacyRoleCatalog.resolve(role)
            if (mapping != null) {
                permissions += mapping.permissions
            }
        }
        permissions += record.legacyPermissions.map { it.trim() }.filter { it.isNotBlank() }

        val migrationStatus =
            if (record.tenantId.isBlank() || record.username.isNullOrBlank() || roles.any { LegacyRoleCatalog.resolve(it) == null }) {
                "MANUAL_REVIEW_REQUIRED"
            } else {
                "READY"
            }

        return LegacyUserAttributes(
            tenantId = record.tenantId.trim(),
            legacyUserId = record.legacyUserId.trim(),
            sourceSystem = record.sourceSystem.trim(),
            department = record.department?.trim()?.takeIf { it.isNotBlank() } ?: "unknown",
            riskLevel = record.riskLevel?.trim()?.takeIf { it.isNotBlank() } ?: "medium",
            legacyRoles = roles,
            permissions = permissions,
            migrationStatus = migrationStatus
        )
    }
}
