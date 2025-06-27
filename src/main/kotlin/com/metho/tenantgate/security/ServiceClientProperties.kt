package com.metho.tenantgate.security

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties(prefix = "tenantgate.services.document")
data class DocumentServiceClientProperties(
    var baseUrl: String = "http://localhost:8080",
    var tokenUrl: String = "http://localhost:8080/realms/tenantgate/protocol/openid-connect/token",
    var clientId: String = "tenantgate-project-service",
    var clientSecret: String = "tenantgate-project-secret",
    var timeoutMs: Long = 2000
)

