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
class TenantControllerSecurityTests(
    @LocalServerPort private val port: Int
) {

    private val httpClient = HttpClient.newHttpClient()

    @Test
    fun `anonymous requests are rejected`() {
        val response = get("/api/me")

        assertEquals(HttpStatus.UNAUTHORIZED.value(), response.statusCode())
    }

    @Test
    fun `authenticated tenant users can read their tenant profile`() {
        val response = get("/api/me", "tenant-admin")

        assertEquals(HttpStatus.OK.value(), response.statusCode())
        assertContains(response.body(), "\"tenantId\":\"tenant-alpha\"")
        assertContains(response.body(), "\"username\":\"demo-admin\"")
        assertContains(response.body(), "\"department\":\"platform\"")
        assertContains(response.body(), "\"riskLevel\":\"low\"")
        assertContains(response.body(), "tenant_admin")
        assertContains(response.body(), "editor")
        assertContains(response.body(), "tenant:read")
        assertContains(response.body(), "tenant:write")
    }

    @Test
    fun `missing tenant id is denied even for authenticated users`() {
        val response = get("/api/me", "tenant-user-no-tenant")

        assertEquals(HttpStatus.FORBIDDEN.value(), response.statusCode())
    }

    @Test
    fun `tenant admin endpoint requires tenant admin role`() {
        val response = get("/api/admin/overview", "tenant-admin")

        assertEquals(HttpStatus.OK.value(), response.statusCode())
        assertContains(response.body(), "\"tenantId\":\"tenant-alpha\"")
        assertContains(response.body(), "\"message\":\"tenant-admin access granted\"")
    }

    @Test
    fun `viewer cannot access tenant admin endpoint`() {
        val response = get("/api/admin/overview", "tenant-viewer")

        assertEquals(HttpStatus.FORBIDDEN.value(), response.statusCode())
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
                    "tenant-admin" -> buildJwt(
                        tokenValue = token,
                        subject = "demo-admin",
                        username = "demo-admin",
                        tenantId = "tenant-alpha",
                        department = "platform",
                        riskLevel = "low",
                        permissions = listOf("tenant:read", "tenant:write"),
                        realmRoles = listOf("tenant_admin", "editor")
                    )

                    "tenant-viewer" -> buildJwt(
                        tokenValue = token,
                        subject = "demo-viewer",
                        username = "demo-viewer",
                        tenantId = "tenant-beta",
                        department = "operations",
                        riskLevel = "medium",
                        permissions = listOf("tenant:read"),
                        realmRoles = listOf("viewer")
                    )

                    "tenant-user-no-tenant" -> buildJwt(
                        tokenValue = token,
                        subject = "demo-viewer",
                        username = "demo-viewer",
                        tenantId = null,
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
            tenantId: String?,
            department: String?,
            riskLevel: String?,
            permissions: List<String>,
            realmRoles: List<String>
        ): Jwt {
            val claims = mutableMapOf<String, Any>(
                "sub" to subject,
                "preferred_username" to username,
                "permissions" to permissions,
                "realm_access" to mapOf("roles" to realmRoles)
            )

            if (tenantId != null) {
                claims["tenant_id"] = tenantId
            }
            if (department != null) {
                claims["department"] = department
            }
            if (riskLevel != null) {
                claims["risk_level"] = riskLevel
            }

            return Jwt.withTokenValue(tokenValue)
                .header("alg", "none")
                .subject(subject)
                .claim("preferred_username", username)
                .claims { it.putAll(claims) }
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(300))
                .build()
        }
    }
}
