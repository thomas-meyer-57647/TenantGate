package com.metho.tenantgate.security

import org.springframework.security.core.Authentication
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken
import org.springframework.stereotype.Component

@Component("tenantAccessGuard")
class TenantAccessGuard {

    fun hasTenant(authentication: Authentication?): Boolean = tenantId(authentication) != null

    fun hasTenantAdmin(authentication: Authentication?): Boolean {
        val roles = roles(authentication)
        val permissions = permissions(authentication)
        return "tenant_admin" in roles || "tenant:admin" in permissions
    }

    fun hasTenantRead(authentication: Authentication?): Boolean {
        val roles = roles(authentication)
        val permissions = permissions(authentication)
        return "viewer" in roles ||
            "editor" in roles ||
            "tenant_admin" in roles ||
            "tenant:read" in permissions ||
            "tenant:write" in permissions ||
            "tenant:admin" in permissions
    }

    fun hasTenantWrite(authentication: Authentication?): Boolean {
        val roles = roles(authentication)
        val permissions = permissions(authentication)
        return "editor" in roles ||
            "tenant_admin" in roles ||
            "tenant:write" in permissions ||
            "tenant:admin" in permissions
    }

    fun hasDocumentWrite(authentication: Authentication?): Boolean {
        val roles = roles(authentication)
        return "editor" in roles || "tenant_admin" in roles || hasPermission(authentication, "document:write")
    }

    fun hasDocumentPublish(authentication: Authentication?): Boolean {
        val roles = roles(authentication)
        return "tenant_admin" in roles || "document_publisher" in roles || hasPermission(authentication, "document:publish")
    }

    fun hasAuditRead(authentication: Authentication?): Boolean {
        val roles = roles(authentication)
        return "tenant_admin" in roles || "audit_admin" in roles || hasPermission(authentication, "audit:read")
    }

    fun hasAuditWrite(authentication: Authentication?): Boolean {
        val roles = roles(authentication)
        return "tenant_admin" in roles ||
            "audit_writer" in roles ||
            hasPermission(authentication, "audit:write")
    }

    fun hasInternalAuditClient(authentication: Authentication?): Boolean {
        return clientIds(authentication).contains("tenantgate-audit-listener")
    }

    fun hasInternalLegacyClient(authentication: Authentication?): Boolean {
        return clientIds(authentication).contains("tenantgate-legacy-user-reader")
    }

    fun hasInternalProjectClient(authentication: Authentication?): Boolean {
        return clientIds(authentication).contains("tenantgate-project-service")
    }

    fun hasPermission(authentication: Authentication?, permission: String): Boolean {
        return permissions(authentication).contains(permission)
    }

    fun tenantId(authentication: Authentication?): String? {
        val jwt = jwt(authentication) ?: return null
        return jwt.token.getClaimAsString("tenant_id")?.takeIf { it.isNotBlank() }
    }

    fun roles(authentication: Authentication?): Set<String> {
        val jwtAuthentication = authentication as? JwtAuthenticationToken ?: return emptySet()
        return jwtAuthentication.authorities
            .mapNotNull { it.authority }
            .filter { it.startsWith("ROLE_") }
            .map { it.removePrefix("ROLE_") }
            .toSet()
    }

    fun permissions(authentication: Authentication?): Set<String> {
        val jwtAuthentication = authentication as? JwtAuthenticationToken ?: return emptySet()
        val fromAuthorities = jwtAuthentication.authorities
            .mapNotNull { it.authority }
            .filter { it.startsWith("PERM_") }
            .map { it.removePrefix("PERM_") }
            .toSet()
        if (fromAuthorities.isNotEmpty()) {
            return fromAuthorities
        }

        val permissionsClaim = jwtAuthentication.token.claims["permissions"] ?: return emptySet()
        return when (permissionsClaim) {
            is String -> (permissionsClaim as String).split(",")
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .toSet()

            is Collection<*> -> (permissionsClaim as Collection<*>)
                .mapNotNull { it as? String }
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .toSet()

            else -> emptySet()
        }
    }

    fun clientIds(authentication: Authentication?): Set<String> {
        val jwtAuthentication = authentication as? JwtAuthenticationToken ?: return emptySet()
        return jwtAuthentication.authorities
            .mapNotNull { it.authority }
            .filter { it.startsWith("CLIENT_") }
            .map { it.removePrefix("CLIENT_") }
            .toSet()
    }

    private fun jwt(authentication: Authentication?): JwtAuthenticationToken? {
        return authentication as? JwtAuthenticationToken
    }
}
