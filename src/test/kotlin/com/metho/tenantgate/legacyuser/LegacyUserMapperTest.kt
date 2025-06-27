package com.metho.tenantgate.legacyuser

import org.junit.jupiter.api.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class LegacyUserMapperTest {

    private val mapper = LegacyUserMapper()

    @Test
    fun `maps legacy editor to new role and permissions`() {
        val target = mapper.map(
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

        assertEquals("tenant-alpha", target.tenantId)
        assertContains(target.roles, "editor")
        assertContains(target.permissions, "tenant:write")
        assertContains(target.permissions, "document:write")
        assertContains(target.permissions, "legacy:edit")
        assertEquals(LegacyMigrationStatus.READY, target.migrationStatus)
    }

    @Test
    fun `unknown legacy roles require manual review`() {
        val preview = mapper.preview(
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
                legacyPermissions = emptySet()
            )
        )

        assertTrue(preview.target.migrationStatus == LegacyMigrationStatus.MANUAL_REVIEW_REQUIRED)
        assertContains(preview.unmappedLegacyRoles, "LEGACY_SUPPORT")
    }

    @Test
    fun `incomplete legacy user data fails fast`() {
        assertFailsWith<LegacyUserDataIncompleteException> {
            mapper.map(
                LegacyUserRecord(
                    legacyUserId = "legacy-broken",
                    tenantId = null,
                    sourceSystem = "legacy-ldap",
                    username = "broken.user",
                    email = null,
                    displayName = null,
                    department = null,
                    riskLevel = null
                )
            )
        }
    }
}

