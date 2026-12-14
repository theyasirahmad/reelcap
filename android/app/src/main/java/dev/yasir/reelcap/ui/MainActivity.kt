package dev.yasir.reelcap.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import dagger.hilt.android.AndroidEntryPoint
import dev.yasir.reelcap.data.model.BlockConfig
import dev.yasir.reelcap.flavor.FlavorFeatures
import dev.yasir.reelcap.ui.screens.DashboardScreen
import dev.yasir.reelcap.ui.screens.DisclosureScreen
import dev.yasir.reelcap.ui.screens.SettingsScreen
import dev.yasir.reelcap.ui.screens.SetupScreen
import dev.yasir.reelcap.ui.theme.ReelcapTheme
import dev.yasir.reelcap.ui.viewmodel.AppViewModel
import dev.yasir.reelcap.util.Permissions

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val appViewModel: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            ReelcapTheme {
                Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
                    AppNavigation(appViewModel)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Full flavor: (re)start the fallback monitor while we're in the foreground.
        if (appViewModel.onboardingDone.value == true) FlavorFeatures.onAppStarted(this)
    }
}

private object Routes {
    const val SETUP = "setup"
    const val DASHBOARD = "dashboard"
    const val SETTINGS = "settings"
    const val DISCLOSURE = "disclosure"
}

@Composable
private fun AppNavigation(appViewModel: AppViewModel) {
    val done by appViewModel.onboardingDone.collectAsStateWithLifecycle()
    val config by appViewModel.config.collectAsStateWithLifecycle()
    val ctx = LocalContext.current
    val start = when (done) {
        null -> return  // config still loading
        true -> Routes.DASHBOARD
        false -> Routes.SETUP
    }
    val nav = rememberNavController()

    // The disclosure is always shown before the Accessibility settings screen
    // unless the user already agreed to the current version.
    val enableAccessibility: () -> Unit = {
        val agreed = (config?.disclosureAcceptedVersion ?: 0) >= BlockConfig.CURRENT_DISCLOSURE_VERSION
        if (agreed) runCatching { ctx.startActivity(Permissions.accessibilitySettingsIntent()) }
        else nav.navigate(Routes.DISCLOSURE)
    }

    NavHost(navController = nav, startDestination = start) {
        composable(Routes.SETUP) {
            SetupScreen(
                onAcceptDisclosure = appViewModel::acceptDisclosure,
                onDeclineDisclosure = appViewModel::declineDisclosure,
                onVpnGranted = { appViewModel.setVpnEnabled(true) },
                onFinished = {
                    appViewModel.finishOnboarding()
                    FlavorFeatures.onAppStarted(ctx)
                    nav.navigate(Routes.DASHBOARD) { popUpTo(Routes.SETUP) { inclusive = true } }
                },
            )
        }
        composable(Routes.DASHBOARD) {
            DashboardScreen(
                onOpenSettings = { nav.navigate(Routes.SETTINGS) },
                onEnableAccessibility = enableAccessibility,
                onEnableUsageAccess = { runCatching { ctx.startActivity(Permissions.usageAccessIntent()) } },
            )
        }
        composable(Routes.SETTINGS) {
            SettingsScreen(
                onBack = { nav.popBackStack() },
                onEnableAccessibility = enableAccessibility,
            )
        }
        composable(Routes.DISCLOSURE) {
            DisclosureScreen(
                onAgree = {
                    appViewModel.acceptDisclosure()
                    nav.popBackStack()
                    runCatching { ctx.startActivity(Permissions.accessibilitySettingsIntent()) }
                },
                onDecline = {
                    appViewModel.declineDisclosure()
                    nav.popBackStack()
                },
            )
        }
    }
}

