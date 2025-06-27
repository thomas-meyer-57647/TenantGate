package com.metho.tenantgate.keycloak.userstorage

import org.keycloak.component.ComponentModel
import org.keycloak.models.KeycloakSession
import org.keycloak.models.RealmModel
import org.keycloak.models.UserModel
import org.keycloak.storage.StorageId
import org.keycloak.storage.UserStorageProvider
import org.keycloak.storage.user.UserLookupProvider

class LegacyUserStorageProvider(
    private val session: KeycloakSession,
    private val model: ComponentModel,
    private val source: LegacyUserSource,
    private val attributeMapper: LegacyUserAttributeMapper
) : UserStorageProvider, UserLookupProvider {

    override fun close() {
    }

    override fun getUserById(realm: RealmModel, id: String): UserModel? {
        val externalId = StorageId(id).externalId ?: return null
        val identity = LegacyUserIdentity.parse(externalId) ?: return null
        val record = source.findByIdentity(identity) ?: return null
        return createAdapter(realm, record)
    }

    override fun getUserByUsername(realm: RealmModel, username: String): UserModel? {
        val record = source.findByUsername(username) ?: return null
        return createAdapter(realm, record)
    }

    override fun getUserByEmail(realm: RealmModel, email: String): UserModel? {
        val record = source.findByEmail(email) ?: return null
        return createAdapter(realm, record)
    }

    private fun createAdapter(realm: RealmModel, record: LegacyUserRecord): LegacyUserAdapter {
        return LegacyUserAdapter(session, realm, model, record, attributeMapper.map(record))
    }
}
