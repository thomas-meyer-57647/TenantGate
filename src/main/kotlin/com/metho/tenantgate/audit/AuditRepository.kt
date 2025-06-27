package com.metho.tenantgate.audit

import org.springframework.stereotype.Repository
import java.time.Instant
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

@Repository
class AuditRepository {

    private val sequence = AtomicLong(0)
    private val revision = AtomicLong(0)
    private val events = ConcurrentHashMap<Long, AuditEntity>()

    init {
        append(
            tenantId = "tenant-alpha",
            timestamp = Instant.parse("2026-04-07T00:00:00Z"),
            eventType = "LOGIN_SUCCESS",
            source = "keycloak",
            actorType = "user",
            actorId = "demo-admin",
            clientId = "tenantgate-frontend",
            targetType = "realm",
            targetId = "tenantgate",
            details = mapOf("risk_level" to "low", "department" to "platform")
        )
        append(
            tenantId = "tenant-beta",
            timestamp = Instant.parse("2026-04-07T00:05:00Z"),
            eventType = "ROLE_CHANGED",
            source = "admin-console",
            actorType = "user",
            actorId = "demo-admin",
            clientId = "tenantgate-frontend",
            targetType = "user",
            targetId = "demo-viewer",
            details = mapOf("role" to "viewer")
        )
    }

    fun listByTenant(tenantId: String, eventType: String? = null): List<AuditEntity> {
        return events.values
            .filter { it.tenantId == tenantId }
            .filter { eventType.isNullOrBlank() || it.eventType == eventType }
            .sortedWith(compareByDescending<AuditEntity> { it.timestamp }.thenByDescending { it.id })
    }

    fun findByTenantAndId(tenantId: String, id: Long): AuditEntity? {
        return events[id]?.takeIf { it.tenantId == tenantId }
    }

    fun append(
        tenantId: String,
        timestamp: Instant,
        eventType: String,
        source: String,
        actorType: String,
        actorId: String,
        clientId: String?,
        targetType: String?,
        targetId: String?,
        details: Map<String, String?>
    ): AuditEntity {
        val nextRevision = revision.incrementAndGet()
        val event = AuditEntity(
            id = sequence.incrementAndGet(),
            revision = nextRevision,
            timestamp = timestamp,
            eventType = eventType,
            source = source,
            tenantId = tenantId,
            actorType = actorType,
            actorId = actorId,
            clientId = clientId,
            targetType = targetType,
            targetId = targetId,
            details = details.toMap()
        )
        events[event.id] = event
        return event
    }
}
