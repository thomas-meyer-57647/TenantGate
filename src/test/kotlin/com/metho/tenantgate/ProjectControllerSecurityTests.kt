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
class ProjectControllerSecurityTests(
    @LocalServerPort private val port: Int
) {

    private val httpClient = HttpClient.newHttpClient()

    @Test
    fun `viewer can read projects in own tenant`() {
        val response = get("/api/projects", "tenant-alpha-viewer")

        assertEquals(HttpStatus.OK.value(), response.statusCode())
        assertContains(response.body(), "\"tenantId\":\"tenant-alpha\"")
        assertContains(response.body(), "\"name\":\"Tenant Alpha Documents\"")
        assertContains(response.body(), "\"members\":[\"demo-admin\"]")
    }

    @Test
    fun `foreign tenant cannot read project from another tenant`() {
        val response = get("/api/projects/1", "tenant-beta-viewer")

        assertEquals(HttpStatus.NOT_FOUND.value(), response.statusCode())
    }

    @Test
    fun `viewer cannot create projects`() {
        val response = post(
            "/api/projects",
            "tenant-alpha-viewer",
            """{"name":"Blocked Project","description":"should fail"}"""
        )

        assertEquals(HttpStatus.FORBIDDEN.value(), response.statusCode())
    }

    @Test
    fun `editor can create and update projects in own tenant`() {
        val createResponse = post(
            "/api/projects",
            "tenant-alpha-editor",
            """{"name":"Editor Project","description":"created by editor"}"""
        )

        assertEquals(HttpStatus.OK.value(), createResponse.statusCode())
        assertContains(createResponse.body(), "\"tenantId\":\"tenant-alpha\"")
        assertContains(createResponse.body(), "\"name\":\"Editor Project\"")

        val createdId = extractId(createResponse.body())
        val updateResponse = put(
            "/api/projects/$createdId",
            "tenant-alpha-editor",
            """{"name":"Editor Project v2","description":"updated by editor"}"""
        )

        assertEquals(HttpStatus.OK.value(), updateResponse.statusCode())
        assertContains(updateResponse.body(), "\"name\":\"Editor Project v2\"")
    }

    @Test
    fun `tenant admin can manage project members`() {
        val response = post(
            "/api/projects/1/members",
            "tenant-alpha-admin",
            """{"memberId":"alice"}"""
        )

        assertEquals(HttpStatus.OK.value(), response.statusCode())
        assertContains(response.body(), "\"tenantId\":\"tenant-alpha\"")
        assertContains(response.body(), "\"alice\"")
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
        return request("POST", path, token, body)
    }

    private fun put(path: String, token: String, body: String): HttpResponse<String> {
        return request("PUT", path, token, body)
    }

    private fun request(method: String, path: String, token: String, body: String): HttpResponse<String> {
        val builder = HttpRequest.newBuilder(URI.create("http://localhost:$port$path"))
            .header("Accept", "application/json")
            .header("Content-Type", "application/json")
            .header("Authorization", "Bearer $token")

        when (method) {
            "POST" -> builder.POST(HttpRequest.BodyPublishers.ofString(body))
            "PUT" -> builder.PUT(HttpRequest.BodyPublishers.ofString(body))
            else -> throw IllegalArgumentException("Unsupported method: $method")
        }

        return httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString())
    }

    private fun extractId(body: String): Long {
        val marker = "\"id\":"
        val start = body.indexOf(marker)
        require(start >= 0) { "id not found in response body" }
        val tail = body.substring(start + marker.length)
        val end = tail.indexOfAny(charArrayOf(',', '}')).takeIf { it >= 0 } ?: tail.length
        return tail.substring(0, end).trim().toLong()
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
                        subject = "demo-admin",
                        username = "demo-admin",
                        tenantId = "tenant-alpha",
                        department = "platform",
                        riskLevel = "low",
                        permissions = listOf("tenant:read", "tenant:write"),
                        realmRoles = listOf("tenant_admin", "editor", "viewer")
                    )

                    "tenant-alpha-editor" -> buildJwt(
                        tokenValue = token,
                        subject = "demo-editor",
                        username = "demo-editor",
                        tenantId = "tenant-alpha",
                        department = "product",
                        riskLevel = "medium",
                        permissions = listOf("tenant:read", "tenant:write"),
                        realmRoles = listOf("editor", "viewer")
                    )

                    "tenant-alpha-viewer" -> buildJwt(
                        tokenValue = token,
                        subject = "demo-viewer",
                        username = "demo-viewer",
                        tenantId = "tenant-alpha",
                        department = "operations",
                        riskLevel = "low",
                        permissions = listOf("tenant:read"),
                        realmRoles = listOf("viewer")
                    )

                    "tenant-beta-viewer" -> buildJwt(
                        tokenValue = token,
                        subject = "other-viewer",
                        username = "other-viewer",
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
