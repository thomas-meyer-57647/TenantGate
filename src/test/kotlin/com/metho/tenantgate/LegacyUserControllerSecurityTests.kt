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
class LegacyUserControllerSecurityTests(
    @LocalServerPort private val port: Int
) {

    private val httpClient = HttpClient.newHttpClient()

    @Test
    fun `tenant admin can read legacy users in own tenant`() {
        val response = get("/api/legacy-users", "tenant-alpha-admin")

        assertEquals(HttpStatus.OK.value(), response.statusCode())
        assertContains(response.body(), "\"tenantId\":\"tenant-alpha\"")
        assertContains(response.body(), "\"legacyUserId\":\"legacy-alpha-admin\"")
        assertContains(response.body(), "\"legacyRoles\":[\"LEGACY_ADMIN\"]")
    }

    @Test
    fun `tenant admin can preview migration mapping`() {
        val response = get("/api/legacy-users/legacy-alpha-editor/mapping", "tenant-alpha-admin")

        assertEquals(HttpStatus.OK.value(), response.statusCode())
        assertContains(response.body(), "\"tenantId\":\"tenant-alpha\"")
        assertContains(response.body(), "\"targetRoles\":[\"editor\"]")
        assertContains(response.body(), "\"permissions\":[\"document:write\",\"legacy:edit\",\"tenant:read\",\"tenant:write\"]")
    }

    @Test
    fun `viewer cannot read legacy users`() {
        val response = get("/api/legacy-users", "tenant-alpha-viewer")

        assertEquals(HttpStatus.FORBIDDEN.value(), response.statusCode())
    }

    @Test
    fun `foreign tenant cannot read another tenants legacy user`() {
        val response = get("/api/legacy-users/legacy-alpha-admin", "tenant-beta-admin")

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
                        permissions = listOf("tenant:read", "tenant:write"),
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
                        permissions = listOf("tenant:read", "tenant:write"),
                        realmRoles = listOf("tenant_admin")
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
