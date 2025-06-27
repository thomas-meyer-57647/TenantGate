package com.metho.tenantgate.api

data class TenantProfileResponse(
    val subject: String,
    val username: String?,
    val tenantId: String,
    val roles: Set<String>,
    val permissions: Set<String>,
    val department: String?,
    val riskLevel: String?
)
