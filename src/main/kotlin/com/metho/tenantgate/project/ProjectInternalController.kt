package com.metho.tenantgate.project

import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/internal/projects")
class ProjectInternalController(
    private val documentClient: ProjectDocumentClient
) {

    @GetMapping("/{tenantId}/documents")
    @PreAuthorize("@tenantAccessGuard.hasInternalProjectClient(authentication)")
    fun documentsForTenant(
        @PathVariable tenantId: String
    ): ResponseEntity<String> {
        return ResponseEntity.ok(documentClient.fetchDocumentsForTenant(tenantId))
    }
}
