package com.metho.tenantgate

import org.junit.jupiter.api.Test
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.boot.test.web.server.LocalServerPort
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Primary
import org.springframework.http.HttpStatus
import org.springframework.security.oauth2.jwt.Jwt
import org.springframework.security.oauth2.jwt.JwtDecoder
import org.springframework.security.oauth2.jwt.JwtException
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Instant
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class AuditControllerSecurityTests(
    @LocalServerPort private val port: Int
) {

    private val httpClient = HttpClient.newHttpClient()

    @Test
    fun `tenant admin sees audit data of own tenant`() {
        val response = get("/api/audit/events?eventType=LOGIN_SUCCESS", "tenant-alpha-admin")

        assertEquals(HttpStatus.OK.value(), response.statusCode())
        assertContains(response.body(), "\"tenantId\":\"tenant-alpha\"")
        assertContains(response.body(), "\"eventType\":\"LOGIN_SUCCESS\"")
        assertContains(response.body(), "\"source\":\"keycloak\"")
    }

    @Test
    fun `viewer cannot read audit data`() {
        val response = get("/api/audit/events", "tenant-alpha-viewer")

        assertEquals(HttpStatus.FORBIDDEN.value(), response.statusCode())
    }

    @Test
    fun `foreign tenant cannot inspect another tenants audit data`() {
        val response = get("/api/audit/events/1", "tenant-beta-admin")

        assertEquals(HttpStatus.NOT_FOUND.value(), response.statusCode())
    }

    @Test
    fun `technical audit ingest stores append only event in tenant scope`() {
        val body = """
            {
              "eventType": "ROLE_CHANGED",
              "source": "event-listener-spi",
              "actorType": "user",
              "actorId": "demo-admin",
              "clientId": "tenantgate-frontend",
              "targetType": "user",
              "targetId": "demo-viewer",
              "details": {
                "role": "viewer",
                "change": "added"
              }
            }
        """.trimIndent()

        val response = post("/api/audit/events", "tenant-alpha-writer", body)

        assertEquals(HttpStatus.OK.value(), response.statusCode())
        assertContains(response.body(), "\"tenantId\":\"tenant-alpha\"")
        assertContains(response.body(), "\"eventType\":\"ROLE_CHANGED\"")
        assertContains(response.body(), "\"source\":\"event-listener-spi\"")
    }

    @Test
    fun `internal audit listener client can write without tenant claim`() {
        val body = """
            {
              "tenantId": "tenant-alpha",
              "eventType": "LOGIN_SUCCESS",
              "source": "keycloak-event-listener-spi",
              "actorType": "user",
              "actorId": "demo-admin",
              "clientId": "tenantgate-frontend",
              "targetType": "realm",
              "targetId": "tenantgate",
              "details": {
                "login_type": "user"
              }
            }
        """.trimIndent()

        val response = post("/api/internal/audit/events", "tenantgate-audit-listener", body)

        assertEquals(HttpStatus.OK.value(), response.statusCode())
        assertContains(response.body(), "\"tenantId\":\"tenant-alpha\"")
        assertContains(response.body(), "\"source\":\"keycloak-event-listener-spi\"")
    }

    @Test
    fun `application context loads`() {
        assertTrue(port > 0)
        assertNotNull(httpClient)
    }

    private fun get(path: String, token: String? = null): HttpResponse<String> {
        val builder = HttpRequest.newBuilder(URI.create("http://localhost:$port$path"))
            .GET()
            .header("Accept", "application/json")

        if (token != null) {
            builder.header("Authorization", "Bearer $token")
        }

        return httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString())
    }

    private fun post(path: String, token: String, body: String): HttpResponse<String> {
        val builder = HttpRequest.newBuilder(URI.create("http://localhost:$port$path"))
            .header("Accept", "application/json")
            .header("Content-Type", "application/json")
            .header("Authorization", "Bearer $token")
            .POST(HttpRequest.BodyPublishers.ofString(body))

        return httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString())
    }

    @TestConfiguration
    class TestJwtConfig {

        @Bean
        @Primary
        fun testJwtDecoder(): JwtDecoder {
            return JwtDecoder { token ->
                when (token) {
                    "tenant-alpha-admin" -> buildJwt(
                        tokenValue = token,
                        subject = "alpha-admin",
                        username = "alpha-admin",
                        tenantId = "tenant-alpha",
                        department = "platform",
                        riskLevel = "low",
                        permissions = listOf("tenant:read"),
                        realmRoles = listOf("tenant_admin")
                    )

                    "tenant-alpha-viewer" -> buildJwt(
                        tokenValue = token,
                        subject = "alpha-viewer",
                        username = "alpha-viewer",
                        tenantId = "tenant-alpha",
                        department = "operations",
                        riskLevel = "low",
                        permissions = listOf("tenant:read"),
                        realmRoles = listOf("viewer")
                    )

                    "tenant-beta-admin" -> buildJwt(
                        tokenValue = token,
                        subject = "beta-admin",
                        username = "beta-admin",
                        tenantId = "tenant-beta",
                        department = "platform",
                        riskLevel = "medium",
                        permissions = listOf("tenant:read"),
                        realmRoles = listOf("tenant_admin")
                    )

                    "tenant-alpha-writer" -> buildJwt(
                        tokenValue = token,
                        subject = "alpha-writer",
                        username = "alpha-writer",
                        tenantId = "tenant-alpha",
                        department = "platform",
                        riskLevel = "low",
                        permissions = listOf("audit:write"),
                        realmRoles = listOf("viewer")
                    )

                    "tenantgate-audit-listener" -> buildJwt(
                        tokenValue = token,
                        subject = "tenantgate-audit-listener",
                        username = "tenantgate-audit-listener",
                        tenantId = null,
                        department = "platform",
                        riskLevel = "low",
                        permissions = emptyList(),
                        realmRoles = emptyList(),
                        azp = "tenantgate-audit-listener"
                    )

                    else -> throw JwtException("Unknown test token: $token")
                }
            }
        }

        private fun buildJwt(
            tokenValue: String,
            subject: String,
            username: String,
            tenantId: String?,
            department: String,
            riskLevel: String,
            permissions: List<String>,
            realmRoles: List<String>,
            azp: String? = null
        ): Jwt {
            val builder = Jwt.withTokenValue(tokenValue)
                .header("alg", "none")
                .subject(subject)
                .claim("preferred_username", username)
                .claim("department", department)
                .claim("risk_level", riskLevel)
                .claim("permissions", permissions)
                .claim("realm_access", mapOf("roles" to realmRoles))
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(300))

            if (tenantId != null) {
                builder.claim("tenant_id", tenantId)
            }
            if (azp != null) {
                builder.claim("azp", azp)
            }

            return builder.build()
        }
    }
}
