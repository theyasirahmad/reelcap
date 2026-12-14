package dev.yasir.reelcap.domain

/** What kind of screen the user is looking at inside a social app. */
enum class Surface { REEL, FEED, LONG_FORM, ALLOWED, UNKNOWN }

enum class UiEventType { WINDOW_STATE_CHANGED, VIEW_SCROLLED }

/**
 * Android-free snapshot of an AccessibilityEvent, so detection can be unit-tested.
 *
 * @param fromIndex first visible item index reported by the scrolled list, or -1.
 */
data class UiEvent(
    val packageName: String,
    val type: UiEventType,
    val className: String?,
    val viewId: String?,
    val fromIndex: Int = -1,
    val timestampMs: Long = 0L,
)

data class Detection(
    val surface: Surface,
    /** True when this event means the user moved on to a new reel/short. */
    val countsAsReel: Boolean,
)

/**
 * Classifies accessibility events into surfaces and decides when a swipe
 * counts as one reel. Stateful only for per-package "last visible index"
 * and the last known surface. Not thread-safe; use it from one thread.
 */
class ReelDetector(signatures: List<AppSignature>) {

    private var byPackage: Map<String, AppSignature> = signatures.associateBy { it.packageName }
    private val lastIndex = HashMap<String, Int>()
    private val lastSurface = HashMap<String, Surface>()

    val supportedPackages: Set<String> get() = byPackage.keys

    fun updateSignatures(signatures: List<AppSignature>) {
        byPackage = signatures.associateBy { it.packageName }
    }

    fun lastSurface(packageName: String): Surface = lastSurface[packageName] ?: Surface.UNKNOWN

    fun onEvent(event: UiEvent): Detection {
        val sig = byPackage[event.packageName] ?: return Detection(Surface.UNKNOWN, false)
        val surface = classify(sig, event)

        // Window changes update the surface but never count: opening Shorts isn't a swipe.
        if (event.type == UiEventType.WINDOW_STATE_CHANGED) {
            if (surface != Surface.UNKNOWN) lastSurface[event.packageName] = surface
            lastIndex.remove(event.packageName)
            return Detection(surface, false)
        }

        if (surface != Surface.UNKNOWN) lastSurface[event.packageName] = surface
        if (surface != Surface.REEL) return Detection(surface, false)

        // Prefer index changes from paged lists. Fall back to "any scroll"
        // (debounced by the caller) when the view doesn't report indices.
        val counts = if (event.fromIndex >= 0) {
            val previous = lastIndex.put(event.packageName, event.fromIndex)
            previous != null && previous != event.fromIndex
        } else {
            true
        }
        return Detection(surface, counts)
    }

    internal fun classify(sig: AppSignature, event: UiEvent): Surface {
        val cls = event.className.orEmpty()
        val id = event.viewId.orEmpty()
        val clsLower = cls.lowercase()
        val idLower = id.lowercase()

        fun matchesAny(entries: List<String>): Boolean = entries.any { entry ->
            entry.isNotBlank() && (cls == entry || id == entry ||
                cls.endsWith(entry) || id.endsWith(entry) ||
                (entry.length >= 6 && (cls.contains(entry) || id.contains(entry))))
        }
        fun hasKeyword(keywords: List<String>): Boolean =
            keywords.any { k -> clsLower.contains(k) || idLower.contains(k) }

        // Order matters: allow (DMs, search) > reel > long-form > feed.
        // Reel is checked before long-form because YouTube's Shorts player
        // reuses "watch"-style names internally.
        if (hasKeyword(sig.allowKeywords)) return Surface.ALLOWED
        if (matchesAny(sig.reelClasses) || matchesAny(sig.reelViewIds) || hasKeyword(sig.reelKeywords))
            return Surface.REEL
        if (matchesAny(sig.longFormClasses) || hasKeyword(sig.longFormClasses.map(String::lowercase)))
            return Surface.LONG_FORM
        if (matchesAny(sig.feedClasses) || matchesAny(sig.feedViewIds)) return Surface.FEED

        if (event.type == UiEventType.VIEW_SCROLLED) {
            if (sig.wholeAppIsReel) return Surface.REEL
            if (sig.unknownScrollIsFeed) return Surface.FEED
        }
        return Surface.UNKNOWN
    }
}

/** Which surfaces are blocked while a cooldown is running. */
object CooldownRules {
    fun isBlocked(surface: Surface, allowLongForm: Boolean): Boolean = when (surface) {
        Surface.REEL, Surface.FEED -> true
        Surface.LONG_FORM -> !allowLongForm
        Surface.ALLOWED, Surface.UNKNOWN -> false
    }
}
