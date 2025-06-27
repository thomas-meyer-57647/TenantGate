package com.metho.tenantgate.legacyuser

import com.metho.tenantgate.security.TenantAccessGuard
import org.springframework.security.access.AccessDeniedException
import org.springframework.security.core.Authentication
import org.springframework.stereotype.Service

@Service
class LegacyUserService(
    private val repository: LegacyUserRepository,
    private val mapper: LegacyUserMapper,
    private val tenantAccessGuard: TenantAccessGuard
) {

    fun list(authentication: Authentication): List<LegacyUserResponse> {
        val tenantId = tenantId(authentication)
        requireAdminAccess(authentication)
        return repository.listByTenant(tenantId).map { mapper.toSourceResponse(it) }
    }

    fun get(authentication: Authentication, legacyUserId: String): LegacyUserResponse {
        val tenantId = tenantId(authentication)
        requireAdminAccess(authentication)
        return repository.findByTenantAndLegacyUserId(tenantId, legacyUserId)
            ?.let { mapper.toSourceResponse(it) }
            ?: throw LegacyUserNotFoundException(legacyUserId)
    }

    fun preview(authentication: Authentication, legacyUserId: String): LegacyUserMappingResponse {
        val tenantId = tenantId(authentication)
        requireAdminAccess(authentication)
        val record = repository.findByTenantAndLegacyUserId(tenantId, legacyUserId)
            ?: throw LegacyUserNotFoundException(legacyUserId)
        return mapper.preview(record)
    }

    fun findByUsername(username: String): LegacyUserResponse? {
        return repository.findUniqueByUsername(username)?.let { mapper.toSourceResponse(it) }
    }

    fun findByEmail(email: String): LegacyUserResponse? {
        return repository.findUniqueByEmail(email)?.let { mapper.toSourceResponse(it) }
    }

    fun listForTenant(tenantId: String): List<LegacyUserRecord> {
        return repository.listByTenant(tenantId)
    }

    fun findRawForTenant(tenantId: String, legacyUserId: String): LegacyUserRecord? {
        return repository.findByTenantAndLegacyUserId(tenantId, legacyUserId)
    }

    fun previewForTenant(tenantId: String, legacyUserId: String): LegacyUserMappingResponse {
        val record = findRawForTenant(tenantId, legacyUserId)
            ?: throw LegacyUserNotFoundException(legacyUserId)
        return mapper.preview(record)
    }

    fun map(record: LegacyUserRecord): LegacyUserTarget {
        return mapper.map(record)
    }

    fun toSourceResponse(record: LegacyUserRecord): LegacyUserResponse {
        return mapper.toSourceResponse(record)
    }

    fun supportedMappings(): List<LegacyRoleMapping> {
        return mapper.supportedMappings()
    }

    private fun tenantId(authentication: Authentication): String {
        return tenantAccessGuard.tenantId(authentication)
            ?: throw AccessDeniedException("tenant_id is required for legacy user access")
    }

    private fun requireAdminAccess(authentication: Authentication) {
        if (!tenantAccessGuard.hasTenantAdmin(authentication)) {
            throw AccessDeniedException("tenant admin access required")
        }
    }
}
