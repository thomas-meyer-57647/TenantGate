package com.metho.tenantgate.keycloak.protocolmapper

import org.keycloak.models.ClientSessionContext
import org.keycloak.models.KeycloakSession
import org.keycloak.models.ProtocolMapperModel
import org.keycloak.models.UserSessionModel
import org.keycloak.protocol.ProtocolMapper
import org.keycloak.protocol.oidc.OIDCLoginProtocol
import org.keycloak.protocol.oidc.mappers.AbstractOIDCProtocolMapper
import org.keycloak.protocol.oidc.mappers.OIDCAccessTokenMapper
import org.keycloak.representations.AccessToken

class TenantClaimsProtocolMapper : AbstractOIDCProtocolMapper(), OIDCAccessTokenMapper {

    override fun transformAccessToken(
        token: AccessToken,
        mappingModel: ProtocolMapperModel,
        session: KeycloakSession,
        userSession: UserSessionModel,
        clientSessionCtx: ClientSessionContext
    ): AccessToken {
        val user = userSession.user
        val resolved = resolver.resolve(
            TenantClaimSource(
                tenantIdAttribute = user.getFirstAttribute("tenant_id"),
                permissionsAttributeValues = user.getAttributeStream("permissions")
                    .map { it.trim() }
                    .filter { it.isNotBlank() }
                    .toList(),
                departmentAttribute = user.getFirstAttribute("department"),
                riskLevelAttribute = user.getFirstAttribute("risk_level"),
                realmRoles = user.getRealmRoleMappingsStream()
                    .map { it.name }
                    .filter { it.isNotBlank() }
                    .toList()
                    .toSet()
            )
        )

        token.otherClaims["tenant_id"] = resolved.tenantId
        token.otherClaims["permissions"] = resolved.permissions
        token.otherClaims["department"] = resolved.department
        token.otherClaims["risk_level"] = resolved.riskLevel
        return token
    }

    override fun getDisplayType(): String = "TenantGate Claims Protocol Mapper"

    override fun getDisplayCategory(): String = TOKEN_MAPPER_CATEGORY

    override fun getHelpText(): String =
        "Adds tenant_id, permissions, department, and risk_level to access tokens."

    override fun getConfigProperties() = emptyList<org.keycloak.provider.ProviderConfigProperty>()

    override fun getId(): String = PROVIDER_ID

    override fun getProtocol(): String = OIDCLoginProtocol.LOGIN_PROTOCOL

    companion object {
        const val PROVIDER_ID = "tenantgate-claims-protocol-mapper"
        private val resolver = TenantClaimResolver()
    }
}
