package com.metho.tenantgate.keycloak.authenticator

data class StepUpPolicyConfig(
    val sensitiveRoles: Set<String>,
    val triggerRiskLevels: Set<String>,
    val stepUpCodeAttribute: String,
    val stepUpFormField: String,
    val completedNote: String
) {
    companion object {
        fun defaults(): StepUpPolicyConfig {
            return StepUpPolicyConfig(
                sensitiveRoles = setOf("tenant_admin"),
                triggerRiskLevels = setOf("high", "critical"),
                stepUpCodeAttribute = "step_up_code",
                stepUpFormField = "totp",
                completedNote = "tenantgate.stepup.completed"
            )
        }
    }
}

data class StepUpDecision(
    val required: Boolean,
    val reason: String? = null
)

data class StepUpContext(
    val riskLevel: String?,
    val roles: Set<String>,
    val stepUpCode: String?
)
