package com.metho.tenantgate.keycloak.authenticator

class StepUpPolicy(
    private val config: StepUpPolicyConfig = StepUpPolicyConfig.defaults()
) {

    fun decide(context: StepUpContext?): StepUpDecision {
        if (context == null) {
            return StepUpDecision(required = true, reason = "missing_user")
        }

        val riskLevel = context.riskLevel?.trim()?.lowercase()
        if (!riskLevel.isNullOrBlank() && riskLevel in config.triggerRiskLevels) {
            return StepUpDecision(required = true, reason = "risk_level:$riskLevel")
        }

        val matchedRole = config.sensitiveRoles.firstOrNull { it in context.roles }
        if (matchedRole != null) {
            return StepUpDecision(required = true, reason = "role:$matchedRole")
        }

        return StepUpDecision(required = false)
    }

    fun expectedCode(context: StepUpContext?): String? {
        return context?.stepUpCode?.trim()?.takeIf { it.isNotBlank() }
    }
}
