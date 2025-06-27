package com.metho.tenantgate.keycloak.userstorage

interface LegacyUserSource {
    fun findByUsername(username: String): LegacyUserRecord?
    fun findByEmail(email: String): LegacyUserRecord?
    fun findByIdentity(identity: LegacyUserIdentity): LegacyUserRecord?
}
