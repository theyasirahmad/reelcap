package dev.yasir.focusguard.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

// ─────────────────────────────────────────────
// Reel / short-video session tracking
// One row per app per day
// ─────────────────────────────────────────────
@Entity(
    tableName = "reel_sessions",
    primaryKeys = ["packageName", "dateKey"]
)
data class ReelSession(
    val packageName: String,
    val dateKey: String,                       // "2026-12-14"
    val reelCount: Int = 0,                    // total reels watched today for this app
    val cooldownUntilEpoch: Long = 0L,         // epoch ms — if > now(), reel cooldown active
    val lastUpdatedEpoch: Long = System.currentTimeMillis()
)

// ─────────────────────────────────────────────
// Reel config — per-app or global settings
// ─────────────────────────────────────────────
@Entity(tableName = "reel_config")
data class ReelConfig(
    @PrimaryKey val id: Int = 1,
    val reelCountingEnabled: Boolean = true,
    val reelLimitPerDay: Int = 100,            // reels before cooldown kicks in
    val cooldownMinutes: Int = 30,             // how long cooldown lasts
    val poolReelCounting: Boolean = true,      // true = count across all apps together
    val allowLongFormDuringCooldown: Boolean = true,  // YouTube regular videos OK
    val longFormThresholdSeconds: Int = 180,   // content > 3 min = long-form
    val notifyAt: Int = 80,                    // notify user at this count (before limit)
)

// ─────────────────────────────────────────────
// Which apps support reel detection
// ─────────────────────────────────────────────
enum class ReelSupportedApp(
    val packageName: String,
    val displayName: String,
    val reelDetectionMethod: ReelDetectionMethod
) {
    TIKTOK(
        "com.zhiliaoapp.musically",
        "TikTok",
        ReelDetectionMethod.WINDOW_STATE_VERTICAL_SWIPE
    ),
    INSTAGRAM(
        "com.instagram.android",
        "Instagram Reels",
        ReelDetectionMethod.VIEW_SCROLLED_REEL_CONTAINER
    ),
    YOUTUBE_SHORTS(
        "com.google.android.youtube",
        "YouTube Shorts",
        ReelDetectionMethod.WINDOW_STATE_SHORTS_TAB
    ),
    FACEBOOK_REELS(
        "com.facebook.katana",
        "Facebook Reels",
        ReelDetectionMethod.VIEW_SCROLLED_REEL_CONTAINER
    ),
    SNAPCHAT_SPOTLIGHT(
        "com.snapchat.android",
        "Snapchat Spotlight",
        ReelDetectionMethod.WINDOW_STATE_VERTICAL_SWIPE
    ),
    REDDIT_VIDEO(
        "com.reddit.frontpage",
        "Reddit Video Feed",
        ReelDetectionMethod.VIEW_SCROLLED_REEL_CONTAINER
    );

    companion object {
        fun fromPackage(pkg: String): ReelSupportedApp? =
            values().firstOrNull { it.packageName == pkg }
    }
}

enum class ReelDetectionMethod {
    // TikTok / Snapchat: full-screen vertical swipe, each swipe = new reel
    WINDOW_STATE_VERTICAL_SWIPE,
    // Instagram / Facebook: scroll inside a known reel container class
    VIEW_SCROLLED_REEL_CONTAINER,
    // YouTube: detect Shorts tab active + window state change = new short
    WINDOW_STATE_SHORTS_TAB,
}

// ─────────────────────────────────────────────
// App allowlist during reel cooldown
// (these are always allowed even during cooldown)
// ─────────────────────────────────────────────
object CooldownAllowlist {
    val ALWAYS_ALLOWED = setOf(
        // Long-form video / podcasts
        "com.spotify.music",
        "com.google.android.apps.youtube.music",
        "fm.castbox.audiobook.radio.podcast",
        "com.bambuna.podcastaddict",
        "com.apple.android.music",
        // Reading / articles
        "com.medium.reader",
        "org.wikipedia",
        "com.pocket",
        "com.instapaper.android",
        // Productivity
        "com.google.android.gm",          // Gmail
        "com.microsoft.launcher",
        "com.todoist.android.Todoist",
        "com.notion.id",
        // Maps / navigation
        "com.google.android.apps.maps",
        // Banking / utilities — never block these
        "com.android.phone",
        "com.google.android.dialer",
    )

    // YouTube is in the blocked list but allowed during cooldown
    // IF the user is watching a non-Shorts video (detected via accessibility)
    val CONDITIONAL_ALLOW = mapOf(
        "com.google.android.youtube" to "long_form_only"
    )
}
