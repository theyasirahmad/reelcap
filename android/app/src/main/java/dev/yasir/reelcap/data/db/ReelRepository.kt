package dev.yasir.reelcap.data.db

import dev.yasir.reelcap.data.model.BlockConfig
import dev.yasir.reelcap.data.model.CooldownState
import dev.yasir.reelcap.data.model.ReelSession
import dev.yasir.reelcap.domain.CooldownClock
import dev.yasir.reelcap.domain.ReelPolicy
import dev.yasir.reelcap.util.DateUtil
import dev.yasir.reelcap.util.DeviceClock
import dev.yasir.reelcap.util.todayKeyFlow
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

/** Outcome of recording one or more reels. */
data class ReelUpdate(
    val totalToday: Int,
    val sinceLastCooldown: Int,
    val limit: Int,
    val warn: Boolean,
    val cooldownStarted: Boolean,
    val cooldownMinutes: Int,
)

/** Reel counts and the cooldown they trigger. */
@OptIn(ExperimentalCoroutinesApi::class)
@Singleton
class ReelRepository @Inject constructor(
    private val reelDao: ReelSessionDao,
    private val cooldownDao: CooldownStateDao,
    private val configDao: BlockConfigDao,
    private val clock: DeviceClock,
) {
    private val mutex = Mutex()

    /**
     * Records [delta] reels for [packageName] and starts a cooldown when the
     * limit is reached. Serialised so concurrent swipes can't double-trigger.
     */
    suspend fun recordReels(packageName: String, delta: Int = 1): ReelUpdate = mutex.withLock {
        val config = configDao.get() ?: BlockConfig()
        val today = DateUtil.todayKey()
        val now = clock.wallClock()

        val state = cooldownDao.get() ?: CooldownState()
        val before = ReelPolicy.reelsSinceLastCooldown(reelDao.totalForDate(today), state, today)

        reelDao.insertIfAbsent(ReelSession(packageName, today, 0, now))
        reelDao.increment(packageName, today, delta, now)
        val total = reelDao.totalForDate(today)
        val since = ReelPolicy.reelsSinceLastCooldown(total, state, today)

        val active = CooldownClock.isActive(state, clock.elapsedRealtime(), now, clock.bootCount())
        val start = config.isActive && config.reelCountingEnabled &&
            ReelPolicy.shouldStartCooldown(since, config.reelLimitCount, active)

        if (start) {
            cooldownDao.upsert(
                CooldownClock.start(
                    state = state,
                    dateKey = today,
                    totalReelsToday = total,
                    durationMs = config.cooldownMinutes * 60_000L,
                    nowElapsed = clock.elapsedRealtime(),
                    nowWall = now,
                    bootCount = clock.bootCount(),
                )
            )
        }

        ReelUpdate(
            totalToday = total,
            sinceLastCooldown = if (start) 0 else since,
            limit = config.reelLimitCount,
            warn = !start && !active && ReelPolicy.shouldWarn(before, since, config.reelLimitCount),
            cooldownStarted = start,
            cooldownMinutes = config.cooldownMinutes,
        )
    }

    suspend fun cooldownState(): CooldownState = cooldownDao.get() ?: CooldownState()

    suspend fun cooldownRemainingMs(): Long {
        val state = cooldownDao.get() ?: return 0L
        return remainingFor(state)
    }

    fun remainingFor(state: CooldownState): Long =
        CooldownClock.remainingMs(state, clock.elapsedRealtime(), clock.wallClock(), clock.bootCount())

    fun observeCooldownState(): Flow<CooldownState> = cooldownDao.observe().map { it ?: CooldownState() }

    fun observeTotalReelsToday(): Flow<Int> =
        todayKeyFlow().flatMapLatest { reelDao.observeTotalForDate(it) }

    fun observeSessionsToday(): Flow<List<ReelSession>> =
        todayKeyFlow().flatMapLatest { reelDao.observeForDate(it) }

    suspend fun pruneOld() = reelDao.deleteOlderThan(DateUtil.daysAgoKey(LimitsRepository.RETENTION_DAYS))
}
