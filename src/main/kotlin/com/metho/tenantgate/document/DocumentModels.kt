package com.metho.tenantgate.document

data class DocumentResponse(
    val id: Long,
    val tenantId: String,
    val title: String,
    val content: String,
    val published: Boolean,
    val sharedWith: List<String>,
    val permissions: List<String>
)

data class CreateDocumentRequest(
    val title: String,
    val content: String
)

data class UpdateDocumentRequest(
    val title: String,
    val content: String
)
