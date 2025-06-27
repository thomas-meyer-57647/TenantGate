package com.metho.tenantgate.keycloak.eventlistener

import org.junit.jupiter.api.Test
import org.keycloak.events.Event
import org.keycloak.events.EventType
import org.keycloak.events.admin.AdminEvent
import org.keycloak.events.admin.AuthDetails
import org.keycloak.events.admin.OperationType
import org.keycloak.events.admin.ResourceType
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class KeycloakAuditEventMapperTest {

    private val mapper = KeycloakAuditEventMapper(
        tenantContextResolver = object : TenantContextResolver {
            override fun resolveTenantId(event: Event): String? = "tenant-alpha"
            override fun resolveTenantId(event: AdminEvent, target: EventTarget): String? = "tenant-alpha"
            override fun resolveActorId(event: Event): String = event.userId ?: "unknown"
            override fun resolveActorId(event: AdminEvent): String = event.authDetails?.userId ?: "unknown"
            override fun resolveActorType(event: Event): String = "user"
            override fun resolveActorType(event: AdminEvent): String = "user"
            override fun resolveTarget(event: AdminEvent): EventTarget = EventTarget("role-mapping", "demo-viewer")
        }
    )

    @Test
    fun `login event maps to login success payload`() {
        val event = Event().apply {
            type = EventType.LOGIN
            realmId = "tenantgate"
            clientId = "tenantgate-frontend"
            userId = "demo-admin"
            time = 1_000L
            ipAddress = "127.0.0.1"
            details = mapOf("username" to "demo-admin", "code_id" to "sensitive")
        }

        val payload = mapper.map(event)

        assertNotNull(payload)
        assertEquals("LOGIN_SUCCESS", payload.eventType)
        assertEquals("tenant-alpha", payload.tenantId)
        assertEquals("user", payload.actorType)
        assertEquals("demo-admin", payload.actorId)
        assertEquals("tenantgate-frontend", payload.clientId)
        assertEquals("127.0.0.1", payload.details["ip_address"])
        assertEquals("user", payload.details["login_type"])
    }

    @Test
    fun `admin role mapping event maps to role changed payload`() {
        val adminEvent = AdminEvent().apply {
            time = 2_000L
            realmId = "tenantgate"
            operationType = OperationType.UPDATE
            resourceType = ResourceType.REALM_ROLE_MAPPING
            resourcePath = "users/demo-viewer/role-mappings/realm"
            authDetails = AuthDetails().apply {
                userId = "demo-admin"
                clientId = "tenantgate-admin"
                ipAddress = "127.0.0.1"
            }
            representation = """{"attributes":{"tenant_id":["tenant-alpha"]}}"""
        }

        val payload = mapper.map(adminEvent, includeRepresentation = false)

        assertNotNull(payload)
        assertEquals("ROLE_CHANGED", payload.eventType)
        assertEquals("tenant-alpha", payload.tenantId)
        assertEquals("demo-admin", payload.actorId)
        assertEquals("role-mapping", payload.targetType)
        assertEquals("demo-viewer", payload.targetId)
        assertEquals("UPDATE", payload.details["operationType"])
        assertEquals("REALM_ROLE_MAPPING", payload.details["resourceType"])
    }
}
