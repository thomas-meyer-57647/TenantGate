package com.metho.tenantgate.audit

import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.ResponseStatus

@ResponseStatus(HttpStatus.NOT_FOUND)
class AuditNotFoundException(eventId: Long) : RuntimeException("Audit event $eventId not found in tenant scope")
