package com.vertus.focusguard.data.db

import com.vertus.focusguard.data.model.*
import com.vertus.focusguard.util.DateUtil
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.security.MessageDigest
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FocusRepository @Inject constructor(
    private val db: AppDatabase
) {
    private val appDao     = db.blockedAppDao()
    private val usageDao   = db.dailyUsageDao()
    private val configDao  = db.blockConfigDao()
    private val domainDao  = db.blockedDomainDao()

    // ── Seed on first run ──────────────────────────────────────────
    suspend fun seedIfEmpty() {
        if (appDao.getEnabled().isEmpty()) {
            appDao.upsertAll(SocialMediaPresets.APPS)
            domainDao.upsertAll(SocialMediaPresets.DOMAINS)
        }
        if (configDao.get() == null) {
            configDao.upsert(BlockConfig())
        }
    }

    // ── Blocked apps ───────────────────────────────────────────────
    fun observeAllApps(): Flow<List<BlockedApp>>     = appDao.observeAll()
    fun observeEnabledApps(): Flow<List<BlockedApp>> = appDao.observeEnabled()
    suspend fun getEnabledApps(): List<BlockedApp>   = appDao.getEnabled()
    suspend fun setAppEnabled(pkg: String, enabled: Boolean) = appDao.setEnabled(pkg, enabled)
    suspend fun upsertApp(app: BlockedApp) = appDao.upsert(app)

    // ── Daily usage ─────────────────────────────────────────────────
    fun observeTodayUsage(): Flow<List<DailyUsage>> =
        usageDao.observeForDate(DateUtil.todayKey())

    fun observeTotalUsedTodayMillis(): Flow<Long> =
        usageDao.observeTotalForDate(DateUtil.todayKey())

    fun observeRemainingMillis(limitMinutes: Int): Flow<Long> =
        observeTotalUsedTodayMillis().map { used ->
            val limitMs = limitMinutes * 60_000L
            (limitMs - used).coerceAtLeast(0L)
        }

    suspend fun incrementUsage(pkg: String, deltaMillis: Long) {
        val key = DateUtil.todayKey()
        // Ensure row exists first
        val existing = usageDao.get(pkg, key)
        if (existing == null) {
            usageDao.upsert(DailyUsage(pkg, key, deltaMillis))
        } else {
            usageDao.increment(pkg, key, deltaMillis)
        }
    }

    suspend fun getUsageForApp(pkg: String): DailyUsage? =
        usageDao.get(pkg, DateUtil.todayKey())

    suspend fun pruneOldUsage() =
        usageDao.deleteOlderThan(DateUtil.daysAgoKey(30))

    // ── Config ─────────────────────────────────────────────────────
    fun observeConfig(): Flow<BlockConfig>  = configDao.observe()
    suspend fun getConfig(): BlockConfig    = configDao.get() ?: BlockConfig()
    suspend fun saveConfig(config: BlockConfig) = configDao.upsert(config)

    suspend fun setPinEnabled(pin: String) {
        val config = getConfig()
        configDao.upsert(config.copy(pinHash = hashPin(pin), pinEnabled = true))
    }

    suspend fun disablePin() {
        val config = getConfig()
        configDao.upsert(config.copy(pinHash = "", pinEnabled = false))
    }

    suspend fun verifyPin(input: String): Boolean {
        val config = getConfig()
        return config.pinEnabled && hashPin(input) == config.pinHash
    }

    // ── Domains ────────────────────────────────────────────────────
    suspend fun getActiveBlockedDomains(): List<BlockedDomain> =
        domainDao.getActiveBlockedDomains()

    // ── Helpers ────────────────────────────────────────────────────
    private fun hashPin(pin: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        return digest.digest(pin.toByteArray()).joinToString("") { "%02x".format(it) }
    }
}
