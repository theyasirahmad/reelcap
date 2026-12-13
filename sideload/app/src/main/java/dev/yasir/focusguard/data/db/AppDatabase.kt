package dev.yasir.focusguard.data.db

import android.content.Context
import androidx.room.*
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import dev.yasir.focusguard.data.model.*
import kotlinx.coroutines.flow.Flow
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

// ─────────────────────────────────────────────
// DAOs
// ─────────────────────────────────────────────

@Dao
interface BlockedAppDao {
    @Query("SELECT * FROM blocked_apps ORDER BY displayName")
    fun observeAll(): Flow<List<BlockedApp>>

    @Query("SELECT * FROM blocked_apps WHERE isEnabled = 1")
    suspend fun getEnabled(): List<BlockedApp>

    @Query("SELECT * FROM blocked_apps WHERE isEnabled = 1")
    fun observeEnabled(): Flow<List<BlockedApp>>

    @Upsert
    suspend fun upsert(app: BlockedApp)

    @Upsert
    suspend fun upsertAll(apps: List<BlockedApp>)

    @Query("UPDATE blocked_apps SET isEnabled = :enabled WHERE packageName = :pkg")
    suspend fun setEnabled(pkg: String, enabled: Boolean)

    @Delete
    suspend fun delete(app: BlockedApp)
}

@Dao
interface DailyUsageDao {
    @Query("SELECT * FROM daily_usage WHERE dateKey = :dateKey")
    fun observeForDate(dateKey: String): Flow<List<DailyUsage>>

    @Query("SELECT * FROM daily_usage WHERE packageName = :pkg AND dateKey = :dateKey LIMIT 1")
    suspend fun get(pkg: String, dateKey: String): DailyUsage?

    @Query("SELECT COALESCE(SUM(usedMillis), 0) FROM daily_usage WHERE dateKey = :dateKey AND packageName IN (SELECT packageName FROM blocked_apps WHERE isEnabled = 1)")
    fun observeTotalForDate(dateKey: String): Flow<Long>

    @Upsert
    suspend fun upsert(usage: DailyUsage)

    @Query("DELETE FROM daily_usage WHERE dateKey < :beforeDateKey")
    suspend fun deleteOlderThan(beforeDateKey: String)

    // Atomic increment — avoids race conditions in polling loop
    @Query("""
        UPDATE daily_usage
        SET usedMillis = usedMillis + :deltaMillis, lastUpdatedEpoch = :now
        WHERE packageName = :pkg AND dateKey = :dateKey
    """)
    suspend fun increment(pkg: String, dateKey: String, deltaMillis: Long, now: Long = System.currentTimeMillis())
}

@Dao
interface BlockConfigDao {
    @Query("SELECT * FROM block_config WHERE id = 1 LIMIT 1")
    fun observe(): Flow<BlockConfig>

    @Query("SELECT * FROM block_config WHERE id = 1 LIMIT 1")
    suspend fun get(): BlockConfig?

    @Upsert
    suspend fun upsert(config: BlockConfig)
}

@Dao
interface BlockedDomainDao {
    @Query("SELECT * FROM blocked_domains")
    suspend fun getAll(): List<BlockedDomain>

    // Returns domains for currently-enabled apps only
    @Query("""
        SELECT d.* FROM blocked_domains d
        INNER JOIN blocked_apps a ON d.packageName = a.packageName
        WHERE a.isEnabled = 1
    """)
    suspend fun getActiveBlockedDomains(): List<BlockedDomain>

    @Upsert
    suspend fun upsertAll(domains: List<BlockedDomain>)
}

// ─────────────────────────────────────────────
// Database
// ─────────────────────────────────────────────

@Database(
    entities = [
        BlockedApp::class,
        DailyUsage::class,
        BlockConfig::class,
        BlockedDomain::class,
        ReelSession::class,         // v2: reel counter
    ],
    version = 2,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun blockedAppDao(): BlockedAppDao
    abstract fun dailyUsageDao(): DailyUsageDao
    abstract fun blockConfigDao(): BlockConfigDao
    abstract fun blockedDomainDao(): BlockedDomainDao
    abstract fun reelSessionDao(): ReelSessionDao    // v2

    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null

        /** Migration: v1 → v2 adds reel_sessions table + new columns on block_config */
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS reel_sessions (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        dateKey TEXT NOT NULL,
                        appPackage TEXT NOT NULL,
                        reelCount INTEGER NOT NULL DEFAULT 0,
                        feedScrollCount INTEGER NOT NULL DEFAULT 0,
                        cooldownUntilElapsed INTEGER NOT NULL DEFAULT 0,
                        updatedAt INTEGER NOT NULL
                    )
                    """
                )
                database.execSQL(
                    "ALTER TABLE block_config ADD COLUMN reelLimitCount INTEGER NOT NULL DEFAULT 100"
                )
                database.execSQL(
                    "ALTER TABLE block_config ADD COLUMN cooldownMinutes INTEGER NOT NULL DEFAULT 30"
                )
                database.execSQL(
                    "ALTER TABLE block_config ADD COLUMN allowLongFormDuringCooldown INTEGER NOT NULL DEFAULT 1"
                )
                database.execSQL(
                    "ALTER TABLE block_config ADD COLUMN longFormMinDurationSeconds INTEGER NOT NULL DEFAULT 180"
                )
            }
        }

        fun getInstance(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "focusguard.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .addCallback(SeedCallback())
                    .build()
                    .also { INSTANCE = it }
            }
    }

    // Seed default blocked apps and domains on first creation
    private class SeedCallback : RoomDatabase.Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            // Seeding is handled in Repository.init() after DB is ready
        }
    }
}
