package com.metho.tenantgate.migration

import org.junit.jupiter.api.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class MigrationMapperTest {

    private val mapper = MigrationMapper()

    @Test
    fun `successful mapping produces target draft`() {
        val result = mapper.map(
            LegacyUserRecord(
                legacyUserId = "legacy-alpha-editor",
                tenantId = "tenant-alpha",
                sourceSystem = "legacy-crm",
                username = "alpha.editor",
                email = "alpha.editor@example.com",
                displayName = "Alpha Editor",
                department = "product",
                riskLevel = "medium",
                legacyRoles = setOf("LEGACY_EDITOR"),
                legacyPermissions = setOf("legacy:edit")
            )
        )

        assertEquals(MigrationStatus.READY, result.status)
        assertEquals("tenant-alpha", result.target.tenantId)
        assertContains(result.target.roles, "editor")
        assertContains(result.target.permissions, "document:write")
        assertContains(result.target.permissions, "legacy:edit")
        assertTrue(result.unmappedRoles.isEmpty())
    }

    @Test
    fun `unknown alt role requires manual review`() {
        val result = mapper.map(
            LegacyUserRecord(
                legacyUserId = "legacy-alpha-support",
                tenantId = "tenant-alpha",
                sourceSystem = "legacy-ldap",
                username = "alpha.support",
                email = "alpha.support@example.com",
                displayName = "Alpha Support",
                department = "support",
                riskLevel = "low",
                legacyRoles = setOf("LEGACY_SUPPORT"),
                legacyPermissions = setOf("legacy:read")
            )
        )

        assertEquals(MigrationStatus.MANUAL_REVIEW_REQUIRED, result.status)
        assertTrue(result.unmappedRoles.contains("LEGACY_SUPPORT"))
    }

    @Test
    fun `incomplete legacy data fails fast`() {
        assertFailsWith<IllegalArgumentException> {
            mapper.map(
                LegacyUserRecord(
                    legacyUserId = "broken",
                    tenantId = null,
                    sourceSystem = "legacy-ldap",
                    username = "broken",
                    email = null,
                    displayName = null,
                    department = null,
                    riskLevel = null
                )
            )
        }
    }
}
