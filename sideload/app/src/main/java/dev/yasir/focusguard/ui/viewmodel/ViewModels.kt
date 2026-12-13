package dev.yasir.focusguard.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.yasir.focusguard.data.db.FocusRepository
import dev.yasir.focusguard.data.db.ReelRepository
import dev.yasir.focusguard.data.model.BlockConfig
import dev.yasir.focusguard.data.model.BlockedApp
import dev.yasir.focusguard.data.model.DailyUsage
import dev.yasir.focusguard.util.DateUtil
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

// ─────────────────────────────────────────────
// Dashboard ViewModel
// ─────────────────────────────────────────────
@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val repository     : FocusRepository,
    private val reelRepository : ReelRepository
) : ViewModel() {

    val config      : StateFlow<BlockConfig?>    = repository.observeConfig()
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val todayUsage  : StateFlow<List<DailyUsage>> = repository.observeTodayUsage()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val enabledApps : StateFlow<List<BlockedApp>> = repository.observeEnabledApps()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val isActive    : StateFlow<Boolean> = config
        .map { it?.isActive ?: true }
        .stateIn(viewModelScope, SharingStarted.Eagerly, true)

    /** Total reels scrolled today (pool mode: sum across all monitored apps). */
    val reelCountToday : StateFlow<Int> = reelRepository
        .observeTotalReelCount(DateUtil.todayKey())
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

    /**
     * Elapsed-realtime value until which the cooldown is active.
     * Compare against SystemClock.elapsedRealtime() to determine remaining time.
     * 0L means no active cooldown.
     */
    val cooldownUntil : StateFlow<Long> = reelRepository
        .observeCooldownUntil(DateUtil.todayKey())
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0L)

    fun setActive(active: Boolean) = viewModelScope.launch {
        val current = repository.getConfig()
        repository.saveConfig(current.copy(isActive = active))
    }
}

// ─────────────────────────────────────────────
// Settings ViewModel
// ─────────────────────────────────────────────
@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val repository: FocusRepository
) : ViewModel() {

    val config  : StateFlow<BlockConfig?>     = repository.observeConfig()
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val allApps : StateFlow<List<BlockedApp>> = repository.observeAllApps()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    fun updateLimit(minutes: Int) = viewModelScope.launch {
        val current = repository.getConfig()
        repository.saveConfig(current.copy(poolLimitMinutes = minutes))
    }

    fun toggleApp(packageName: String, enabled: Boolean) = viewModelScope.launch {
        repository.setAppEnabled(packageName, enabled)
    }

    fun setVpnEnabled(enabled: Boolean) = viewModelScope.launch {
        val current = repository.getConfig()
        repository.saveConfig(current.copy(vpnEnabled = enabled))
    }

    fun setPin(pin: String) = viewModelScope.launch {
        repository.setPinEnabled(pin)
    }

    fun disablePin() = viewModelScope.launch {
        repository.disablePin()
    }
}

// ─────────────────────────────────────────────
// Lock overlay ViewModel
// ─────────────────────────────────────────────
@HiltViewModel
class LockViewModel @Inject constructor(
    private val repository: FocusRepository
) : ViewModel() {

    val config : StateFlow<BlockConfig?> = repository.observeConfig()
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val usedTodayMillis : StateFlow<Long> = repository.observeTotalUsedTodayMillis()
        .stateIn(viewModelScope, SharingStarted.Eagerly, 0L)

    fun verifyAndDisable(pin: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = repository.verifyPin(pin)
            if (ok) {
                val current = repository.getConfig()
                repository.saveConfig(current.copy(isActive = false))
            }
            onResult(ok)
        }
    }
}
