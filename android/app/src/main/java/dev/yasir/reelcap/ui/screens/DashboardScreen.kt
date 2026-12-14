package dev.yasir.reelcap.ui.screens

import android.os.SystemClock
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.yasir.reelcap.R
import dev.yasir.reelcap.data.model.BlockedApp
import dev.yasir.reelcap.data.model.DailyUsage
import dev.yasir.reelcap.domain.CommitmentLock
import dev.yasir.reelcap.domain.ReelPolicy
import dev.yasir.reelcap.ui.components.PinDialog
import dev.yasir.reelcap.ui.components.rememberResumeTick
import dev.yasir.reelcap.ui.viewmodel.DashboardViewModel
import dev.yasir.reelcap.util.DateUtil
import dev.yasir.reelcap.util.Permissions
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    onOpenSettings: () -> Unit,
    onEnableAccessibility: () -> Unit,
    onEnableUsageAccess: () -> Unit,
    viewModel: DashboardViewModel = hiltViewModel(),
) {
    val ctx = LocalContext.current
    val config by viewModel.config.collectAsStateWithLifecycle()
    val usage by viewModel.todayUsage.collectAsStateWithLifecycle()
    val apps by viewModel.enabledApps.collectAsStateWithLifecycle()
    val reelsToday by viewModel.reelsToday.collectAsStateWithLifecycle()
    val cooldownState by viewModel.cooldownState.collectAsStateWithLifecycle()
    val lockMs by viewModel.lockRemainingMs.collectAsStateWithLifecycle()

    val resumeTick = rememberResumeTick()
    val a11yOn = remember(resumeTick) { Permissions.isAccessibilityEnabled(ctx) }
    val usageOn = remember(resumeTick) { Permissions.hasUsageAccess(ctx) }

    // Refresh usage totals while the dashboard is visible.
    LaunchedEffect(resumeTick) {
        while (true) {
            viewModel.refreshUsage()
            delay(30_000)
        }
    }
    // One-second tick for the cooldown countdown.
    var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = SystemClock.elapsedRealtime()
            delay(1_000)
        }
    }
    val cooldownRemaining = remember(now, cooldownState) { viewModel.cooldownRemainingMs(cooldownState) }

    val enabledPkgs = apps.map { it.packageName }.toSet()
    val limitedUsage = usage.filter { it.packageName in enabledPkgs }
    val limitMs = config.poolLimitMinutes * 60_000L
    val usedMs = limitedUsage.sumOf { it.usedMillis }
    val sinceCooldown = ReelPolicy.reelsSinceLastCooldown(reelsToday, cooldownState, DateUtil.todayKey())

    var askPinToPause by remember { mutableStateOf(false) }
    var askPinForSettings by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name), fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = { if (config.pinEnabled) askPinForSettings = true else onOpenSettings() }) {
                        Icon(Icons.Default.Settings, contentDescription = stringResource(R.string.settings))
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (!a11yOn) item {
                NoticeCard(
                    stringResource(R.string.dashboard_a11y_off_title),
                    stringResource(R.string.dashboard_a11y_off_body),
                    onEnableAccessibility,
                )
            }
            if (!usageOn) item {
                NoticeCard(
                    stringResource(R.string.dashboard_usage_off_title),
                    stringResource(R.string.dashboard_usage_off_body),
                    onEnableUsageAccess,
                )
            }
            if (cooldownRemaining > 0) item {
                CooldownBanner(cooldownRemaining, config.allowLongFormDuringCooldown)
            }
            item {
                ReelCounterCard(
                    sinceCooldown = sinceCooldown,
                    total = reelsToday,
                    limit = config.reelLimitCount,
                    cooldownMinutes = config.cooldownMinutes,
                    cooldownActive = cooldownRemaining > 0,
                )
            }
            item { UsageRingCard(usedMs, limitMs) }
            item {
                // Pausing is a weakening change, so the commitment lock disables it (PIN or not).
                val lockedNote = if (lockMs > 0 && config.isActive) {
                    stringResource(R.string.locked_note, CommitmentLock.minutesLeft(lockMs))
                } else null
                ActiveToggleCard(config.isActive, lockedNote) { wantActive ->
                    if (!wantActive && config.pinEnabled) askPinToPause = true else viewModel.setActive(wantActive)
                }
            }
            if (limitedUsage.isNotEmpty()) {
                item {
                    Text(stringResource(R.string.dashboard_breakdown), style = MaterialTheme.typography.titleMedium)
                }
                items(limitedUsage.sortedByDescending { it.usedMillis }, key = { it.packageName }) { u ->
                    AppUsageRow(u, apps.firstOrNull { it.packageName == u.packageName }, limitMs)
                }
            } else {
                item {
                    Text(
                        stringResource(R.string.dashboard_empty),
                        color = Color.Gray,
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                    )
                }
            }
        }
    }

    if (askPinToPause) {
        PinDialog(
            title = stringResource(R.string.pin_enter_title),
            onDismiss = { askPinToPause = false },
            verify = viewModel::verifyPin,
            onSuccess = { askPinToPause = false; viewModel.setActive(false) },
        )
    }
    if (askPinForSettings) {
        PinDialog(
            title = stringResource(R.string.pin_enter_title),
            onDismiss = { askPinForSettings = false },
            verify = viewModel::verifyPin,
            onSuccess = { askPinForSettings = false; onOpenSettings() },
        )
    }
}

@Composable
private fun NoticeCard(title: String, body: String, onAction: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF3B2A06)),
    ) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold, color = Color(0xFFFBBF24))
                Text(body, fontSize = 12.sp, color = Color(0xFFD1D5DB))
            }
            TextButton(onClick = onAction) { Text(stringResource(R.string.btn_turn_on)) }
        }
    }
}

@Composable
private fun CooldownBanner(remainingMs: Long, allowLongForm: Boolean) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF7F1D1D)),
    ) {
        Row(
            Modifier.padding(16.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("🧊", fontSize = 32.sp)
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.dashboard_cooldown_title), fontWeight = FontWeight.Bold, color = Color(0xFFFCA5A5))
                Text(
                    stringResource(R.string.dashboard_cooldown_body, DateUtil.formatCountdown(remainingMs)),
                    color = Color(0xFFFECACA), fontSize = 13.sp,
                )
                if (allowLongForm) {
                    Text(stringResource(R.string.dashboard_cooldown_longform), color = Color(0xFFD1D5DB), fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun ReelCounterCard(sinceCooldown: Int, total: Int, limit: Int, cooldownMinutes: Int, cooldownActive: Boolean) {
    val progress = if (limit > 0) (sinceCooldown.toFloat() / limit).coerceIn(0f, 1f) else 0f
    val barColor = when {
        cooldownActive -> Color(0xFFEF4444)
        progress > 0.8f -> Color(0xFFF59E0B)
        else -> Color(0xFF7C3AED)
    }
    val animated by animateFloatAsState(progress, tween(600, easing = EaseOutCubic), label = "reels")

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("📱  " + stringResource(R.string.dashboard_reels_today), fontWeight = FontWeight.SemiBold)
                Text(
                    stringResource(R.string.dashboard_reels_progress, sinceCooldown, limit),
                    fontWeight = FontWeight.Bold, color = barColor,
                )
            }
            Spacer(Modifier.height(10.dp))
            Box(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(Color(0xFF2D2D2D))) {
                Box(Modifier.fillMaxHeight().fillMaxWidth(animated).clip(CircleShape).background(barColor))
            }
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.dashboard_reels_remaining, (limit - sinceCooldown).coerceAtLeast(0), cooldownMinutes),
                color = Color.Gray, fontSize = 12.sp,
            )
            Text(stringResource(R.string.dashboard_reels_total, total), color = Color.Gray, fontSize = 12.sp)
        }
    }
}

@Composable
private fun UsageRingCard(usedMs: Long, limitMs: Long) {
    val progress = if (limitMs > 0) (usedMs.toFloat() / limitMs).coerceIn(0f, 1f) else 0f
    val locked = usedMs >= limitMs
    val color = when {
        locked -> Color(0xFFEF4444)
        progress > 0.75f -> Color(0xFFF59E0B)
        else -> Color(0xFF7C3AED)
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
    ) {
        Column(Modifier.padding(24.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(150.dp)) {
                ProgressRing(progress, color, 150.dp)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(DateUtil.formatMillisShort(usedMs), fontSize = 28.sp, fontWeight = FontWeight.Bold)
                    Text(stringResource(R.string.dashboard_of, DateUtil.formatMillisShort(limitMs)), fontSize = 12.sp, color = Color.Gray)
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                if (locked) stringResource(R.string.dashboard_limit_reached)
                else stringResource(R.string.dashboard_remaining, DateUtil.formatMillisShort(limitMs - usedMs)),
                color = if (locked) Color(0xFFEF4444) else Color(0xFF9CA3AF),
            )
        }
    }
}

@Composable
private fun ProgressRing(progress: Float, color: Color, size: Dp) {
    val animated by animateFloatAsState(progress, tween(800, easing = EaseOutCubic), label = "ring")
    Canvas(Modifier.size(size)) {
        val stroke = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round)
        drawArc(color.copy(alpha = 0.15f), -90f, 360f, false, style = stroke)
        drawArc(color, -90f, 360f * animated, false, style = stroke)
    }
}

@Composable
private fun ActiveToggleCard(isActive: Boolean, lockedNote: String?, onToggle: (Boolean) -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isActive) Color(0xFF0D2B1A) else MaterialTheme.colorScheme.surfaceVariant,
        ),
    ) {
        Row(
            Modifier.padding(16.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column {
                Text(
                    stringResource(if (isActive) R.string.dashboard_active else R.string.dashboard_paused),
                    fontWeight = FontWeight.SemiBold,
                    color = if (isActive) Color(0xFF34D399) else Color.Gray,
                )
                Text(stringResource(R.string.dashboard_active_sub), fontSize = 12.sp, color = Color.Gray)
                if (lockedNote != null) Text("🔒 $lockedNote", fontSize = 12.sp, color = Color(0xFFF59E0B))
            }
            Switch(
                checked = isActive,
                onCheckedChange = onToggle,
                enabled = lockedNote == null,
                colors = SwitchDefaults.colors(checkedTrackColor = Color(0xFF059669)),
            )
        }
    }
}

@Composable
private fun AppUsageRow(usage: DailyUsage, app: BlockedApp?, limitMs: Long) {
    val fraction = if (limitMs > 0) (usage.usedMillis.toFloat() / limitMs).coerceIn(0f, 1f) else 0f
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(app?.displayName ?: usage.packageName.substringAfterLast('.'), Modifier.width(100.dp), fontSize = 13.sp)
        Box(Modifier.weight(1f).height(6.dp).clip(CircleShape).background(Color(0xFF2D2D2D))) {
            Box(Modifier.fillMaxHeight().fillMaxWidth(fraction).clip(CircleShape).background(Color(0xFF7C3AED)))
        }
        Text(DateUtil.formatMillisShort(usage.usedMillis), fontSize = 12.sp, color = Color.Gray, modifier = Modifier.width(48.dp))
    }
}
