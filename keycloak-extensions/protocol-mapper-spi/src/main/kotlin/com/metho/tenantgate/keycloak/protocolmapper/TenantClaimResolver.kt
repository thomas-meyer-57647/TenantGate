package com.metho.tenantgate.keycloak.protocolmapper

data class TenantClaimSource(
    val tenantIdAttribute: String?,
    val permissionsAttributeValues: List<String>,
    val departmentAttribute: String?,
    val riskLevelAttribute: String?,
    val realmRoles: Set<String>
)

data class ResolvedTenantClaims(
    val tenantId: String,
    val permissions: List<String>,
    val department: String,
    val riskLevel: String
)

class TenantClaimResolver {

    fun resolve(source: TenantClaimSource): ResolvedTenantClaims {
        val tenantId = source.tenantIdAttribute?.trim().orEmpty()
        require(tenantId.isNotBlank()) { "tenant_id user attribute is required" }

        val permissions = linkedSetOf<String>()
        source.permissionsAttributeValues
            .flatMap(::parsePermissions)
            .forEach { permissions += it }
        source.realmRoles
            .flatMap(::rolePermissions)
            .forEach { permissions += it }

        return ResolvedTenantClaims(
            tenantId = tenantId,
            permissions = permissions.toList(),
            department = source.departmentAttribute?.trim().takeUnless { it.isNullOrBlank() } ?: "unknown",
            riskLevel = source.riskLevelAttribute?.trim().takeUnless { it.isNullOrBlank() } ?: "medium"
        )
    }

    private fun parsePermissions(rawValue: String): List<String> {
        return rawValue
            .split(",")
            .map { it.trim() }
            .filter { it.isNotBlank() }
    }

    private fun rolePermissions(roleName: String): List<String> {
        return when (roleName) {
            "tenant_admin" -> listOf(
                "tenant:read",
                "tenant:write",
                "tenant:admin",
                "document:read",
                "document:write",
                "document:publish",
                "audit:read",
                "audit:write"
            )

            "editor" -> listOf(
                "tenant:read",
                "tenant:write",
                "document:read",
                "document:write"
            )

            "viewer" -> listOf(
                "tenant:read",
                "document:read",
                "audit:read"
            )

            else -> emptyList()
        }
    }
}
