package dev.yasir.reelcap.domain

import org.json.JSONArray
import org.json.JSONObject

enum class DetectionMethod {
    WINDOW_STATE_VERTICAL_SWIPE,
    VIEW_SCROLLED_REEL_CONTAINER,
    WINDOW_STATE_SHORTS_TAB,
    TIME_BASED_ESTIMATION;

    companion object {
        fun parse(value: String?): DetectionMethod =
            entries.firstOrNull { it.name == value } ?: VIEW_SCROLLED_REEL_CONTAINER
    }
}

/**
 * How to recognise reel, feed and long-form surfaces inside one app.
 *
 * Class names and view IDs come from `shared/blocked-signatures/app-signatures.json`
 * and change whenever an app ships a new UI. The keyword lists are built-in
 * fallbacks that survive most renames ("reel", "shorts", "clips" …).
 */
data class AppSignature(
    val packageName: String,
    val appName: String,
    val method: DetectionMethod,
    val reelClasses: List<String> = emptyList(),
    val reelViewIds: List<String> = emptyList(),
    val feedClasses: List<String> = emptyList(),
    val feedViewIds: List<String> = emptyList(),
    val longFormClasses: List<String> = emptyList(),
    /** Lower-case substrings that mark a reel surface in a class name or view ID. */
    val reelKeywords: List<String> = emptyList(),
    /** Lower-case substrings that mark a surface which is never blocked (DMs, search…). */
    val allowKeywords: List<String> = emptyList(),
    /** Every scrollable surface in this app is a reel feed (TikTok). */
    val wholeAppIsReel: Boolean = false,
    /** Unrecognised scrollable surfaces count as feed (Instagram, Facebook). */
    val unknownScrollIsFeed: Boolean = false,
)

object SignatureParser {

    /**
     * Parses app-signatures.json. Android-platform entries are merged over the
     * built-in defaults: the file overrides class/view lists, while defaults
     * keep supplying keyword fallbacks. Malformed entries are skipped.
     */
    fun parse(json: String, defaults: List<AppSignature> = DefaultSignatures.ALL): List<AppSignature> {
        val root = JSONObject(json)
        val array = root.optJSONArray("signatures") ?: JSONArray()
        val fromFile = mutableMapOf<String, AppSignature>()

        for (i in 0 until array.length()) {
            val o = array.optJSONObject(i) ?: continue
            val pkg = o.optString("packageName").takeIf { it.isNotBlank() } ?: continue
            val platform = o.optString("platform", "android")
            if (platform != "android" && platform != "both") continue

            val base = defaults.firstOrNull { it.packageName == pkg }
            fromFile[pkg] = AppSignature(
                packageName     = pkg,
                appName         = o.optString("appName", base?.appName ?: pkg),
                method          = DetectionMethod.parse(o.optString("detectionMethod")),
                reelClasses     = o.strings("reelContainerClasses"),
                reelViewIds     = o.strings("reelContainerViewIds"),
                feedClasses     = o.strings("feedScrollClasses"),
                feedViewIds     = o.strings("feedScrollViewIds"),
                longFormClasses = (o.strings("longFormAllowedClasses") + (base?.longFormClasses ?: emptyList())).distinct(),
                reelKeywords    = base?.reelKeywords ?: emptyList(),
                allowKeywords   = base?.allowKeywords ?: emptyList(),
                wholeAppIsReel  = base?.wholeAppIsReel ?: false,
                unknownScrollIsFeed = base?.unknownScrollIsFeed ?: false,
            )
        }

        val merged = defaults.associateBy { it.packageName }.toMutableMap()
        merged.putAll(fromFile)
        return merged.values.toList()
    }

    private fun JSONObject.strings(key: String): List<String> {
        val arr = optJSONArray(key) ?: return emptyList()
        return (0 until arr.length()).mapNotNull { arr.optString(it).takeIf(String::isNotBlank) }
    }
}

/** Built-in fallbacks used when the asset is missing or an app isn't listed. */
object DefaultSignatures {

    private val MESSAGING = listOf("direct", "inbox", "thread", "message", "chat", "composer", "search")

    val ALL: List<AppSignature> = listOf(
        AppSignature(
            packageName = "com.zhiliaoapp.musically",
            appName = "TikTok",
            method = DetectionMethod.WINDOW_STATE_VERTICAL_SWIPE,
            reelKeywords = listOf("feed", "viewpager", "video"),
            allowKeywords = MESSAGING,
            wholeAppIsReel = true,
        ),
        AppSignature(
            packageName = "com.ss.android.ugc.trill",
            appName = "TikTok",
            method = DetectionMethod.WINDOW_STATE_VERTICAL_SWIPE,
            reelKeywords = listOf("feed", "viewpager", "video"),
            allowKeywords = MESSAGING,
            wholeAppIsReel = true,
        ),
        AppSignature(
            packageName = "com.instagram.android",
            appName = "Instagram",
            method = DetectionMethod.VIEW_SCROLLED_REEL_CONTAINER,
            reelKeywords = listOf("clips", "reel"),
            allowKeywords = MESSAGING,
            unknownScrollIsFeed = true,
        ),
        AppSignature(
            packageName = "com.facebook.katana",
            appName = "Facebook",
            method = DetectionMethod.VIEW_SCROLLED_REEL_CONTAINER,
            reelKeywords = listOf("reel", "video_home", "watch_feed"),
            allowKeywords = MESSAGING,
            unknownScrollIsFeed = true,
        ),
        AppSignature(
            packageName = "com.google.android.youtube",
            appName = "YouTube",
            method = DetectionMethod.WINDOW_STATE_SHORTS_TAB,
            // YouTube names its Shorts views "reel_*" internally.
            reelKeywords = listOf("shorts", "reel_"),
            longFormClasses = listOf("watch", "player_view", "watch_while"),
        ),
        AppSignature(
            packageName = "com.snapchat.android",
            appName = "Snapchat",
            method = DetectionMethod.WINDOW_STATE_VERTICAL_SWIPE,
            reelKeywords = listOf("spotlight"),
            allowKeywords = MESSAGING,
        ),
        AppSignature(
            packageName = "com.twitter.android",
            appName = "X",
            method = DetectionMethod.VIEW_SCROLLED_REEL_CONTAINER,
            reelKeywords = listOf("immersive", "reel", "vertical_video"),
            allowKeywords = MESSAGING,
            unknownScrollIsFeed = true,
        ),
        AppSignature(
            packageName = "com.reddit.frontpage",
            appName = "Reddit",
            method = DetectionMethod.VIEW_SCROLLED_REEL_CONTAINER,
            reelKeywords = listOf("video_feed", "fullbleed", "immersive"),
            allowKeywords = MESSAGING,
            unknownScrollIsFeed = true,
        ),
    )
}
