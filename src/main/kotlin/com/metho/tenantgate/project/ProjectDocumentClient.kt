package com.metho.tenantgate.project

import com.metho.tenantgate.document.DocumentServiceClient
import org.springframework.stereotype.Service

@Service
open class ProjectDocumentClient(
    private val documentServiceClient: DocumentServiceClient
) {

    open fun fetchDocumentsForTenant(tenantId: String): String {
        return documentServiceClient.listDocumentsForTenant(tenantId)
    }
}
