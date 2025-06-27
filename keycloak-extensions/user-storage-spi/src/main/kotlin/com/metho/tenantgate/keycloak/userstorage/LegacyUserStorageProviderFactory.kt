package com.metho.tenantgate.keycloak.userstorage

import org.keycloak.component.ComponentModel
import org.keycloak.component.ComponentValidationException
import org.keycloak.Config
import org.keycloak.models.RealmModel
import org.keycloak.models.KeycloakSession
import org.keycloak.models.KeycloakSessionFactory
import org.keycloak.provider.ProviderConfigProperty
import org.keycloak.storage.UserStorageProviderFactory

class LegacyUserStorageProviderFactory : UserStorageProviderFactory<LegacyUserStorageProvider> {

    override fun getId(): String = "tenantgate-legacy-user-storage"

    override fun create(session: KeycloakSession, model: ComponentModel): LegacyUserStorageProvider {
        val config = LegacyUserStorageConfig.from(model)
        val source: LegacyUserSource = when (config.source.lowercase()) {
            "http" -> HttpLegacyUserSource(
                baseUrl = config.httpBaseUrl,
                tokenUrl = config.tokenUrl,
                clientId = config.clientId,
                clientSecret = config.clientSecret,
                timeoutMs = config.timeoutMs
            )
            else -> MockLegacyUserSource()
        }
        return LegacyUserStorageProvider(session, model, source, LegacyUserAttributeMapper())
    }

    override fun init(config: Config.Scope) {
    }

    override fun postInit(factory: KeycloakSessionFactory) {
    }

    override fun close() {
    }

    override fun validateConfiguration(session: KeycloakSession, realm: RealmModel, model: ComponentModel) {
        val config = LegacyUserStorageConfig.from(model)
        if (config.source.equals("http", ignoreCase = true) && config.clientSecret.isBlank()) {
            throw ComponentValidationException("clientSecret is required when source=http")
        }
    }

    override fun getConfigProperties(): List<ProviderConfigProperty> {
        return listOf(
            ProviderConfigProperty("source", "Source", "mock or http", ProviderConfigProperty.STRING_TYPE, "mock"),
            ProviderConfigProperty("httpBaseUrl", "HTTP Base URL", "Base URL of the legacy-user-service", ProviderConfigProperty.STRING_TYPE, "http://host.docker.internal:8080"),
            ProviderConfigProperty("tokenUrl", "Token URL", "Keycloak token endpoint for client credentials", ProviderConfigProperty.STRING_TYPE, "http://localhost:8080/realms/tenantgate/protocol/openid-connect/token"),
            ProviderConfigProperty("clientId", "Client ID", "Client credentials client", ProviderConfigProperty.STRING_TYPE, "tenantgate-legacy-user-reader"),
            ProviderConfigProperty("clientSecret", "Client Secret", "Client secret for the legacy reader client", ProviderConfigProperty.STRING_TYPE, ""),
            ProviderConfigProperty("timeoutMs", "Timeout (ms)", "HTTP timeout in milliseconds", ProviderConfigProperty.STRING_TYPE, "2000")
        )
    }
}
