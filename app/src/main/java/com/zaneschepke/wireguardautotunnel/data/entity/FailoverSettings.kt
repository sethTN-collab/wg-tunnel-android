package com.zaneschepke.wireguardautotunnel.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "failover_settings")
data class FailoverSettings(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    // Ben 2026-12-22: fail-over ON by default.
    @ColumnInfo(name = "enabled", defaultValue = "1") val enabled: Boolean = true,
    @ColumnInfo(name = "failure_threshold_sec", defaultValue = "180")
    val failureThresholdSec: Int = 180,
    @ColumnInfo(name = "recovery_attempts_threshold", defaultValue = "8")
    val recoveryAttemptsThreshold: Int = 8,
    @ColumnInfo(name = "min_failover_interval_sec", defaultValue = "300")
    val minFailoverIntervalSec: Int = 300,
    @ColumnInfo(name = "per_tunnel_cooldown_sec", defaultValue = "1800")
    val perTunnelCooldownSec: Int = 1800,
    @ColumnInfo(name = "max_failovers_per_window", defaultValue = "3")
    val maxFailoversPerWindow: Int = 3,
    @ColumnInfo(name = "window_sec", defaultValue = "21600") val windowSec: Int = 21600,
    @ColumnInfo(name = "last_failover_wall_ms", defaultValue = "0")
    val lastFailoverWallMs: Long = 0L,
    @ColumnInfo(name = "last_failover_elapsed_ms", defaultValue = "0")
    val lastFailoverElapsedMs: Long = 0L,
    @ColumnInfo(name = "boot_id", defaultValue = "") val bootId: String = "",
    @ColumnInfo(name = "recent_failovers", defaultValue = "") val recentFailovers: String = "",
    // Ben 2026-12-22: user-settable fail-back variables (UI-exposed).
    @ColumnInfo(name = "failback_hold_down_sec", defaultValue = "1800")
    val failbackHoldDownSec: Int = 1800,
    @ColumnInfo(name = "max_failback_attempts", defaultValue = "2")
    val maxFailbackAttempts: Int = 2,
)
