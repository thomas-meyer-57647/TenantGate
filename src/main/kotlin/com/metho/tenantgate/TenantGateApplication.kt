package com.metho.tenantgate

import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.context.properties.ConfigurationPropertiesScan
import org.springframework.boot.runApplication

@SpringBootApplication
@ConfigurationPropertiesScan
class TenantGateApplication

fun main(args: Array<String>) {
    runApplication<TenantGateApplication>(*args)
}
