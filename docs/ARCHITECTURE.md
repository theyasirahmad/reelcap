# Reelcap: Architecture

Two native apps, one product. Each platform has a different ceiling on what a third-party app may observe. Android can see which screen another app is showing (through an accessibility service). iOS can only measure time in apps the user picked and pause them (through Screen Time). Everything below follows from that difference.

## Why two native codebases

| Option | Verdict | Reason |
|---|---|---|
| **Kotlin + Swift, separate** | ✅ Chosen | The core of each app is a system extension point: an Android `AccessibilityService`, and four iOS app extensions. Cross-platform frameworks can't run inside either. |
| Flutter / React Native | ❌ | The accessibility callbacks and Screen Time extensions would still be native, leaving a thin shared UI that isn't worth a second toolchain. |
| Kotlin Multiplatform | Later, maybe | Could share the pure rules (budget, cooldown, lock). Today those rules are about 300 lines per platform, each with its own tests. |

What *is* shared: `shared/blocked-signatures/app-signatures.json` (Android reel-screen signatures, community-maintained) and its JSON schema.

## Repository layout

```
android/                 one Gradle project, flavors: play | full
  app/src/main/          shared code: accessibility engine, rules, UI, Room
  app/src/play/          Play-only switches (FlavorFeatures)
  app/src/full/          VPN DNS filter, Device Admin, fallback monitor, boot receiver
  app/src/test/          JVM unit tests for the pure rules
ios/
  project.yml            XcodeGen spec (name and bundle prefix in one place)
  App/                   SwiftUI app: onboarding, dashboard, settings
  Extensions/            Monitor · ShieldConfiguration · ShieldAction · Report
  Shared/                code compiled into several targets (engine, state, links)
  Packages/ReelcapCore/  pure rules + unit tests (swift test / xcodebuild test)
shared/                  signatures JSON + schema
site/                    public website: landing, privacy policy, support (GitHub Pages)
docs/                    research, launch plan, listings, this file
.github/                 CI workflows, issue templates, build-check scripts
```

---

## Android

### Flavors

| | `play` (`dev.yasir.reelcap`) | `full` (`dev.yasir.reelcap.full`) |
|---|---|---|
| Distribution | Google Play | GitHub Releases, F-Droid |
| Enforcement engine | Accessibility service only | Accessibility service, plus a foreground poll monitor when Accessibility is off |
| Block screens | `TYPE_ACCESSIBILITY_OVERLAY` (no extra permission) | Same, plus a `SYSTEM_ALERT_WINDOW` activity in fallback mode |
| Permissions | Usage access, notifications | + overlay, foreground service, boot, VPN, Device Admin, INTERNET (VPN only) |
| Website blocking | — | On-device DNS filter (`ReelcapVpnService`) |

`.github/scripts/check_play_build.py` runs in CI on the merged `play` manifest and fails the build if a Play-forbidden permission or component appears there. The reasons each item is excluded are in [PLAY_STORE_COMPLIANCE.md](PLAY_STORE_COMPLIANCE.md).

### How a reel gets counted

```
Instagram shows a new reel
        │  TYPE_WINDOW_STATE_CHANGED / TYPE_VIEW_SCROLLED (only for the packages in the config)
        ▼
ReelcapAccessibilityService ──► ReelDetector.onEvent()
        │                         classifies the screen: REEL · FEED · LONG_FORM · ALLOWED · UNKNOWN
        │                         using signatures (class names, view IDs, keyword fallback)
        ▼
ReelDebouncer (one count per package per window) ──► ReelRepository (+1, atomic SQL)
        ▼
ReelPolicy: 80% of the limit? → notification · at the limit? → CooldownClock.start()
        ▼
during a cooldown, a REEL or FEED screen → GLOBAL_ACTION_BACK + OverlayController shows BlockScreen
LONG_FORM (YouTube watch page) and ALLOWED (DMs, search…) are never blocked
```

### Rules (pure Kotlin, unit-tested in `app/src/test`)

| Object | Responsibility |
|---|---|
| `ReelDetector` | Signature matching → `Surface` |
| `ReelPolicy`, `ReelDebouncer` | Counting since the last cooldown, the 80% warning, debounce |
| `CooldownClock` | Start and remaining time using `elapsedRealtime` + wall clock + boot count, so changing the phone's clock doesn't end a cooldown |
| `UsageAggregator` | Turns `UsageStatsManager` events into per-app foreground time for the daily limit |
| `CommitmentLock` | During a cooldown, or after the daily limit until midnight, rejects any settings change that loosens a limit. Enforced in the data layer (`CommitmentGuard`), so neither the UI, the PIN nor the grace period can bypass it |

### Storage (Room, version 1, unreleased so no migrations yet)

`blocked_apps` · `daily_usage` (package, day) · `block_config` (single row) · `blocked_domains` (used by the `full` build) · `reel_sessions` (package, day) · `cooldown_state`. Everything is local; the `play` build has no INTERNET permission.

### Signatures

`SignatureStore` loads `app-signatures.json` from the APK's assets (Gradle packages `shared/blocked-signatures/` as an asset source) and falls back to built-in defaults. **The current entries are unverified seed values.** Capturing real IDs on a device with `adb shell uiautomator dump` is the top contribution need. See [REEL_DETECTION.md](REEL_DETECTION.md).

---

## iOS

### Targets (all with the Family Controls entitlement and App Group `group.dev.yasir.reelcap`)

| Target | Bundle ID | Job |
|---|---|---|
| Reelcap (app) | `dev.yasir.reelcap` | Onboarding → `AuthorizationCenter.requestAuthorization(for: .individual)`, `FamilyActivityPicker` for apps and web domains, settings, dashboard, hosts the report |
| Monitor | `.monitor` | `DeviceActivityMonitor`: threshold events → shield and schedule the cooldown end. Links only Foundation, DeviceActivity, ManagedSettings and UserNotifications to stay under the ~6 MB memory limit |
| ShieldConfiguration | `.shieldconfig` | The custom shield: remaining cooldown and long-form suggestions |
| ShieldAction | `.shieldaction` | Shield button handling ("OK" closes) |
| Report | `.report` | `DeviceActivityReport`: today's usage, drawn inside Apple's sandbox |

No Network Extension (Apple restricts VPN apps to organisations; ManagedSettings already blocks domains) and no sideload variant. See [APP_STORE_COMPLIANCE.md](APP_STORE_COMPLIANCE.md).

### The reel budget state machine

```
budget activity (00:00–23:59, repeats)
   ├─ event "warn" at 0.8 × budget ──► notification
   └─ event "limit" at budget ───────► shield the selected apps (store "cooldown")
                                        save cooldownEndsAt
                                        start one-off activity "cooldownEnd" (begins at now + cooldown)
cooldownEnd.intervalDidStart ─────────► clear the shield, re-arm budget from now to 23:59
                                        (skipped if under 15 min remain in the day)

budget (seconds) = reel limit × seconds per reel (default 100 × 15 s = 25 min)
threshold events within 60 s of startMonitoring are ignored (iOS 26 early-fire bug)
```

The pure parts (budget maths, cooldown end, early-fire guard, re-arm rule, commitment lock, day keys) live in `Packages/ReelcapCore`, with 46 XCTest cases that run in CI on an iOS Simulator.

### Storage

Small keys in App Group `UserDefaults` (`Shared/Core/SharedState.swift`), readable by every extension. The `FamilyActivitySelection` tokens are opaque: the app never learns which apps were picked.

---

## CI

| Workflow | Trigger | Does |
|---|---|---|
| `android-ci.yml` | `android/**`, `shared/**` on `main` and `agency/**` | Matrix `play`/`full`: assemble, unit tests, lint, Play-manifest check. Tags `v*` → signed Play `.aab` + `full` APK in a draft release |
| `ios-ci.yml` | `ios/**` | macOS runner: `xcodegen generate`, build app + 4 extensions unsigned, verify bundle layout and monitor links, run ReelcapCore tests on the Simulator. Errors surface as annotations |
| `validate-signatures.yml` | `shared/**` | Schema + sanity check of `app-signatures.json` |
| `pages.yml` | `site/**` on `main` | Publishes the website to GitHub Pages |

## Minimum versions

Android 8.0 (API 26), target API 36 · iOS 17.4 · JDK 17 · Xcode 26
