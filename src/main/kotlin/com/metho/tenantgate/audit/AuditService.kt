package com.metho.tenantgate.audit

import com.metho.tenantgate.security.TenantAccessGuard
import org.springframework.security.access.AccessDeniedException
import org.springframework.security.core.Authentication
import org.springframework.stereotype.Service
import java.time.Instant

@Service
class AuditService(
    private val repository: AuditRepository,
    private val tenantAccessGuard: TenantAccessGuard
) {

    fun list(authentication: Authentication, eventType: String? = null): List<AuditEventResponse> {
        val tenantId = tenantId(authentication)
        requireReadAccess(authentication)
        return repository.listByTenant(tenantId, eventType).map { it.toResponse() }
    }

    fun get(authentication: Authentication, eventId: Long): AuditEventResponse {
        val tenantId = tenantId(authentication)
        requireReadAccess(authentication)
        return repository.findByTenantAndId(tenantId, eventId)?.toResponse()
            ?: throw AuditNotFoundException(eventId)
    }

    fun ingest(authentication: Authentication, request: AuditIngestRequest): AuditEventResponse {
        val tenantId = tenantId(authentication)
        requireWriteAccess(authentication)
        validate(request)
        return append(
            tenantId = tenantId,
            timestamp = request.timestamp,
            eventType = request.eventType,
            source = request.source,
            actorType = request.actorType,
            actorId = request.actorId,
            clientId = request.clientId,
            targetType = request.targetType,
            targetId = request.targetId,
            details = request.details
        )
    }

    fun ingestInternal(request: InternalAuditIngestRequest): AuditEventResponse {
        validate(request)
        return append(
            tenantId = request.tenantId,
            timestamp = request.timestamp,
            eventType = request.eventType,
            source = request.source,
            actorType = request.actorType,
            actorId = request.actorId,
            clientId = request.clientId,
            targetType = request.targetType,
            targetId = request.targetId,
            details = request.details
        )
    }

    private fun tenantId(authentication: Authentication): String {
        return tenantAccessGuard.tenantId(authentication)
            ?: throw AccessDeniedException("tenant_id is required for audit access")
    }

    private fun requireReadAccess(authentication: Authentication) {
        if (!tenantAccessGuard.hasAuditRead(authentication)) {
            throw AccessDeniedException("audit read access required")
        }
    }

    private fun requireWriteAccess(authentication: Authentication) {
        if (!tenantAccessGuard.hasAuditWrite(authentication)) {
            throw AccessDeniedException("audit write access required")
        }
    }

    private fun validate(request: AuditIngestRequest) {
        if (request.eventType.isBlank() || request.source.isBlank() || request.actorType.isBlank() || request.actorId.isBlank()) {
            throw IllegalArgumentException("required audit fields are missing")
        }
    }

    private fun validate(request: InternalAuditIngestRequest) {
        if (request.tenantId.isBlank() || request.eventType.isBlank() || request.source.isBlank() || request.actorType.isBlank() || request.actorId.isBlank()) {
            throw IllegalArgumentException("required audit fields are missing")
        }
    }

    private fun append(
        tenantId: String,
        timestamp: Instant?,
        eventType: String,
        source: String,
        actorType: String,
        actorId: String,
        clientId: String?,
        targetType: String?,
        targetId: String?,
        details: Map<String, String?>
    ): AuditEventResponse {
        return repository.append(
            tenantId = tenantId.trim(),
            timestamp = timestamp ?: Instant.now(),
            eventType = eventType.trim(),
            source = source.trim(),
            actorType = actorType.trim(),
            actorId = actorId.trim(),
            clientId = clientId?.trim()?.takeIf { it.isNotBlank() },
            targetType = targetType?.trim()?.takeIf { it.isNotBlank() },
            targetId = targetId?.trim()?.takeIf { it.isNotBlank() },
            details = details
                .mapKeys { it.key.trim() }
                .filterKeys { it.isNotBlank() }
                .mapValues { it.value?.trim() }
        ).toResponse()
    }
}
