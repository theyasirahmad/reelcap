# ── FocusGuard ProGuard / R8 rules ─────────────────────────────────────────

# Keep Room entities and DAOs (KSP generates code that accesses these by name)
-keep class com.vertus.focusguard.data.model.** { *; }
-keep interface com.vertus.focusguard.data.db.*Dao { *; }

# Keep Hilt-generated classes
-keep class dagger.hilt.** { *; }
-keep class javax.inject.** { *; }
-keepclasseswithmembers class * {
    @dagger.hilt.android.AndroidEntryPoint *;
}

# WorkManager
-keep class * extends androidx.work.Worker { *; }
-keep class * extends androidx.work.CoroutineWorker { *; }
-keep class androidx.work.** { *; }

# Kotlin coroutines
-keepnames class kotlinx.coroutines.internal.MainDispatcherFactory {}
-keepnames class kotlinx.coroutines.CoroutineExceptionHandler {}
-keepclassmembernames class kotlinx.** {
    volatile <fields>;
}

# VpnService — keep so Android can bind to it
-keep class com.vertus.focusguard.vpn.FocusVpnService { *; }

# Accessibility service (sideload only — harmless in play store build)
-keep class com.vertus.focusguard.service.FocusAccessibilityService { *; }

# Device admin receiver (sideload only — harmless in play store build)
-keep class com.vertus.focusguard.service.FocusDeviceAdminReceiver { *; }

# BroadcastReceivers referenced from the manifest
-keep class com.vertus.focusguard.service.BootReceiver { *; }

# General Android keep rules
-keepclassmembers class * extends android.content.BroadcastReceiver { *; }
-keepclassmembers class * extends android.app.Service { *; }

# Remove logging in release
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
}
