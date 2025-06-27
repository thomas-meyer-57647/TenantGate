package com.metho.tenantgate.migration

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
            legacyUserId = "legacy-alpha-unknown",
            tenantId = "tenant-alpha",
            sourceSystem = "mock-crm",
            username = "alpha.unknown",
            email = "alpha.unknown@example.com",
            displayName = "Alpha Unknown",
            department = "support",
            riskLevel = "medium",
            legacyRoles = setOf("LEGACY_SUPPORT"),
            legacyPermissions = setOf("legacy:read")
        )
    )

    override fun listByTenant(tenantId: String): List<LegacyUserRecord> {
        return records.filter { it.tenantId == tenantId }
    }
}

