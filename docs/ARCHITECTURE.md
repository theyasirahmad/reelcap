# FocusGuard — Technical Architecture

> Last updated: December 2026

## Cross-Platform Strategy

**Decision: Separate native codebases (Kotlin + Swift)**

Both AccessibilityService (Android) and Screen Time API / DeviceActivity (iOS) require deep OS integration that cannot be meaningfully abstracted. Any cross-platform bridge (React Native, Flutter, KMM) adds 50–200ms latency per accessibility event and cannot implement iOS App Extensions—which Apple requires for `DeviceActivityMonitor`. Separate native codebases keep contributor onboarding simple and each platform at full capability.

| Capability | React Native/Flutter | KMM | Separate Native |
|---|---|---|---|
| Android AccessibilityService | ❌ native module required | ✅ Kotlin | ✅ direct |
| iOS Screen Time API | ❌ | ❌ Swift-only | ✅ direct Swift |
| iOS DeviceActivity Extension | ❌ | ❌ | ✅ required |
| Android VpnService | ❌ | ✅ | ✅ |
| iOS NEPacketTunnelProvider | ❌ | ❌ | ✅ |
| Open source contributor UX | 🔴 alienates both communities | 🟡 OK | ✅ |

**Shared layer**: A JSON config schema (`shared/config-schema/focusguard-config.schema.json`) that both platforms read. If backend sync is added in a future premium tier, this schema becomes the API contract.

---

## Repository Layout

```
reelcap/
├── android/                      # one Gradle project, two product flavors
│   ├── app/src/main/             # shared: AccessibilityService engine, Usage access,
│   │                             #   reel detector, cooldowns, commitment lock, UI
│   ├── app/src/play/             # Google Play flavor (FlavorFeatures: everything off)
│   ├── app/src/full/             # self-distributed APK: VPN DNS filter, optional
│   │                             #   Device Admin, FGS fallback monitor + lock activity
│   ├── app/src/test/             # JVM unit tests (detector, cooldown clock, lock rules…)
│   ├── app/schemas/              # exported Room schemas (migrations start at v1)
│   └── gradle/libs.versions.toml
├── ios/
│   ├── appstore/            # Screen Time API + NEDNSProxyProvider
│   └── sideload/            # + ReplayKit-based reel detection (AltStore)
├── shared/
│   ├── config-schema/
│   │   └── app-signatures.schema.json
│   └── blocked-signatures/
│       └── app-signatures.json   # community-maintained class names / view IDs,
│                                 #   bundled into the Android app as an asset
├── docs/
├── .github/
│   ├── ISSUE_TEMPLATE/
│   ├── scripts/validate_signatures.py
│   └── workflows/
│       ├── android-ci.yml        # play + full: assemble, unit tests, lint, Play manifest guard
│       ├── ios-ci.yml
│       └── validate-signatures.yml
└── README.md
```

**Android flavors.** `play` ships to Google Play and declares only Usage access and
notifications. The AccessibilityService enforces everything and draws a
`TYPE_ACCESSIBILITY_OVERLAY`, so the build has no foreground service, no overlay
permission, no VPN, no Device Admin and no INTERNET permission. `full` is the
self-distributed APK (`dev.yasir.reelcap.full`) and adds the optional extras.
Each flavor provides an object `dev.yasir.reelcap.flavor.FlavorFeatures` with
the same API, so shared code never references flavor-only classes.

---

## Android Architecture

### Component Overview

```
┌────────────────────────────────────────────────────────────────┐
│  UI Layer (Jetpack Compose)                                    │
│  DashboardScreen · SettingsScreen · LockOverlayActivity       │
│  PermissionSetupScreen · CooldownOverlayView                  │
└──────────────────────────┬─────────────────────────────────────┘
                           │ ViewModels (Hilt)
┌──────────────────────────▼─────────────────────────────────────┐
│  Domain Layer                                                  │
│  Repository · ReelRepository                                   │
└──────────────────────────┬─────────────────────────────────────┘
                           │
┌──────────────────────────▼─────────────────────────────────────┐
│  Data Layer (Room DB)                                          │
│  BlockedAppDao · DailyUsageDao · BlockConfigDao                │
│  BlockedDomainDao · ReelSessionDao                             │
└────────────────────────────────────────────────────────────────┘

Background Services (always-on):
  UsageMonitorService     ← polls UsageStatsManager every 900ms
  FocusVpnService         ← TUN/NXDOMAIN DNS proxy
  FocusAccessibilityService ← overlay trigger, context detection
  ReelCounterService      ← reel swipe detection (sideload only)
  WatchdogWorker          ← WorkManager 15-min health check
  BootReceiver            ← restart services after reboot
```

### Database Schema (v2)

| Table | Key columns |
|---|---|
| `blocked_apps` | packageName, displayName, isEnabled, dailyLimitMinutes |
| `daily_usage` | (packageName, dateKey) PK, usedMillis, lastUpdatedEpoch |
| `block_config` | id=1, poolLimitMinutes, reelLimitCount, cooldownMinutes, allowLongFormDuringCooldown |
| `blocked_domains` | domain, packageName, isWildcard |
| `reel_sessions` | (dateKey, appPackage), reelCount, cooldownUntilElapsed |

### Time Tracking

`SystemClock.elapsedRealtime()` is used for cooldown expirations — immune to user clock manipulation. `System.currentTimeMillis()` is used only for display/logging.

### Reel Detection (Android)

Each platform uses a different UI pattern:

| App | Detection Method | Signal |
|---|---|---|
| TikTok | `TYPE_WINDOW_STATE_CHANGED` | Activity class contains `VideoPlayer` / `AwemeDetail` |
| Snapchat Spotlight | `TYPE_WINDOW_STATE_CHANGED` | Class contains `Spotlight` |
| Instagram Reels | `TYPE_VIEW_SCROLLED` | View class `VerticalViewPager` or ID contains `clips_viewer` |
| Facebook Reels | `TYPE_VIEW_SCROLLED` | View ID contains `reel` |
| YouTube Shorts | `TYPE_WINDOW_STATE_CHANGED` + `TYPE_VIEW_SCROLLED` | Class `ShortsActivity` / `ShortsPlayerFragment` |

**Debounce**: 500ms window per package to prevent double-counting rapid scroll events.

**Community-maintained signatures**: Class names change with app updates. Contributors submit updates via `shared/blocked-signatures/app-signatures.json` and the `app_signature_update` issue template.

### Blocking Mechanism Priority

```
1. Reel cooldown active + content = SHORT_FORM   → BLOCK (AccessibilityService overlay)
2. Reel cooldown active + content = LONG_FORM
   + allowLongFormDuringCooldown = true          → ALLOW
3. Daily time limit exceeded                     → BLOCK (UsageMonitorService overlay)
4. 5-minute grace period active                  → ALLOW (counted toward usage)
5. VPN DNS block active for domain               → NXDOMAIN
6. App not in blocked list                       → ALLOW
```

### Long-form vs Short-form

YouTube is the split case: Shorts are blocked during cooldown, regular videos (>3 min) are allowed. Detection uses accessibility class name (`ShortsActivity` = short-form). The `longFormMinDurationSeconds` config (default 180s) gates what counts as long-form across all platforms.

---

## iOS Architecture

### Required Xcode Targets

iOS requires **4 separate app extension targets** because Apple mandates specific extension types for each capability:

```
FocusGuard.xcodeproj
├── FocusGuard           (main SwiftUI app)
├── FocusGuardMonitor    (DeviceActivity Monitor Extension — usage thresholds)
├── FocusGuardShield     (Shield Configuration Extension — custom block screen UI)
├── FocusGuardShieldAction (Shield Action Extension — "5-min grace" tap handling)
└── FocusGuardDNS        (Network Extension — NEDNSProxyProvider)
```

All targets share data via App Group: `group.dev.yasir.focusguard`

### Screen Time API Limitations

iOS provides **no API to detect individual reel swipes**. Options evaluated:

| Approach | Feasible? | App Store? |
|---|---|---|
| Screen Time — time threshold | ✅ | ✅ |
| Screen Recording + Vision ML | ⚠️ user must grant each session | ❌ |
| Private APIs | ❌ | ❌ |

**App Store variant**: Time-based reel estimation. Average reel watch = ~15-20s. 25 min in TikTok ≈ 100 reels → trigger cooldown. Surfaced in UI as "~100 reels estimated."

**Sideload variant** (AltStore): `RPSystemBroadcastPickerView` + `Vision` framework analyzes frames for scroll velocity and UI patterns (progress bars, swipe indicators).

### Required Entitlements

| Entitlement | Purpose | Notes |
|---|---|---|
| `com.apple.developer.family-controls` | Screen Time API | Requires written Apple approval (1–5 days) |
| `com.apple.developer.networking.networkextension` with `dns-proxy` | NEDNSProxyProvider | Standard entitlement |
| App Group | Shared data between extensions | Standard |

### iOS Data Layer (SwiftData)

```swift
@Model class DailyUsageRecord      // usedSeconds per app per day
@Model class ReelSessionRecord     // estimatedReelCount, cooldownUntil
@Model class BlockConfiguration    // limits, cooldown settings
@Model class BlockedAppRecord      // bundleId, familyActivityToken
@Model class BlockedDomainRecord   // domain, category
@Model class CooldownOverrideRecord // 5-min grace per app
```

Stored in a `ModelContainer` with group container so extensions can read/write.

---

## CI/CD

### Android (`android-ci.yml`)

- Trigger: push/PR to `android/**`
- Jobs: lint → unit tests → debug APK build (both variants)
- Release: on `v*` tag → build AAB → upload artifact

### iOS (`ios-ci.yml`)

- Trigger: push/PR to `ios/**`
- Runner: `macos-14` (M1)
- Jobs: build (no signing) → unit tests
- TestFlight: on `v*` tag → Fastlane beta lane

### Branch Strategy

```
main       ← stable tagged releases only
develop    ← integration, PRs target here
feature/*  ← new features
fix/*      ← bug fixes
hotfix/*   ← critical prod fixes from main
```

---

## Community Contribution: App Signatures

Social media apps update class names frequently. Rather than hard-coding them, FocusGuard ships a community-maintained file:

**`shared/blocked-signatures/app-signatures.json`**
```json
{
  "schema_version": "1",
  "last_updated": "2026-12-14",
  "apps": {
    "com.instagram.android": {
      "app_version_tested": "314.0.0",
      "reel_fragments": ["com.instagram.reels.fragment.ReelsViewerFragment"],
      "feed_fragments": ["com.instagram.feed.fragment.FeedFragment"]
    }
  }
}
```

Contributors use the `app_signature_update` issue template when reel detection breaks after an app update. CI validates the JSON schema on every PR.

---

## Future Backend (Premium)

Tech: **Supabase** (open source, self-hostable — fits OSS ethos)

Endpoints:
- `GET/PUT /v1/config` — sync limits across devices
- `GET/POST /v1/stats` — usage history for streak calculation
- `POST /v1/family/invite` — family accounts (premium)
- `GET /v1/streaks` — days under limit

**Data that stays on-device only** (never syncs):
- Exact timestamps of app opens
- Which reels were watched
- Raw scroll events

Subscriptions via **RevenueCat** (abstracts App Store + Play Store).

---

## Minimum Platform Versions

| Platform | Minimum | Reason |
|---|---|---|
| Android | API 26 (Android 8.0) | UsageStatsManager fine-grained stats |
| iOS | iOS 16.0 | FamilyControls + SwiftData |
