package com.vertus.focusguard.ui.screens

import android.app.AppOpsManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.net.VpnService
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// ── Data ─────────────────────────────────────────────────────────────────────

private data class PermStep(
    val title: String,
    val description: String,
    val emoji: String,
    val isGranted: (Context) -> Boolean,
    val request: (Context, (Intent) -> Unit) -> Unit,
)

private fun hasUsageAccess(ctx: Context): Boolean {
    return try {
        val ops = ctx.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = ops.checkOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            android.os.Process.myUid(),
            ctx.packageName
        )
        mode == AppOpsManager.MODE_ALLOWED
    } catch (e: Exception) { false }
}

private fun hasOverlayPermission(ctx: Context): Boolean =
    Settings.canDrawOverlays(ctx)

private fun hasNotificationPermission(ctx: Context): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ctx.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) ==
                android.content.pm.PackageManager.PERMISSION_GRANTED
    } else true

private fun steps(ctx: Context) = listOf(
    PermStep(
        title = "Usage Access",
        description = "FocusGuard needs to see which app is in the foreground so it can track your social media time accurately.",
        emoji = "📊",
        isGranted = ::hasUsageAccess,
        request = { c, launch ->
            launch(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
        }
    ),
    PermStep(
        title = "Display Over Other Apps",
        description = "Required to show the focus lock screen on top of blocked apps when your limit is reached.",
        emoji = "🛡️",
        isGranted = ::hasOverlayPermission,
        request = { c, launch ->
            launch(
                Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:${c.packageName}")
                )
            )
        }
    ),
    PermStep(
        title = "Notifications",
        description = "FocusGuard runs a background service with a persistent notification so Android doesn't kill it.",
        emoji = "🔔",
        isGranted = ::hasNotificationPermission,
        request = { c, launch ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                // Handled via system dialog — caller passes intent via launcher
                launch(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                    putExtra(Settings.EXTRA_APP_PACKAGE, c.packageName)
                })
            }
        }
    ),
    PermStep(
        title = "VPN Permission (Optional)",
        description = "Runs an on-device DNS filter that blocks social media in browsers too. No data leaves your device.",
        emoji = "🔒",
        isGranted = { c -> VpnService.prepare(c) == null },
        request = { c, launch ->
            val intent = VpnService.prepare(c)
            if (intent != null) launch(intent)
        }
    ),
)

// ── Screen ────────────────────────────────────────────────────────────────────

@Composable
fun PermissionSetupScreen(onAllGranted: () -> Unit) {
    val ctx = LocalContext.current
    val allSteps = remember { steps(ctx) }

    var currentStep by remember { mutableIntStateOf(0) }
    // Recheck granted status when user returns from settings
    var tick by remember { mutableIntStateOf(0) }

    // Generic settings launcher (re-checks after return)
    val settingsLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { tick++ }

    // Notification runtime permission launcher (Android 13+)
    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { tick++ }

    val step = allSteps.getOrNull(currentStep) ?: run {
        // All steps exhausted
        LaunchedEffect(Unit) { onAllGranted() }
        return
    }

    val granted = remember(tick, currentStep) { step.isGranted(ctx) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .systemBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 32.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // ── Progress dots ────────────────────────────────────────────────
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                allSteps.forEachIndexed { i, s ->
                    val active = i == currentStep
                    val done   = remember(tick) { s.isGranted(ctx) } && i < currentStep
                    Box(
                        modifier = Modifier
                            .size(if (active) 10.dp else 8.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    done   -> MaterialTheme.colorScheme.primary
                                    active -> MaterialTheme.colorScheme.primary
                                    else   -> MaterialTheme.colorScheme.outline
                                }
                            )
                    )
                }
            }

            Spacer(Modifier.weight(1f))

            // ── Animated content area ────────────────────────────────────────
            AnimatedContent(
                targetState = currentStep,
                transitionSpec = {
                    (slideInHorizontally { it } + fadeIn()) togetherWith
                            (slideOutHorizontally { -it } + fadeOut())
                },
                label = "perm_step"
            ) { idx ->
                val s = allSteps[idx]
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = s.emoji,
                        fontSize = 72.sp
                    )
                    Spacer(Modifier.height(24.dp))
                    Text(
                        text = s.title,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Spacer(Modifier.height(16.dp))
                    Text(
                        text = s.description,
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 24.sp
                    )
                }
            }

            Spacer(Modifier.weight(1f))

            // ── Buttons ──────────────────────────────────────────────────────
            if (!granted) {
                Button(
                    onClick = {
                        // Special-case notification permission on Android 13+
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            currentStep == 2  // notification step index
                        ) {
                            notifLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            step.request(ctx) { intent ->
                                settingsLauncher.launch(intent)
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Text(
                        text = if (currentStep == allSteps.lastIndex) "Grant (Optional)" else "Grant Permission",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
                Spacer(Modifier.height(12.dp))
                // Skip allowed for the optional VPN step
                if (currentStep == allSteps.lastIndex) {
                    TextButton(
                        onClick = { onAllGranted() },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Skip for now", color = MaterialTheme.colorScheme.outline)
                    }
                }
            } else {
                // Already granted — show Next / Finish
                val isLast = currentStep == allSteps.lastIndex
                Button(
                    onClick = {
                        if (isLast) onAllGranted()
                        else currentStep++
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary
                    )
                ) {
                    Text(
                        text = if (isLast) "✓ All Set!" else "Next →",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }
}
