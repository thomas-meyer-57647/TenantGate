package com.metho.tenantgate.migration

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
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

class HttpLegacyUserSourceTest {

    private lateinit var server: HttpServer
    private var port: Int = -1

    @BeforeEach
    fun setUp() {
        server = HttpServer.create(InetSocketAddress(0), 0)
        server.executor = Executors.newSingleThreadExecutor()
        server.createContext("/realms/tenantgate/protocol/openid-connect/token") { exchange ->
            val response = """{"access_token":"test-token"}"""
            exchange.sendResponseHeaders(200, response.toByteArray().size.toLong())
            exchange.responseBody.use { it.write(response.toByteArray()) }
        }
        server.createContext("/api/internal/legacy-users/by-tenant/tenant-alpha") { exchange ->
            val auth = exchange.requestHeaders.getFirst("Authorization")
            if (auth != "Bearer test-token") {
                exchange.sendResponseHeaders(401, -1)
                return@createContext
            }
            val response = """
                [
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
                ]
            """.trimIndent()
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
    fun `http source loads tenant scoped users`() {
        val source = HttpLegacyUserSource(
            baseUrl = "http://localhost:$port",
            tokenUrl = "http://localhost:$port/realms/tenantgate/protocol/openid-connect/token",
            clientId = "tenantgate-legacy-user-reader",
            clientSecret = "tenantgate-legacy-reader-secret",
            timeoutMs = 2000
        )

        val users = source.listByTenant("tenant-alpha")

        assertEquals(1, users.size)
        assertNotNull(users.first().username)
        assertEquals("tenant-alpha", users.first().tenantId)
    }
}
