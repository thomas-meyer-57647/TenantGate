package com.metho.tenantgate.migration

object LegacyRoleCatalog {

    private val mappings = linkedMapOf(
        "LEGACY_ADMIN" to RoleMapping(
            legacyRole = "LEGACY_ADMIN",
            targetRoles = setOf("tenant_admin"),
            permissions = setOf("tenant:read", "tenant:write", "document:write", "document:publish", "audit:read", "audit:write")
        ),
        "LEGACY_EDITOR" to RoleMapping(
            legacyRole = "LEGACY_EDITOR",
            targetRoles = setOf("editor"),
            permissions = setOf("tenant:read", "tenant:write", "document:write")
        ),
        "LEGACY_VIEWER" to RoleMapping(
            legacyRole = "LEGACY_VIEWER",
            targetRoles = setOf("viewer"),
            permissions = setOf("tenant:read")
        )
    )

    fun resolve(legacyRole: String): RoleMapping? {
        return mappings[legacyRole.trim().uppercase()]
    }

    fun all(): List<RoleMapping> = mappings.values.toList()
}

