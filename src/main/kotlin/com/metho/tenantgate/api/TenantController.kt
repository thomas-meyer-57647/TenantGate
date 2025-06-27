package com.metho.tenantgate.api

import com.metho.tenantgate.security.TenantAccessGuard
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.security.core.Authentication
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api")
class TenantController(
    private val tenantAccessGuard: TenantAccessGuard
) {

    @GetMapping("/me")
    @PreAuthorize("@tenantAccessGuard.hasTenant(authentication)")
    fun me(authentication: Authentication): TenantProfileResponse {
        val jwt = authentication.asJwt()
        val token = jwt.token
        return TenantProfileResponse(
            subject = token.subject,
            username = token.getClaimAsString("preferred_username"),
            tenantId = tenantAccessGuard.tenantId(authentication)
                ?: throw IllegalStateException("tenant_id is required for authenticated access"),
            roles = tenantAccessGuard.roles(authentication),
            permissions = tenantAccessGuard.permissions(authentication),
            department = token.getClaimAsString("department"),
            riskLevel = token.getClaimAsString("risk_level")
        )
    }

    @GetMapping("/admin/overview")
    @PreAuthorize("@tenantAccessGuard.hasTenant(authentication) and @tenantAccessGuard.hasTenantAdmin(authentication)")
    fun admin(authentication: Authentication): Map<String, Any?> {
        val jwt = authentication.asJwt()
        val token = jwt.token
        return mapOf(
            "message" to "tenant-admin access granted",
            "tenantId" to tenantAccessGuard.tenantId(authentication),
            "subject" to token.subject,
            "roles" to tenantAccessGuard.roles(authentication).sorted(),
            "permissions" to tenantAccessGuard.permissions(authentication).sorted()
        )
    }

    private fun Authentication.asJwt(): JwtAuthenticationToken {
        return this as? JwtAuthenticationToken
            ?: throw IllegalStateException("JWT authentication is required")
    }
}
