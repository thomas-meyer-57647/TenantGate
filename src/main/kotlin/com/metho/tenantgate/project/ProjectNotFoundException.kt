package com.metho.tenantgate.project

import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.ResponseStatus

@ResponseStatus(HttpStatus.NOT_FOUND)
class ProjectNotFoundException(projectId: Long) : RuntimeException("Project $projectId not found in tenant scope")
