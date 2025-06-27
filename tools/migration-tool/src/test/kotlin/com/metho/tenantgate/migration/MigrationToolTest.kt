package com.metho.tenantgate.migration

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MigrationToolTest {

    @Test
    fun `dry run reports counts and steps`() {
        val report = MigrationTool(MockLegacyUserSource()).run(listOf("tenant-alpha"), dryRun = true)

        assertEquals(true, report.dryRun)
        assertEquals(3, report.processed)
        assertEquals(2, report.ready)
        assertEquals(1, report.manualReviewRequired)
        assertTrue(report.steps.any { it.legacyUserId == "legacy-alpha-admin" && it.migrationStatus == MigrationStatus.READY })
        assertTrue(report.steps.any { it.legacyUserId == "legacy-alpha-unknown" && it.migrationStatus == MigrationStatus.MANUAL_REVIEW_REQUIRED })
    }
}
