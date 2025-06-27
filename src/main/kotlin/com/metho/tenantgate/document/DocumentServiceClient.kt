package com.metho.tenantgate.document

import com.metho.tenantgate.security.DocumentServiceClientProperties
import com.metho.tenantgate.security.ServiceTokenClient
import org.springframework.stereotype.Component
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration

@Component
class DocumentServiceClient(
    private val properties: DocumentServiceClientProperties,
    private val tokenClient: ServiceTokenClient
) {

    private val httpClient = HttpClient.newBuilder()
        .connectTimeout(Duration.ofMillis(properties.timeoutMs))
        .build()

    fun listDocumentsForTenant(tenantId: String): String {
        val request = HttpRequest.newBuilder()
            .uri(URI.create(properties.baseUrl.trimEnd('/') + "/api/internal/documents/tenant/$tenantId"))
            .timeout(Duration.ofMillis(properties.timeoutMs))
            .header("Accept", "application/json")
            .header("Authorization", "Bearer ${tokenClient.token()}")
            .GET()
            .build()

        val response = httpClient.send(request, HttpResponse.BodyHandlers.ofString())
        if (response.statusCode() != 200) {
            throw IllegalStateException("document-service responded with ${response.statusCode()}")
        }
        return response.body()
    }
}
