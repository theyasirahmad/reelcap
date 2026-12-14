package dev.yasir.reelcap.data

import dev.yasir.reelcap.data.db.LimitsRepository
import dev.yasir.reelcap.data.db.ReelRepository
import dev.yasir.reelcap.data.model.BlockConfig
import dev.yasir.reelcap.domain.CommitmentLock
import dev.yasir.reelcap.util.UsageTracker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import javax.inject.Inject
import javax.inject.Singleton

/** Single entry point for user-initiated settings writes; applies [CommitmentLock]. */
@Singleton
class CommitmentGuard @Inject constructor(
    private val repository: LimitsRepository,
    private val reelRepository: ReelRepository,
    private val usageTracker: UsageTracker,
) {
    suspend fun lockRemainingMs(): Long {
        val config = repository.getConfig()
        val cooldown = reelRepository.cooldownRemainingMs()
        val enabled = repository.getEnabledApps().map { it.packageName }.toSet()
        val used = withContext(Dispatchers.IO) { usageTracker.todayByPackage(enabled).values.sum() }
        val reached = config.isActive && used >= config.poolLimitMinutes * 60_000L
        return CommitmentLock.remainingMs(cooldown, reached, msUntilMidnight())
    }

    /** Returns false when the change was refused because it weakens a locked limit. */
    suspend fun updateConfig(transform: (BlockConfig) -> BlockConfig): Boolean {
        val old = repository.getConfig()
        val new = transform(old)
        if (CommitmentLock.isWeakening(old, new) && lockRemainingMs() > 0) return false
        repository.saveConfig(new)
        return true
    }

    suspend fun setAppEnabled(packageName: String, enable: Boolean): Boolean {
        val wasEnabled = repository.getEnabledApps().any { it.packageName == packageName }
        if (CommitmentLock.isWeakeningAppChange(wasEnabled, enable) && lockRemainingMs() > 0) return false
        repository.setAppEnabled(packageName, enable)
        return true
    }

    suspend fun setPin(pin: String) = repository.setPin(pin)

    suspend fun disablePin(): Boolean = updateConfig { it.copy(pinHash = "", pinEnabled = false) }

    private fun msUntilMidnight(): Long =
        Duration.between(LocalDateTime.now(), LocalDate.now().plusDays(1).atStartOfDay()).toMillis()
}
