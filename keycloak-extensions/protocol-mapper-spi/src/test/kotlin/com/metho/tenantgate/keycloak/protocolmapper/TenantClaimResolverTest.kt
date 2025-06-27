package com.metho.tenantgate.keycloak.protocolmapper

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith

class TenantClaimResolverTest {

    private val resolver = TenantClaimResolver()

    @Test
    fun `resolves tenant and attribute based claims`() {
        val result = resolver.resolve(
            TenantClaimSource(
                tenantIdAttribute = "tenant-alpha",
                permissionsAttributeValues = listOf("tenant:read,tenant:write", "document:publish"),
                departmentAttribute = "platform",
                riskLevelAttribute = "low",
                realmRoles = setOf("viewer")
            )
        )

        assertEquals("tenant-alpha", result.tenantId)
        assertEquals("platform", result.department)
        assertEquals("low", result.riskLevel)
        assertEquals(
            listOf("tenant:read", "tenant:write", "document:publish", "document:read", "audit:read"),
            result.permissions
        )
    }

    @Test
    fun `falls back to conservative role based permissions and defaults`() {
        val result = resolver.resolve(
            TenantClaimSource(
                tenantIdAttribute = "tenant-beta",
                permissionsAttributeValues = emptyList(),
                departmentAttribute = null,
                riskLevelAttribute = null,
                realmRoles = setOf("tenant_admin")
            )
        )

        assertEquals("tenant-beta", result.tenantId)
        assertEquals("unknown", result.department)
        assertEquals("medium", result.riskLevel)
        assertEquals(
            listOf(
                "tenant:read",
                "tenant:write",
                "tenant:admin",
                "document:read",
                "document:write",
                "document:publish",
                "audit:read",
                "audit:write"
            ),
            result.permissions
        )
    }

    @Test
    fun `rejects missing tenant id`() {
        assertFailsWith<IllegalArgumentException> {
            resolver.resolve(
                TenantClaimSource(
                    tenantIdAttribute = null,
                    permissionsAttributeValues = emptyList(),
                    departmentAttribute = "platform",
                    riskLevelAttribute = "low",
                    realmRoles = emptySet()
                )
            )
        }
    }
}
