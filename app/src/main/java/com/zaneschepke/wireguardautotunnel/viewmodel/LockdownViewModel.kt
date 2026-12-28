package com.zaneschepke.wireguardautotunnel.viewmodel

import androidx.lifecycle.ViewModel
import com.dokar.sonner.ToastType
import com.zaneschepke.wireguardautotunnel.R
import com.zaneschepke.wireguardautotunnel.core.orchestration.TunnelCoordinator
import com.zaneschepke.wireguardautotunnel.domain.repository.GlobalEffectRepository
import com.zaneschepke.wireguardautotunnel.domain.repository.LockdownSettingsRepository
import com.zaneschepke.wireguardautotunnel.domain.sideeffect.GlobalSideEffect
import com.zaneschepke.wireguardautotunnel.ui.state.LockdownSettingsUiState
import com.zaneschepke.wireguardautotunnel.util.StringValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.orbitmvi.orbit.OrbitContainerHost
import org.orbitmvi.orbit.viewmodel.orbitContainer

class LockdownViewModel(
    private val lockdownSettingsRepository: LockdownSettingsRepository,
    private val tunnelCoordinator: TunnelCoordinator,
    private val globalEffectRepository: GlobalEffectRepository,
) : OrbitContainerHost<LockdownSettingsUiState, LockdownSettingsUiState, Nothing>, ViewModel() {

    override val container =
        orbitContainer<LockdownSettingsUiState, Nothing>(
            LockdownSettingsUiState(),
            buildSettings = { repeatOnSubscribedStopTimeout = 5000L },
        ) {
            lockdownSettingsRepository.flow.collect {
                reduce {
                    state.copy(
                        lockdownSettings = it,
                        metered = it.metered,
                        dualStack = it.dualStack,
                        bypassLan = it.bypassLan,
                        automationEnabled = it.automationEnabled,
                        unprotectedSSIDsText = it.unprotectedNetworkSSIDs.joinToString(", "),
                        isLoading = false,
                    )
                }
            }
        }

    fun setLockdownSettings() = intent {
        reduce { state.copy(showSaveModal = false) }

        val updated =
            state.lockdownSettings.copy(
                metered = state.metered,
                dualStack = state.dualStack,
                bypassLan = state.bypassLan,
            )

        lockdownSettingsRepository.upsert(updated)
        val applied =
            if (updated.enabled) {
                withContext(Dispatchers.IO) { tunnelCoordinator.applyKillSwitch(updated) }
            } else {
                Result.success(Unit)
            }
        if (applied.isFailure) {
            return@intent postSideEffect(
                GlobalSideEffect.Snackbar(
                    StringValue.StringResource(R.string.lockdown_apply_failed),
                    ToastType.Error,
                ),
            )
        }

        postSideEffect(GlobalSideEffect.PopBackStack)
        postSideEffect(
            GlobalSideEffect.Snackbar(
                StringValue.StringResource(R.string.config_changes_saved),
                ToastType.Success,
            ),
        )
    }

    suspend fun postSideEffect(globalSideEffect: GlobalSideEffect) {
        globalEffectRepository.post(globalSideEffect)
    }

    fun setShowSaveModal(to: Boolean) = intent { reduce { state.copy(showSaveModal = to) } }

    fun setMetered(value: Boolean) = intent { reduce { state.copy(metered = value) } }

    fun setDualStack(value: Boolean) = intent { reduce { state.copy(dualStack = value) } }

    fun setBypassLan(value: Boolean) = intent { reduce { state.copy(bypassLan = value) } }

    // TunBridge fork: automation master flag (per-device; default OFF so other devices unchanged)
    fun setAutomationEnabled(value: Boolean) = intent {
        reduce { state.copy(automationEnabled = value) }
        val updated = state.lockdownSettings.copy(automationEnabled = value)
        lockdownSettingsRepository.upsert(updated)
    }

    fun setUnprotectedSSIDs(text: String) = intent {
        reduce { state.copy(unprotectedSSIDsText = text) }
        val ssids = text.split(',').map { it.trim().trim('"') }.filter { it.isNotEmpty() }
        lockdownSettingsRepository.upsert(state.lockdownSettings.copy(unprotectedNetworkSSIDs = ssids))
    }
}
