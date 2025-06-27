package com.metho.tenantgate.project

import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/projects")
class ProjectController(
    private val projectService: ProjectService
) {

    @GetMapping
    @PreAuthorize("@tenantAccessGuard.hasTenant(authentication) and @tenantAccessGuard.hasTenantRead(authentication)")
    fun list(authentication: Authentication): List<ProjectResponse> {
        return projectService.list(authentication)
    }

    @GetMapping("/{projectId}")
    @PreAuthorize("@tenantAccessGuard.hasTenant(authentication) and @tenantAccessGuard.hasTenantRead(authentication)")
    fun get(
        authentication: Authentication,
        @PathVariable projectId: Long
    ): ProjectResponse {
        return projectService.get(authentication, projectId)
    }

    @PostMapping
    @PreAuthorize("@tenantAccessGuard.hasTenant(authentication) and @tenantAccessGuard.hasTenantWrite(authentication)")
    fun create(
        authentication: Authentication,
        @RequestBody request: CreateProjectRequest
    ): ProjectResponse {
        return projectService.create(authentication, request)
    }

    @PutMapping("/{projectId}")
    @PreAuthorize("@tenantAccessGuard.hasTenant(authentication) and @tenantAccessGuard.hasTenantWrite(authentication)")
    fun update(
        authentication: Authentication,
        @PathVariable projectId: Long,
        @RequestBody request: UpdateProjectRequest
    ): ProjectResponse {
        return projectService.update(authentication, projectId, request)
    }

    @DeleteMapping("/{projectId}")
    @PreAuthorize("@tenantAccessGuard.hasTenant(authentication) and @tenantAccessGuard.hasTenantAdmin(authentication)")
    fun delete(
        authentication: Authentication,
        @PathVariable projectId: Long
    ) {
        projectService.delete(authentication, projectId)
    }

    @PostMapping("/{projectId}/members")
    @PreAuthorize("@tenantAccessGuard.hasTenant(authentication) and @tenantAccessGuard.hasTenantAdmin(authentication)")
    fun addMember(
        authentication: Authentication,
        @PathVariable projectId: Long,
        @RequestBody request: AddProjectMemberRequest
    ): ProjectResponse {
        return projectService.addMember(authentication, projectId, request)
    }

    @DeleteMapping("/{projectId}/members/{memberId}")
    @PreAuthorize("@tenantAccessGuard.hasTenant(authentication) and @tenantAccessGuard.hasTenantAdmin(authentication)")
    fun removeMember(
        authentication: Authentication,
        @PathVariable projectId: Long,
        @PathVariable memberId: String
    ): ProjectResponse {
        return projectService.removeMember(authentication, projectId, memberId)
    }
}
