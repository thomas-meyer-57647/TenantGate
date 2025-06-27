package com.metho.tenantgate.audit

import java.time.Instant

data class AuditEventResponse(
    val id: Long,
    val revision: Long,
    val timestamp: Instant,
    val eventType: String,
    val source: String,
    val tenantId: String,
    val actorType: String,
    val actorId: String,
    val clientId: String?,
    val targetType: String?,
    val targetId: String?,
    val details: Map<String, String?>
)

data class AuditIngestRequest(
    val timestamp: Instant? = null,
    val eventType: String,
    val source: String,
    val actorType: String,
    val actorId: String,
    val clientId: String? = null,
    val targetType: String? = null,
    val targetId: String? = null,
    val details: Map<String, String?> = emptyMap()
)

data class InternalAuditIngestRequest(
    val tenantId: String,
    val timestamp: Instant? = null,
    val eventType: String,
    val source: String,
    val actorType: String,
    val actorId: String,
    val clientId: String? = null,
    val targetType: String? = null,
    val targetId: String? = null,
    val details: Map<String, String?> = emptyMap()
)

data class AuditQueryResponse(
    val items: List<AuditEventResponse>
)
