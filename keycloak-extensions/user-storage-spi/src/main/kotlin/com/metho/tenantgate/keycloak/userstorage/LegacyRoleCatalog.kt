package com.metho.tenantgate.keycloak.userstorage

data class LegacyRoleMapping(
    val legacyRole: String,
    val targetRoles: Set<String>,
    val permissions: Set<String>
)

object LegacyRoleCatalog {
    private val mappings = mapOf(
        "LEGACY_ADMIN" to LegacyRoleMapping(
            legacyRole = "LEGACY_ADMIN",
            targetRoles = setOf("tenant_admin"),
            permissions = setOf("tenant:read", "tenant:write", "document:write", "document:publish", "audit:read", "audit:write")
        ),
        "LEGACY_EDITOR" to LegacyRoleMapping(
            legacyRole = "LEGACY_EDITOR",
            targetRoles = setOf("editor"),
            permissions = setOf("tenant:read", "tenant:write", "document:write")
        ),
        "LEGACY_VIEWER" to LegacyRoleMapping(
            legacyRole = "LEGACY_VIEWER",
            targetRoles = setOf("viewer"),
            permissions = setOf("tenant:read")
        )
    )

    fun resolve(legacyRole: String): LegacyRoleMapping? {
        return mappings[legacyRole.trim().uppercase()]
    }
}
