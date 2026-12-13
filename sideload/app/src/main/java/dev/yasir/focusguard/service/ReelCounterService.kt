package dev.yasir.focusguard.service

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import dagger.hilt.android.AndroidEntryPoint
import dev.yasir.focusguard.data.db.ReelRepository
import dev.yasir.focusguard.data.model.CooldownAllowlist
import dev.yasir.focusguard.data.model.ReelDetectionMethod
import dev.yasir.focusguard.data.model.ReelSupportedApp
import dev.yasir.focusguard.util.DateUtil
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * ReelCounterService
 *
 * An AccessibilityService that counts reel / short-form video swipes across
 * TikTok, Instagram Reels, YouTube Shorts, Facebook Reels, Snapchat Spotlight.
 *
 * Detection strategy per app:
 *
 * TikTok / Snapchat:
 *   Full-screen vertical swipe UIs. Each TYPE_WINDOW_STATE_CHANGED where
 *   the class is the video player = new reel loaded. We debounce 400ms to
 *   avoid double-counting.
 *
 * Instagram / Facebook Reels:
 *   TYPE_VIEW_SCROLLED on a container whose class name contains "reel" or
 *   "clips". Each scroll event where the scroll delta crosses a threshold
 *   (full-screen height ≈ one reel swipe) counts as 1 reel.
 *
 * YouTube Shorts:
 *   TYPE_WINDOW_STATE_CHANGED when the Shorts tab is active. Each new
 *   activity/fragment transition inside Shorts = 1 short.
 *
 * After the reel limit is hit:
 *   - ReelRepository records cooldownUntilEpoch
 *   - UsageMonitorService / FocusAccessibilityService enforces the cooldown
 *     (shows lock overlay for feed/reel access but allows long-form)
 */
@AndroidEntryPoint
class ReelCounterService : AccessibilityService() {

    @Inject lateinit var reelRepository: ReelRepository

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // ── Debounce state ───────────────────────────────────────────────────────
    private var lastReelCountedPackage: String = ""
    private var lastReelCountedTime: Long = 0L
    private val DEBOUNCE_MS = 500L

    // ── YouTube Shorts detection state ───────────────────────────────────────
    private var youtubeInShortsTab = false
    private var lastYoutubeClassName = ""

    // ── Instagram / Facebook scroll tracking ─────────────────────────────────
    // Track scroll position changes — a full-screen swipe is roughly one reel
    private val scrollState = mutableMapOf<String, Int>() // pkg -> last scroll Y

    // ─────────────────────────────────────────────────────────────────────────
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        event ?: return
        val pkg = event.packageName?.toString() ?: return
        val app = ReelSupportedApp.fromPackage(pkg) ?: return

        when (app.reelDetectionMethod) {
            ReelDetectionMethod.WINDOW_STATE_VERTICAL_SWIPE ->
                handleVerticalSwipeApp(event, pkg)

            ReelDetectionMethod.VIEW_SCROLLED_REEL_CONTAINER ->
                handleScrollContainerApp(event, pkg)

            ReelDetectionMethod.WINDOW_STATE_SHORTS_TAB ->
                handleYouTubeShorts(event, pkg)
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // TikTok / Snapchat: each new window state in the video player = new reel
    // ─────────────────────────────────────────────────────────────────────────
    private fun handleVerticalSwipeApp(event: AccessibilityEvent, pkg: String) {
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return

        val className = event.className?.toString() ?: return

        // TikTok video player activity class names (may change with app updates)
        val isTikTokVideoPlayer = pkg == "com.zhiliaoapp.musically" && (
            className.contains("VideoPlayer", ignoreCase = true) ||
            className.contains("FeedVideoCard", ignoreCase = true) ||
            className.contains("AwemeDetailActivity", ignoreCase = true)
        )

        // Snapchat Spotlight
        val isSnapSpotlight = pkg == "com.snapchat.android" && (
            className.contains("Spotlight", ignoreCase = true) ||
            className.contains("StorySnapActivity", ignoreCase = true)
        )

        if (isTikTokVideoPlayer || isSnapSpotlight) {
            incrementReelCount(pkg)
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Instagram / Facebook: scroll events inside reel container
    // ─────────────────────────────────────────────────────────────────────────
    private fun handleScrollContainerApp(event: AccessibilityEvent, pkg: String) {
        if (event.eventType != AccessibilityEvent.TYPE_VIEW_SCROLLED) return

        val className = event.className?.toString() ?: return
        val source: AccessibilityNodeInfo? = event.source

        // Check if the scrolled view is a reel/clips container
        val isReelContainer = className.contains("reel", ignoreCase = true) ||
            className.contains("clips", ignoreCase = true) ||
            className.contains("VideoFeed", ignoreCase = true) ||
            source?.viewIdResourceName?.contains("reel", ignoreCase = true) == true ||
            source?.viewIdResourceName?.contains("clips", ignoreCase = true) == true

        // Instagram-specific: the reel viewer has a vertical RecyclerView
        // that scrolls by exactly one full screen per reel
        val isInstagramReelViewer = pkg == "com.instagram.android" && (
            className.contains("VerticalViewPager", ignoreCase = true) ||
            source?.viewIdResourceName?.contains("clips_viewer", ignoreCase = true) == true
        )

        // Facebook Reels
        val isFacebookReelViewer = pkg == "com.facebook.katana" && (
            source?.viewIdResourceName?.contains("reel", ignoreCase = true) == true
        )

        if (isInstagramReelViewer || isFacebookReelViewer || isReelContainer) {
            // scrollToIndex or fromIndex change = one full reel swipe
            val fromIndex = event.fromIndex
            val toIndex = event.toIndex
            if (fromIndex >= 0 && toIndex > fromIndex) {
                // Each index change = one reel (ViewPager-style pagination)
                val reelsScrolled = toIndex - fromIndex
                repeat(reelsScrolled) { incrementReelCount(pkg) }
            } else {
                // Fallback: treat any scroll event in reel container as a reel
                incrementReelCount(pkg)
            }
        }
        source?.recycle()
    }

    // ─────────────────────────────────────────────────────────────────────────
    // YouTube Shorts detection
    // ─────────────────────────────────────────────────────────────────────────
    private fun handleYouTubeShorts(event: AccessibilityEvent, pkg: String) {
        val className = event.className?.toString() ?: return

        when (event.eventType) {
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> {
                // Detect when user enters or leaves Shorts
                val enteringShorts = className.contains("ShortsActivity", ignoreCase = true) ||
                    className.contains("ReelWatchFragment", ignoreCase = true) ||
                    className.contains("ShortsPlayerFragment", ignoreCase = true)

                val leavingShorts = !enteringShorts &&
                    youtubeInShortsTab &&
                    className.contains("Activity", ignoreCase = true)

                if (enteringShorts && !youtubeInShortsTab) {
                    youtubeInShortsTab = true
                    // Count as 1 reel for opening Shorts
                    incrementReelCount(pkg)
                } else if (enteringShorts && youtubeInShortsTab &&
                    className != lastYoutubeClassName) {
                    // New short loaded (class changed within Shorts)
                    incrementReelCount(pkg)
                } else if (leavingShorts) {
                    youtubeInShortsTab = false
                }

                lastYoutubeClassName = className
            }

            AccessibilityEvent.TYPE_VIEW_SCROLLED -> {
                if (youtubeInShortsTab) {
                    // Vertical swipe within Shorts = new short
                    incrementReelCount(pkg)
                }
            }
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Core: increment reel count with debounce
    // ─────────────────────────────────────────────────────────────────────────
    private fun incrementReelCount(packageName: String) {
        val now = System.currentTimeMillis()
        // Debounce: skip if same app counted within DEBOUNCE_MS
        if (packageName == lastReelCountedPackage && now - lastReelCountedTime < DEBOUNCE_MS) {
            return
        }
        lastReelCountedPackage = packageName
        lastReelCountedTime = now

        serviceScope.launch {
            val dateKey = DateUtil.todayKey()
            val newCount = reelRepository.incrementReelCount(packageName, dateKey)
            val config = reelRepository.getReelConfig()

            // Check if we've hit the limit
            val totalCount = if (config.poolReelCounting) {
                reelRepository.getTotalReelCountToday(dateKey)
            } else {
                newCount
            }

            if (totalCount >= config.reelLimitPerDay) {
                // Trigger cooldown
                val cooldownUntil = now + (config.cooldownMinutes * 60 * 1000L)
                reelRepository.setCooldown(packageName, dateKey, cooldownUntil)

                // If pool mode, set cooldown on all reel-supported apps
                if (config.poolReelCounting) {
                    reelRepository.setGlobalReelCooldown(dateKey, cooldownUntil)
                }
            } else if (totalCount >= config.notifyAt) {
                // Send warning notification
                reelRepository.sendReelWarningNotification(totalCount, config.reelLimitPerDay)
            }
        }
    }

    override fun onInterrupt() {
        // Service interrupted — nothing to clean up
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        // Service info is configured via XML (accessibility_service_config.xml)
    }
}
