package dev.yasir.focusguard.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import dev.yasir.focusguard.data.model.BlockedApp
import dev.yasir.focusguard.data.model.DailyUsage
import dev.yasir.focusguard.ui.viewmodel.DashboardViewModel
import dev.yasir.focusguard.util.DateUtil
import kotlin.math.max

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    onNavigateToSettings : () -> Unit,
    viewModel            : DashboardViewModel = hiltViewModel()
) {
    val config         by viewModel.config.collectAsState()
    val usageList      by viewModel.todayUsage.collectAsState()
    val enabledApps    by viewModel.enabledApps.collectAsState()
    val isActive       by viewModel.isActive.collectAsState()
    val reelCount      by viewModel.reelCountToday.collectAsState()
    val cooldownUntil  by viewModel.cooldownUntil.collectAsState()

    val limitMs       = (config?.poolLimitMinutes ?: 30) * 60_000L
    val reelLimit     = config?.reelLimitCount ?: 100
    val cooldownMins  = config?.cooldownMinutes ?: 30
    val usedMs        = usageList.sumOf { it.usedMillis }
    val progress      = (usedMs.toFloat() / limitMs).coerceIn(0f, 1f)
    val reelProgress  = (reelCount.toFloat() / reelLimit).coerceIn(0f, 1f)

    val isCooldownActive = cooldownUntil > android.os.SystemClock.elapsedRealtime()
    val cooldownRemainingMs = max(0L, cooldownUntil - android.os.SystemClock.elapsedRealtime())

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("FocusGuard", fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = onNavigateToSettings) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { padding ->
        LazyColumn(
            modifier            = Modifier.padding(padding).fillMaxSize(),
            contentPadding      = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // ── Cooldown banner (shown only when cooldown is active) ──
            if (isCooldownActive) {
                item {
                    CooldownBannerCard(remainingMs = cooldownRemainingMs, cooldownMins = cooldownMins)
                }
            }

            // ── Main usage ring ──
            item {
                UsageRingCard(
                    usedMs    = usedMs,
                    limitMs   = limitMs,
                    progress  = progress,
                    isLocked  = usedMs >= limitMs
                )
            }

            // ── Reel counter card ──
            item {
                ReelCounterCard(
                    reelCount        = reelCount,
                    reelLimit        = reelLimit,
                    reelProgress     = reelProgress,
                    isCooldownActive = isCooldownActive,
                    cooldownMins     = cooldownMins
                )
            }

            // ── Active toggle ──
            item {
                ActiveToggleCard(
                    isActive  = isActive,
                    onToggle  = { viewModel.setActive(it) }
                )
            }

            // ── Per-app breakdown ──
            if (usageList.isNotEmpty()) {
                item {
                    Text(
                        "Today's Breakdown",
                        style     = MaterialTheme.typography.titleMedium,
                        modifier  = Modifier.padding(vertical = 4.dp)
                    )
                }
                items(usageList.sortedByDescending { it.usedMillis }) { usage ->
                    val app = enabledApps.firstOrNull { it.packageName == usage.packageName }
                    AppUsageRow(usage = usage, app = app, limitMs = limitMs)
                }
            } else {
                item {
                    EmptyState()
                }
            }
        }
    }
}

@Composable
fun CooldownBannerCard(remainingMs: Long, cooldownMins: Int) {
    val remainingMins = (remainingMs / 60_000).toInt()
    val remainingSecs = ((remainingMs % 60_000) / 1000).toInt()

    // Pulse animation for the banner
    val infiniteTransition = rememberInfiniteTransition(label = "cooldown_pulse")
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.7f, targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = EaseInOut),
            repeatMode = RepeatMode.Reverse
        ),
        label = "banner_alpha"
    )

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape    = RoundedCornerShape(16.dp),
        colors   = CardDefaults.cardColors(containerColor = Color(0xFF7F1D1D).copy(alpha = alpha))
    ) {
        Row(
            modifier              = Modifier.padding(16.dp).fillMaxWidth(),
            verticalAlignment     = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("🧊", fontSize = 32.sp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "Scroll Cooldown Active",
                    fontWeight = FontWeight.Bold,
                    color      = Color(0xFFFCA5A5),
                    fontSize   = 15.sp
                )
                Text(
                    "Feed scrolling & reels blocked for ${remainingMins}m ${remainingSecs}s",
                    color    = Color(0xFFEF4444),
                    fontSize = 12.sp
                )
                Text(
                    "Long-form content (YouTube, articles) is still allowed.",
                    color    = Color.Gray,
                    fontSize = 11.sp
                )
            }
        }
    }
}

@Composable
fun ReelCounterCard(
    reelCount        : Int,
    reelLimit        : Int,
    reelProgress     : Float,
    isCooldownActive : Boolean,
    cooldownMins     : Int
) {
    val barColor = when {
        isCooldownActive   -> Color(0xFFEF4444)
        reelProgress > 0.8f -> Color(0xFFF59E0B)
        else               -> Color(0xFF7C3AED)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape    = RoundedCornerShape(16.dp),
        colors   = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment     = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier              = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment  = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("📱", fontSize = 20.sp)
                    Text(
                        "Reels Today",
                        fontWeight = FontWeight.SemiBold,
                        fontSize   = 15.sp
                    )
                }
                Text(
                    "$reelCount / $reelLimit",
                    fontWeight = FontWeight.Bold,
                    fontSize   = 16.sp,
                    color      = barColor
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Box(modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(Color(0xFF2D2D2D))) {
                val animatedProgress by animateFloatAsState(
                    targetValue   = reelProgress,
                    animationSpec = tween(600, easing = EaseOutCubic),
                    label         = "reel_bar"
                )
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(animatedProgress)
                        .clip(CircleShape)
                        .background(barColor)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (isCooldownActive) {
                Text(
                    "🔒 Cooldown active — reel limit reached",
                    color    = Color(0xFFEF4444),
                    fontSize = 12.sp
                )
            } else {
                val remaining = reelLimit - reelCount
                Text(
                    if (remaining > 0)
                        "$remaining reels remaining before ${cooldownMins}-min cooldown"
                    else
                        "Reel limit reached — cooldown starting",
                    color    = Color.Gray,
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
fun UsageRingCard(
    usedMs  : Long,
    limitMs : Long,
    progress: Float,
    isLocked: Boolean
) {
    val ringColor = when {
        isLocked          -> Color(0xFFEF4444)
        progress > 0.75f  -> Color(0xFFF59E0B)
        else              -> Color(0xFF7C3AED)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape    = RoundedCornerShape(20.dp),
        colors   = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier            = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(160.dp)) {
                CircularProgressRing(progress = progress, color = ringColor, size = 160.dp)
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        DateUtil.formatMillisShort(usedMs),
                        fontSize   = 28.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text("of ${DateUtil.formatMillisShort(limitMs)}", fontSize = 12.sp, color = Color.Gray)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (isLocked) {
                Text("🔒 Daily limit reached", color = Color(0xFFEF4444), fontWeight = FontWeight.SemiBold)
            } else {
                val remaining = limitMs - usedMs
                Text("${DateUtil.formatMillisShort(remaining)} remaining", color = Color(0xFF6B7280))
            }
        }
    }
}

@Composable
fun CircularProgressRing(progress: Float, color: Color, size: Dp) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress,
        animationSpec = tween(800, easing = EaseOutCubic),
        label = "ring"
    )
    androidx.compose.foundation.Canvas(modifier = Modifier.size(size)) {
        val strokeWidth = 16.dp.toPx()
        drawArc(
            color      = color.copy(alpha = 0.15f),
            startAngle = -90f,
            sweepAngle = 360f,
            useCenter  = false,
            style      = Stroke(width = strokeWidth, cap = StrokeCap.Round)
        )
        drawArc(
            color      = color,
            startAngle = -90f,
            sweepAngle = 360f * animatedProgress,
            useCenter  = false,
            style      = Stroke(width = strokeWidth, cap = StrokeCap.Round)
        )
    }
}

@Composable
fun ActiveToggleCard(isActive: Boolean, onToggle: (Boolean) -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape    = RoundedCornerShape(16.dp),
        colors   = CardDefaults.cardColors(
            containerColor = if (isActive) Color(0xFF0D2B1A) else MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Row(
            modifier = Modifier.padding(16.dp).fillMaxWidth(),
            verticalAlignment       = Alignment.CenterVertically,
            horizontalArrangement   = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    if (isActive) "Blocking Active" else "Blocking Paused",
                    fontWeight = FontWeight.SemiBold,
                    color      = if (isActive) Color(0xFF34D399) else Color.Gray
                )
                Text("Social media apps", fontSize = 12.sp, color = Color.Gray)
            }
            Switch(
                checked        = isActive,
                onCheckedChange = onToggle,
                colors         = SwitchDefaults.colors(
                    checkedThumbColor  = Color.White,
                    checkedTrackColor  = Color(0xFF059669)
                )
            )
        }
    }
}

@Composable
fun AppUsageRow(usage: DailyUsage, app: BlockedApp?, limitMs: Long) {
    val fraction = (usage.usedMillis.toFloat() / limitMs).coerceIn(0f, 1f)
    val barColor = when {
        fraction > 0.9f -> Color(0xFFEF4444)
        fraction > 0.6f -> Color(0xFFF59E0B)
        else            -> Color(0xFF7C3AED)
    }

    Row(
        modifier            = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment   = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text     = app?.displayName ?: usage.packageName.substringAfterLast('.'),
            modifier = Modifier.width(100.dp),
            fontSize = 13.sp
        )
        Box(modifier = Modifier.weight(1f).height(6.dp).clip(CircleShape).background(Color(0xFF2D2D2D))) {
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(fraction)
                    .clip(CircleShape)
                    .background(barColor)
            )
        }
        Text(
            DateUtil.formatMillisShort(usage.usedMillis),
            fontSize = 12.sp,
            color    = Color.Gray,
            modifier = Modifier.width(44.dp)
        )
    }
}

@Composable
fun EmptyState() {
    Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("✅", fontSize = 48.sp)
            Spacer(modifier = Modifier.height(8.dp))
            Text("No social media used today", color = Color.Gray)
        }
    }
}
