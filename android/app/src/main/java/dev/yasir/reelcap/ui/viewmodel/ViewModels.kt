package dev.yasir.reelcap.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.yasir.reelcap.data.CommitmentGuard
import dev.yasir.reelcap.data.db.LimitsRepository
import dev.yasir.reelcap.data.db.ReelRepository
import dev.yasir.reelcap.data.model.BlockConfig
import dev.yasir.reelcap.data.model.BlockedApp
import dev.yasir.reelcap.data.model.CooldownState
import dev.yasir.reelcap.data.model.DailyUsage
import dev.yasir.reelcap.util.UsageTracker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Decides where the app starts and records onboarding choices. */
@HiltViewModel
class AppViewModel @Inject constructor(
    private val repository: LimitsRepository,
) : ViewModel() {

    val config: StateFlow<BlockConfig?> = repository.observeConfig()
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val onboardingDone: StateFlow<Boolean?> = repository.observeConfig()
        .map { it.onboardingDone }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun acceptDisclosure() = viewModelScope.launch {
        repository.updateConfig {
            it.copy(disclosureAcceptedVersion = BlockConfig.CURRENT_DISCLOSURE_VERSION, disclosureDeclined = false)
        }
    }

    fun declineDisclosure() = viewModelScope.launch {
        repository.updateConfig { it.copy(disclosureDeclined = true) }
    }

    fun setVpnEnabled(enabled: Boolean) = viewModelScope.launch {
        repository.updateConfig { it.copy(vpnEnabled = enabled) }
    }

    fun finishOnboarding() = viewModelScope.launch {
        repository.seedIfEmpty()
        repository.updateConfig { it.copy(onboardingDone = true) }
    }

    suspend fun verifyPin(pin: String): Boolean = repository.verifyPin(pin)
}

/** Re-evaluates the commitment lock every 15 s while collected. */
private fun lockFlow(guard: CommitmentGuard): Flow<Long> = flow {
    while (true) {
        emit(guard.lockRemainingMs())
        delay(15_000)
    }
}

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val repository: LimitsRepository,
    private val reelRepository: ReelRepository,
    private val usageTracker: UsageTracker,
    private val guard: CommitmentGuard,
) : ViewModel() {

    /** ms until weakening changes (like pausing) are allowed again; 0 = unlocked. */
    val lockRemainingMs: StateFlow<Long> = lockFlow(guard)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0L)

    val config: StateFlow<BlockConfig> = repository.observeConfig()
        .stateIn(viewModelScope, SharingStarted.Eagerly, BlockConfig())

    val todayUsage: StateFlow<List<DailyUsage>> = repository.observeTodayUsage()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val enabledApps: StateFlow<List<BlockedApp>> = repository.observeEnabledApps()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val reelsToday: StateFlow<Int> = reelRepository.observeTotalReelsToday()
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    val cooldownState: StateFlow<CooldownState> = reelRepository.observeCooldownState()
        .stateIn(viewModelScope, SharingStarted.Eagerly, CooldownState())

    fun cooldownRemainingMs(state: CooldownState): Long = reelRepository.remainingFor(state)

    /** Pulls fresh totals from Usage access into the dashboard cache. */
    fun refreshUsage() = viewModelScope.launch(Dispatchers.IO) { usageTracker.refreshToday() }

    /** Pausing is refused while the commitment lock is on, even with the PIN. */
    fun setActive(active: Boolean) = viewModelScope.launch {
        guard.updateConfig { it.copy(isActive = active) }
    }

    suspend fun verifyPin(pin: String): Boolean = repository.verifyPin(pin)
}

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repository: LimitsRepository,
    private val guard: CommitmentGuard,
) : ViewModel() {

    val config: StateFlow<BlockConfig?> = repository.observeConfig()
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val allApps: StateFlow<List<BlockedApp>> = repository.observeAllApps()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    /** ms until weakening changes are allowed again; 0 = unlocked. */
    val lockRemainingMs: StateFlow<Long> = lockFlow(guard)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0L)

    /** Every write goes through the guard, which refuses weakening changes while locked. */
    private fun update(transform: (BlockConfig) -> BlockConfig) =
        viewModelScope.launch { guard.updateConfig(transform) }

    fun updateDailyLimit(minutes: Int) = update { it.copy(poolLimitMinutes = minutes.coerceIn(DAILY_MIN, DAILY_MAX)) }

    fun setReelCountingEnabled(enabled: Boolean) = update { it.copy(reelCountingEnabled = enabled) }

    fun updateReelLimit(count: Int) = update {
        it.copy(reelLimitCount = count.coerceIn(BlockConfig.REEL_LIMIT_MIN, BlockConfig.REEL_LIMIT_MAX))
    }

    fun updateCooldownMinutes(minutes: Int) = update {
        it.copy(cooldownMinutes = minutes.coerceIn(BlockConfig.COOLDOWN_MIN, BlockConfig.COOLDOWN_MAX))
    }

    fun setAllowLongForm(allowed: Boolean) = update { it.copy(allowLongFormDuringCooldown = allowed) }

    fun updateLongFormThreshold(seconds: Int) = update {
        it.copy(
            longFormMinDurationSeconds =
                seconds.coerceIn(BlockConfig.LONG_FORM_MIN_SECONDS, BlockConfig.LONG_FORM_MAX_SECONDS)
        )
    }

    fun setVpnEnabled(enabled: Boolean) = update { it.copy(vpnEnabled = enabled) }

    fun toggleApp(packageName: String, enabled: Boolean) =
        viewModelScope.launch { guard.setAppEnabled(packageName, enabled) }

    fun setPin(pin: String) = viewModelScope.launch { guard.setPin(pin) }
    fun disablePin() = viewModelScope.launch { guard.disablePin() }

    companion object {
        const val DAILY_MIN = 5
        const val DAILY_MAX = 240
    }
}
