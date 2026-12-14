package dev.yasir.reelcap.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.yasir.reelcap.BuildConfig
import dev.yasir.reelcap.R
import dev.yasir.reelcap.data.model.BlockConfig
import dev.yasir.reelcap.domain.CommitmentLock
import dev.yasir.reelcap.flavor.FlavorFeatures
import dev.yasir.reelcap.ui.components.rememberResumeTick
import dev.yasir.reelcap.ui.viewmodel.SettingsViewModel
import dev.yasir.reelcap.util.DateUtil
import dev.yasir.reelcap.util.Permissions
import dev.yasir.reelcap.util.openUrl
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onEnableAccessibility: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val ctx = LocalContext.current
    val config by viewModel.config.collectAsStateWithLifecycle()
    val apps by viewModel.allApps.collectAsStateWithLifecycle()
    val lockMs by viewModel.lockRemainingMs.collectAsStateWithLifecycle()
    val locked = lockMs > 0
    val lockNote = if (locked) stringResource(R.string.locked_note, CommitmentLock.minutesLeft(lockMs)) else null
    val c = config ?: BlockConfig()
    val resumeTick = rememberResumeTick()
    val a11yOn = remember(resumeTick) { Permissions.isAccessibilityEnabled(ctx) }
    val usageOn = remember(resumeTick) { Permissions.hasUsageAccess(ctx) }
    val adminOn = remember(resumeTick) { FlavorFeatures.isDeviceAdminActive(ctx) }

    var showPinSetup by remember { mutableStateOf(false) }
    val vpnLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        if (FlavorFeatures.vpnPrepareIntent(ctx) == null) viewModel.setVpnEnabled(true)
    }
    val adminLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back))
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding).fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (locked) item {
                Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text("🔒  " + stringResource(R.string.lock_banner_title), fontWeight = FontWeight.SemiBold)
                        Text(
                            stringResource(R.string.lock_banner_body, CommitmentLock.minutesLeft(lockMs)),
                            fontSize = 12.sp, color = Color.Gray,
                        )
                    }
                }
            }

            // ── Reels ─────────────────────────────────────────────────
            item { SectionHeader(stringResource(R.string.settings_reels_section)) }
            item {
                SettingsCard {
                    SwitchRow(
                        stringResource(R.string.settings_reel_counting),
                        stringResource(R.string.settings_reel_counting_desc),
                        c.reelCountingEnabled,
                        onChange = viewModel::setReelCountingEnabled,
                        lockedNote = lockNote.takeIf { c.reelCountingEnabled },
                    )
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                    StepSlider(
                        label = { stringResource(R.string.settings_reel_limit, it) },
                        value = c.reelLimitCount,
                        range = BlockConfig.REEL_LIMIT_MIN..BlockConfig.REEL_LIMIT_MAX,
                        step = 10,
                        enabled = c.reelCountingEnabled,
                        onCommit = viewModel::updateReelLimit,
                        stricterIsLower = true,
                        lockedNote = lockNote,
                    )
                    StepSlider(
                        label = { stringResource(R.string.settings_cooldown_length, it) },
                        value = c.cooldownMinutes,
                        range = BlockConfig.COOLDOWN_MIN..BlockConfig.COOLDOWN_MAX,
                        step = 5,
                        enabled = c.reelCountingEnabled,
                        onCommit = viewModel::updateCooldownMinutes,
                        stricterIsLower = false,
                        lockedNote = lockNote,
                    )
                    HorizontalDivider(Modifier.padding(vertical = 8.dp))
                    SwitchRow(
                        stringResource(R.string.settings_long_form),
                        stringResource(R.string.settings_long_form_desc),
                        c.allowLongFormDuringCooldown,
                        onChange = viewModel::setAllowLongForm,
                        lockedNote = lockNote.takeIf { !c.allowLongFormDuringCooldown },
                    )
                    StepSlider(
                        label = { stringResource(R.string.settings_long_form_threshold, DateUtil.formatMillis(it * 1000L)) },
                        value = c.longFormMinDurationSeconds,
                        range = BlockConfig.LONG_FORM_MIN_SECONDS..BlockConfig.LONG_FORM_MAX_SECONDS,
                        step = 30,
                        enabled = c.allowLongFormDuringCooldown,
                        onCommit = viewModel::updateLongFormThreshold,
                        description = stringResource(R.string.settings_long_form_threshold_desc),
                        stricterIsLower = false,
                        lockedNote = lockNote,
                    )
                }
            }

            // ── Daily time limit ──────────────────────────────────────
            item { SectionHeader(stringResource(R.string.settings_daily_section)) }
            item {
                SettingsCard {
                    StepSlider(
                        label = { stringResource(R.string.settings_daily_limit, it) },
                        value = c.poolLimitMinutes,
                        range = SettingsViewModel.DAILY_MIN..SettingsViewModel.DAILY_MAX,
                        step = 5,
                        enabled = true,
                        onCommit = viewModel::updateDailyLimit,
                        description = stringResource(R.string.settings_daily_limit_desc),
                        stricterIsLower = true,
                        lockedNote = lockNote,
                    )
                }
            }

            item { SectionHeader(stringResource(R.string.settings_apps_section)) }
            items(apps, key = { it.packageName }) { app ->
                SettingsCard {
                    SwitchRow(
                        app.displayName, null, app.isEnabled,
                        lockedNote = lockNote.takeIf { app.isEnabled },
                    ) { viewModel.toggleApp(app.packageName, it) }
                }
            }

            // ── Browsers (full flavor) ────────────────────────────────
            if (FlavorFeatures.SUPPORTS_VPN) {
                item { SectionHeader(stringResource(R.string.settings_browser_section)) }
                item {
                    SettingsCard {
                        SwitchRow(
                            stringResource(R.string.settings_vpn),
                            stringResource(R.string.settings_vpn_desc),
                            c.vpnEnabled,
                            lockedNote = lockNote.takeIf { c.vpnEnabled },
                        ) { enabled ->
                            if (enabled) {
                                val prepare = FlavorFeatures.vpnPrepareIntent(ctx)
                                if (prepare != null) vpnLauncher.launch(prepare) else viewModel.setVpnEnabled(true)
                            } else {
                                viewModel.setVpnEnabled(false)
                                FlavorFeatures.onVpnSettingChanged(ctx, false)
                            }
                        }
                    }
                }
            }

            // ── Protection ────────────────────────────────────────────
            item { SectionHeader(stringResource(R.string.settings_protection_section)) }
            item {
                SettingsCard {
                    SwitchRow(
                        stringResource(R.string.settings_pin),
                        stringResource(R.string.settings_pin_desc),
                        c.pinEnabled,
                        lockedNote = lockNote.takeIf { c.pinEnabled },
                    ) { enabled -> if (enabled) showPinSetup = true else viewModel.disablePin() }
                    if (c.pinEnabled) {
                        OutlinedButton(onClick = { showPinSetup = true }, modifier = Modifier.fillMaxWidth()) {
                            Text(stringResource(R.string.settings_pin_change))
                        }
                    }
                    if (FlavorFeatures.SUPPORTS_DEVICE_ADMIN) {
                        HorizontalDivider(Modifier.padding(vertical = 8.dp))
                        SwitchRow(
                            stringResource(R.string.settings_device_admin), stringResource(R.string.setup_admin_body), adminOn,
                            lockedNote = lockNote.takeIf { adminOn },
                        ) { enable ->
                            if (enable) FlavorFeatures.deviceAdminRequestIntent(ctx)?.let { adminLauncher.launch(it) }
                            else ctx.startActivity(Permissions.appDetailsIntent(ctx))
                        }
                    }
                }
            }

            // ── Permissions ───────────────────────────────────────────
            item { SectionHeader(stringResource(R.string.settings_permissions_section)) }
            item {
                SettingsCard {
                    StatusRow(stringResource(R.string.settings_a11y_status), a11yOn, onEnableAccessibility)
                    StatusRow(stringResource(R.string.settings_usage_status), usageOn) {
                        ctx.startActivity(Permissions.usageAccessIntent())
                    }
                }
            }

            // ── About ─────────────────────────────────────────────────
            item { SectionHeader(stringResource(R.string.settings_about_section)) }
            item {
                Column(Modifier.fillMaxWidth()) {
                    TextButton(onClick = { ctx.openUrl(R.string.privacy_policy_url) }) { Text(stringResource(R.string.settings_privacy)) }
                    TextButton(onClick = { ctx.openUrl(R.string.support_url) }) { Text(stringResource(R.string.settings_support)) }
                    TextButton(onClick = { ctx.openUrl(R.string.source_code_url) }) { Text(stringResource(R.string.settings_source)) }
                    Text(
                        stringResource(R.string.settings_version, BuildConfig.VERSION_NAME),
                        fontSize = 12.sp, color = Color.Gray, modifier = Modifier.padding(start = 12.dp),
                    )
                }
            }
        }
    }

    if (showPinSetup) {
        PinSetupDialog(
            onDismiss = { showPinSetup = false },
            onSave = { viewModel.setPin(it); showPinSetup = false },
        )
    }
}


@Composable
fun SectionHeader(text: String) {
    Text(text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) { content() }
    }
}

/** [lockedNote] non-null means the commitment lock currently disables this switch. */
@Composable
private fun SwitchRow(
    title: String,
    description: String?,
    checked: Boolean,
    lockedNote: String? = null,
    onChange: (Boolean) -> Unit,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Medium)
            if (description != null) Text(description, fontSize = 12.sp, color = Color.Gray)
            if (lockedNote != null) Text("🔒 $lockedNote", fontSize = 12.sp, color = Color(0xFFF59E0B))
        }
        Spacer(Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onChange, enabled = lockedNote == null)
    }
}

@Composable
private fun StatusRow(title: String, on: Boolean, onFix: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f))
        Text(
            stringResource(if (on) R.string.status_on else R.string.status_off),
            color = if (on) Color(0xFF34D399) else Color(0xFFF59E0B),
        )
        if (!on) TextButton(onClick = onFix) { Text(stringResource(R.string.btn_turn_on)) }
    }
}

/** Slider that snaps to [step] and only saves when the finger lifts. */
@Composable
private fun StepSlider(
    label: @Composable (Int) -> String,
    value: Int,
    range: IntRange,
    step: Int,
    enabled: Boolean,
    onCommit: (Int) -> Unit,
    description: String? = null,
    stricterIsLower: Boolean = true,
    lockedNote: String? = null,
) {
    // While locked, the thumb can only move toward a stricter value.
    val allowed = CommitmentLock.allowedRange(range, value, stricterIsLower, locked = lockedNote != null)
    var current by remember(value) { mutableFloatStateOf(value.toFloat()) }
    val snapped = ((current / step).roundToInt() * step).coerceIn(allowed.first, allowed.last)
    Column(Modifier.padding(vertical = 4.dp)) {
        Text(label(snapped), fontWeight = FontWeight.SemiBold)
        if (description != null) Text(description, fontSize = 12.sp, color = Color.Gray)
        if (lockedNote != null) Text("🔒 $lockedNote", fontSize = 12.sp, color = Color(0xFFF59E0B))
        Slider(
            value = current,
            onValueChange = { current = it.coerceIn(allowed.first.toFloat(), allowed.last.toFloat()) },
            onValueChangeFinished = { onCommit(snapped) },
            valueRange = range.first.toFloat()..range.last.toFloat(),
            steps = ((range.last - range.first) / step - 1).coerceAtLeast(0),
            enabled = enabled,
        )
    }
}

@Composable
private fun PinSetupDialog(onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var pin by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.pin_set_title)) },
        text = {
            OutlinedTextField(
                value = pin,
                onValueChange = { v -> if (v.length <= 6 && v.all(Char::isDigit)) pin = v },
                label = { Text(stringResource(R.string.pin_hint)) },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            )
        },
        confirmButton = {
            TextButton(enabled = pin.length >= 4, onClick = { onSave(pin) }) { Text(stringResource(R.string.btn_save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.btn_cancel)) } },
    )
}
