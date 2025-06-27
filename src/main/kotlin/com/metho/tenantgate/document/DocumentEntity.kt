package com.metho.tenantgate.document

data class DocumentEntity(
    val id: Long,
    val tenantId: String,
    var title: String,
    var content: String,
    var published: Boolean = false,
    val sharedWith: MutableSet<String> = linkedSetOf()
)
