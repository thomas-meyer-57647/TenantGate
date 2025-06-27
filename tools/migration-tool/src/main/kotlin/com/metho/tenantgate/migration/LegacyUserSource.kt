package com.metho.tenantgate.migration

interface LegacyUserSource {
    fun listByTenant(tenantId: String): List<LegacyUserRecord>
}

