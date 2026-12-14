package dev.yasir.reelcap.ui.screens

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.yasir.reelcap.R
import dev.yasir.reelcap.flavor.FlavorFeatures
import dev.yasir.reelcap.ui.components.rememberResumeTick
import dev.yasir.reelcap.util.Permissions
import dev.yasir.reelcap.util.openUrl

private enum class Step {
    WELCOME, USAGE, RESTRICTED, DISCLOSURE, ACCESSIBILITY, NOTIFICATIONS, OVERLAY, VPN, ADMIN, DONE
}

private fun buildSteps(): List<Step> = buildList {
    add(Step.WELCOME)
    add(Step.USAGE)
    // Sideloaded APKs hit Android 13+ "restricted settings" at the Accessibility step.
    if (FlavorFeatures.IS_SIDELOADED) add(Step.RESTRICTED)
    add(Step.DISCLOSURE)
    add(Step.ACCESSIBILITY)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) add(Step.NOTIFICATIONS)
    if (FlavorFeatures.SUPPORTS_OVERLAY_FALLBACK) add(Step.OVERLAY)
    if (FlavorFeatures.SUPPORTS_VPN) add(Step.VPN)
    if (FlavorFeatures.SUPPORTS_DEVICE_ADMIN) add(Step.ADMIN)
    add(Step.DONE)
}

/**
 * First-run setup. Each permission gets its own screen and rationale. The
 * Accessibility disclosure is a separate step, and declining it skips the
 * Accessibility step while leaving the app usable.
 */
@Composable
fun SetupScreen(
    onAcceptDisclosure: () -> Unit,
    onDeclineDisclosure: () -> Unit,
    onVpnGranted: () -> Unit,
    onFinished: () -> Unit,
) {
    val ctx = LocalContext.current
    val appName = stringResource(R.string.app_name)
    val steps = remember { buildSteps() }
    var index by rememberSaveable { mutableIntStateOf(0) }
    val resumeTick = rememberResumeTick()
    var resultTick by remember { mutableIntStateOf(0) }

    val settingsLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        resultTick++
    }
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        resultTick++
    }
    val vpnLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (FlavorFeatures.vpnPrepareIntent(ctx) == null) onVpnGranted()
        resultTick++
    }

    fun launch(intent: Intent?) {
        if (intent == null) return
        try { settingsLauncher.launch(intent) } catch (_: ActivityNotFoundException) { }
    }
    fun next() { if (index < steps.lastIndex) index++ }

    val step = steps[index]

    if (step == Step.DISCLOSURE) {
        DisclosureScreen(
            onAgree = {
                onAcceptDisclosure()
                next()
                launch(Permissions.accessibilitySettingsIntent())
            },
            onDecline = {
                onDeclineDisclosure()
                // Skip the Accessibility step entirely.
                index = (steps.indexOf(Step.ACCESSIBILITY) + 1).coerceAtMost(steps.lastIndex)
            },
        )
        return
    }

    // Re-evaluated whenever we come back from Settings or a permission dialog.
    val granted: Boolean = remember(step, resumeTick, resultTick) {
        when (step) {
            Step.USAGE -> Permissions.hasUsageAccess(ctx)
            Step.ACCESSIBILITY -> Permissions.isAccessibilityEnabled(ctx)
            Step.NOTIFICATIONS -> Permissions.hasNotificationPermission(ctx)
            Step.OVERLAY -> FlavorFeatures.canDrawOverlays(ctx)
            Step.VPN -> FlavorFeatures.vpnPrepareIntent(ctx) == null
            Step.ADMIN -> FlavorFeatures.isDeviceAdminActive(ctx)
            else -> false
        }
    }

    val (emoji, title, body) = when (step) {
        Step.WELCOME -> Triple("🌊", stringResource(R.string.setup_welcome_title), stringResource(R.string.setup_welcome_body, appName))
        Step.USAGE -> Triple("📊", stringResource(R.string.setup_usage_title), stringResource(R.string.setup_usage_body, appName))
        Step.RESTRICTED -> Triple("🔓", stringResource(R.string.setup_restricted_title), stringResource(R.string.setup_restricted_body))
        Step.ACCESSIBILITY -> Triple("📱", stringResource(R.string.accessibility_service_label), stringResource(R.string.accessibility_service_summary))
        Step.NOTIFICATIONS -> Triple("🔔", stringResource(R.string.setup_notifications_title), stringResource(R.string.setup_notifications_body, appName))
        Step.OVERLAY -> Triple("🛡️", stringResource(R.string.setup_overlay_title), stringResource(R.string.setup_overlay_body))
        Step.VPN -> Triple("🌐", stringResource(R.string.setup_vpn_title), stringResource(R.string.setup_vpn_body))
        Step.ADMIN -> Triple("🔐", stringResource(R.string.setup_admin_title), stringResource(R.string.setup_admin_body))
        Step.DONE -> Triple("✅", stringResource(R.string.setup_done_title), stringResource(R.string.setup_done_body))
        Step.DISCLOSURE -> error("handled above")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .systemBarsPadding()
            .padding(horizontal = 32.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            steps.forEachIndexed { i, _ ->
                Box(
                    Modifier
                        .size(if (i == index) 10.dp else 8.dp)
                        .clip(CircleShape)
                        .background(
                            if (i <= index) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outline
                        )
                )
            }
        }
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Spacer(Modifier.height(48.dp))
            Text(emoji, fontSize = 64.sp)
            Spacer(Modifier.height(20.dp))
            Text(
                title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onBackground,
            )
            Spacer(Modifier.height(14.dp))
            Text(
                body, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 24.sp,
            )
            if (granted) {
                Spacer(Modifier.height(16.dp))
                Text(stringResource(R.string.granted), color = MaterialTheme.colorScheme.secondary)
            }
            if (step == Step.WELCOME) {
                Spacer(Modifier.height(16.dp))
                TextButton(onClick = { ctx.openUrl(R.string.privacy_policy_url) }) {
                    Text(stringResource(R.string.settings_privacy))
                }
            }
        }

        val primaryText: String
        val primaryAction: () -> Unit
        when {
            step == Step.WELCOME -> { primaryText = stringResource(R.string.btn_continue); primaryAction = ::next }
            step == Step.DONE -> { primaryText = stringResource(R.string.btn_finish); primaryAction = onFinished }
            step == Step.RESTRICTED -> {
                primaryText = stringResource(R.string.setup_open_app_info)
                primaryAction = { launch(Permissions.appDetailsIntent(ctx)) }
            }
            granted -> { primaryText = stringResource(R.string.btn_next); primaryAction = ::next }
            else -> {
                primaryText = stringResource(if (step == Step.NOTIFICATIONS) R.string.btn_grant else R.string.btn_open_settings)
                primaryAction = {
                    when (step) {
                        Step.USAGE -> launch(Permissions.usageAccessIntent())
                        Step.ACCESSIBILITY -> launch(Permissions.accessibilitySettingsIntent())
                        Step.NOTIFICATIONS -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        Step.OVERLAY -> launch(FlavorFeatures.overlayPermissionIntent(ctx))
                        Step.VPN -> FlavorFeatures.vpnPrepareIntent(ctx)?.let { vpnLauncher.launch(it) }
                        Step.ADMIN -> launch(FlavorFeatures.deviceAdminRequestIntent(ctx))
                        else -> Unit
                    }
                }
            }
        }

        Button(
            onClick = primaryAction,
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(16.dp),
        ) { Text(primaryText) }

        val showSkip = step !in setOf(Step.WELCOME, Step.DONE) && !granted
        if (showSkip || step == Step.RESTRICTED) {
            TextButton(onClick = ::next, modifier = Modifier.fillMaxWidth()) {
                Text(
                    stringResource(if (step == Step.RESTRICTED) R.string.btn_continue else R.string.btn_skip),
                    color = MaterialTheme.colorScheme.outline,
                )
            }
        } else {
            Spacer(Modifier.height(48.dp))
        }
    }
}
