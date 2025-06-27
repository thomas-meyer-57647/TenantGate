package com.metho.tenantgate.migration

class MigrationTool(
    private val source: LegacyUserSource,
    private val mapper: MigrationMapper = MigrationMapper(),
    private val logger: MigrationLogger = ConsoleMigrationLogger()
) {

    fun run(tenants: List<String>, dryRun: Boolean = true): MigrationReport {
        val steps = mutableListOf<MigrationStep>()
        tenants.forEach { tenantId ->
            logger.info("reading legacy users for tenant=$tenantId")
            source.listByTenant(tenantId).forEach { record ->
                val result = mapper.map(record)
                logger.info(
                    "mapped legacyUserId=${record.legacyUserId} tenantId=${result.target.tenantId} " +
                        "status=${result.status} roles=${result.target.roles.joinToString(",")} permissions=${result.target.permissions.joinToString(",")}"
                )
                if (!dryRun) {
                    logger.warn("apply mode is not implemented; dry-run is the default and only safe behavior in phase 1")
                }
                steps += MigrationStep(
                    tenantId = result.target.tenantId,
                    legacyUserId = result.source.legacyUserId,
                    username = result.target.username,
                    sourceSystem = result.source.sourceSystem,
                    migrationStatus = result.status,
                    unmappedLegacyRoles = result.unmappedRoles,
                    targetRoles = result.target.roles.sorted(),
                    permissions = result.target.permissions.sorted()
                )
            }
        }

        return MigrationReport(
            dryRun = dryRun,
            processed = steps.size,
            ready = steps.count { it.migrationStatus == MigrationStatus.READY },
            manualReviewRequired = steps.count { it.migrationStatus == MigrationStatus.MANUAL_REVIEW_REQUIRED },
            steps = steps
        )
    }
}

interface MigrationLogger {
    fun info(message: String)
    fun warn(message: String)
}

class ConsoleMigrationLogger : MigrationLogger {
    override fun info(message: String) {
        println("[INFO] $message")
    }

    override fun warn(message: String) {
        println("[WARN] $message")
    }
}
