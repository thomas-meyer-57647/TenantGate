package com.metho.tenantgate.audit

import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/audit")
class AuditController(
    private val auditService: AuditService
) {

    @GetMapping("/events")
    @PreAuthorize("@tenantAccessGuard.hasTenant(authentication) and @tenantAccessGuard.hasAuditRead(authentication)")
    fun list(
        authentication: Authentication,
        @RequestParam(required = false) eventType: String?
    ): AuditQueryResponse {
        return AuditQueryResponse(items = auditService.list(authentication, eventType))
    }

    @GetMapping("/events/{eventId}")
    @PreAuthorize("@tenantAccessGuard.hasTenant(authentication) and @tenantAccessGuard.hasAuditRead(authentication)")
    fun get(
        authentication: Authentication,
        @PathVariable eventId: Long
    ): AuditEventResponse {
        return auditService.get(authentication, eventId)
    }

    @PostMapping("/events")
    @PreAuthorize("@tenantAccessGuard.hasTenant(authentication) and @tenantAccessGuard.hasAuditWrite(authentication)")
    fun ingest(
        authentication: Authentication,
        @RequestBody request: AuditIngestRequest
    ): AuditEventResponse {
        return auditService.ingest(authentication, request)
    }
}
