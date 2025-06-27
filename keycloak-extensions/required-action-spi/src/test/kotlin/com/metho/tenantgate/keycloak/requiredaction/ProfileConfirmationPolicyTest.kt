package com.metho.tenantgate.keycloak.requiredaction

import org.junit.jupiter.api.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class ProfileConfirmationPolicyTest {

    private val policy = ProfileConfirmationPolicy()

    @Test
    fun `requires action when profile not confirmed`() {
        val decision = policy.decide("tenant-alpha", "platform", "low", false)
        assertTrue(decision.requiresAction)
    }

    @Test
    fun `does not require action when already confirmed`() {
        val decision = policy.decide("tenant-alpha", "platform", "low", true)
        assertFalse(decision.requiresAction)
    }

    @Test
    fun `missing tenant id still requires action conservatively`() {
        val decision = policy.decide(null, "platform", "low", false)
        assertTrue(decision.requiresAction)
    }
}
