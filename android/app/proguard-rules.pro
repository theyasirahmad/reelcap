# ── Reelcap R8 rules ─────────────────────────────────────────────────────────
# Room, Hilt and Compose ship their own consumer rules; only app-specific
# keeps are needed here.

# Components referenced from the manifest by name (R8 keeps these by default,
# listed for clarity when someone adds reflection).
-keep class dev.yasir.reelcap.service.ReelcapAccessibilityService { *; }

# org.json models are parsed by key name, not reflection, so nothing to keep.

# Strip verbose logging in release builds.
-assumenosideeffects class android.util.Log {
    public static int v(...);
    public static int d(...);
}
