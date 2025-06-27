package com.metho.tenantgate.keycloak.userstorage

class MockLegacyUserSource : LegacyUserSource {

    private val records = listOf(
        LegacyUserRecord(
            legacyUserId = "legacy-alpha-admin",
            tenantId = "tenant-alpha",
            sourceSystem = "mock-ldap",
            username = "alpha.admin",
            email = "alpha.admin@example.com",
            displayName = "Alpha Admin",
            department = "platform",
            riskLevel = "low",
            legacyRoles = setOf("LEGACY_ADMIN"),
            legacyPermissions = setOf("legacy:export")
        ),
        LegacyUserRecord(
            legacyUserId = "legacy-alpha-editor",
            tenantId = "tenant-alpha",
            sourceSystem = "mock-crm",
            username = "alpha.editor",
            email = "alpha.editor@example.com",
            displayName = "Alpha Editor",
            department = "product",
            riskLevel = "medium",
            legacyRoles = setOf("LEGACY_EDITOR"),
            legacyPermissions = setOf("legacy:edit")
        ),
        LegacyUserRecord(
            legacyUserId = "legacy-beta-viewer",
            tenantId = "tenant-beta",
            sourceSystem = "mock-ldap",
            username = "beta.viewer",
            email = "beta.viewer@example.com",
            displayName = "Beta Viewer",
            department = "operations",
            riskLevel = "low",
            legacyRoles = setOf("LEGACY_VIEWER")
        )
    )

    override fun findByUsername(username: String): LegacyUserRecord? {
        val normalized = username.trim()
        return records.singleOrNull { it.username?.trim() == normalized }
    }

    override fun findByEmail(email: String): LegacyUserRecord? {
        val normalized = email.trim()
        return records.singleOrNull { it.email?.trim()?.equals(normalized, ignoreCase = true) == true }
    }

    override fun findByIdentity(identity: LegacyUserIdentity): LegacyUserRecord? {
        return records.singleOrNull {
            it.tenantId == identity.tenantId && it.legacyUserId == identity.legacyUserId
        }
    }
}
