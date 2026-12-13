package dev.yasir.focusguard.data.db

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

// ── Entity ────────────────────────────────────────────────────────────────────

@Entity(tableName = "reel_sessions")
data class ReelSession(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateKey: String,            // "2026-12-14"
    val appPackage: String,         // "com.zhiliaoapp.musically"
    val reelCount: Int = 0,
    val feedScrollCount: Int = 0,
    val cooldownUntilElapsed: Long = 0L,  // SystemClock.elapsedRealtime() epoch
    val updatedAt: Long = System.currentTimeMillis()
)

// ── DAO ───────────────────────────────────────────────────────────────────────

@Dao
interface ReelSessionDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIfAbsent(session: ReelSession)

    @Query("SELECT * FROM reel_sessions WHERE dateKey = :dateKey AND appPackage = :pkg LIMIT 1")
    suspend fun getSession(dateKey: String, pkg: String): ReelSession?

    @Query(
        """
        UPDATE reel_sessions
        SET reelCount = reelCount + 1, updatedAt = :now
        WHERE dateKey = :dateKey AND appPackage = :pkg
        """
    )
    suspend fun incrementReelCount(dateKey: String, pkg: String, now: Long)

    @Query(
        """
        UPDATE reel_sessions
        SET cooldownUntilElapsed = :cooldownUntil
        WHERE dateKey = :dateKey AND appPackage = :pkg
        """
    )
    suspend fun setCooldown(dateKey: String, pkg: String, cooldownUntil: Long)

    /**
     * Pool mode: set the same cooldown across all packages for today.
     */
    @Query(
        """
        UPDATE reel_sessions
        SET cooldownUntilElapsed = :cooldownUntil
        WHERE dateKey = :dateKey
        """
    )
    suspend fun setGlobalCooldown(dateKey: String, cooldownUntil: Long)

    @Query("SELECT SUM(reelCount) FROM reel_sessions WHERE dateKey = :dateKey")
    suspend fun getTotalReelCount(dateKey: String): Int?

    @Query("SELECT SUM(reelCount) FROM reel_sessions WHERE dateKey = :dateKey")
    fun observeTotalReelCount(dateKey: String): Flow<Int?>

    @Query(
        """
        SELECT MAX(cooldownUntilElapsed) FROM reel_sessions
        WHERE dateKey = :dateKey
        """
    )
    suspend fun getActiveCooldownUntil(dateKey: String): Long?

    @Query(
        """
        SELECT MAX(cooldownUntilElapsed) FROM reel_sessions
        WHERE dateKey = :dateKey
        """
    )
    fun observeCooldownUntil(dateKey: String): Flow<Long?>

    @Query("SELECT * FROM reel_sessions WHERE dateKey = :dateKey ORDER BY reelCount DESC")
    fun observeSessionsForDay(dateKey: String): Flow<List<ReelSession>>
}
