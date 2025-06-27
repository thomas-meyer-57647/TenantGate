package com.metho.tenantgate.keycloak.userstorage

import org.keycloak.component.ComponentModel
import org.keycloak.models.KeycloakSession
import org.keycloak.models.RealmModel
import org.keycloak.models.RoleModel
import org.keycloak.storage.ReadOnlyException
import org.keycloak.storage.StorageId
import org.keycloak.storage.adapter.AbstractUserAdapterFederatedStorage
import java.util.stream.Stream

class LegacyUserAdapter(
    session: KeycloakSession,
    realm: RealmModel,
    private val model: ComponentModel,
    private val record: LegacyUserRecord,
    private val attributes: LegacyUserAttributes
) : AbstractUserAdapterFederatedStorage(session, realm, model) {

    override fun getId(): String {
        return StorageId.keycloakId(model, LegacyUserIdentity(record.tenantId, record.legacyUserId).externalId())
    }

    override fun getUsername(): String = record.username ?: record.legacyUserId

    override fun setUsername(username: String?) {
        throw ReadOnlyException("legacy users are read-only")
    }

    override fun getFirstName(): String? = record.displayName?.trim()?.split(" ")?.firstOrNull()

    override fun getLastName(): String? = record.displayName?.trim()?.split(" ")?.drop(1)?.takeIf { it.isNotEmpty() }?.joinToString(" ")

    override fun getEmail(): String? = record.email

    override fun setEmail(email: String?) {
        throw ReadOnlyException("legacy users are read-only")
    }

    override fun isEmailVerified(): Boolean = record.email != null

    override fun setEmailVerified(verified: Boolean) {
        throw ReadOnlyException("legacy users are read-only")
    }

    override fun isEnabled(): Boolean = record.status.equals("ACTIVE", ignoreCase = true)

    override fun setEnabled(enabled: Boolean) {
        throw ReadOnlyException("legacy users are read-only")
    }

    override fun getAttributeStream(name: String?): Stream<String> {
        if (name == null) {
            return Stream.empty()
        }
        return getAttributes()[name]?.stream() ?: Stream.empty()
    }

    override fun getFirstAttribute(name: String?): String? {
        if (name == null) {
            return null
        }
        return getAttributes()[name]?.firstOrNull()
    }

    override fun setSingleAttribute(name: String?, value: String?) {
        throw ReadOnlyException("legacy users are read-only")
    }

    override fun setAttribute(name: String?, values: MutableList<String>?) {
        throw ReadOnlyException("legacy users are read-only")
    }

    override fun removeAttribute(name: String?) {
        throw ReadOnlyException("legacy users are read-only")
    }

    override fun getAttributes(): MutableMap<String, MutableList<String>> {
        return linkedMapOf(
            "tenant_id" to mutableListOf(attributes.tenantId),
            "legacy_user_id" to mutableListOf(attributes.legacyUserId),
            "source_system" to mutableListOf(attributes.sourceSystem),
            "department" to mutableListOf(attributes.department),
            "risk_level" to mutableListOf(attributes.riskLevel),
            "legacy_roles" to attributes.legacyRoles.sorted().toMutableList(),
            "permissions" to attributes.permissions.sorted().toMutableList(),
            "migration_status" to mutableListOf(attributes.migrationStatus)
        )
    }

    override fun grantRole(role: RoleModel?) {
        throw ReadOnlyException("legacy users are read-only")
    }

    override fun deleteRoleMapping(role: RoleModel?) {
        throw ReadOnlyException("legacy users are read-only")
    }

    override fun getRoleMappingsStream(): Stream<RoleModel> = Stream.empty()
}
