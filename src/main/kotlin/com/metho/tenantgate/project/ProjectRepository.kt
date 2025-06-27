package com.metho.tenantgate.project

import org.springframework.stereotype.Repository
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

@Repository
class ProjectRepository {

    private val sequence = AtomicLong(0)
    private val projects = ConcurrentHashMap<Long, ProjectEntity>()

    init {
        val demoProject = ProjectEntity(
            id = sequence.incrementAndGet(),
            tenantId = "tenant-alpha",
            name = "Tenant Alpha Documents",
            description = "Demo project for tenant-alpha",
            members = linkedSetOf("demo-admin")
        )
        projects[demoProject.id] = demoProject
    }

    fun listByTenant(tenantId: String): List<ProjectEntity> {
        return projects.values
            .filter { it.tenantId == tenantId }
            .sortedBy { it.id }
    }

    fun findByTenantAndId(tenantId: String, id: Long): ProjectEntity? {
        return projects[id]?.takeIf { it.tenantId == tenantId }
    }

    fun create(tenantId: String, name: String, description: String?): ProjectEntity {
        val project = ProjectEntity(
            id = sequence.incrementAndGet(),
            tenantId = tenantId,
            name = name,
            description = description
        )
        projects[project.id] = project
        return project
    }

    fun update(tenantId: String, id: Long, name: String, description: String?): ProjectEntity? {
        val project = findByTenantAndId(tenantId, id) ?: return null
        project.name = name
        project.description = description
        return project
    }

    fun delete(tenantId: String, id: Long): Boolean {
        val project = findByTenantAndId(tenantId, id) ?: return false
        return projects.remove(project.id) != null
    }

    fun addMember(tenantId: String, id: Long, memberId: String): ProjectEntity? {
        val project = findByTenantAndId(tenantId, id) ?: return null
        project.members += memberId
        return project
    }

    fun removeMember(tenantId: String, id: Long, memberId: String): ProjectEntity? {
        val project = findByTenantAndId(tenantId, id) ?: return null
        project.members -= memberId
        return project
    }
}
