package com.metho.tenantgate

import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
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
class DocumentControllerSecurityTests(
    @LocalServerPort private val port: Int
) {

    private val httpClient = HttpClient.newHttpClient()

    @Test
    fun `viewer can read documents in own tenant`() {
        val response = get("/api/documents/1", "tenant-alpha-viewer")

        assertEquals(HttpStatus.OK.value(), response.statusCode())
        assertContains(response.body(), "\"tenantId\":\"tenant-alpha\"")
        assertContains(response.body(), "\"title\":\"Tenant Alpha Handbook\"")
    }

    @Test
    fun `viewer cannot write documents`() {
        val response = post(
            "/api/documents",
            "tenant-alpha-viewer",
            """{"title":"Blocked","content":"viewer must not write"}"""
        )

        assertEquals(HttpStatus.FORBIDDEN.value(), response.statusCode())
    }

    @Test
    fun `editor can create documents`() {
        val response = post(
            "/api/documents",
            "tenant-alpha-editor",
            """{"title":"Editor Draft","content":"created by editor"}"""
        )

        assertEquals(HttpStatus.OK.value(), response.statusCode())
        assertContains(response.body(), "\"tenantId\":\"tenant-alpha\"")
        assertContains(response.body(), "\"title\":\"Editor Draft\"")
    }

    @Test
    fun `editor cannot publish without additional right`() {
        val response = post(
            "/api/documents/1/publish",
            "tenant-alpha-editor",
            ""
        )

        assertEquals(HttpStatus.FORBIDDEN.value(), response.statusCode())
    }

    @Test
    fun `tenant admin can publish`() {
        val response = post(
            "/api/documents/1/publish",
            "tenant-alpha-admin",
            ""
        )

        assertEquals(HttpStatus.OK.value(), response.statusCode())
        assertContains(response.body(), "\"tenantId\":\"tenant-alpha\"")
        assertContains(response.body(), "\"published\":true")
    }

    @Test
    fun `foreign tenant cannot access another tenants document`() {
        val response = get("/api/documents/1", "tenant-beta-viewer")

        assertEquals(HttpStatus.NOT_FOUND.value(), response.statusCode())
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

                    "tenant-alpha-editor" -> buildJwt(
                        tokenValue = token,
                        subject = "alpha-editor",
                        username = "alpha-editor",
                        tenantId = "tenant-alpha",
                        department = "product",
                        riskLevel = "medium",
                        permissions = listOf("tenant:read", "tenant:write"),
                        realmRoles = listOf("editor")
                    )

                    "tenant-alpha-admin" -> buildJwt(
                        tokenValue = token,
                        subject = "alpha-admin",
                        username = "alpha-admin",
                        tenantId = "tenant-alpha",
                        department = "platform",
                        riskLevel = "low",
                        permissions = listOf("tenant:read", "tenant:write"),
                        realmRoles = listOf("tenant_admin")
                    )

                    "tenant-beta-viewer" -> buildJwt(
                        tokenValue = token,
                        subject = "beta-viewer",
                        username = "beta-viewer",
                        tenantId = "tenant-beta",
                        department = "operations",
                        riskLevel = "medium",
                        permissions = listOf("tenant:read"),
                        realmRoles = listOf("viewer")
                    )

                    else -> throw JwtException("Unknown test token: $token")
                }
            }
        }

        private fun buildJwt(
            tokenValue: String,
            subject: String,
            username: String,
            tenantId: String,
            department: String,
            riskLevel: String,
            permissions: List<String>,
            realmRoles: List<String>
        ): Jwt {
            return Jwt.withTokenValue(tokenValue)
                .header("alg", "none")
                .subject(subject)
                .claim("preferred_username", username)
                .claim("tenant_id", tenantId)
                .claim("department", department)
                .claim("risk_level", riskLevel)
                .claim("permissions", permissions)
                .claim("realm_access", mapOf("roles" to realmRoles))
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(300))
                .build()
        }
    }
}
