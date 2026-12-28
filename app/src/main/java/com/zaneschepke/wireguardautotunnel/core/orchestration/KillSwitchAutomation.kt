package com.zaneschepke.wireguardautotunnel.core.orchestration

import android.os.SystemClock
import co.touchlab.kermit.Logger
import com.zaneschepke.networkmonitor.ActiveNetwork
import com.zaneschepke.networkmonitor.StableNetworkEngine
import com.zaneschepke.wireguardautotunnel.domain.model.LockdownSettings
import com.zaneschepke.wireguardautotunnel.core.tunnel.TunnelProvider
import com.zaneschepke.wireguardautotunnel.domain.repository.LockdownSettingsRepository
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private val log = Logger.withTag("KillSwitchAutomation")

/**
 * TunBridge fork (Ben 2026-12-27): zero-touch kill-switch automation.
 *
 * Master flag [LockdownSettings.automationEnabled] defaults OFF — devices that never enable it
 * behave exactly as upstream (manual kill switch). When ON (Ben's device, for testing):
 *  - active timed pause with unprotected=true  → kill switch OFF for the pause window
 *  - active timed pause protected              → kill switch ON
 *  - current Wi-Fi SSID in unprotectedNetworkSSIDs → kill switch OFF on that network
 *  - everything else (cellular, unknown Wi-Fi, no network) → kill switch ON (block = safe)
 */
object KillSwitchAutomation {

    fun desiredKillSwitchEnabled(
        settings: LockdownSettings,
        activeSsid: String?,
        nowElapsedMs: Long = SystemClock.elapsedRealtime(),
    ): Boolean {
        if (!settings.automationEnabled) return settings.enabled
        if (settings.pauseUntilElapsedMs > 0 && nowElapsedMs < settings.pauseUntilElapsedMs) {
            return !settings.pauseUnprotected
        }
        if (activeSsid != null &&
            settings.unprotectedNetworkSSIDs.any { it.equals(activeSsid.trim('"'), ignoreCase = true) }
        ) {
            return false
        }
        return true
    }

    fun pauseActive(settings: LockdownSettings, nowElapsedMs: Long = SystemClock.elapsedRealtime()): Boolean =
        settings.pauseUntilElapsedMs > 0 && nowElapsedMs < settings.pauseUntilElapsedMs
}

/**
 * Applies the kill switch whenever the desired state changes (network change, settings change,
 * pause expiry), and enforces timed pauses: while paused, any tunnel that comes up (e.g. from
 * auto-tunnel) is stopped again; when the pause expires it is cleared and auto-tunnel may resume.
 */
class KillSwitchAutomationCoordinator(
    private val networkEngine: StableNetworkEngine,
    private val lockdownSettingsRepository: LockdownSettingsRepository,
    private val tunnelCoordinator: TunnelCoordinator,
    private val tunnelProvider: TunnelProvider,
    private val dispatcher: CoroutineDispatcher,
) {
    private var lastApplied: Boolean? = null
    private var started = false

    fun start(scope: CoroutineScope) {
        if (started) return
        started = true
        // Re-evaluate on network + settings changes
        scope.launch(dispatcher) {
            val ssidFlow =
                networkEngine.stableState
                    .map { (it?.state?.activeNetwork as? ActiveNetwork.Wifi)?.ssid }
                    .distinctUntilChanged()
            combine(ssidFlow, lockdownSettingsRepository.flow) { ssid, settings -> ssid to settings }
                .collectLatest { (ssid, settings) ->
                    val now = SystemClock.elapsedRealtime()
                    if (settings.pauseUntilElapsedMs > 0 && now >= settings.pauseUntilElapsedMs) {
                        // pause expired → clear it; next emission re-evaluates
                        lockdownSettingsRepository.upsert(
                            settings.copy(pauseUntilElapsedMs = 0, pauseUnprotected = false)
                        )
                        log.i { "VPN pause expired, resuming normal automation" }
                        return@collectLatest
                    }
                    applyIfChanged(settings, ssid, now)
                }
        }
        // 30s ticker: pause enforcement (keep tunnel down while paused) + re-check
        scope.launch(dispatcher) {
            while (isActive) {
                delay(30_000)
                val settings = lockdownSettingsRepository.getLockdownSettings()
                if (!KillSwitchAutomation.pauseActive(settings)) continue
                val desired = !settings.pauseUnprotected
                applyIfChanged(settings, currentSsid(), SystemClock.elapsedRealtime())
                if (desired) {
                    // protected pause: also make sure no tunnel is up (kill switch blocks, but
                    // stopping avoids a blackholed tunnel UI)
                    val status = tunnelProvider.backendStatus.value
                    if (status.activeTunnels.isNotEmpty()) {
                        log.i { "pause active: stopping tunnel that came up during pause" }
                        tunnelCoordinator.stopActiveTunnels()
                    }
                }
            }
        }
    }

    private suspend fun currentSsid(): String? =
        (networkEngine.stableState.value?.state?.activeNetwork as? ActiveNetwork.Wifi)?.ssid

    private suspend fun applyIfChanged(settings: LockdownSettings, ssid: String?, now: Long) {
        if (!settings.automationEnabled) return
        val desired = KillSwitchAutomation.desiredKillSwitchEnabled(settings, ssid, now)
        if (desired == lastApplied) return
        lastApplied = desired
        val applied = tunnelCoordinator.applyKillSwitch(settings.copy(enabled = desired))
        if (applied.isFailure) {
            log.w(applied.exceptionOrNull()) { "kill switch automation apply failed" }
        } else {
            log.i { "kill switch automation applied: enabled=$desired (ssid=$ssid)" }
        }
    }
}
