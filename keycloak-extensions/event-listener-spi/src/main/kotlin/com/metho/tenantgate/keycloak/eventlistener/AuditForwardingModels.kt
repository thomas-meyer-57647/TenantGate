package com.metho.tenantgate.keycloak.eventlistener

import java.time.Instant

data class AuditForwardingConfig(
    val auditServiceBaseUrl: String,
    val tokenEndpointUrl: String,
    val clientId: String,
    val clientSecret: String,
    val requestTimeoutMillis: Long
) {
    val forwardingEnabled: Boolean = auditServiceBaseUrl.isNotBlank() &&
        tokenEndpointUrl.isNotBlank() &&
        clientId.isNotBlank() &&
        clientSecret.isNotBlank()
}

data class ForwardedAuditEvent(
    val timestamp: Instant,
    val eventType: String,
    val source: String,
    val tenantId: String,
    val actorType: String,
    val actorId: String,
    val clientId: String? = null,
    val targetType: String? = null,
    val targetId: String? = null,
    val details: Map<String, String?> = emptyMap()
)

data class EventTarget(
    val targetType: String?,
    val targetId: String?
)

interface TenantContextResolver {
    fun resolveTenantId(event: org.keycloak.events.Event): String?
    fun resolveTenantId(event: org.keycloak.events.admin.AdminEvent, target: EventTarget): String?
    fun resolveActorId(event: org.keycloak.events.Event): String
    fun resolveActorId(event: org.keycloak.events.admin.AdminEvent): String
    fun resolveActorType(event: org.keycloak.events.Event): String
    fun resolveActorType(event: org.keycloak.events.admin.AdminEvent): String
    fun resolveTarget(event: org.keycloak.events.admin.AdminEvent): EventTarget
}
