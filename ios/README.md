# FocusGuard — iOS

> **Status:** In development. Requires Apple FamilyControls entitlement (apply at developer.apple.com).

## Architecture

FocusGuard iOS uses Apple's **Screen Time API** (iOS 15+):

| Framework | Role |
|-----------|------|
| `FamilyControls` | Authorization + app picker UI (`FamilyActivityPicker`) |
| `ManagedSettings` | Apply/remove blocks on selected apps |
| `DeviceActivity` | Monitor usage thresholds; fire extension when limit hit |

The app has **two targets**:

1. **FocusGuard** (main app) — SwiftUI dashboard, settings, PIN setup
2. **FocusGuardExtension** (DeviceActivity Monitor extension) — runs out-of-process; enforces blocks when thresholds fire

## Why a Separate Extension?

Apple's Screen Time API enforces a security model: the entity that *applies* restrictions is separate from the entity that *monitors* usage. The extension runs in a sandboxed process and can apply `ManagedSettings` blocks without the main app being open.

## iOS Limitations vs Android

| Feature | Android | iOS |
|---------|---------|-----|
| Exact reel count | ✅ (AccessibilityService) | ❌ (time-based heuristic) |
| Block specific in-app features (Reels vs DMs) | ✅ | ❌ (whole-app only) |
| Works without root/sideload | ✅ (Play Store) | ✅ (App Store) |
| VPN domain blocking | ✅ | ⚠️ (allowed, but can't block apps via VPN) |
| PIN-hard bypass prevention | ✅ | Partial (Apple ID family PIN) |

## Setup

### Requirements

- Xcode 15+
- iOS 16+ deployment target (FamilyControls has best support on 16+)
- Apple Developer Account ($99/year)
- **FamilyControls entitlement** — apply at: https://developer.apple.com/contact/request/family-controls-distribution

### Xcode Setup

1. Open `ios/FocusGuard/FocusGuard.xcodeproj`
2. Set your Team in Signing & Capabilities
3. Add capabilities:
   - **Family Controls** (requires entitlement from Apple first)
   - **App Groups**: `group.com.vertus.focusguard`
   - **Push Notifications**
4. For the Extension target, add:
   - **App Groups**: `group.com.vertus.focusguard` (same group, to share UserDefaults)
5. Build and run on a physical device (Screen Time API does not work in Simulator)

### File Structure

```
ios/
├── FocusGuard/
│   └── FocusGuard/
│       ├── FocusGuardApp.swift           # App entry point + AppDelegate
│       ├── Models/
│       │   └── AppModels.swift           # FocusConfig, DailyUsage, ShortFormApp
│       ├── Services/
│       │   └── BlockingService.swift     # ManagedSettings + DeviceActivity integration
│       └── Views/
│           └── ContentView.swift         # SwiftUI: Dashboard, Settings, About, Permission
└── FocusGuardExtension/
    └── FocusGuardMonitor.swift           # DeviceActivityMonitor extension
```

## Reel Counter — iOS Approach

Apple does not expose scroll events through any public API. We use a time-based heuristic:

```
estimated_reels = time_in_app_seconds ÷ average_reel_duration_seconds
```

Default average: **15 seconds/reel** (configurable). At 100 reels × 15s = **25 minutes** of short-form content triggers cooldown.

This is less precise than Android's per-swipe detection. We're transparent about this in the UI.

**Future possibility:** A packet-level content length heuristic (each reel = one network segment of roughly 1–5MB) could approximate reel counts more accurately without Apple's permission, but this requires significant engineering and may violate App Store guidelines.

## Privacy

- No data leaves the device
- No analytics SDK embedded
- App Group shared container: used only for extension ↔ main app communication
- All FocusConfig stored in device UserDefaults

## Contributing

See [CONTRIBUTING.md](../../CONTRIBUTING.md) at the repo root.

iOS-specific contribution areas:
- Improve reel count heuristic (network heuristics, app-specific timing profiles)
- Family/parental mode (remote management via iCloud-synced config)
- Widget extension (home screen reel counter display)
- Shortcuts integration (Siri: "Start focus session")
