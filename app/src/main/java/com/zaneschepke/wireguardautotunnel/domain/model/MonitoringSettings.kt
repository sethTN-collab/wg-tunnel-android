package com.zaneschepke.wireguardautotunnel.domain.model

data class MonitoringSettings(
    val id: Int = 0,
    val isLocalLogsEnabled: Boolean = false,
    val tunnelStatisticsEnabled: Boolean = true,
    val tunnelStatisticsPollInterval: Int = 3,
    val seamlessRecoveryEnabled: Boolean = true,
    val seamlessRecoveryBounceDelaySec: Int = 30,
    val ddnsRecoveryEnabled: Boolean = true, // app-wide DDNS recovery (Ben 2026-12-22, default ON)
)
