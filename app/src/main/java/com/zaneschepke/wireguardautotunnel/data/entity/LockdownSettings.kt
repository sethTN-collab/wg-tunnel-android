package com.zaneschepke.wireguardautotunnel.data.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "lockdown_settings")
data class LockdownSettings(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "enabled", defaultValue = "0") val enabled: Boolean = false,
    @ColumnInfo(name = "bypass_lan", defaultValue = "0") val bypassLan: Boolean = false,
    @ColumnInfo(name = "metered", defaultValue = "0") val metered: Boolean = false,
    @ColumnInfo(name = "dual_stack", defaultValue = "0") val dualStack: Boolean = false,
    // Ben 2026-12-27 TunBridge fork: zero-touch kill-switch automation (master flag, default OFF
    // so other devices are unchanged; Ben enables per-device to test).
    @ColumnInfo(name = "automation_enabled", defaultValue = "0") val automationEnabled: Boolean = false,
    @ColumnInfo(name = "unprotected_network_ssids", defaultValue = "[]")
    val unprotectedNetworkSSIDs: List<String> = emptyList(),
    @ColumnInfo(name = "pause_until_elapsed_ms", defaultValue = "0") val pauseUntilElapsedMs: Long = 0,
    @ColumnInfo(name = "pause_unprotected", defaultValue = "0") val pauseUnprotected: Boolean = false,
)
