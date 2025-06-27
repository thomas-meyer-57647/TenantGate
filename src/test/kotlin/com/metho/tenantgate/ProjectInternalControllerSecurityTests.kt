package com.metho.tenantgate

import com.metho.tenantgate.document.DocumentServiceClient
import com.metho.tenantgate.project.ProjectDocumentClient
import com.metho.tenantgate.security.DocumentServiceClientProperties
import com.metho.tenantgate.security.ServiceTokenClient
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
class ProjectInternalControllerSecurityTests(
    @LocalServerPort private val port: Int
) {

    private val httpClient = HttpClient.newHttpClient()

    @Test
    fun `internal project route is restricted to technical client`() {
        val allowed = get("/api/internal/projects/tenant-alpha/documents", "tenantgate-project-service")
        assertEquals(HttpStatus.OK.value(), allowed.statusCode())
        assertContains(allowed.body(), "\"tenantId\":\"tenant-alpha\"")
        assertContains(allowed.body(), "\"title\":\"Alpha Doc\"")

        val denied = get("/api/internal/projects/tenant-alpha/documents", "tenant-alpha-admin")
        assertEquals(HttpStatus.FORBIDDEN.value(), denied.statusCode())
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
        fun projectDocumentClient(): ProjectDocumentClient {
            val props = DocumentServiceClientProperties(
                baseUrl = "http://localhost:0",
                tokenUrl = "http://localhost:0",
                clientId = "tenantgate-project-service",
                clientSecret = "tenantgate-project-secret",
                timeoutMs = 1
            )
            val tokenClient = ServiceTokenClient(props)
            val documentServiceClient = DocumentServiceClient(props, tokenClient)
            return object : ProjectDocumentClient(documentServiceClient) {
                override fun fetchDocumentsForTenant(tenantId: String): String {
                    return """[{"id":1,"tenantId":"$tenantId","title":"Alpha Doc","content":"x","published":false,"sharedWith":[],"permissions":["document:read"]}]"""
                }
            }
        }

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
