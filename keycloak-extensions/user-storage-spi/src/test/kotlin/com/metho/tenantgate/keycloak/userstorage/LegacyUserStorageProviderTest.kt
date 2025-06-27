package com.metho.tenantgate.keycloak.userstorage

import com.sun.net.httpserver.HttpServer
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.net.InetSocketAddress
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.util.concurrent.Executors
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

class LegacyUserStorageProviderTest {

    private lateinit var server: HttpServer
    private var port: Int = -1

    @BeforeEach
    fun setUp() {
        server = HttpServer.create(InetSocketAddress(0), 0)
        server.executor = Executors.newSingleThreadExecutor()
        server.createContext("/realms/tenantgate/protocol/openid-connect/token") { exchange ->
            val response = """{"access_token":"test-token","expires_in":300}"""
            exchange.responseHeaders.add("Content-Type", "application/json")
            exchange.sendResponseHeaders(200, response.toByteArray().size.toLong())
            exchange.responseBody.use { it.write(response.toByteArray()) }
        }
        server.createContext("/api/internal/legacy-users/by-username/alpha.admin") { exchange ->
            val response = """
                {
                  "legacyUserId":"legacy-alpha-admin",
                  "tenantId":"tenant-alpha",
                  "sourceSystem":"legacy-ldap",
                  "username":"alpha.admin",
                  "email":"alpha.admin@example.com",
                  "displayName":"Alpha Admin",
                  "department":"platform",
                  "riskLevel":"low",
                  "legacyRoles":["LEGACY_ADMIN"],
                  "legacyPermissions":["legacy:export"],
                  "status":"ACTIVE"
                }
            """.trimIndent()
            exchange.responseHeaders.add("Content-Type", "application/json")
            if (exchange.requestHeaders.getFirst("Authorization") == "Bearer test-token") {
                exchange.sendResponseHeaders(200, response.toByteArray().size.toLong())
                exchange.responseBody.use { it.write(response.toByteArray()) }
            } else {
                exchange.sendResponseHeaders(401, -1)
            }
        }
        server.createContext("/api/internal/legacy-users/by-email/alpha.admin%40example.com") { exchange ->
            val response = """{"legacyUserId":"legacy-alpha-admin","tenantId":"tenant-alpha","sourceSystem":"legacy-ldap","username":"alpha.admin","email":"alpha.admin@example.com","displayName":"Alpha Admin","department":"platform","riskLevel":"low","legacyRoles":["LEGACY_ADMIN"],"legacyPermissions":["legacy:export"],"status":"ACTIVE"}"""
            exchange.responseHeaders.add("Content-Type", "application/json")
            exchange.sendResponseHeaders(200, response.toByteArray().size.toLong())
            exchange.responseBody.use { it.write(response.toByteArray()) }
        }
        server.createContext("/api/internal/legacy-users/tenant-alpha/legacy-alpha-admin") { exchange ->
            val response = """{"legacyUserId":"legacy-alpha-admin","tenantId":"tenant-alpha","sourceSystem":"legacy-ldap","username":"alpha.admin","email":"alpha.admin@example.com","displayName":"Alpha Admin","department":"platform","riskLevel":"low","legacyRoles":["LEGACY_ADMIN"],"legacyPermissions":["legacy:export"],"status":"ACTIVE"}"""
            exchange.responseHeaders.add("Content-Type", "application/json")
            exchange.sendResponseHeaders(200, response.toByteArray().size.toLong())
            exchange.responseBody.use { it.write(response.toByteArray()) }
        }
        server.start()
        port = server.address.port
    }

    @AfterEach
    fun tearDown() {
        server.stop(0)
    }

    @Test
    fun `mock source exposes legacy users and mappings`() {
        val source = MockLegacyUserSource()
        val record = source.findByUsername("alpha.admin")

        assertNotNull(record)
        assertEquals("tenant-alpha", record.tenantId)
        assertContains(record.legacyRoles, "LEGACY_ADMIN")
    }

    @Test
    fun `http source reads legacy user through backend endpoint`() {
        val source = HttpLegacyUserSource(
            baseUrl = "http://localhost:$port",
            tokenUrl = "http://localhost:$port/realms/tenantgate/protocol/openid-connect/token",
            clientId = "tenantgate-legacy-user-reader",
            clientSecret = "tenantgate-legacy-reader-secret",
            timeoutMs = 2000
        )

        val record = source.findByUsername("alpha.admin")

        assertNotNull(record)
        assertEquals("tenant-alpha", record.tenantId)
        assertEquals("legacy-alpha-admin", record.legacyUserId)
    }

    @Test
    fun `mapper prepares tenant and role attributes`() {
        val mapper = LegacyUserAttributeMapper()
        val attributes = mapper.map(
            LegacyUserRecord(
                legacyUserId = "legacy-alpha-admin",
                tenantId = "tenant-alpha",
                sourceSystem = "legacy-ldap",
                username = "alpha.admin",
                email = "alpha.admin@example.com",
                displayName = "Alpha Admin",
                department = "platform",
                riskLevel = "low",
                legacyRoles = setOf("LEGACY_ADMIN"),
                legacyPermissions = setOf("legacy:export")
            )
        )

        assertEquals("tenant-alpha", attributes.tenantId)
        assertContains(attributes.legacyRoles, "LEGACY_ADMIN")
        assertContains(attributes.permissions, "tenant:write")
        assertEquals("READY", attributes.migrationStatus)
    }

    @Test
    fun `identity parsing is reversible`() {
        val identity = LegacyUserIdentity("tenant-alpha", "legacy-alpha-admin")
        val parsed = LegacyUserIdentity.parse(identity.externalId())

        assertNotNull(parsed)
        assertEquals(identity, parsed)
        assertNull(LegacyUserIdentity.parse("broken"))
    }
}
