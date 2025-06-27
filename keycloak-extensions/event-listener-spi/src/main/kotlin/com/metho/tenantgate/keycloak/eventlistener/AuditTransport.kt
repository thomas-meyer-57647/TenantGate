package com.metho.tenantgate.keycloak.eventlistener

import com.fasterxml.jackson.databind.ObjectMapper
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.nio.charset.StandardCharsets
import java.time.Duration
import java.time.Instant
import java.util.concurrent.atomic.AtomicReference
import java.util.logging.Logger

interface AuditTransport {
    fun send(payload: ForwardedAuditEvent)
}

class NoopAuditTransport(private val reason: String) : AuditTransport {
    override fun send(payload: ForwardedAuditEvent) {
        logger.warning(
            String.format(
                "Audit forwarding disabled (%s); dropping eventType=%s tenantId=%s actorId=%s",
                reason,
                payload.eventType,
                payload.tenantId,
                payload.actorId
            )
        )
    }

    companion object {
        private val logger: Logger = Logger.getLogger(NoopAuditTransport::class.java.name)
    }
}

class HttpAuditTransport(
    private val config: AuditForwardingConfig,
    private val tokenProvider: ClientCredentialsTokenProvider,
    private val objectMapper: ObjectMapper,
    private val httpClient: HttpClient = HttpClient.newBuilder()
        .connectTimeout(Duration.ofMillis(config.requestTimeoutMillis))
        .build()
) : AuditTransport {

    override fun send(payload: ForwardedAuditEvent) {
        try {
            val bearerToken = tokenProvider.getAccessToken() ?: run {
                logger.warning(
                    String.format(
                        "Skipping audit event because no access token could be acquired; eventType=%s tenantId=%s actorId=%s",
                        payload.eventType,
                        payload.tenantId,
                        payload.actorId
                    )
                )
                return
            }

            val request = HttpRequest.newBuilder()
                .uri(URI.create("${config.auditServiceBaseUrl}/api/internal/audit/events"))
                .timeout(Duration.ofMillis(config.requestTimeoutMillis))
                .header("Authorization", "Bearer $bearerToken")
                .header("Accept", "application/json")
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(payload), StandardCharsets.UTF_8))
                .build()

            val response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
            if (response.statusCode() !in 200..299) {
                logger.warning(
                    String.format(
                        "Audit forwarding failed with HTTP %d for eventType=%s tenantId=%s actorId=%s",
                        response.statusCode(),
                        payload.eventType,
                        payload.tenantId,
                        payload.actorId
                    )
                )
            } else {
                logger.fine(
                    String.format(
                        "Audit event forwarded successfully eventType=%s tenantId=%s actorId=%s",
                        payload.eventType,
                        payload.tenantId,
                        payload.actorId
                    )
                )
            }
        } catch (exception: Exception) {
            logger.warning(
                String.format(
                    "Audit forwarding failed for eventType=%s tenantId=%s actorId=%s: %s",
                    payload.eventType,
                    payload.tenantId,
                    payload.actorId,
                    exception.message
                )
            )
        }
    }

    companion object {
        private val logger: Logger = Logger.getLogger(HttpAuditTransport::class.java.name)
    }
}

class ClientCredentialsTokenProvider(
    private val config: AuditForwardingConfig,
    private val objectMapper: ObjectMapper,
    private val httpClient: HttpClient = HttpClient.newBuilder()
        .connectTimeout(Duration.ofMillis(config.requestTimeoutMillis))
        .build()
) {
    private val cachedToken = AtomicReference<CachedToken?>()

    fun getAccessToken(): String? {
        cachedToken.get()?.let { cached ->
            if (cached.isValid()) {
                return cached.value
            }
        }

        synchronized(this) {
            cachedToken.get()?.let { cached ->
                if (cached.isValid()) {
                    return cached.value
                }
            }

            val token = fetchNewToken() ?: return null
            cachedToken.set(token)
            return token.value
        }
    }

    private fun fetchNewToken(): CachedToken? {
        val requestBody = listOf(
            "grant_type=client_credentials",
            "client_id=${encode(config.clientId)}",
            "client_secret=${encode(config.clientSecret)}"
        ).joinToString("&")

        val request = HttpRequest.newBuilder()
            .uri(URI.create(config.tokenEndpointUrl))
            .timeout(Duration.ofMillis(config.requestTimeoutMillis))
            .header("Content-Type", "application/x-www-form-urlencoded")
            .header("Accept", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(requestBody, StandardCharsets.UTF_8))
            .build()

        val response = httpClient.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8))
        if (response.statusCode() !in 200..299) {
            logger.warning(String.format("Token request failed with HTTP %d", response.statusCode()))
            return null
        }

        val json = try {
            objectMapper.readTree(response.body())
        } catch (exception: Exception) {
            logger.warning("Token response could not be parsed: ${exception.message}")
            return null
        }

        val accessToken = json.path("access_token").asText().takeIf { it.isNotBlank() } ?: return null
        val expiresIn = json.path("expires_in").asLong(30)
        return CachedToken(accessToken, Instant.now().plusSeconds(maxOf(5, expiresIn - 30)))
    }

    private fun encode(value: String): String {
        return java.net.URLEncoder.encode(value, StandardCharsets.UTF_8)
    }

    private data class CachedToken(
        val value: String,
        val expiresAt: Instant
    ) {
        fun isValid(): Boolean {
            return Instant.now().isBefore(expiresAt)
        }
    }

    companion object {
        private val logger: Logger = Logger.getLogger(ClientCredentialsTokenProvider::class.java.name)
    }
}
