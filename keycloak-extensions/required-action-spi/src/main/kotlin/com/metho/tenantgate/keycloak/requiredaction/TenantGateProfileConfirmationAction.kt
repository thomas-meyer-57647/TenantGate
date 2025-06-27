package com.metho.tenantgate.keycloak.requiredaction

import jakarta.ws.rs.core.MediaType
import jakarta.ws.rs.core.Response
import org.keycloak.Config
import org.keycloak.authentication.RequiredActionContext
import org.keycloak.authentication.RequiredActionFactory
import org.keycloak.authentication.RequiredActionProvider
import org.keycloak.component.ComponentValidationException
import org.keycloak.models.KeycloakSession
import org.keycloak.models.RealmModel
import org.keycloak.models.UserModel
import org.keycloak.provider.ProviderConfigProperty

class TenantGateProfileConfirmationAction : RequiredActionProvider {

    private val policy = ProfileConfirmationPolicy()

    override fun evaluateTriggers(context: RequiredActionContext) {
        val confirmed = context.user.getFirstAttribute(CONFIRMED_ATTRIBUTE)?.equals("true", ignoreCase = true) == true
        val decision = policy.decide(
            tenantId = context.user.getFirstAttribute("tenant_id"),
            department = context.user.getFirstAttribute("department"),
            riskLevel = context.user.getFirstAttribute("risk_level"),
            confirmed = confirmed
        )

        if (decision.requiresAction) {
            context.user.addRequiredAction(PROVIDER_ID)
        }
    }

    override fun requiredActionChallenge(context: RequiredActionContext) {
        val html = """
            <html>
              <head><title>TenantGate Profilprüfung</title></head>
              <body>
                <h1>Profil bestätigen</h1>
                <p>Bitte bestätige die folgenden Profildaten vor der vollständigen Nutzung.</p>
                <ul>
                  <li>Tenant: ${escape(context.user.getFirstAttribute("tenant_id"))}</li>
                  <li>Department: ${escape(context.user.getFirstAttribute("department"))}</li>
                  <li>Risk Level: ${escape(context.user.getFirstAttribute("risk_level"))}</li>
                </ul>
                <form method="post" action="${escape(context.getActionUrl().toString())}">
                  <label>
                    <input type="checkbox" name="confirm" value="yes" />
                    Ich bestätige meine Profildaten.
                  </label>
                  <button type="submit">Bestätigen</button>
                </form>
              </body>
            </html>
        """.trimIndent()

        context.challenge(
            Response.ok(html)
                .type(MediaType.TEXT_HTML_TYPE)
                .build()
        )
    }

    override fun processAction(context: RequiredActionContext) {
        val formData = context.httpRequest.decodedFormParameters
        val confirmed = formData.getFirst("confirm") == "yes"

        if (!confirmed) {
            context.challenge(
                Response.ok(
                    """
                    <html>
                      <body>
                        <p>Die Profilbestätigung ist erforderlich.</p>
                        <form method="post" action="${escape(context.getActionUrl().toString())}">
                          <label>
                            <input type="checkbox" name="confirm" value="yes" />
                            Ich bestätige meine Profildaten.
                          </label>
                          <button type="submit">Bestätigen</button>
                        </form>
                      </body>
                    </html>
                    """.trimIndent()
                ).type(MediaType.TEXT_HTML_TYPE).build()
            )
            return
        }

        context.user.setSingleAttribute(CONFIRMED_ATTRIBUTE, "true")
        context.user.setSingleAttribute(CONFIRMED_AT_ATTRIBUTE, System.currentTimeMillis().toString())
        context.user.removeRequiredAction(PROVIDER_ID)
        context.success()
    }

    override fun close() {
    }

    companion object {
        const val PROVIDER_ID = "tenantgate-profile-confirmation"
        private const val CONFIRMED_ATTRIBUTE = "profile_confirmed"
        private const val CONFIRMED_AT_ATTRIBUTE = "profile_confirmed_at"

        private fun escape(value: String?): String {
            return value
                ?.replace("&", "&amp;")
                ?.replace("<", "&lt;")
                ?.replace(">", "&gt;")
                ?.replace("\"", "&quot;")
                ?: ""
        }
    }
}

class TenantGateProfileConfirmationActionFactory : RequiredActionFactory {

    override fun create(session: KeycloakSession): RequiredActionProvider = TenantGateProfileConfirmationAction()

    override fun getId(): String = TenantGateProfileConfirmationAction.PROVIDER_ID

    override fun getDisplayText(): String = "TenantGate Profile Confirmation"

    override fun init(config: Config.Scope) {
    }

    override fun postInit(factory: org.keycloak.models.KeycloakSessionFactory) {
    }

    override fun close() {
    }

    override fun isConfigurable(): Boolean = false

    override fun isOneTimeAction(): Boolean = true

    override fun validateConfig(session: KeycloakSession, realm: RealmModel, model: org.keycloak.models.RequiredActionConfigModel) {
        if (model.alias?.isNotBlank() == true && model.alias != getId()) {
            throw ComponentValidationException("unexpected required action alias")
        }
    }

    override fun getConfigMetadata(): List<ProviderConfigProperty> = emptyList()
}
