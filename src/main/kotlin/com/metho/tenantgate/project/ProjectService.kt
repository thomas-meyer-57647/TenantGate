package com.metho.tenantgate.project

import com.metho.tenantgate.security.TenantAccessGuard
import org.springframework.security.access.AccessDeniedException
import org.springframework.security.core.Authentication
import org.springframework.stereotype.Service

@Service
class ProjectService(
    private val repository: ProjectRepository,
    private val tenantAccessGuard: TenantAccessGuard
) {

    fun list(authentication: Authentication): List<ProjectResponse> {
        val tenantId = tenantId(authentication)
        requireReadAccess(authentication)
        return repository.listByTenant(tenantId).map { it.toResponse() }
    }

    fun get(authentication: Authentication, projectId: Long): ProjectResponse {
        val tenantId = tenantId(authentication)
        requireReadAccess(authentication)
        return repository.findByTenantAndId(tenantId, projectId)?.toResponse()
            ?: throw ProjectNotFoundException(projectId)
    }

    fun create(authentication: Authentication, request: CreateProjectRequest): ProjectResponse {
        val tenantId = tenantId(authentication)
        requireWriteAccess(authentication)
        validateName(request.name)
        return repository.create(tenantId, request.name.trim(), request.description?.trim())
            .toResponse()
    }

    fun update(authentication: Authentication, projectId: Long, request: UpdateProjectRequest): ProjectResponse {
        val tenantId = tenantId(authentication)
        requireWriteAccess(authentication)
        validateName(request.name)
        return repository.update(tenantId, projectId, request.name.trim(), request.description?.trim())
            ?.toResponse()
            ?: throw ProjectNotFoundException(projectId)
    }

    fun delete(authentication: Authentication, projectId: Long) {
        val tenantId = tenantId(authentication)
        requireAdminAccess(authentication)
        if (!repository.delete(tenantId, projectId)) {
            throw ProjectNotFoundException(projectId)
        }
    }

    fun addMember(authentication: Authentication, projectId: Long, request: AddProjectMemberRequest): ProjectResponse {
        val tenantId = tenantId(authentication)
        requireAdminAccess(authentication)
        validateMemberId(request.memberId)
        return repository.addMember(tenantId, projectId, request.memberId.trim())
            ?.toResponse()
            ?: throw ProjectNotFoundException(projectId)
    }

    fun removeMember(authentication: Authentication, projectId: Long, memberId: String): ProjectResponse {
        val tenantId = tenantId(authentication)
        requireAdminAccess(authentication)
        validateMemberId(memberId)
        return repository.removeMember(tenantId, projectId, memberId.trim())
            ?.toResponse()
            ?: throw ProjectNotFoundException(projectId)
    }

    private fun tenantId(authentication: Authentication): String {
        return tenantAccessGuard.tenantId(authentication)
            ?: throw AccessDeniedException("tenant_id is required for project access")
    }

    private fun requireReadAccess(authentication: Authentication) {
        if (!tenantAccessGuard.hasTenantRead(authentication)) {
            throw AccessDeniedException("read access required")
        }
    }

    private fun requireWriteAccess(authentication: Authentication) {
        if (!tenantAccessGuard.hasTenantWrite(authentication)) {
            throw AccessDeniedException("write access required")
        }
    }

    private fun requireAdminAccess(authentication: Authentication) {
        if (!tenantAccessGuard.hasTenantAdmin(authentication)) {
            throw AccessDeniedException("tenant admin access required")
        }
    }

    private fun validateName(name: String) {
        if (name.isBlank()) {
            throw IllegalArgumentException("project name must not be blank")
        }
    }

    private fun validateMemberId(memberId: String) {
        if (memberId.isBlank()) {
            throw IllegalArgumentException("memberId must not be blank")
        }
    }

    private fun ProjectEntity.toResponse(): ProjectResponse {
        return ProjectResponse(
            id = id,
            tenantId = tenantId,
            name = name,
            description = description,
            members = members.toList()
        )
    }
}
