package com.metho.tenantgate.migration

import com.fasterxml.jackson.databind.DeserializationFeature
import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule
import com.fasterxml.jackson.module.kotlin.KotlinModule
import com.fasterxml.jackson.core.type.TypeReference
import java.net.URI
import java.net.URLEncoder
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.charset.StandardCharsets
import java.time.Duration

class HttpLegacyUserSource(
    private val baseUrl: String,
    private val tokenUrl: String,
    private val clientId: String,
    private val clientSecret: String,
    timeoutMs: Long
) : LegacyUserSource {

    private val httpClient = HttpClient.newBuilder()
        .connectTimeout(Duration.ofMillis(timeoutMs))
        .build()

    private val mapper = ObjectMapper()
        .registerModule(KotlinModule.Builder().build())
        .registerModule(JavaTimeModule())
        .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)

    override fun listByTenant(tenantId: String): List<LegacyUserRecord> {
        val request = HttpRequest.newBuilder()
            .uri(URI.create(baseUrl.trimEnd('/') + "/api/internal/legacy-users/by-tenant/${urlEncode(tenantId)}"))
            .timeout(Duration.ofSeconds(3))
            .header("Accept", "application/json")
            .header("Authorization", "Bearer ${token()}")
            .GET()
            .build()

        val response = httpClient.send(request, HttpResponse.BodyHandlers.ofString())
        return when (response.statusCode()) {
            200 -> mapper.readValue(
                response.body(),
                object : TypeReference<List<LegacyUserRecord>>() {}
            )
            404 -> emptyList()
            else -> throw IllegalStateException("legacy-user-service responded with ${response.statusCode()}")
        }
    }

    private fun token(): String {
        val body = buildString {
            append("grant_type=client_credentials")
            append("&client_id=").append(urlEncode(clientId))
            append("&client_secret=").append(urlEncode(clientSecret))
        }
        val request = HttpRequest.newBuilder()
            .uri(URI.create(tokenUrl))
            .timeout(Duration.ofSeconds(3))
            .header("Content-Type", "application/x-www-form-urlencoded")
            .POST(HttpRequest.BodyPublishers.ofString(body))
            .build()

        val response = httpClient.send(request, HttpResponse.BodyHandlers.ofString())
        if (response.statusCode() != 200) {
            throw IllegalStateException("failed to obtain migration token: ${response.statusCode()}")
        }
        val json = mapper.readTree(response.body())
        return json["access_token"]?.asText()
            ?: throw IllegalStateException("token response missing access_token")
    }

    private fun urlEncode(value: String): String = URLEncoder.encode(value, StandardCharsets.UTF_8)
}
