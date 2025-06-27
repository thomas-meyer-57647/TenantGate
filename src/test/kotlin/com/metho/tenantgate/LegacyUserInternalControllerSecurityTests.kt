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
class LegacyUserInternalControllerSecurityTests(
    @LocalServerPort private val port: Int
) {

    private val httpClient = HttpClient.newHttpClient()

    @Test
    fun `internal legacy reader can read legacy user by username`() {
        val response = get("/api/internal/legacy-users/by-username/alpha.admin", "tenantgate-legacy-user-reader")

        assertEquals(HttpStatus.OK.value(), response.statusCode())
        assertContains(response.body(), "\"tenantId\":\"tenant-alpha\"")
        assertContains(response.body(), "\"legacyUserId\":\"legacy-alpha-admin\"")
    }

    @Test
    fun `internal legacy reader can list tenant users`() {
        val response = get("/api/internal/legacy-users/by-tenant/tenant-alpha", "tenantgate-legacy-user-reader")

        assertEquals(HttpStatus.OK.value(), response.statusCode())
        assertContains(response.body(), "\"tenantId\":\"tenant-alpha\"")
        assertContains(response.body(), "\"legacyUserId\":\"legacy-alpha-admin\"")
    }

    @Test
    fun `internal legacy reader cannot read foreign legacy user`() {
        val response = get("/api/internal/legacy-users/tenant-beta/legacy-alpha-admin", "tenantgate-legacy-user-reader")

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
                    "tenantgate-legacy-user-reader" -> buildJwt(
                        tokenValue = token,
                        subject = "tenantgate-legacy-user-reader",
                        username = "tenantgate-legacy-user-reader",
                        tenantId = null,
                        department = "platform",
                        riskLevel = "low",
                        permissions = emptyList(),
                        realmRoles = emptyList(),
                        azp = "tenantgate-legacy-user-reader"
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
