package com.vertus.focusguard.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.vertus.focusguard.ui.viewmodel.SettingsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack    : () -> Unit,
    viewModel : SettingsViewModel = hiltViewModel()
) {
    val config      by viewModel.config.collectAsState()
    val apps        by viewModel.allApps.collectAsState()

    var limitSlider  by remember(config) { mutableStateOf(config?.poolLimitMinutes?.toFloat() ?: 30f) }
    var showPinSetup by remember { mutableStateOf(false) }
    var newPin       by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier       = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {

            // ── Daily limit ──────────────────────────────────────────
            item {
                SectionHeader("Daily Limit")
                Card(shape = RoundedCornerShape(16.dp)) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            "${limitSlider.toInt()} minutes total",
                            fontWeight = FontWeight.SemiBold,
                            fontSize   = 18.sp
                        )
                        Text("Shared across all blocked apps", fontSize = 12.sp, color = Color.Gray)
                        Spacer(modifier = Modifier.height(8.dp))
                        Slider(
                            value         = limitSlider,
                            onValueChange = { limitSlider = it },
                            onValueChangeFinished = {
                                viewModel.updateLimit(limitSlider.toInt())
                            },
                            valueRange = 5f..180f,
                            steps      = 34
                        )
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("5m", fontSize = 11.sp, color = Color.Gray)
                            Text("3h", fontSize = 11.sp, color = Color.Gray)
                        }
                    }
                }
            }

            // ── VPN DNS toggle ───────────────────────────────────────
            item {
                SectionHeader("Network Blocking")
                Card(shape = RoundedCornerShape(16.dp)) {
                    Row(
                        modifier = Modifier.padding(16.dp).fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Block via VPN/DNS", fontWeight = FontWeight.SemiBold)
                            Text(
                                "Prevents access through browser too. On-device only — no data leaves your phone.",
                                fontSize = 12.sp,
                                color    = Color.Gray
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked         = config?.vpnEnabled ?: true,
                            onCheckedChange = { viewModel.setVpnEnabled(it) }
                        )
                    }
                }
            }

            // ── PIN protection ───────────────────────────────────────
            item {
                SectionHeader("PIN Protection")
                Card(shape = RoundedCornerShape(16.dp)) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Require PIN to disable", fontWeight = FontWeight.SemiBold)
                                Text("Adds friction against turning off the blocker", fontSize = 12.sp, color = Color.Gray)
                            }
                            Switch(
                                checked         = config?.pinEnabled ?: false,
                                onCheckedChange = { enabled ->
                                    if (enabled) showPinSetup = true
                                    else viewModel.disablePin()
                                }
                            )
                        }
                        if (config?.pinEnabled == true) {
                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                onClick  = { showPinSetup = true },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Change PIN")
                            }
                        }
                    }
                }
            }

            // ── App list ─────────────────────────────────────────────
            item { SectionHeader("Blocked Apps") }

            items(apps) { app ->
                Card(shape = RoundedCornerShape(12.dp)) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp).fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(app.displayName, fontWeight = FontWeight.Medium)
                            Text(app.packageName, fontSize = 11.sp, color = Color.Gray)
                        }
                        Switch(
                            checked         = app.isEnabled,
                            onCheckedChange = { viewModel.toggleApp(app.packageName, it) }
                        )
                    }
                }
            }
        }
    }

    // PIN setup dialog
    if (showPinSetup) {
        AlertDialog(
            onDismissRequest = { showPinSetup = false },
            title   = { Text("Set PIN") },
            text    = {
                OutlinedTextField(
                    value         = newPin,
                    onValueChange = { if (it.length <= 6) newPin = it },
                    label         = { Text("4–6 digit PIN") },
                    singleLine    = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (newPin.length >= 4) {
                        viewModel.setPin(newPin)
                        newPin = ""
                        showPinSetup = false
                    }
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showPinSetup = false; newPin = "" }) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun SectionHeader(text: String) {
    Text(
        text     = text,
        style    = MaterialTheme.typography.labelLarge,
        color    = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(bottom = 4.dp)
    )
}
