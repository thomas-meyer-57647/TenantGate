package com.metho.tenantgate.legacyuser

import org.springframework.stereotype.Repository
import java.util.concurrent.ConcurrentHashMap

@Repository
class LegacyUserRepository {

    private val usersByTenant = ConcurrentHashMap<String, ConcurrentHashMap<String, LegacyUserRecord>>()

    init {
        save(
            LegacyUserRecord(
                legacyUserId = "legacy-alpha-admin",
                tenantId = "tenant-alpha",
                sourceSystem = "legacy-ldap",
                username = "alpha.admin",
                email = "alpha.admin@example.com",
                displayName = "Alpha Admin",
                department = "platform",
                riskLevel = "low",
                legacyRoles = setOf("LEGACY_ADMIN"),
                legacyPermissions = setOf("legacy:export")
            )
        )
        save(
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
        save(
            LegacyUserRecord(
                legacyUserId = "legacy-beta-viewer",
                tenantId = "tenant-beta",
                sourceSystem = "legacy-ldap",
                username = "beta.viewer",
                email = "beta.viewer@example.com",
                displayName = "Beta Viewer",
                department = "operations",
                riskLevel = "low",
                legacyRoles = setOf("LEGACY_VIEWER"),
                legacyPermissions = emptySet()
            )
        )
    }

    fun listByTenant(tenantId: String): List<LegacyUserRecord> {
        return usersByTenant[tenantId]
            ?.values
            ?.sortedBy { it.legacyUserId }
            ?: emptyList()
    }

    fun findByTenantAndLegacyUserId(tenantId: String, legacyUserId: String): LegacyUserRecord? {
        return usersByTenant[tenantId]?.get(legacyUserId)
    }

    fun findUniqueByUsername(username: String): LegacyUserRecord? {
        val normalized = username.trim()
        if (normalized.isBlank()) {
            return null
        }

        val matches = usersByTenant.values
            .flatMap { it.values }
            .filter { it.username?.trim() == normalized }

        return matches.singleOrNull()
    }

    fun findUniqueByEmail(email: String): LegacyUserRecord? {
        val normalized = email.trim()
        if (normalized.isBlank()) {
            return null
        }

        val matches = usersByTenant.values
            .flatMap { it.values }
            .filter { it.email?.trim()?.equals(normalized, ignoreCase = true) == true }

        return matches.singleOrNull()
    }

    private fun save(record: LegacyUserRecord) {
        val tenantId = record.tenantId?.trim().takeIf { !it.isNullOrBlank() }
            ?: throw IllegalArgumentException("legacy user record must have tenant_id")
        val legacyUserId = record.legacyUserId.trim()
        require(legacyUserId.isNotBlank()) { "legacy user record must have legacyUserId" }
        usersByTenant.computeIfAbsent(tenantId) { ConcurrentHashMap() }[legacyUserId] = record.copy(
            tenantId = tenantId,
            legacyUserId = legacyUserId
        )
    }
}
