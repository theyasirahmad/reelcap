package dev.yasir.focusguard.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

// ─────────────────────────────────────────────
// Blocked app configuration
// ─────────────────────────────────────────────
@Entity(tableName = "blocked_apps")
data class BlockedApp(
    @PrimaryKey val packageName: String,
    val displayName: String,
    val isEnabled: Boolean = true,
    val dailyLimitMinutes: Int = 30,       // per-app OR shared pool (see BlockConfig)
    val iconResName: String = ""
)

// ─────────────────────────────────────────────
// Daily usage record — one row per app per day
// ─────────────────────────────────────────────
@Entity(
    tableName = "daily_usage",
    primaryKeys = ["packageName", "dateKey"]
)
data class DailyUsage(
    val packageName: String,
    val dateKey: String,                   // "2026-11-25"
    val usedMillis: Long = 0L,
    val lastUpdatedEpoch: Long = System.currentTimeMillis()
)

// ─────────────────────────────────────────────
// Global config (single row, id always = 1)
// ─────────────────────────────────────────────
@Entity(tableName = "block_config")
data class BlockConfig(
    @PrimaryKey val id: Int = 1,
    val isActive: Boolean = true,
    val poolLimitMinutes: Int = 30,        // shared pool across all blocked apps
    val usePoolMode: Boolean = true,       // true = shared pool, false = per-app limits
    val pinHash: String = "",              // SHA-256 hash of PIN
    val pinEnabled: Boolean = false,
    val hardSessionActive: Boolean = false,
    val hardSessionEndEpoch: Long = 0L,
    val vpnEnabled: Boolean = true,
    val resetHour: Int = 0,                // hour of day to reset daily counters (0 = midnight)
    // ── Reel counter (added in DB v2) ───────────────────────────────────────
    val reelLimitCount: Int = 100,         // trigger cooldown after N reels
    val cooldownMinutes: Int = 30,         // duration of feed/reel lockout
    val allowLongFormDuringCooldown: Boolean = true,  // YouTube regular videos OK
    val longFormMinDurationSeconds: Int = 180,        // 3 min = long-form threshold
    // alias kept for pool mode flag consistency
    val poolMode: Boolean = true
)

// ─────────────────────────────────────────────
// Domain block list entry
// ─────────────────────────────────────────────
@Entity(tableName = "blocked_domains")
data class BlockedDomain(
    @PrimaryKey val domain: String,
    val packageName: String,               // links to BlockedApp
    val isWildcard: Boolean = true         // true = block *.domain too
)

// ─────────────────────────────────────────────
// Preset social media apps (seed data)
// ─────────────────────────────────────────────
object SocialMediaPresets {

    val APPS = listOf(
        BlockedApp("com.facebook.katana",          "Facebook"),
        BlockedApp("com.instagram.android",        "Instagram"),
        BlockedApp("com.zhiliaoapp.musically",     "TikTok"),
        BlockedApp("com.snapchat.android",         "Snapchat"),
        BlockedApp("com.twitter.android",          "X (Twitter)"),
        BlockedApp("com.reddit.frontpage",         "Reddit"),
        BlockedApp("com.linkedin.android",         "LinkedIn"),
        BlockedApp("com.pinterest",                "Pinterest"),
        BlockedApp("com.tumblr",                   "Tumblr"),
        BlockedApp("com.whatsapp",                 "WhatsApp",   isEnabled = false),
        BlockedApp("org.telegram.messenger",       "Telegram",   isEnabled = false),
        BlockedApp("com.google.android.youtube",   "YouTube",    isEnabled = false),
    )

    val DOMAINS = listOf(
        // Facebook
        BlockedDomain("facebook.com",        "com.facebook.katana"),
        BlockedDomain("fbcdn.net",           "com.facebook.katana"),
        BlockedDomain("fb.com",              "com.facebook.katana"),
        // Instagram
        BlockedDomain("instagram.com",       "com.instagram.android"),
        BlockedDomain("cdninstagram.com",    "com.instagram.android"),
        // TikTok
        BlockedDomain("tiktok.com",          "com.zhiliaoapp.musically"),
        BlockedDomain("tiktokv.com",         "com.zhiliaoapp.musically"),
        BlockedDomain("musical.ly",          "com.zhiliaoapp.musically"),
        BlockedDomain("byteoversea.com",     "com.zhiliaoapp.musically"),
        // Snapchat
        BlockedDomain("snapchat.com",        "com.snapchat.android"),
        BlockedDomain("snap.com",            "com.snapchat.android"),
        // Twitter / X
        BlockedDomain("twitter.com",         "com.twitter.android"),
        BlockedDomain("x.com",               "com.twitter.android"),
        BlockedDomain("t.co",                "com.twitter.android"),
        BlockedDomain("twimg.com",           "com.twitter.android"),
        // Reddit
        BlockedDomain("reddit.com",          "com.reddit.frontpage"),
        BlockedDomain("redd.it",             "com.reddit.frontpage"),
        BlockedDomain("redditmedia.com",     "com.reddit.frontpage"),
        // LinkedIn
        BlockedDomain("linkedin.com",        "com.linkedin.android"),
        BlockedDomain("licdn.com",           "com.linkedin.android"),
        // Pinterest
        BlockedDomain("pinterest.com",       "com.pinterest"),
        BlockedDomain("pinimg.com",          "com.pinterest"),
        // YouTube
        BlockedDomain("youtube.com",         "com.google.android.youtube"),
        BlockedDomain("youtu.be",            "com.google.android.youtube"),
        BlockedDomain("googlevideo.com",     "com.google.android.youtube"),
    )
}
