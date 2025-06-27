package com.metho.tenantgate.legacyuser

import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/legacy-users")
class LegacyUserController(
    private val legacyUserService: LegacyUserService
) {

    @GetMapping
    @PreAuthorize("@tenantAccessGuard.hasTenant(authentication) and @tenantAccessGuard.hasTenantAdmin(authentication)")
    fun list(authentication: Authentication): List<LegacyUserResponse> {
        return legacyUserService.list(authentication)
    }

    @GetMapping("/{legacyUserId}")
    @PreAuthorize("@tenantAccessGuard.hasTenant(authentication) and @tenantAccessGuard.hasTenantAdmin(authentication)")
    fun get(
        authentication: Authentication,
        @PathVariable legacyUserId: String
    ): LegacyUserResponse {
        return legacyUserService.get(authentication, legacyUserId)
    }

    @GetMapping("/{legacyUserId}/mapping")
    @PreAuthorize("@tenantAccessGuard.hasTenant(authentication) and @tenantAccessGuard.hasTenantAdmin(authentication)")
    fun preview(
        authentication: Authentication,
        @PathVariable legacyUserId: String
    ): LegacyUserMappingResponse {
        return legacyUserService.preview(authentication, legacyUserId)
    }
}

