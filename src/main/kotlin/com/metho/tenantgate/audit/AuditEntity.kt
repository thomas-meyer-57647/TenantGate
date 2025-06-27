package com.metho.tenantgate.audit

import java.time.Instant

data class AuditEntity(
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
) {
    fun toResponse(): AuditEventResponse {
        return AuditEventResponse(
            id = id,
            revision = revision,
            timestamp = timestamp,
            eventType = eventType,
            source = source,
            tenantId = tenantId,
            actorType = actorType,
            actorId = actorId,
            clientId = clientId,
            targetType = targetType,
            targetId = targetId,
            details = details
        )
    }
}
