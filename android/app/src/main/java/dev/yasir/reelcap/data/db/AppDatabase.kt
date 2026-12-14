package dev.yasir.reelcap.data.db

import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RoomDatabase
import androidx.room.Upsert
import dev.yasir.reelcap.data.model.BlockConfig
import dev.yasir.reelcap.data.model.BlockedApp
import dev.yasir.reelcap.data.model.BlockedDomain
import dev.yasir.reelcap.data.model.CooldownState
import dev.yasir.reelcap.data.model.DailyUsage
import dev.yasir.reelcap.data.model.ReelSession
import kotlinx.coroutines.flow.Flow

@Dao
interface BlockedAppDao {
    @Query("SELECT * FROM blocked_apps ORDER BY displayName")
    fun observeAll(): Flow<List<BlockedApp>>

    @Query("SELECT * FROM blocked_apps WHERE isEnabled = 1")
    suspend fun getEnabled(): List<BlockedApp>

    @Query("SELECT COUNT(*) FROM blocked_apps")
    suspend fun count(): Int

    @Query("SELECT * FROM blocked_apps WHERE isEnabled = 1")
    fun observeEnabled(): Flow<List<BlockedApp>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIfAbsent(apps: List<BlockedApp>)

    @Query("UPDATE blocked_apps SET isEnabled = :enabled WHERE packageName = :pkg")
    suspend fun setEnabled(pkg: String, enabled: Boolean)
}

@Dao
interface DailyUsageDao {
    @Query("SELECT * FROM daily_usage WHERE dateKey = :dateKey")
    fun observeForDate(dateKey: String): Flow<List<DailyUsage>>

    @Query(
        """SELECT COALESCE(SUM(usedMillis), 0) FROM daily_usage
           WHERE dateKey = :dateKey
             AND packageName IN (SELECT packageName FROM blocked_apps WHERE isEnabled = 1)"""
    )
    fun observeTotalForDate(dateKey: String): Flow<Long>

    @Query(
        """SELECT COALESCE(SUM(usedMillis), 0) FROM daily_usage
           WHERE dateKey = :dateKey
             AND packageName IN (SELECT packageName FROM blocked_apps WHERE isEnabled = 1)"""
    )
    suspend fun totalForDate(dateKey: String): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfAbsent(usage: DailyUsage)

    @Query(
        """UPDATE daily_usage SET usedMillis = usedMillis + :deltaMillis, lastUpdatedEpoch = :now
           WHERE packageName = :pkg AND dateKey = :dateKey"""
    )
    suspend fun increment(pkg: String, dateKey: String, deltaMillis: Long, now: Long)

    @Upsert
    suspend fun upsertAll(rows: List<DailyUsage>)

    @Query("DELETE FROM daily_usage WHERE dateKey < :beforeDateKey")
    suspend fun deleteOlderThan(beforeDateKey: String)
}

@Dao
interface BlockConfigDao {
    @Query("SELECT * FROM block_config WHERE id = 1 LIMIT 1")
    fun observe(): Flow<BlockConfig?>

    @Query("SELECT * FROM block_config WHERE id = 1 LIMIT 1")
    suspend fun get(): BlockConfig?

    @Upsert
    suspend fun upsert(config: BlockConfig)
}

@Dao
interface BlockedDomainDao {
    @Query(
        """SELECT d.* FROM blocked_domains d
           INNER JOIN blocked_apps a ON d.packageName = a.packageName
           WHERE a.isEnabled = 1"""
    )
    suspend fun getActiveBlockedDomains(): List<BlockedDomain>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIfAbsent(domains: List<BlockedDomain>)
}

@Dao
interface ReelSessionDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfAbsent(session: ReelSession)

    @Query(
        """UPDATE reel_sessions SET reelCount = reelCount + :delta, updatedEpoch = :now
           WHERE packageName = :pkg AND dateKey = :dateKey"""
    )
    suspend fun increment(pkg: String, dateKey: String, delta: Int, now: Long)

    @Query("SELECT COALESCE(SUM(reelCount), 0) FROM reel_sessions WHERE dateKey = :dateKey")
    suspend fun totalForDate(dateKey: String): Int

    @Query("SELECT COALESCE(SUM(reelCount), 0) FROM reel_sessions WHERE dateKey = :dateKey")
    fun observeTotalForDate(dateKey: String): Flow<Int>

    @Query("SELECT * FROM reel_sessions WHERE dateKey = :dateKey ORDER BY reelCount DESC")
    fun observeForDate(dateKey: String): Flow<List<ReelSession>>

    @Query("DELETE FROM reel_sessions WHERE dateKey < :beforeDateKey")
    suspend fun deleteOlderThan(beforeDateKey: String)
}

@Dao
interface CooldownStateDao {
    @Query("SELECT * FROM cooldown_state WHERE id = 1 LIMIT 1")
    suspend fun get(): CooldownState?

    @Query("SELECT * FROM cooldown_state WHERE id = 1 LIMIT 1")
    fun observe(): Flow<CooldownState?>

    @Upsert
    suspend fun upsert(state: CooldownState)
}

/**
 * Version 1 is the first released schema. Any future change needs a Migration
 * plus the exported JSON in app/schemas/ — never fallbackToDestructiveMigration,
 * which would silently wipe a user's limits and history.
 */
@Database(
    entities = [
        BlockedApp::class,
        DailyUsage::class,
        BlockConfig::class,
        BlockedDomain::class,
        ReelSession::class,
        CooldownState::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun blockedAppDao(): BlockedAppDao
    abstract fun dailyUsageDao(): DailyUsageDao
    abstract fun blockConfigDao(): BlockConfigDao
    abstract fun blockedDomainDao(): BlockedDomainDao
    abstract fun reelSessionDao(): ReelSessionDao
    abstract fun cooldownStateDao(): CooldownStateDao

    companion object {
        const val NAME = "reelcap.db"
    }
}
