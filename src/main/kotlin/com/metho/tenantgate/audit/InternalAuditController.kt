package com.metho.tenantgate.audit

import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/internal/audit")
class InternalAuditController(
    private val auditService: AuditService
) {

    @PostMapping("/events")
    @PreAuthorize("@tenantAccessGuard.hasInternalAuditClient(authentication)")
    fun ingest(
        authentication: Authentication,
        @RequestBody request: InternalAuditIngestRequest
    ): AuditEventResponse {
        return auditService.ingestInternal(request)
    }
}
