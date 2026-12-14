package dev.yasir.reelcap.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

/** An app the user wants to limit. */
@Entity(tableName = "blocked_apps")
data class BlockedApp(
    @PrimaryKey val packageName: String,
    val displayName: String,
    val isEnabled: Boolean = true,
)

/** Foreground time spent in one app on one day. */
@Entity(tableName = "daily_usage", primaryKeys = ["packageName", "dateKey"])
data class DailyUsage(
    val packageName: String,
    val dateKey: String,                    // "2026-12-14"
    val usedMillis: Long = 0L,
    val lastUpdatedEpoch: Long = 0L,
)

/** Global settings — single row, id = 1. */
@Entity(tableName = "block_config")
data class BlockConfig(
    @PrimaryKey val id: Int = 1,
    val isActive: Boolean = true,
    /** Daily time limit shared by all enabled apps. */
    val poolLimitMinutes: Int = 30,
    val pinHash: String = "",
    val pinEnabled: Boolean = false,
    /** Only used by the `full` flavor (on-device DNS filter). */
    val vpnEnabled: Boolean = false,

    // ── Reel counter ────────────────────────────────────────────────
    val reelCountingEnabled: Boolean = true,
    /** Start a cooldown after this many reels/shorts. */
    val reelLimitCount: Int = DEFAULT_REEL_LIMIT,
    /** How long feeds and reels stay blocked once the cooldown starts. */
    val cooldownMinutes: Int = DEFAULT_COOLDOWN_MINUTES,
    /** Keep long-form surfaces (e.g. the YouTube watch page) open during a cooldown. */
    val allowLongFormDuringCooldown: Boolean = true,
    /** Videos at or above this length count as long-form where the app exposes duration. */
    val longFormMinDurationSeconds: Int = 180,

    /** Version of the prominent disclosure the user agreed to; 0 = not yet. */
    val disclosureAcceptedVersion: Int = 0,
    /** The user saw the disclosure and chose "Not now". */
    val disclosureDeclined: Boolean = false,
    val onboardingDone: Boolean = false,
) {
    companion object {
        const val DEFAULT_REEL_LIMIT = 100
        const val DEFAULT_COOLDOWN_MINUTES = 30
        const val REEL_LIMIT_MIN = 10
        const val REEL_LIMIT_MAX = 300
        const val COOLDOWN_MIN = 5
        const val COOLDOWN_MAX = 120
        const val LONG_FORM_MIN_SECONDS = 60
        const val LONG_FORM_MAX_SECONDS = 600
        /** Bump when the disclosure text changes materially, so users re-consent. */
        const val CURRENT_DISCLOSURE_VERSION = 1
    }
}

/** Domain to block in browsers (used by the `full` flavor's DNS filter). */
@Entity(tableName = "blocked_domains")
data class BlockedDomain(
    @PrimaryKey val domain: String,
    val packageName: String,
    val isWildcard: Boolean = true,
)

/** Reels/shorts counted for one app on one day. */
@Entity(tableName = "reel_sessions", primaryKeys = ["packageName", "dateKey"])
data class ReelSession(
    val packageName: String,
    val dateKey: String,
    val reelCount: Int = 0,
    val updatedEpoch: Long = 0L,
)

/**
 * Cooldown state — single row, id = 1.
 *
 * The end time is tracked with [android.os.SystemClock.elapsedRealtime] so that
 * changing the wall clock cannot shorten a cooldown. elapsedRealtime resets on
 * reboot, so the boot count and a wall-clock fallback are stored too; see
 * [dev.yasir.reelcap.domain.CooldownClock].
 */
@Entity(tableName = "cooldown_state")
data class CooldownState(
    @PrimaryKey val id: Int = 1,
    val dateKey: String = "",
    /** Today's total reel count at the moment the last cooldown started. */
    val reelsAtLastCooldown: Int = 0,
    val untilElapsedRealtime: Long = 0L,
    val untilWallClock: Long = 0L,
    val bootCount: Int = -1,
)

object SocialMediaPresets {

    val APPS = listOf(
        BlockedApp("com.facebook.katana",        "Facebook"),
        BlockedApp("com.instagram.android",      "Instagram"),
        BlockedApp("com.zhiliaoapp.musically",   "TikTok"),
        BlockedApp("com.ss.android.ugc.trill",   "TikTok (Asia)"),
        BlockedApp("com.snapchat.android",       "Snapchat"),
        BlockedApp("com.twitter.android",        "X (Twitter)"),
        BlockedApp("com.reddit.frontpage",       "Reddit"),
        BlockedApp("com.linkedin.android",       "LinkedIn",  isEnabled = false),
        BlockedApp("com.pinterest",              "Pinterest", isEnabled = false),
        BlockedApp("com.google.android.youtube", "YouTube",   isEnabled = false),
    )

    val DOMAINS = listOf(
        BlockedDomain("facebook.com",     "com.facebook.katana"),
        BlockedDomain("fbcdn.net",        "com.facebook.katana"),
        BlockedDomain("fb.com",           "com.facebook.katana"),
        BlockedDomain("instagram.com",    "com.instagram.android"),
        BlockedDomain("cdninstagram.com", "com.instagram.android"),
        BlockedDomain("tiktok.com",       "com.zhiliaoapp.musically"),
        BlockedDomain("tiktokv.com",      "com.zhiliaoapp.musically"),
        BlockedDomain("tiktokcdn.com",    "com.zhiliaoapp.musically"),
        BlockedDomain("snapchat.com",     "com.snapchat.android"),
        BlockedDomain("twitter.com",      "com.twitter.android"),
        BlockedDomain("x.com",            "com.twitter.android"),
        BlockedDomain("twimg.com",        "com.twitter.android"),
        BlockedDomain("reddit.com",       "com.reddit.frontpage"),
        BlockedDomain("redd.it",          "com.reddit.frontpage"),
        BlockedDomain("linkedin.com",     "com.linkedin.android"),
        BlockedDomain("pinterest.com",    "com.pinterest"),
        BlockedDomain("pinimg.com",       "com.pinterest"),
        BlockedDomain("youtube.com",      "com.google.android.youtube"),
        BlockedDomain("youtu.be",         "com.google.android.youtube"),
    )
}
