package com.metho.tenantgate.legacyuser

import org.springframework.http.HttpStatus
import org.springframework.web.bind.annotation.ResponseStatus

@ResponseStatus(HttpStatus.NOT_FOUND)
class LegacyUserNotFoundException(legacyUserId: String) :
    RuntimeException("Legacy user $legacyUserId not found in tenant scope")

@ResponseStatus(HttpStatus.BAD_REQUEST)
class LegacyUserDataIncompleteException(message: String) : RuntimeException(message)

