package dev.yasir.reelcap.data.db

import dev.yasir.reelcap.data.model.BlockConfig
import dev.yasir.reelcap.data.model.BlockedApp
import dev.yasir.reelcap.data.model.BlockedDomain
import dev.yasir.reelcap.data.model.DailyUsage
import dev.yasir.reelcap.data.model.SocialMediaPresets
import dev.yasir.reelcap.util.DateUtil
import dev.yasir.reelcap.util.PinHasher
import dev.yasir.reelcap.util.todayKeyFlow
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/** Apps, daily usage, settings and PIN. */
@OptIn(ExperimentalCoroutinesApi::class)
@Singleton
class LimitsRepository @Inject constructor(
    private val appDao: BlockedAppDao,
    private val usageDao: DailyUsageDao,
    private val configDao: BlockConfigDao,
    private val domainDao: BlockedDomainDao,
) {

    /** Idempotent: adds new presets after app updates without touching user choices. */
    suspend fun seedIfEmpty() {
        appDao.insertAllIfAbsent(SocialMediaPresets.APPS)
        domainDao.insertAllIfAbsent(SocialMediaPresets.DOMAINS)
        if (configDao.get() == null) configDao.upsert(BlockConfig())
    }

    // ── Apps ────────────────────────────────────────────────────────
    fun observeAllApps(): Flow<List<BlockedApp>> = appDao.observeAll()
    fun observeEnabledApps(): Flow<List<BlockedApp>> = appDao.observeEnabled()
    suspend fun getEnabledApps(): List<BlockedApp> = appDao.getEnabled()
    suspend fun setAppEnabled(pkg: String, enabled: Boolean) = appDao.setEnabled(pkg, enabled)

    // ── Usage ───────────────────────────────────────────────────────
    fun observeTodayUsage(): Flow<List<DailyUsage>> =
        todayKeyFlow().flatMapLatest { usageDao.observeForDate(it) }

    fun observeTotalUsedTodayMillis(): Flow<Long> =
        todayKeyFlow().flatMapLatest { usageDao.observeTotalForDate(it) }

    suspend fun totalUsedTodayMillis(): Long = usageDao.totalForDate(DateUtil.todayKey())

    suspend fun incrementUsage(pkg: String, deltaMillis: Long) {
        if (deltaMillis <= 0) return
        val key = DateUtil.todayKey()
        val now = System.currentTimeMillis()
        usageDao.insertIfAbsent(DailyUsage(pkg, key, 0L, now))
        usageDao.increment(pkg, key, deltaMillis, now)
    }

    /** Stores absolute totals computed from UsageStatsManager. */
    suspend fun replaceTodayUsage(byPackage: Map<String, Long>) {
        val key = DateUtil.todayKey()
        val now = System.currentTimeMillis()
        usageDao.upsertAll(byPackage.map { (pkg, ms) -> DailyUsage(pkg, key, ms, now) })
    }

    suspend fun pruneOldUsage() = usageDao.deleteOlderThan(DateUtil.daysAgoKey(RETENTION_DAYS))

    // ── Config ──────────────────────────────────────────────────────
    fun observeConfig(): Flow<BlockConfig> = configDao.observe().map { it ?: BlockConfig() }
    suspend fun getConfig(): BlockConfig = configDao.get() ?: BlockConfig()
    suspend fun saveConfig(config: BlockConfig) = configDao.upsert(config)
    suspend fun updateConfig(transform: (BlockConfig) -> BlockConfig) =
        configDao.upsert(transform(getConfig()))

    suspend fun setPin(pin: String) = updateConfig { it.copy(pinHash = PinHasher.hash(pin), pinEnabled = true) }
    suspend fun disablePin() = updateConfig { it.copy(pinHash = "", pinEnabled = false) }
    suspend fun verifyPin(input: String): Boolean {
        val config = getConfig()
        return config.pinEnabled && PinHasher.verify(input, config.pinHash)
    }

    // ── Domains (full flavor) ───────────────────────────────────────
    suspend fun getActiveBlockedDomains(): List<BlockedDomain> = domainDao.getActiveBlockedDomains()

    companion object {
        const val RETENTION_DAYS = 30L
    }
}
