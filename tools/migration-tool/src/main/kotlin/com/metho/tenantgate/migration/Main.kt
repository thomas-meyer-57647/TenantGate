package com.metho.tenantgate.migration

fun main(args: Array<String>) {
    Main.main(args)
}

object Main {
    @JvmStatic
    fun main(args: Array<String>) {
    val options = MigrationCliOptions.parse(args)
    val source = when (options.sourceMode.lowercase()) {
        "http" -> HttpLegacyUserSource(
            baseUrl = options.httpBaseUrl,
            tokenUrl = options.tokenUrl,
            clientId = options.clientId,
            clientSecret = options.clientSecret,
            timeoutMs = options.timeoutMs
        )
        else -> MockLegacyUserSource()
    }

    val report = MigrationTool(source).run(options.tenants, dryRun = options.dryRun)
    println("processed=${report.processed} ready=${report.ready} manual_review_required=${report.manualReviewRequired}")
    }
}

data class MigrationCliOptions(
    val sourceMode: String = "mock",
    val tenants: List<String> = listOf("tenant-alpha"),
    val dryRun: Boolean = true,
    val httpBaseUrl: String = "http://host.docker.internal:8080",
    val tokenUrl: String = "http://localhost:8080/realms/tenantgate/protocol/openid-connect/token",
    val clientId: String = "tenantgate-legacy-user-reader",
    val clientSecret: String = "",
    val timeoutMs: Long = 2000
) {
    companion object {
        fun parse(args: Array<String>): MigrationCliOptions {
            val values = args.mapNotNull { arg ->
                val index = arg.indexOf('=')
                if (!arg.startsWith("--") || index < 0) null else arg.substring(2, index) to arg.substring(index + 1)
            }.toMap()

            return MigrationCliOptions(
                sourceMode = values["source"] ?: "mock",
                tenants = values["tenants"]?.split(",")?.map { it.trim() }?.filter { it.isNotBlank() } ?: listOf("tenant-alpha"),
                dryRun = values["dryRun"]?.toBooleanStrictOrNull() ?: true,
                httpBaseUrl = values["httpBaseUrl"] ?: "http://host.docker.internal:8080",
                tokenUrl = values["tokenUrl"] ?: "http://localhost:8080/realms/tenantgate/protocol/openid-connect/token",
                clientId = values["clientId"] ?: "tenantgate-legacy-user-reader",
                clientSecret = values["clientSecret"] ?: "",
                timeoutMs = values["timeoutMs"]?.toLongOrNull() ?: 2000
            )
        }
    }
}
