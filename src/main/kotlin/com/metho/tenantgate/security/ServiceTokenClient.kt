package com.metho.tenantgate.security

import org.springframework.stereotype.Component
import java.net.URI
import java.net.URLEncoder
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.charset.StandardCharsets
import java.time.Duration
import java.time.Instant
import kotlin.text.RegexOption.IGNORE_CASE

@Component
class ServiceTokenClient(
    private val properties: DocumentServiceClientProperties
) {

    private val httpClient = HttpClient.newBuilder()
        .connectTimeout(Duration.ofMillis(properties.timeoutMs))
        .build()

    @Volatile
    private var cachedToken: CachedToken? = null

    fun token(): String {
        val current = cachedToken
        if (current != null && current.expiresAt.isAfter(Instant.now().plusSeconds(10))) {
            return current.value
        }

        synchronized(this) {
            val refreshedCurrent = cachedToken
            if (refreshedCurrent != null && refreshedCurrent.expiresAt.isAfter(Instant.now().plusSeconds(10))) {
                return refreshedCurrent.value
            }
            val fetched = fetchToken()
            cachedToken = fetched
            return fetched.value
        }
    }

    private fun fetchToken(): CachedToken {
        val body = buildString {
            append("grant_type=client_credentials")
            append("&client_id=").append(urlEncode(properties.clientId))
            append("&client_secret=").append(urlEncode(properties.clientSecret))
        }

        val request = HttpRequest.newBuilder()
            .uri(URI.create(properties.tokenUrl))
            .timeout(Duration.ofMillis(properties.timeoutMs))
            .header("Content-Type", "application/x-www-form-urlencoded")
            .POST(HttpRequest.BodyPublishers.ofString(body))
            .build()

        val response = httpClient.send(request, HttpResponse.BodyHandlers.ofString())
        if (response.statusCode() != 200) {
            throw IllegalStateException("failed to obtain service token: ${response.statusCode()}")
        }

        val accessToken = extractJsonString(response.body(), "access_token")
            ?: throw IllegalStateException("service token response missing access_token")
        val expiresIn = extractJsonLong(response.body(), "expires_in") ?: 300L
        return CachedToken(accessToken, Instant.now().plusSeconds(expiresIn))
    }

    private fun urlEncode(value: String): String = URLEncoder.encode(value, StandardCharsets.UTF_8)

    private fun extractJsonString(json: String, key: String): String? {
        val pattern = """"$key"\s*:\s*"([^"]+)"""".toRegex(setOf(IGNORE_CASE))
        return pattern.find(json)?.groupValues?.getOrNull(1)
    }

    private fun extractJsonLong(json: String, key: String): Long? {
        val pattern = """"$key"\s*:\s*(\d+)""".toRegex(setOf(IGNORE_CASE))
        return pattern.find(json)?.groupValues?.getOrNull(1)?.toLongOrNull()
    }

    data class CachedToken(val value: String, val expiresAt: Instant)
}
