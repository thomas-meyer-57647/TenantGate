package com.metho.tenantgate.legacyuser

import org.springframework.stereotype.Service

@Service
class LegacyUserMapper {

    fun map(record: LegacyUserRecord): LegacyUserTarget {
        val tenantId = required(record.tenantId, "tenant_id")
        val username = required(record.username, "username")
        val sourceRoles = record.legacyRoles
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .toSet()
        val resolution = resolve(sourceRoles, record.legacyPermissions)
        val department = normalize(record.department, fallback = "unknown")
        val riskLevel = normalize(record.riskLevel, fallback = "medium")

        return LegacyUserTarget(
            tenantId = tenantId,
            username = username,
            email = record.email?.trim()?.takeIf { it.isNotBlank() },
            displayName = record.displayName?.trim()?.takeIf { it.isNotBlank() },
            department = department,
            riskLevel = riskLevel,
            roles = resolution.targetRoles,
            permissions = resolution.permissions,
            migrationStatus = if (resolution.requiresManualReview) {
                LegacyMigrationStatus.MANUAL_REVIEW_REQUIRED
            } else {
                LegacyMigrationStatus.READY
            }
        )
    }

    fun preview(record: LegacyUserRecord): LegacyUserMappingResponse {
        val resolution = resolve(
            record.legacyRoles
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .toSet(),
            record.legacyPermissions
        )
        val target = map(record)
        return LegacyUserMappingResponse(
            source = record.asSourceResponse(),
            target = target.asTargetResponse(),
            roleMappings = resolution.mappings.map {
                LegacyRoleMappingResponse(
                    legacyRole = it.legacyRole,
                    targetRoles = it.targetRoles.sorted(),
                    permissions = it.permissions.sorted(),
                    requiresManualReview = it.requiresManualReview
                )
            },
            unmappedLegacyRoles = resolution.unmappedRoles.sorted()
        )
    }

    fun supportedMappings(): List<LegacyRoleMapping> {
        return LegacyRoleCatalog.all()
    }

    private fun resolve(
        legacyRoles: Set<String>,
        legacyPermissions: Set<String>
    ): LegacyRoleResolution {
        val roleMappings = mutableListOf<LegacyRoleMapping>()
        val targetRoles = linkedSetOf<String>()
        val permissions = linkedSetOf<String>()
        val unmappedRoles = linkedSetOf<String>()

        legacyRoles.sorted().forEach { legacyRole ->
            val mapping = LegacyRoleCatalog.resolve(legacyRole)
            if (mapping == null) {
                unmappedRoles += legacyRole
            } else {
                roleMappings += mapping
                targetRoles += mapping.targetRoles
                permissions += mapping.permissions
            }
        }

        permissions += legacyPermissions
            .map { it.trim() }
            .filter { it.isNotBlank() }

        return LegacyRoleResolution(
            mappings = roleMappings,
            targetRoles = targetRoles,
            permissions = permissions,
            unmappedRoles = unmappedRoles,
            requiresManualReview = unmappedRoles.isNotEmpty()
        )
    }

    private fun required(value: String?, fieldName: String): String {
        return value?.trim()?.takeIf { it.isNotBlank() }
            ?: throw LegacyUserDataIncompleteException("$fieldName is required")
    }

    private fun normalize(value: String?, fallback: String): String {
        return value?.trim()?.takeIf { it.isNotBlank() } ?: fallback
    }

    fun toSourceResponse(record: LegacyUserRecord): LegacyUserResponse {
        return record.asSourceResponse()
    }

    fun toTargetResponse(target: LegacyUserTarget): LegacyUserTargetResponse {
        return target.asTargetResponse()
    }

    private fun LegacyUserRecord.asSourceResponse(): LegacyUserResponse {
        return LegacyUserResponse(
            legacyUserId = legacyUserId,
            tenantId = required(tenantId, "tenant_id"),
            sourceSystem = required(sourceSystem, "sourceSystem"),
            username = required(username, "username"),
            email = email?.trim()?.takeIf { it.isNotBlank() },
            displayName = displayName?.trim()?.takeIf { it.isNotBlank() },
            department = department?.trim()?.takeIf { it.isNotBlank() },
            riskLevel = riskLevel?.trim()?.takeIf { it.isNotBlank() },
            legacyRoles = legacyRoles.map { it.trim() }.filter { it.isNotBlank() }.sorted(),
            legacyPermissions = legacyPermissions.map { it.trim() }.filter { it.isNotBlank() }.sorted(),
            status = status.trim().ifBlank { "ACTIVE" }
        )
    }

    private fun LegacyUserTarget.asTargetResponse(): LegacyUserTargetResponse {
        return LegacyUserTargetResponse(
            tenantId = tenantId,
            username = username,
            email = email,
            displayName = displayName,
            department = department,
            riskLevel = riskLevel,
            roles = roles.sorted(),
            permissions = permissions.sorted(),
            migrationStatus = migrationStatus
        )
    }
}
