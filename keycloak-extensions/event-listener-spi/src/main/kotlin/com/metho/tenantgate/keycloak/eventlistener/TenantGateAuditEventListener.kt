package com.metho.tenantgate.keycloak.eventlistener

import com.fasterxml.jackson.databind.ObjectMapper
import org.keycloak.Config
import org.keycloak.events.Event
import org.keycloak.events.EventListenerProvider
import org.keycloak.events.EventListenerProviderFactory
import org.keycloak.events.admin.AdminEvent
import org.keycloak.models.KeycloakSession
import org.keycloak.models.KeycloakSessionFactory
import org.keycloak.provider.ProviderConfigProperty
import java.util.logging.Logger

class TenantGateAuditEventListener(
    private val mapper: KeycloakAuditEventMapper,
    private val transport: AuditTransport
) : EventListenerProvider {

    override fun onEvent(event: Event) {
        val payload = mapper.map(event)
        if (payload == null) {
            logger.fine(String.format("Ignoring event type=%s because no tenant could be resolved", event.type?.name))
            return
        }

        logger.fine(
            String.format(
                "Forwarding login event type=%s tenantId=%s actorId=%s clientId=%s",
                payload.eventType,
                payload.tenantId,
                payload.actorId,
                payload.clientId
            )
        )
        transport.send(payload)
    }

    override fun onEvent(event: AdminEvent, includeRepresentation: Boolean) {
        val payload = mapper.map(event, includeRepresentation)
        if (payload == null) {
            logger.warning(
                String.format(
                    "Ignoring admin event resourceType=%s operationType=%s because no tenant could be resolved",
                    event.resourceTypeAsString ?: event.resourceType?.name,
                    event.operationType?.name
                )
            )
            return
        }

        logger.fine(
            String.format(
                "Forwarding admin event type=%s tenantId=%s actorId=%s targetType=%s targetId=%s",
                payload.eventType,
                payload.tenantId,
                payload.actorId,
                payload.targetType,
                payload.targetId
            )
        )
        transport.send(payload)
    }

    override fun close() {
        // synchronous transports do not hold resources
    }

    companion object {
        private val logger: Logger = Logger.getLogger(TenantGateAuditEventListener::class.java.name)
    }
}

class TenantGateAuditEventListenerFactory : EventListenerProviderFactory {

    private lateinit var config: AuditForwardingConfig
    private lateinit var objectMapper: ObjectMapper
    private lateinit var transport: AuditTransport

    override fun init(config: Config.Scope) {
        this.config = AuditForwardingConfigLoader.load(config)
        this.objectMapper = ObjectMapper().findAndRegisterModules()
        this.transport = createTransport(this.config, this.objectMapper)
    }

    override fun postInit(factory: KeycloakSessionFactory) {
        // nothing to initialize
    }

    override fun create(session: KeycloakSession): EventListenerProvider {
        val resolver = KeycloakTenantContextResolver(session, objectMapper)
        val mapper = KeycloakAuditEventMapper(resolver)
        return TenantGateAuditEventListener(mapper, transport)
    }

    override fun close() {
        // no-op
    }

    override fun getId(): String = PROVIDER_ID

    override fun getConfigMetadata(): List<ProviderConfigProperty> = listOf(
        stringProperty("auditServiceBaseUrl", "Audit Service URL", "Base URL of the TenantGate audit-service"),
        stringProperty("tokenEndpointUrl", "Token Endpoint URL", "Keycloak token endpoint for client-credentials flow"),
        stringProperty("clientId", "Client ID", "Confidential client used for audit forwarding"),
        stringProperty("clientSecret", "Client Secret", "Secret of the confidential audit client"),
        stringProperty("requestTimeoutMillis", "Request Timeout (ms)", "HTTP timeout for token and event calls")
    )

    private fun createTransport(config: AuditForwardingConfig, objectMapper: ObjectMapper): AuditTransport {
        if (!config.forwardingEnabled) {
            return NoopAuditTransport("missing audit forwarding configuration")
        }

        return HttpAuditTransport(
            config = config,
            tokenProvider = ClientCredentialsTokenProvider(config, objectMapper),
            objectMapper = objectMapper
        )
    }

    private fun stringProperty(name: String, label: String, helpText: String): ProviderConfigProperty {
        return ProviderConfigProperty().apply {
            this.name = name
            this.label = label
            this.helpText = helpText
            this.type = ProviderConfigProperty.STRING_TYPE
        }
    }

    companion object {
        const val PROVIDER_ID = "tenantgate-audit-listener"
    }
}
