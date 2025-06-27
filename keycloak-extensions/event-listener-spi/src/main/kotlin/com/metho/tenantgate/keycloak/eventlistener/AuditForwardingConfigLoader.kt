package com.metho.tenantgate.keycloak.eventlistener

import org.keycloak.Config

object AuditForwardingConfigLoader {

    private const val ENV_BASE_URL = "TENANTGATE_AUDIT_SERVICE_URL"
    private const val ENV_TOKEN_URL = "TENANTGATE_AUDIT_TOKEN_URL"
    private const val ENV_CLIENT_ID = "TENANTGATE_AUDIT_CLIENT_ID"
    private const val ENV_CLIENT_SECRET = "TENANTGATE_AUDIT_CLIENT_SECRET"
    private const val ENV_TIMEOUT = "TENANTGATE_AUDIT_TIMEOUT_MS"

    fun load(scope: Config.Scope? = null): AuditForwardingConfig {
        val auditServiceBaseUrl = read(scope, "auditServiceBaseUrl", ENV_BASE_URL, "http://host.docker.internal:8080")
        val tokenEndpointUrl = read(
            scope,
            "tokenEndpointUrl",
            ENV_TOKEN_URL,
            "http://localhost:8080/realms/tenantgate/protocol/openid-connect/token"
        )
        val clientId = read(scope, "clientId", ENV_CLIENT_ID, "tenantgate-audit-listener")
        val clientSecret = read(scope, "clientSecret", ENV_CLIENT_SECRET, "tenantgate-audit-secret")
        val timeoutMillis = read(scope, "requestTimeoutMillis", ENV_TIMEOUT, "2000").toLongOrNull() ?: 2000L

        return AuditForwardingConfig(
            auditServiceBaseUrl = auditServiceBaseUrl.trimEnd('/'),
            tokenEndpointUrl = tokenEndpointUrl,
            clientId = clientId,
            clientSecret = clientSecret,
            requestTimeoutMillis = timeoutMillis
        )
    }

    private fun read(scope: Config.Scope?, propertyName: String, envName: String, defaultValue: String): String {
        val fromScope = scope?.get(propertyName)
        if (!fromScope.isNullOrBlank()) {
            return fromScope
        }

        val fromEnv = System.getenv(envName)
        if (!fromEnv.isNullOrBlank()) {
            return fromEnv
        }

        return defaultValue
    }
}
