package com.metho.tenantgate.keycloak.requiredaction

data class ProfileConfirmationDecision(
    val requiresAction: Boolean,
    val reason: String
)

class ProfileConfirmationPolicy {

    fun decide(tenantId: String?, department: String?, riskLevel: String?, confirmed: Boolean): ProfileConfirmationDecision {
        if (confirmed) {
            return ProfileConfirmationDecision(false, "profile already confirmed")
        }

        if (tenantId.isNullOrBlank()) {
            return ProfileConfirmationDecision(true, "tenant_id missing")
        }

        if (department.isNullOrBlank()) {
            return ProfileConfirmationDecision(true, "department missing")
        }

        if (riskLevel.isNullOrBlank()) {
            return ProfileConfirmationDecision(true, "risk_level missing")
        }

        return ProfileConfirmationDecision(true, "profile confirmation required")
    }
}
