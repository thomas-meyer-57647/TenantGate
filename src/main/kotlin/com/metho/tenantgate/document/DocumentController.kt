package com.metho.tenantgate.document

import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/documents")
class DocumentController(
    private val documentService: DocumentService
) {

    @GetMapping
    @PreAuthorize("@tenantAccessGuard.hasTenant(authentication) and @tenantAccessGuard.hasTenantRead(authentication)")
    fun list(authentication: Authentication): List<DocumentResponse> {
        return documentService.list(authentication)
    }

    @GetMapping("/{documentId}")
    @PreAuthorize("@tenantAccessGuard.hasTenant(authentication) and @tenantAccessGuard.hasTenantRead(authentication)")
    fun get(
        authentication: Authentication,
        @PathVariable documentId: Long
    ): DocumentResponse {
        return documentService.get(authentication, documentId)
    }

    @PostMapping
    @PreAuthorize("@tenantAccessGuard.hasTenant(authentication) and @tenantAccessGuard.hasDocumentWrite(authentication)")
    fun create(
        authentication: Authentication,
        @RequestBody request: CreateDocumentRequest
    ): DocumentResponse {
        return documentService.create(authentication, request)
    }

    @PutMapping("/{documentId}")
    @PreAuthorize("@tenantAccessGuard.hasTenant(authentication) and @tenantAccessGuard.hasDocumentWrite(authentication)")
    fun update(
        authentication: Authentication,
        @PathVariable documentId: Long,
        @RequestBody request: UpdateDocumentRequest
    ): DocumentResponse {
        return documentService.update(authentication, documentId, request)
    }

    @PostMapping("/{documentId}/publish")
    @PreAuthorize("@tenantAccessGuard.hasTenant(authentication) and @tenantAccessGuard.hasDocumentPublish(authentication)")
    fun publish(
        authentication: Authentication,
        @PathVariable documentId: Long
    ): DocumentResponse {
        return documentService.publish(authentication, documentId)
    }
}
