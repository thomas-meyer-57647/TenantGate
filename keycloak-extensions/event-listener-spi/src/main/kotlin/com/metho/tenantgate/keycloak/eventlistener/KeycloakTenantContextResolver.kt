package com.metho.tenantgate.keycloak.eventlistener

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import org.keycloak.events.Event
import org.keycloak.events.EventType
import org.keycloak.events.admin.AdminEvent
import org.keycloak.models.KeycloakSession
import org.keycloak.models.RealmModel

class KeycloakTenantContextResolver(
    private val session: KeycloakSession,
    private val objectMapper: ObjectMapper
) : TenantContextResolver {

    override fun resolveTenantId(event: Event): String? {
        val realm = realm(event.realmId)
        return tenantFromUser(realm, event.userId, event.details["username"])
    }

    override fun resolveTenantId(event: AdminEvent, target: EventTarget): String? {
        val realm = realm(event.realmId)

        tenantFromRepresentation(event.representation)?.let { return it }
        tenantFromTargetPath(realm, event.resourcePath, target)?.let { return it }
        tenantFromUser(realm, event.authDetails?.userId, null)?.let { return it }

        return null
    }

    override fun resolveActorId(event: Event): String {
        return event.userId?.takeIf { it.isNotBlank() }
            ?: event.details["username"]?.takeIf { it.isNotBlank() }
            ?: event.clientId?.takeIf { it.isNotBlank() }
            ?: "unknown"
    }

    override fun resolveActorId(event: AdminEvent): String {
        return event.authDetails?.userId?.takeIf { it.isNotBlank() }
            ?: event.authDetails?.clientId?.takeIf { it.isNotBlank() }
            ?: "unknown"
    }

    override fun resolveActorType(event: Event): String {
        return when (event.type) {
            EventType.CLIENT_LOGIN, EventType.CLIENT_LOGIN_ERROR -> "client"
            else -> "user"
        }
    }

    override fun resolveActorType(event: AdminEvent): String {
        return if (event.authDetails?.userId.isNullOrBlank()) "client" else "user"
    }

    override fun resolveTarget(event: AdminEvent): EventTarget {
        val resourceType = event.resourceTypeAsString?.takeIf { it.isNotBlank() }
            ?: event.resourceType?.name?.lowercase()
        val resourcePath = event.resourcePath?.takeIf { it.isNotBlank() }

        return EventTarget(
            targetType = when {
                resourcePath?.contains("role-mappings", ignoreCase = true) == true -> "role-mapping"
                resourceType?.contains("role", ignoreCase = true) == true -> "role"
                resourceType?.contains("client", ignoreCase = true) == true -> "client"
                resourceType?.contains("user", ignoreCase = true) == true -> "user"
                else -> resourceType
            },
            targetId = extractTargetId(resourcePath)
        )
    }

    private fun realm(realmId: String?): RealmModel? {
        return realmId?.let { session.realms().getRealm(it) }
    }

    private fun tenantFromUser(realm: RealmModel?, userId: String?, username: String?): String? {
        if (realm == null) {
            return null
        }

        val user = when {
            !userId.isNullOrBlank() -> session.users().getUserById(realm, userId)
            !username.isNullOrBlank() -> session.users().getUserByUsername(realm, username)
            else -> null
        } ?: return null

        return user.getFirstAttribute("tenant_id")?.trim()?.takeIf { it.isNotBlank() }
    }

    private fun tenantFromTargetPath(realm: RealmModel?, resourcePath: String?, target: EventTarget): String? {
        if (realm == null || resourcePath.isNullOrBlank()) {
            return null
        }

        val segments = resourcePath.split('/').filter { it.isNotBlank() }
        val targetUserId = when {
            segments.size >= 2 && segments[0] == "users" -> segments[1]
            target.targetType == "user" -> target.targetId
            else -> null
        }

        if (!targetUserId.isNullOrBlank()) {
            tenantFromUser(realm, targetUserId, null)?.let { return it }
        }

        if (segments.size >= 2 && segments[0] == "clients") {
            val client = session.clients().getClientByClientId(realm, segments[1]) ?: return null
            return client.getAttribute("tenant_id")?.trim()?.takeIf { it.isNotBlank() }
        }

        return null
    }

    private fun tenantFromRepresentation(representation: String?): String? {
        if (representation.isNullOrBlank()) {
            return null
        }

        val root: JsonNode = try {
            objectMapper.readTree(representation)
        } catch (_: Exception) {
            return null
        }

        val tenantNodes = root.path("attributes").path("tenant_id")
        return when {
            tenantNodes.isTextual -> tenantNodes.asText().trim().takeIf { it.isNotBlank() }
            tenantNodes.isArray && tenantNodes.size() > 0 -> tenantNodes[0].asText().trim().takeIf { it.isNotBlank() }
            else -> null
        }
    }

    private fun extractTargetId(resourcePath: String?): String? {
        if (resourcePath.isNullOrBlank()) {
            return null
        }

        val segments = resourcePath.split('/').filter { it.isNotBlank() }
        return when {
            segments.size >= 2 && segments[0] == "users" -> segments[1]
            segments.size >= 2 && segments[0] == "clients" -> segments[1]
            segments.isNotEmpty() -> segments.last()
            else -> null
        }
    }
}
