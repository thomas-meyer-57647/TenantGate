package com.metho.tenantgate.legacyuser

import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/internal/legacy-users")
class InternalLegacyUserController(
    private val legacyUserService: LegacyUserService
) {

    @GetMapping("/by-username/{username}")
    @PreAuthorize("@tenantAccessGuard.hasInternalLegacyClient(authentication)")
    fun byUsername(@PathVariable username: String): ResponseEntity<LegacyUserResponse> {
        return legacyUserService.findByUsername(username)?.let { ResponseEntity.ok(it) }
            ?: ResponseEntity.notFound().build()
    }

    @GetMapping("/by-email/{email}")
    @PreAuthorize("@tenantAccessGuard.hasInternalLegacyClient(authentication)")
    fun byEmail(@PathVariable email: String): ResponseEntity<LegacyUserResponse> {
        return legacyUserService.findByEmail(email)?.let { ResponseEntity.ok(it) }
            ?: ResponseEntity.notFound().build()
    }

    @GetMapping("/by-tenant/{tenantId}")
    @PreAuthorize("@tenantAccessGuard.hasInternalLegacyClient(authentication)")
    fun byTenant(
        @PathVariable tenantId: String
    ): ResponseEntity<List<LegacyUserResponse>> {
        return ResponseEntity.ok(
            legacyUserService.listForTenant(tenantId).map { legacyUserService.toSourceResponse(it) }
        )
    }

    @GetMapping("/{tenantId}/{legacyUserId}")
    @PreAuthorize("@tenantAccessGuard.hasInternalLegacyClient(authentication)")
    fun byTenantAndId(
        @PathVariable tenantId: String,
        @PathVariable legacyUserId: String
    ): ResponseEntity<LegacyUserResponse> {
        return legacyUserService.findRawForTenant(tenantId, legacyUserId)
            ?.let { ResponseEntity.ok(legacyUserService.toSourceResponse(it)) }
            ?: ResponseEntity.notFound().build()
    }
}
