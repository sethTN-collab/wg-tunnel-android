package com.zaneschepke.wireguardautotunnel.core.orchestration

import com.zaneschepke.wireguardautotunnel.domain.model.LockdownSettings
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class KillSwitchAutomationTest {

    private fun settings(
        automation: Boolean = true,
        enabled: Boolean = false,
        unprotected: List<String> = emptyList(),
        pauseUntil: Long = 0,
        pauseUnprotected: Boolean = false,
    ) = LockdownSettings(
        enabled = enabled,
        automationEnabled = automation,
        unprotectedNetworkSSIDs = unprotected,
        pauseUntilElapsedMs = pauseUntil,
        pauseUnprotected = pauseUnprotected,
    )

    @Test fun `automation off keeps manual setting`() {
        assertFalse(KillSwitchAutomation.desiredKillSwitchEnabled(settings(automation = false, enabled = false), "Home", 1000))
        assertTrue(KillSwitchAutomation.desiredKillSwitchEnabled(settings(automation = false, enabled = true), "Home", 1000))
    }

    @Test fun `automation on blocks everywhere by default incl cellular`() {
        assertTrue(KillSwitchAutomation.desiredKillSwitchEnabled(settings(), null, 1000))       // cellular
        assertTrue(KillSwitchAutomation.desiredKillSwitchEnabled(settings(), "CoffeeShop", 1000))
        assertTrue(KillSwitchAutomation.desiredKillSwitchEnabled(settings(), null, 0))           // no network
    }

    @Test fun `whitelisted ssid is unprotected`() {
        val s = settings(unprotected = listOf("HomeWifi", "Inflight"))
        assertFalse(KillSwitchAutomation.desiredKillSwitchEnabled(s, "HomeWifi", 1000))
        assertFalse(KillSwitchAutomation.desiredKillSwitchEnabled(s, "\"Inflight\"", 1000)) // quoted ssid
        assertTrue(KillSwitchAutomation.desiredKillSwitchEnabled(s, "Other", 1000))
    }

    @Test fun `pause protected blocks, pause unprotected allows, expired pause ignored`() {
        assertTrue(KillSwitchAutomation.desiredKillSwitchEnabled(settings(pauseUntil = 5000, pauseUnprotected = false), null, 1000))
        assertFalse(KillSwitchAutomation.desiredKillSwitchEnabled(settings(pauseUntil = 5000, pauseUnprotected = true), null, 1000))
        assertTrue(KillSwitchAutomation.desiredKillSwitchEnabled(settings(pauseUntil = 5000, pauseUnprotected = true), null, 6000)) // expired
    }

    @Test fun `pauseActive`() {
        assertTrue(KillSwitchAutomation.pauseActive(settings(pauseUntil = 5000), 1000))
        assertFalse(KillSwitchAutomation.pauseActive(settings(pauseUntil = 5000), 6000))
        assertFalse(KillSwitchAutomation.pauseActive(settings(pauseUntil = 0), 1000))
    }
}
