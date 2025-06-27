package com.metho.tenantgate.keycloak.eventlistener

import org.keycloak.events.Event
import org.keycloak.events.EventType
import org.keycloak.events.admin.AdminEvent
import org.keycloak.events.admin.ResourceType
import java.time.Instant

class KeycloakAuditEventMapper(
    private val tenantContextResolver: TenantContextResolver
) {

    fun map(event: Event): ForwardedAuditEvent? {
        val tenantId = tenantContextResolver.resolveTenantId(event) ?: return null
        val eventType = when (event.type) {
            EventType.LOGIN -> "LOGIN_SUCCESS"
            EventType.LOGIN_ERROR -> "LOGIN_ERROR"
            EventType.CLIENT_LOGIN -> "LOGIN_SUCCESS"
            EventType.CLIENT_LOGIN_ERROR -> "LOGIN_ERROR"
            else -> return null
        }

        val details = linkedMapOf<String, String?>()
        event.error?.takeIf { it.isNotBlank() }?.let { details["error"] = it }
        event.ipAddress?.takeIf { it.isNotBlank() }?.let { details["ip_address"] = it }
        details["login_type"] = if (event.type == EventType.CLIENT_LOGIN || event.type == EventType.CLIENT_LOGIN_ERROR) {
            "client"
        } else {
            "user"
        }

        return ForwardedAuditEvent(
            timestamp = Instant.ofEpochMilli(event.time),
            eventType = eventType,
            source = SOURCE,
            tenantId = tenantId,
            actorType = tenantContextResolver.resolveActorType(event),
            actorId = tenantContextResolver.resolveActorId(event),
            clientId = event.clientId?.takeIf { it.isNotBlank() },
            targetType = "realm",
            targetId = event.realmId?.takeIf { it.isNotBlank() },
            details = details.filterValues { it != null }.mapValues { it.value }
        )
    }

    fun map(event: AdminEvent, includeRepresentation: Boolean): ForwardedAuditEvent? {
        val target = tenantContextResolver.resolveTarget(event)
        val tenantId = tenantContextResolver.resolveTenantId(event, target) ?: return null
        val eventType = if (isRoleRelated(event.resourceType, event.resourcePath)) "ROLE_CHANGED" else "ADMIN_CHANGE"

        val details = linkedMapOf<String, String?>()
        details["operationType"] = event.operationType?.name
        details["resourceType"] = event.resourceTypeAsString?.takeIf { it.isNotBlank() }
            ?: event.resourceType?.name
        details["resourcePath"] = event.resourcePath
        details["includeRepresentation"] = includeRepresentation.toString()
        event.error?.takeIf { it.isNotBlank() }?.let { details["error"] = it }
        event.authDetails?.ipAddress?.takeIf { it.isNotBlank() }?.let { details["ip_address"] = it }

        return ForwardedAuditEvent(
            timestamp = Instant.ofEpochMilli(event.time),
            eventType = eventType,
            source = SOURCE,
            tenantId = tenantId,
            actorType = tenantContextResolver.resolveActorType(event),
            actorId = tenantContextResolver.resolveActorId(event),
            clientId = event.authDetails?.clientId?.takeIf { it.isNotBlank() },
            targetType = target.targetType,
            targetId = target.targetId,
            details = details.filterValues { it != null }.mapValues { it.value }
        )
    }

    private fun isRoleRelated(resourceType: ResourceType?, resourcePath: String?): Boolean {
        if (resourcePath?.contains("role-mappings", ignoreCase = true) == true) {
            return true
        }

        return when (resourceType) {
            ResourceType.REALM_ROLE,
            ResourceType.REALM_ROLE_MAPPING,
            ResourceType.REALM_SCOPE_MAPPING,
            ResourceType.CLIENT_ROLE,
            ResourceType.CLIENT_ROLE_MAPPING,
            ResourceType.CLIENT_SCOPE,
            ResourceType.CLIENT_SCOPE_MAPPING,
            ResourceType.CLIENT_SCOPE_CLIENT_MAPPING -> true

            else -> false
        }
    }

    companion object {
        const val SOURCE = "keycloak-event-listener-spi"
    }
}
