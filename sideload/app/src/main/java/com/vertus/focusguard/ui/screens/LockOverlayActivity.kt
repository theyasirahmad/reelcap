package com.vertus.focusguard.ui.screens

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vertus.focusguard.service.UsageMonitorService
import com.vertus.focusguard.ui.theme.FocusGuardTheme
import com.vertus.focusguard.ui.viewmodel.LockViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class LockOverlayActivity : ComponentActivity() {

    private val viewModel: LockViewModel by viewModels()

    companion object {
        const val EXTRA_BLOCKED_PKG = "blocked_pkg"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val blockedPkg = intent.getStringExtra(EXTRA_BLOCKED_PKG) ?: ""

        setContent {
            FocusGuardTheme {
                LockScreen(
                    blockedPkg    = blockedPkg,
                    viewModel     = viewModel,
                    onTempUnlock  = { handleTempUnlock(blockedPkg) },
                    onGoBack      = { goHome() }
                )
            }
        }
    }

    private fun handleTempUnlock(pkg: String) {
        // Send 5-min grace to service
        val intent = Intent(this, UsageMonitorService::class.java).apply {
            action = UsageMonitorService.ACTION_UNLOCK_TEMP
            putExtra(UsageMonitorService.EXTRA_UNLOCK_PKG, pkg)
        }
        startService(intent)
        finish()
    }

    private fun goHome() {
        val homeIntent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }
        startActivity(homeIntent)
        finish()
    }

    override fun onBackPressed() {
        // Block back button — user must explicitly choose
        goHome()
    }
}

@Composable
fun LockScreen(
    blockedPkg   : String,
    viewModel    : LockViewModel,
    onTempUnlock : () -> Unit,
    onGoBack     : () -> Unit
) {
    val config      by viewModel.config.collectAsState()
    val usedToday   by viewModel.usedTodayMillis.collectAsState()

    var showPinDialog   by remember { mutableStateOf(false) }
    var showUnlockWarn  by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF0D0D0D), Color(0xFF1A0A2E))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp),
            modifier = Modifier.padding(32.dp)
        ) {
            // Shield icon
            Text("🛡️", fontSize = 72.sp)

            Text(
                text       = "Focus Time",
                fontSize   = 32.sp,
                fontWeight = FontWeight.Bold,
                color      = Color.White
            )

            Text(
                text      = "You've used your ${config?.poolLimitMinutes ?: 30} min daily limit for social media.",
                fontSize  = 16.sp,
                color     = Color(0xFFB0B0B0),
                textAlign = TextAlign.Center
            )

            // Usage stat
            val usedMin = usedToday / 60_000L
            Text(
                text      = "Used today: ${usedMin}m",
                fontSize  = 14.sp,
                color     = Color(0xFF8B5CF6)
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Primary: Go back home
            Button(
                onClick = onGoBack,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF7C3AED)
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("Go Back", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            }

            // Secondary: 5-min unlock (adds friction)
            OutlinedButton(
                onClick  = { showUnlockWarn = true },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                colors   = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFD97706)),
                border   = BorderStroke(1.dp, Color(0xFFD97706)),
                shape    = RoundedCornerShape(12.dp)
            ) {
                Text("Allow 5 More Minutes", fontSize = 15.sp)
            }

            // PIN disable (if PIN is set)
            if (config?.pinEnabled == true) {
                TextButton(onClick = { showPinDialog = true }) {
                    Text("Disable Blocker (PIN Required)", color = Color(0xFF6B7280), fontSize = 13.sp)
                }
            }

            Text(
                text      = "Resets at midnight",
                fontSize  = 12.sp,
                color     = Color(0xFF4B5563)
            )
        }

        // PIN dialog
        if (showPinDialog) {
            PinDialog(
                onDismiss = { showPinDialog = false },
                onVerify  = { pin ->
                    viewModel.verifyAndDisable(pin) { success ->
                        if (success) onTempUnlock() else { /* shake */ }
                    }
                }
            )
        }

        // 5-min unlock warning
        if (showUnlockWarn) {
            AlertDialog(
                onDismissRequest = { showUnlockWarn = false },
                title   = { Text("5-Minute Unlock", color = Color.White) },
                text    = { Text("You'll get 5 minutes then be blocked again. This counts toward tomorrow's limit too.", color = Color(0xFFB0B0B0)) },
                confirmButton = {
                    TextButton(onClick = { showUnlockWarn = false; onTempUnlock() }) {
                        Text("I understand", color = Color(0xFFD97706))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showUnlockWarn = false }) {
                        Text("Cancel", color = Color(0xFF6B7280))
                    }
                },
                containerColor = Color(0xFF1F1F2E)
            )
        }
    }
}

@Composable
fun PinDialog(
    onDismiss : () -> Unit,
    onVerify  : (String) -> Unit
) {
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title   = { Text("Enter PIN", color = Color.White) },
        text    = {
            Column {
                OutlinedTextField(
                    value         = pin,
                    onValueChange = { if (it.length <= 6) { pin = it; error = false } },
                    label         = { Text("PIN") },
                    isError       = error,
                    singleLine    = true
                )
                if (error) Text("Incorrect PIN", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
            }
        },
        confirmButton = {
            TextButton(onClick = { onVerify(pin) }) { Text("Confirm") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
        containerColor = Color(0xFF1F1F2E)
    )
}
