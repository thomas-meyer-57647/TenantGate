package com.metho.tenantgate.document

import org.springframework.stereotype.Repository
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

@Repository
class DocumentRepository {

    private val sequence = AtomicLong(0)
    private val documents = ConcurrentHashMap<Long, DocumentEntity>()

    init {
        val tenantAlpha = DocumentEntity(
            id = sequence.incrementAndGet(),
            tenantId = "tenant-alpha",
            title = "Tenant Alpha Handbook",
            content = "Initial document for tenant-alpha",
            published = false
        )
        tenantAlpha.sharedWith += "demo-admin"
        documents[tenantAlpha.id] = tenantAlpha

        val tenantBeta = DocumentEntity(
            id = sequence.incrementAndGet(),
            tenantId = "tenant-beta",
            title = "Tenant Beta Draft",
            content = "Initial document for tenant-beta",
            published = false
        )
        documents[tenantBeta.id] = tenantBeta
    }

    fun listByTenant(tenantId: String): List<DocumentEntity> {
        return documents.values
            .filter { it.tenantId == tenantId }
            .sortedBy { it.id }
    }

    fun findByTenantAndId(tenantId: String, id: Long): DocumentEntity? {
        return documents[id]?.takeIf { it.tenantId == tenantId }
    }

    fun create(tenantId: String, title: String, content: String): DocumentEntity {
        val document = DocumentEntity(
            id = sequence.incrementAndGet(),
            tenantId = tenantId,
            title = title,
            content = content
        )
        documents[document.id] = document
        return document
    }

    fun update(tenantId: String, id: Long, title: String, content: String): DocumentEntity? {
        val document = findByTenantAndId(tenantId, id) ?: return null
        document.title = title
        document.content = content
        return document
    }

    fun publish(tenantId: String, id: Long): DocumentEntity? {
        val document = findByTenantAndId(tenantId, id) ?: return null
        document.published = true
        return document
    }
}
