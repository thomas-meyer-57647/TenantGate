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
class DocumentInternalControllerSecurityTests(
    @LocalServerPort private val port: Int
) {

    private val httpClient = HttpClient.newHttpClient()

    @Test
    fun `internal project service client can read tenant scoped documents`() {
        val response = get("/api/internal/documents/tenant/tenant-alpha", "tenantgate-project-service")

        assertEquals(HttpStatus.OK.value(), response.statusCode())
        assertContains(response.body(), "\"tenantId\":\"tenant-alpha\"")
        assertContains(response.body(), "\"title\":\"Tenant Alpha Handbook\"")
    }

    @Test
    fun `regular tenant token is denied on internal document endpoint`() {
        val response = get("/api/internal/documents/tenant/tenant-alpha", "tenant-alpha-admin")

        assertEquals(HttpStatus.FORBIDDEN.value(), response.statusCode())
    }

    @Test
    fun `application context loads`() {
        assertTrue(port > 0)
        assertNotNull(httpClient)
    }

    private fun get(path: String, token: String): HttpResponse<String> {
        val request = HttpRequest.newBuilder(URI.create("http://localhost:$port$path"))
            .GET()
            .header("Accept", "application/json")
            .header("Authorization", "Bearer $token")
            .build()

        return httpClient.send(request, HttpResponse.BodyHandlers.ofString())
    }

    @TestConfiguration
    class TestJwtConfig {

        @Bean
        @Primary
        fun testJwtDecoder(): JwtDecoder {
            return JwtDecoder { token ->
                when (token) {
                    "tenantgate-project-service" -> buildJwt(
                        tokenValue = token,
                        subject = "tenantgate-project-service",
                        username = "tenantgate-project-service",
                        tenantId = null,
                        department = "platform",
                        riskLevel = "low",
                        permissions = emptyList(),
                        realmRoles = emptyList(),
                        azp = "tenantgate-project-service"
                    )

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
