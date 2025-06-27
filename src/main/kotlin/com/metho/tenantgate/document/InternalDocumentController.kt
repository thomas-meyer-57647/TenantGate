package com.metho.tenantgate.document

import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/internal/documents")
class InternalDocumentController(
    private val documentService: DocumentService
) {

    @GetMapping("/tenant/{tenantId}")
    @PreAuthorize("@tenantAccessGuard.hasInternalProjectClient(authentication)")
    fun documentsByTenant(
        @PathVariable tenantId: String
    ): ResponseEntity<List<DocumentResponse>> {
        return ResponseEntity.ok(documentService.listByTenantForInternalUse(tenantId))
    }
}
