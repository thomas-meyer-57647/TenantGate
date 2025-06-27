package com.metho.tenantgate.document

import com.metho.tenantgate.security.TenantAccessGuard
import org.springframework.security.access.AccessDeniedException
import org.springframework.security.core.Authentication
import org.springframework.stereotype.Service

@Service
class DocumentService(
    private val repository: DocumentRepository,
    private val tenantAccessGuard: TenantAccessGuard
) {

    fun list(authentication: Authentication): List<DocumentResponse> {
        val tenantId = tenantId(authentication)
        requireReadAccess(authentication)
        return repository.listByTenant(tenantId).map { it.toResponse() }
    }

    fun get(authentication: Authentication, documentId: Long): DocumentResponse {
        val tenantId = tenantId(authentication)
        requireReadAccess(authentication)
        return repository.findByTenantAndId(tenantId, documentId)?.toResponse()
            ?: throw DocumentNotFoundException(documentId)
    }

    fun create(authentication: Authentication, request: CreateDocumentRequest): DocumentResponse {
        val tenantId = tenantId(authentication)
        requireWriteAccess(authentication)
        validateTitle(request.title)
        validateContent(request.content)
        return repository.create(tenantId, request.title.trim(), request.content.trim()).toResponse()
    }

    fun update(authentication: Authentication, documentId: Long, request: UpdateDocumentRequest): DocumentResponse {
        val tenantId = tenantId(authentication)
        requireWriteAccess(authentication)
        validateTitle(request.title)
        validateContent(request.content)
        return repository.update(tenantId, documentId, request.title.trim(), request.content.trim())?.toResponse()
            ?: throw DocumentNotFoundException(documentId)
    }

    fun publish(authentication: Authentication, documentId: Long): DocumentResponse {
        val tenantId = tenantId(authentication)
        requirePublishAccess(authentication)
        return repository.publish(tenantId, documentId)?.toResponse()
            ?: throw DocumentNotFoundException(documentId)
    }

    fun listByTenantForInternalUse(tenantId: String): List<DocumentResponse> {
        return repository.listByTenant(tenantId).map { it.toResponse() }
    }

    private fun tenantId(authentication: Authentication): String {
        return tenantAccessGuard.tenantId(authentication)
            ?: throw AccessDeniedException("tenant_id is required for document access")
    }

    private fun requireReadAccess(authentication: Authentication) {
        if (!tenantAccessGuard.hasTenantRead(authentication)) {
            throw AccessDeniedException("read access required")
        }
    }

    private fun requireWriteAccess(authentication: Authentication) {
        if (!tenantAccessGuard.hasDocumentWrite(authentication)) {
            throw AccessDeniedException("write access required")
        }
    }

    private fun requirePublishAccess(authentication: Authentication) {
        if (!tenantAccessGuard.hasDocumentPublish(authentication)) {
            throw AccessDeniedException("publish access required")
        }
    }

    private fun validateTitle(title: String) {
        if (title.isBlank()) {
            throw IllegalArgumentException("title must not be blank")
        }
    }

    private fun validateContent(content: String) {
        if (content.isBlank()) {
            throw IllegalArgumentException("content must not be blank")
        }
    }

    private fun DocumentEntity.toResponse(): DocumentResponse {
        return DocumentResponse(
            id = id,
            tenantId = tenantId,
            title = title,
            content = content,
            published = published,
            sharedWith = sharedWith.toList(),
            permissions = listOf("document:read", "document:write", "document:publish")
        )
    }
}
