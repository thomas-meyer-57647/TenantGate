package com.metho.tenantgate.project

data class ProjectResponse(
    val id: Long,
    val tenantId: String,
    val name: String,
    val description: String?,
    val members: List<String>
)

data class CreateProjectRequest(
    val name: String,
    val description: String? = null
)

data class UpdateProjectRequest(
    val name: String,
    val description: String? = null
)

data class AddProjectMemberRequest(
    val memberId: String
)
