package dev.yasir.reelcap.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import dagger.hilt.android.AndroidEntryPoint
import dev.yasir.reelcap.data.db.LimitsRepository
import dev.yasir.reelcap.data.db.ReelRepository
import dev.yasir.reelcap.data.model.BlockConfig
import dev.yasir.reelcap.data.model.CooldownState
import dev.yasir.reelcap.domain.CooldownRules
import dev.yasir.reelcap.domain.ReelDebouncer
import dev.yasir.reelcap.domain.ReelDetector
import dev.yasir.reelcap.domain.SignatureStore
import dev.yasir.reelcap.domain.UiEvent
import dev.yasir.reelcap.domain.UiEventType
import dev.yasir.reelcap.flavor.FlavorFeatures
import dev.yasir.reelcap.overlay.BlockActions
import dev.yasir.reelcap.overlay.BlockModel
import dev.yasir.reelcap.overlay.OverlayController
import dev.yasir.reelcap.ui.MainActivity
import dev.yasir.reelcap.util.DeviceClock
import dev.yasir.reelcap.util.Notifications
import dev.yasir.reelcap.util.UsageTracker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * The enforcement engine.
 *
 * Receives window-state and scroll events from the social apps the user selected,
 * and only from those (`packageNames` is set at runtime). It then:
 *  1. classifies the screen (reel / feed / long-form / allowed) and counts reels;
 *  2. while a reel cooldown runs, backs out of reel and feed screens and shows
 *     the cooldown overlay;
 *  3. enforces the daily time limit using Usage access totals.
 *
 * It never reads message text or typed input, and it sends nothing off the device.
 */
@AndroidEntryPoint
class ReelcapAccessibilityService : AccessibilityService() {

    @Inject lateinit var repository: LimitsRepository
    @Inject lateinit var reelRepository: ReelRepository
    @Inject lateinit var usageTracker: UsageTracker
    @Inject lateinit var signatureStore: SignatureStore
    @Inject lateinit var clock: DeviceClock

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val handler = Handler(Looper.getMainLooper())

    private lateinit var detector: ReelDetector
    private lateinit var overlay: OverlayController
    private val debouncer = ReelDebouncer()

    private var config = BlockConfig()
    private var cooldown = CooldownState()
    private var limitedPackages = emptySet<String>()
    private val graceUntil = HashMap<String, Long>()   // pkg -> elapsedRealtime
    private var lastEnforceAt = 0L
    private var lastUsageRefreshAt = 0L
    private var lastLimitCheckAt = 0L

    private val limitCheck = Runnable { recheckDailyLimit() }

    override fun onServiceConnected() {
        super.onServiceConnected()
        detector = ReelDetector(signatureStore.signatures)
        overlay = OverlayController(this).apply {
            actions = BlockActions(
                onClose = ::onOverlayClose,
                onGrace = ::onGrace,
                onOpenLongForm = ::openLongForm,
                onOpenApp = ::openMainApp,
            )
        }
        _connected.value = true

        scope.launch { repository.observeConfig().collect { config = it } }
        scope.launch { reelRepository.observeCooldownState().collect { cooldown = it } }
        scope.launch {
            repository.observeEnabledApps().collect { apps ->
                limitedPackages = apps.map { it.packageName }.toSet()
                applyPackageFilter()
            }
        }
        scope.launch(Dispatchers.IO) {
            repository.pruneOldUsage()
            reelRepository.pruneOld()
        }
        Log.d(TAG, "connected")
    }

    /** Only receive events from apps we limit or count reels in. */
    private fun applyPackageFilter() {
        val info = serviceInfo ?: return
        val packages = (limitedPackages + detector.supportedPackages).toTypedArray()
        info.packageNames = packages
        info.eventTypes = AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED or AccessibilityEvent.TYPE_VIEW_SCROLLED
        info.flags = info.flags or AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS
        serviceInfo = info
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        event ?: return
        if (!::detector.isInitialized) return
        val pkg = event.packageName?.toString() ?: return
        if (pkg == packageName) return

        val type = when (event.eventType) {
            AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> UiEventType.WINDOW_STATE_CHANGED
            AccessibilityEvent.TYPE_VIEW_SCROLLED -> UiEventType.VIEW_SCROLLED
            else -> return
        }

        if (pkg in detector.supportedPackages) handleReelEvent(event, pkg, type)
        if (type == UiEventType.WINDOW_STATE_CHANGED && pkg in limitedPackages) {
            // Social apps fire many window events per screen; reading usage once every few seconds is enough.
            val now = clock.elapsedRealtime()
            if (now - lastLimitCheckAt >= LIMIT_CHECK_THROTTLE_MS) {
                lastLimitCheckAt = now
                checkDailyLimit(pkg)
            }
        }
    }

    // ── Reels & cooldown ─────────────────────────────────────────────

    private fun handleReelEvent(event: AccessibilityEvent, pkg: String, type: UiEventType) {
        val viewId = if (type == UiEventType.VIEW_SCROLLED) {
            runCatching { event.source?.viewIdResourceName }.getOrNull()
        } else null

        val detection = detector.onEvent(
            UiEvent(
                packageName = pkg,
                type = type,
                className = event.className?.toString(),
                viewId = viewId,
                fromIndex = event.fromIndex,
                timestampMs = event.eventTime,
            )
        )

        if (!config.isActive) return

        if (isCooldownActive() &&
            CooldownRules.isBlocked(detection.surface, config.allowLongFormDuringCooldown)
        ) {
            enforceCooldown(pkg)
            return
        }

        if (config.reelCountingEnabled && detection.countsAsReel &&
            debouncer.shouldCount(pkg, clock.elapsedRealtime())
        ) {
            scope.launch {
                val update = withContext(Dispatchers.IO) { reelRepository.recordReels(pkg) }
                if (update.warn) Notifications.reelWarning(this@ReelcapAccessibilityService, update.sinceLastCooldown, update.limit)
                if (update.cooldownStarted) {
                    cooldown = withContext(Dispatchers.IO) { reelRepository.cooldownState() }
                    Notifications.cooldownStarted(this@ReelcapAccessibilityService, update.cooldownMinutes)
                    enforceCooldown(pkg)
                }
            }
        }
    }

    private fun isCooldownActive(): Boolean = reelRepository.remainingFor(cooldown) > 0L

    private fun enforceCooldown(pkg: String) {
        val now = clock.elapsedRealtime()
        if (now - lastEnforceAt < ENFORCE_THROTTLE_MS) return
        lastEnforceAt = now
        performGlobalAction(GLOBAL_ACTION_BACK)
        overlay.show(
            BlockModel.Cooldown(
                packageName = pkg,
                endsAtElapsed = now + reelRepository.remainingFor(cooldown),
                reelLimit = config.reelLimitCount,
                allowLongForm = config.allowLongFormDuringCooldown,
            )
        )
    }

    // ── Daily time limit ─────────────────────────────────────────────

    private fun checkDailyLimit(pkg: String) {
        if (!config.isActive || !usageTracker.hasAccess()) return
        handler.removeCallbacks(limitCheck)
        val now = clock.elapsedRealtime()
        val grace = graceUntil[pkg] ?: 0L
        if (now < grace) {
            handler.postDelayed(limitCheck, grace - now + 500)
            return
        }
        scope.launch {
            val byPkg = withContext(Dispatchers.IO) { usageTracker.todayByPackage(limitedPackages) }
            val used = byPkg.values.sum()
            val limitMs = config.poolLimitMinutes * 60_000L
            refreshUsageCache()
            if (used >= limitMs) {
                showDailyLimit(pkg, used, limitMs)
            } else {
                handler.postDelayed(limitCheck, (limitMs - used).coerceIn(5_000L, 60_000L))
            }
        }
    }

    /** Timer path: re-check only if a limited app is still on screen. */
    private fun recheckDailyLimit() {
        val power = getSystemService(PowerManager::class.java)
        val front = runCatching { rootInActiveWindow?.packageName?.toString() }.getOrNull()
        if (front == null || front !in limitedPackages) return
        if (power?.isInteractive == false) {
            handler.postDelayed(limitCheck, 30_000L)
            return
        }
        checkDailyLimit(front)
    }

    private fun showDailyLimit(pkg: String, usedMs: Long, limitMs: Long) {
        if (overlay.isShowing) return
        FlavorFeatures.onDailyLimitReached(this, config.vpnEnabled)
        overlay.show(BlockModel.DailyLimit(pkg, usedMs, limitMs, appLabel(pkg)))
    }

    private fun refreshUsageCache() {
        val now = clock.elapsedRealtime()
        if (now - lastUsageRefreshAt < 10_000L) return
        lastUsageRefreshAt = now
        scope.launch(Dispatchers.IO) { usageTracker.refreshToday() }
    }

    // ── Overlay actions ──────────────────────────────────────────────

    private fun onOverlayClose() {
        val model = overlay.current
        overlay.hide()
        if (model is BlockModel.DailyLimit) performGlobalAction(GLOBAL_ACTION_HOME)
    }

    private fun onGrace(pkg: String) {
        graceUntil[pkg] = clock.elapsedRealtime() + GRACE_MS
        overlay.hide()
        handler.removeCallbacks(limitCheck)
        handler.postDelayed(limitCheck, GRACE_MS + 500)
    }

    private fun openLongForm() {
        overlay.hide()
        val intent = packageManager.getLaunchIntentForPackage(YOUTUBE)
            ?: return openMainApp()
        startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    private fun openMainApp() {
        overlay.hide()
        startActivity(
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }

    private fun appLabel(pkg: String): String = runCatching {
        val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.getApplicationInfo(pkg, PackageManager.ApplicationInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION") packageManager.getApplicationInfo(pkg, 0)
        }
        packageManager.getApplicationLabel(info).toString()
    }.getOrDefault(pkg.substringAfterLast('.'))

    override fun onInterrupt() = Unit

    override fun onUnbind(intent: Intent?): Boolean {
        _connected.value = false
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        _connected.value = false
        handler.removeCallbacksAndMessages(null)
        if (::overlay.isInitialized) overlay.hide()
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val TAG = "FocusA11y"
        private const val ENFORCE_THROTTLE_MS = 1_500L
        private const val LIMIT_CHECK_THROTTLE_MS = 3_000L
        private const val GRACE_MS = 5 * 60_000L
        private const val YOUTUBE = "com.google.android.youtube"

        private val _connected = MutableStateFlow(false)
        /** True while the system has this service bound (same process only). */
        val connected: StateFlow<Boolean> = _connected.asStateFlow()
    }
}
