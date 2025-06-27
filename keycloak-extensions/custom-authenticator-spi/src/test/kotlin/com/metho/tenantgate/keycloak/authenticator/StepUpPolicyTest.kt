package com.metho.tenantgate.keycloak.authenticator

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class StepUpPolicyTest {

    private val policy = StepUpPolicy()

    @Test
    fun `high risk level requires step-up`() {
        val decision = policy.decide(
            StepUpContext(
                riskLevel = "high",
                roles = setOf("viewer"),
                stepUpCode = "246810"
            )
        )

        assertTrue(decision.required)
        assertEquals("risk_level:high", decision.reason)
    }

    @Test
    fun `tenant admin role requires step-up`() {
        val decision = policy.decide(
            StepUpContext(
                riskLevel = "low",
                roles = setOf("tenant_admin"),
                stepUpCode = "246810"
            )
        )

        assertTrue(decision.required)
        assertEquals("role:tenant_admin", decision.reason)
    }

    @Test
    fun `viewer with low risk does not require step-up`() {
        val decision = policy.decide(
            StepUpContext(
                riskLevel = "low",
                roles = setOf("viewer"),
                stepUpCode = "246810"
            )
        )

        assertFalse(decision.required)
    }
}
