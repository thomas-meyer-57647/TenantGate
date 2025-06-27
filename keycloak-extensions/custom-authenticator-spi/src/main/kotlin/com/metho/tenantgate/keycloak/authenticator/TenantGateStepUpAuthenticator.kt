package com.metho.tenantgate.keycloak.authenticator

import org.keycloak.authentication.AuthenticationFlowContext
import org.keycloak.authentication.AuthenticationFlowError
import org.keycloak.authentication.Authenticator
import org.keycloak.models.KeycloakSession
import org.keycloak.models.RealmModel
import org.keycloak.models.UserModel
import org.keycloak.provider.ProviderConfigProperty

class TenantGateStepUpAuthenticator(
    private val policy: StepUpPolicy,
    private val config: StepUpPolicyConfig
) : Authenticator {

    override fun authenticate(context: AuthenticationFlowContext) {
        val stepUpContext = context.toStepUpContext()
        val decision = policy.decide(stepUpContext)

        if (!decision.required) {
            context.success()
            return
        }

        if (isCompleted(context)) {
            context.success()
            return
        }

        context.forceChallenge(
            context.form()
                .setAttribute("stepUpRequired", true)
                .setAttribute("stepUpReason", decision.reason ?: "security_policy")
                .setError("stepUpRequired")
                .createLoginTotp()
        )
    }

    override fun action(context: AuthenticationFlowContext) {
        val stepUpContext = context.toStepUpContext()
        val user = context.user ?: run {
            context.failure(AuthenticationFlowError.INVALID_USER)
            return
        }

        val expectedCode = policy.expectedCode(stepUpContext)
        if (expectedCode.isNullOrBlank()) {
            context.failure(AuthenticationFlowError.CREDENTIAL_SETUP_REQUIRED)
            return
        }

        val submittedCode = context.httpRequest.decodedFormParameters.getFirst(policyCodeField())
            ?.trim()
            .orEmpty()

        if (submittedCode == expectedCode) {
            markCompleted(context)
            context.success()
            return
        }

        context.failureChallenge(
            AuthenticationFlowError.INVALID_CREDENTIALS,
            context.form()
                .setAttribute("stepUpRequired", true)
                .setAttribute("stepUpReason", policy.decide(stepUpContext).reason ?: "security_policy")
                .setError("invalidStepUpCode")
                .createLoginTotp()
        )
    }

    override fun requiresUser(): Boolean = true

    override fun configuredFor(session: KeycloakSession, realm: RealmModel, user: UserModel): Boolean {
        return true
    }

    override fun setRequiredActions(session: KeycloakSession, realm: RealmModel, user: UserModel) {
        // no required action; the step-up is enforced inline in the flow
    }

    override fun close() {
        // nothing to release
    }

    private fun markCompleted(context: AuthenticationFlowContext) {
        context.authenticationSession.setAuthNote(completedNote(), "true")
    }

    private fun isCompleted(context: AuthenticationFlowContext): Boolean {
        return context.authenticationSession.getAuthNote(completedNote()) == "true"
    }

    private fun policyCodeField(): String {
        return config.stepUpFormField
    }

    private fun completedNote(): String {
        return config.completedNote
    }

    private fun AuthenticationFlowContext.toStepUpContext(): StepUpContext {
        val currentUser = user
        return StepUpContext(
            riskLevel = currentUser?.getFirstAttribute("risk_level")?.trim(),
            roles = currentUser?.getRealmRoleMappingsStream()
                ?.map { it.name }
                ?.filter { it.isNotBlank() }
                ?.toList()
                ?.toSet()
                .orEmpty(),
            stepUpCode = currentUser?.getFirstAttribute(config.stepUpCodeAttribute)
        )
    }
}

class TenantGateStepUpAuthenticatorFactory : org.keycloak.authentication.AuthenticatorFactory {

    private lateinit var config: StepUpPolicyConfig

    override fun init(config: org.keycloak.Config.Scope) {
        this.config = loadConfig(config)
    }

    override fun postInit(factory: org.keycloak.models.KeycloakSessionFactory) {
        // no-op
    }

    override fun create(session: KeycloakSession): Authenticator {
        return TenantGateStepUpAuthenticator(StepUpPolicy(config), config)
    }

    override fun close() {
        // no-op
    }

    override fun getId(): String = PROVIDER_ID

    override fun getDisplayType(): String = "TenantGate Step-up Authenticator"

    override fun getReferenceCategory(): String = "password"

    override fun isConfigurable(): Boolean = true

    override fun isUserSetupAllowed(): Boolean = false

    override fun getRequirementChoices() = org.keycloak.models.AuthenticationExecutionModel.Requirement.values()

    override fun getHelpText(): String {
        return "Triggers a conservative step-up challenge for high risk levels or sensitive roles."
    }

    override fun getConfigProperties(): MutableList<ProviderConfigProperty> = mutableListOf(
        stringProperty("sensitiveRoles", "Sensitive Roles", "Comma-separated realm roles that must step up"),
        stringProperty("triggerRiskLevels", "Trigger Risk Levels", "Comma-separated risk levels that require step-up"),
        stringProperty("stepUpCodeAttribute", "Step-up Code Attribute", "User attribute that stores the step-up code"),
        stringProperty("stepUpFormField", "Step-up Form Field", "Field name expected in the TOTP step-up form")
    )

    private fun loadConfig(scope: org.keycloak.Config.Scope): StepUpPolicyConfig {
        val defaults = StepUpPolicyConfig.defaults()
        return StepUpPolicyConfig(
            sensitiveRoles = readSet(scope, "sensitiveRoles", defaults.sensitiveRoles),
            triggerRiskLevels = readSet(scope, "triggerRiskLevels", defaults.triggerRiskLevels),
            stepUpCodeAttribute = scope.get("stepUpCodeAttribute", defaults.stepUpCodeAttribute),
            stepUpFormField = scope.get("stepUpFormField", defaults.stepUpFormField),
            completedNote = defaults.completedNote
        )
    }

    private fun readSet(scope: org.keycloak.Config.Scope, key: String, default: Set<String>): Set<String> {
        val raw = scope.get(key)?.takeIf { it.isNotBlank() } ?: return default
        return raw.split(",")
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .toSet()
    }

    private fun stringProperty(name: String, label: String, helpText: String): org.keycloak.provider.ProviderConfigProperty {
        return org.keycloak.provider.ProviderConfigProperty().apply {
            this.name = name
            this.label = label
            this.helpText = helpText
            this.type = org.keycloak.provider.ProviderConfigProperty.STRING_TYPE
        }
    }

    companion object {
        const val PROVIDER_ID = "tenantgate-step-up-authenticator"
    }
}
