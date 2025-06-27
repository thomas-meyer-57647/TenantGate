package com.metho.tenantgate

import com.sun.net.httpserver.HttpServer
import com.metho.tenantgate.document.DocumentServiceClient
import com.metho.tenantgate.project.ProjectDocumentClient
import com.metho.tenantgate.security.DocumentServiceClientProperties
import com.metho.tenantgate.security.ServiceTokenClient
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.net.InetSocketAddress
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.util.concurrent.Executors
import kotlin.test.assertContains

class ProjectDocumentClientTest {

    private lateinit var server: HttpServer
    private var port: Int = -1

    @BeforeEach
    fun setUp() {
        server = HttpServer.create(InetSocketAddress(0), 0)
        server.executor = Executors.newSingleThreadExecutor()
        server.createContext("/realms/tenantgate/protocol/openid-connect/token") { exchange ->
            val response = """{"access_token":"service-token","expires_in":300}"""
            exchange.sendResponseHeaders(200, response.toByteArray().size.toLong())
            exchange.responseBody.use { it.write(response.toByteArray()) }
        }
        server.createContext("/api/internal/documents/tenant/tenant-alpha") { exchange ->
            val auth = exchange.requestHeaders.getFirst("Authorization")
            val response = """[{"id":1,"tenantId":"tenant-alpha","title":"Alpha Doc","content":"x","published":false,"sharedWith":[],"permissions":["document:read"]}]"""
            if (auth == "Bearer service-token") {
                exchange.sendResponseHeaders(200, response.toByteArray().size.toLong())
                exchange.responseBody.use { it.write(response.toByteArray()) }
            } else {
                exchange.sendResponseHeaders(401, -1)
            }
        }
        server.start()
        port = server.address.port
    }

    @AfterEach
    fun tearDown() {
        server.stop(0)
    }

    @Test
    fun `project service client calls document service with client credentials`() {
        val props = DocumentServiceClientProperties(
            baseUrl = "http://localhost:$port",
            tokenUrl = "http://localhost:$port/realms/tenantgate/protocol/openid-connect/token",
            clientId = "tenantgate-project-service",
            clientSecret = "tenantgate-project-secret",
            timeoutMs = 2000
        )
        val tokenClient = ServiceTokenClient(props)
        val documentClient = DocumentServiceClient(props, tokenClient)
        val projectClient = ProjectDocumentClient(documentClient)

        val response = projectClient.fetchDocumentsForTenant("tenant-alpha")

        assertContains(response, "\"tenantId\":\"tenant-alpha\"")
        assertContains(response, "\"title\":\"Alpha Doc\"")
    }
}
