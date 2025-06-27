package com.metho.tenantgate.migration

class MigrationMapper {

    fun map(record: LegacyUserRecord): MigrationStepResult {
        val tenantId = required(record.tenantId, "tenant_id")
        val username = required(record.username, "username")

        val sourceRoles = record.legacyRoles.map { it.trim() }.filter { it.isNotBlank() }.toSet()
        val mappedRoles = linkedSetOf<String>()
        val permissions = linkedSetOf<String>()
        val unmappedRoles = linkedSetOf<String>()
        val mappings = mutableListOf<RoleMapping>()

        sourceRoles.sorted().forEach { legacyRole ->
            val mapping = LegacyRoleCatalog.resolve(legacyRole)
            if (mapping == null) {
                unmappedRoles += legacyRole
            } else {
                mappings += mapping
                mappedRoles += mapping.targetRoles
                permissions += mapping.permissions
            }
        }

        permissions += record.legacyPermissions.map { it.trim() }.filter { it.isNotBlank() }

        val status = if (unmappedRoles.isNotEmpty()) MigrationStatus.MANUAL_REVIEW_REQUIRED else MigrationStatus.READY
        val target = TargetUserDraft(
            tenantId = tenantId,
            username = username,
            email = record.email?.trim()?.takeIf { it.isNotBlank() },
            displayName = record.displayName?.trim()?.takeIf { it.isNotBlank() },
            department = record.department?.trim()?.takeIf { it.isNotBlank() } ?: "unknown",
            riskLevel = record.riskLevel?.trim()?.takeIf { it.isNotBlank() } ?: "medium",
            roles = mappedRoles,
            permissions = permissions,
            migrationStatus = status
        )

        return MigrationStepResult(
            source = record,
            target = target,
            mappings = mappings,
            unmappedRoles = unmappedRoles.toList(),
            status = status
        )
    }

    private fun required(value: String?, fieldName: String): String {
        return value?.trim()?.takeIf { it.isNotBlank() } ?: throw IllegalArgumentException("$fieldName is required")
    }
}

data class MigrationStepResult(
    val source: LegacyUserRecord,
    val target: TargetUserDraft,
    val mappings: List<RoleMapping>,
    val unmappedRoles: List<String>,
    val status: MigrationStatus
)

