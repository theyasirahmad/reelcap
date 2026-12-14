package dev.yasir.reelcap.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import dev.yasir.reelcap.overlay.BlockActions
import dev.yasir.reelcap.overlay.BlockModel
import dev.yasir.reelcap.overlay.BlockScreen
import dev.yasir.reelcap.service.UsageMonitorService
import dev.yasir.reelcap.ui.theme.ReelcapTheme

/**
 * FULL FLAVOR ONLY. Lock screen for the fallback monitor, used when the
 * AccessibilityService is off. Launched over other apps via SYSTEM_ALERT_WINDOW.
 */
class LockOverlayActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val pkg = intent.getStringExtra(EXTRA_PKG).orEmpty()
        val model = BlockModel.DailyLimit(
            packageName = pkg,
            usedMs = intent.getLongExtra(EXTRA_USED_MS, 0L),
            limitMs = intent.getLongExtra(EXTRA_LIMIT_MS, 0L),
            appLabel = pkg.substringAfterLast('.'),
        )
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() = goHome()
        })
        setContent {
            ReelcapTheme {
                BlockScreen(
                    model = model,
                    actions = BlockActions(
                        onClose = ::goHome,
                        onGrace = { UsageMonitorService.grace(this, it); finish() },
                        onOpenLongForm = ::goHome,
                        onOpenApp = {
                            startActivity(Intent(this, MainActivity::class.java))
                            finish()
                        },
                    ),
                )
            }
        }
    }

    private fun goHome() {
        startActivity(
            Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
        finish()
    }

    companion object {
        const val EXTRA_PKG = "pkg"
        const val EXTRA_USED_MS = "used_ms"
        const val EXTRA_LIMIT_MS = "limit_ms"
    }
}
