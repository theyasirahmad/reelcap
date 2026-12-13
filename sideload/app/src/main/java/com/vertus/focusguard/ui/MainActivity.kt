package com.vertus.focusguard.ui

import android.app.AppOpsManager
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.VpnService
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.vertus.focusguard.service.FocusDeviceAdminReceiver
import com.vertus.focusguard.service.UsageMonitorService
import com.vertus.focusguard.service.WatchdogWorker
import com.vertus.focusguard.ui.screens.*
import com.vertus.focusguard.ui.theme.FocusGuardTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private lateinit var devicePolicyManager: DevicePolicyManager
    private lateinit var adminComponent: ComponentName

    private val vpnLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { /* handled */ }

    private val deviceAdminLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { /* handled */ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        devicePolicyManager = getSystemService(DEVICE_POLICY_SERVICE) as DevicePolicyManager
        adminComponent = ComponentName(this, FocusDeviceAdminReceiver::class.java)

        // Prompt Device Admin on first launch (sideload-exclusive anti-uninstall)
        if (!devicePolicyManager.isAdminActive(adminComponent)) {
            val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
                putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, adminComponent)
                putExtra(
                    DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                    getString(com.vertus.focusguard.R.string.device_admin_description)
                )
            }
            deviceAdminLauncher.launch(intent)
        }

        setContent {
            FocusGuardTheme {
                AppNavigation(
                    onSetupComplete = {
                        UsageMonitorService.start(this@MainActivity)
                        WatchdogWorker.schedule(this@MainActivity)
                    }
                )
            }
        }
    }

    fun hasUsagePermission(): Boolean {
        val appOps = getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = appOps.checkOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            android.os.Process.myUid(),
            packageName
        )
        return mode == AppOpsManager.MODE_ALLOWED
    }
}

@Composable
fun AppNavigation(onSetupComplete: () -> Unit) {
    val navController = rememberNavController()
    val context = androidx.compose.ui.platform.LocalContext.current

    val startDest = remember {
        val hasUsage = run {
            val ops = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
            ops.checkOpNoThrow(
                AppOpsManager.OPSTR_GET_USAGE_STATS, android.os.Process.myUid(), context.packageName
            ) == AppOpsManager.MODE_ALLOWED
        }
        val hasOverlay = Settings.canDrawOverlays(context)
        if (hasUsage && hasOverlay) "dashboard" else "setup"
    }

    NavHost(navController = navController, startDestination = startDest) {
        composable("setup") {
            PermissionSetupScreen(
                onAllGranted = {
                    onSetupComplete()
                    navController.navigate("dashboard") {
                        popUpTo("setup") { inclusive = true }
                    }
                }
            )
        }
        composable("dashboard") {
            DashboardScreen(onNavigateToSettings = { navController.navigate("settings") })
        }
        composable("settings") {
            SettingsScreen(onBack = { navController.popBackStack() })
        }
    }
}
