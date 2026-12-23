package com.zaneschepke.wireguardautotunnel.domain.model

/**
 * Global fail-over settings. All thresholds are clamped on read via [clamp].
 *
 * [recentFailovers] is a comma-separated list of wall-clock ms of recent fail-overs, used for the
 * sliding-window budget. [lastFailoverElapsedMs] + [bootId] anchor the monotonic min-interval
 * across process restarts; wall clock covers reboots.
 */
data class FailoverSettings(
    val id: Int = 0,
    val enabled: Boolean = true, // Ben 2026-12-22: ON by default
    val failureThresholdSec: Int = 180,
    val recoveryAttemptsThreshold: Int = 8,
    val minFailoverIntervalSec: Int = 300,
    val perTunnelCooldownSec: Int = 1800,
    val maxFailoversPerWindow: Int = 3,
    val windowSec: Int = 21600,
    val lastFailoverWallMs: Long = 0L,
    val lastFailoverElapsedMs: Long = 0L,
    val bootId: String = "",
    val recentFailovers: List<Long> = emptyList(),
    val failbackHoldDownSec: Int = 1800,
    val maxFailbackAttempts: Int = 2,
) {
    fun clamp(): FailoverSettings =
        copy(
            // floor 180s: below WireGuard RekeyAfterTime(120s)+margin the health check
            // phantom-fires on healthy tunnels (round-1 C-2 / r3b S-2/S-8)
            failureThresholdSec = failureThresholdSec.coerceIn(180, 3600),
            recoveryAttemptsThreshold = recoveryAttemptsThreshold.coerceIn(1, 64),
            minFailoverIntervalSec = minFailoverIntervalSec.coerceIn(60, 86400),
            perTunnelCooldownSec = perTunnelCooldownSec.coerceIn(300, 86400),
            maxFailoversPerWindow = maxFailoversPerWindow.coerceIn(1, 10),
            windowSec = windowSec.coerceIn(600, 604800),
            failbackHoldDownSec = failbackHoldDownSec.coerceIn(300, 86400),
            maxFailbackAttempts = maxFailbackAttempts.coerceIn(1, 10),
        )
}
