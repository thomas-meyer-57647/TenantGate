package com.metho.tenantgate.project

data class ProjectEntity(
    val id: Long,
    val tenantId: String,
    var name: String,
    var description: String?,
    val members: MutableSet<String> = linkedSetOf()
)
