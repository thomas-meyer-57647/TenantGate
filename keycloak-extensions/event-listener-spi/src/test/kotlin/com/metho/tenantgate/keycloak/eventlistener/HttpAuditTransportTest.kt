package com.metho.tenantgate.keycloak.eventlistener

import com.fasterxml.jackson.databind.ObjectMapper
import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Test
import java.net.InetSocketAddress
import java.net.URI
import java.net.http.HttpClient
import java.time.Instant
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class HttpAuditTransportTest {

    private val servers = mutableListOf<HttpServer>()

    @AfterEach
    fun tearDown() {
        servers.forEach { it.stop(0) }
        servers.clear()
    }

    @Test
    fun `transport fetches client credentials token and forwards payload`() {
        val auditRequestReceived = AtomicBoolean(false)
        val tokenServer = startServer { exchange ->
            exchange.respondJson(
                200,
                """{"access_token":"test-token","expires_in":60,"token_type":"Bearer"}"""
            )
        }
        val auditServer = startServer { exchange ->
            val authorization = exchange.requestHeaders.getFirst("Authorization")
            val body = exchange.requestBody.bufferedReader().readText()
            assertEquals("Bearer test-token", authorization)
            assertContains(body, "\"eventType\":\"LOGIN_SUCCESS\"")
            assertContains(body, "\"tenantId\":\"tenant-alpha\"")
            auditRequestReceived.set(true)
            exchange.respondJson(200, """{"id":1}""")
        }

        val config = AuditForwardingConfig(
            auditServiceBaseUrl = "http://localhost:${auditServer.address.port}",
            tokenEndpointUrl = "http://localhost:${tokenServer.address.port}/token",
            clientId = "tenantgate-audit-listener",
            clientSecret = "tenantgate-audit-secret",
            requestTimeoutMillis = 2_000
        )
        val tokenProvider = ClientCredentialsTokenProvider(
            config = config,
            objectMapper = ObjectMapper().findAndRegisterModules(),
            httpClient = HttpClient.newHttpClient()
        )
        val transport = HttpAuditTransport(
            config = config,
            tokenProvider = tokenProvider,
            objectMapper = ObjectMapper().findAndRegisterModules(),
            httpClient = HttpClient.newHttpClient()
        )

        transport.send(
            ForwardedAuditEvent(
                timestamp = Instant.parse("2026-04-07T00:00:00Z"),
                eventType = "LOGIN_SUCCESS",
                source = "keycloak-event-listener-spi",
                tenantId = "tenant-alpha",
                actorType = "user",
                actorId = "demo-admin"
            )
        )

        assertTrue(auditRequestReceived.get())
    }

    private fun startServer(handler: (HttpExchange) -> Unit): HttpServer {
        val server = HttpServer.create(InetSocketAddress(0), 0)
        server.createContext("/") { exchange ->
            try {
                handler(exchange)
            } finally {
                exchange.close()
            }
        }
        server.executor = Executors.newSingleThreadExecutor()
        server.start()
        servers += server
        return server
    }

    private fun HttpExchange.respondJson(status: Int, body: String) {
        responseHeaders.add("Content-Type", "application/json")
        val bytes = body.toByteArray(Charsets.UTF_8)
        sendResponseHeaders(status, bytes.size.toLong())
        responseBody.use { it.write(bytes) }
    }
}
