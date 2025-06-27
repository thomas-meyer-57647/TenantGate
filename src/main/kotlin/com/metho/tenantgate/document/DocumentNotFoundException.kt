package com.metho.tenantgate.document

import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.ResponseStatus

@ResponseStatus(HttpStatus.NOT_FOUND)
class DocumentNotFoundException(documentId: Long) : RuntimeException("Document $documentId not found in tenant scope")
