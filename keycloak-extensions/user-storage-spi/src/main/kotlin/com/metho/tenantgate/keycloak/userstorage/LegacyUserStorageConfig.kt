package com.metho.tenantgate.keycloak.userstorage

import org.keycloak.component.ComponentModel

data class LegacyUserStorageConfig(
    val source: String,
    val httpBaseUrl: String,
    val tokenUrl: String,
    val clientId: String,
    val clientSecret: String,
    val timeoutMs: Long
) {
    companion object {
        fun from(model: ComponentModel): LegacyUserStorageConfig {
            return LegacyUserStorageConfig(
                source = value(model, "source", "TENANTGATE_USER_STORAGE_SOURCE", "mock"),
                httpBaseUrl = value(model, "httpBaseUrl", "TENANTGATE_USER_STORAGE_HTTP_BASE_URL", "http://host.docker.internal:8080"),
                tokenUrl = value(model, "tokenUrl", "TENANTGATE_USER_STORAGE_TOKEN_URL", "http://localhost:8080/realms/tenantgate/protocol/openid-connect/token"),
                clientId = value(model, "clientId", "TENANTGATE_USER_STORAGE_CLIENT_ID", "tenantgate-legacy-user-reader"),
                clientSecret = value(model, "clientSecret", "TENANTGATE_USER_STORAGE_CLIENT_SECRET", ""),
                timeoutMs = value(model, "timeoutMs", "TENANTGATE_USER_STORAGE_TIMEOUT_MS", "2000").toLong()
            )
        }

        private fun value(model: ComponentModel, key: String, envKey: String, defaultValue: String): String {
            return model.getConfig().getFirst(key)
                ?: System.getenv(envKey)
                ?: defaultValue
        }
    }
}
