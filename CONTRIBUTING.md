# Contributing to FocusGuard

First off — thank you! FocusGuard is a community project built for people who want to reclaim their attention. Every contribution matters.

---

## Table of Contents
1. [Code of Conduct](#code-of-conduct)
2. [How to Contribute](#how-to-contribute)
3. [Project Structure](#project-structure)
4. [Development Setup](#development-setup)
5. [Pull Request Process](#pull-request-process)
6. [Issue Labels](#issue-labels)
7. [Good First Issues](#good-first-issues)
8. [Architecture Overview](#architecture-overview)

---

## Code of Conduct

Be kind. This is a project about reducing stress — let's not add to it. Harassment, dismissiveness, or bad-faith criticism will get you removed.

---

## How to Contribute

### Ways to Help
- 🐛 **Bug reports** — open a GitHub issue with device model, Android/iOS version, and steps to reproduce
- 💡 **Feature requests** — open a GitHub issue tagged `enhancement`
- 📝 **Documentation** — fix typos, improve setup guides, translate strings
- 🌍 **Translations** — add your language to `res/values-XX/strings.xml`
- 🧪 **Testing** — test on specific devices and report compatibility
- 💻 **Code** — pick an issue from the backlog and submit a PR

### Not Sure Where to Start?
Look for issues tagged `good first issue` — these are scoped, well-defined, and don't require deep knowledge of the codebase.

---

## Project Structure

```
focusguard/
├── android/
│   ├── playstore/          ← Play Store build (accessibility optional)
│   │   └── app/src/main/
│   │       ├── java/dev/yasir/focusguard/
│   │       │   ├── data/       (Room DB, Repository)
│   │       │   ├── di/         (Hilt modules)
│   │       │   ├── service/    (UsageMonitor, VPN, Watchdog, Boot)
│   │       │   ├── ui/         (Compose screens, ViewModels)
│   │       │   ├── vpn/        (DNS proxy)
│   │       │   └── util/
│   │       └── res/
│   └── sideload/           ← Personal install (Device Admin + Accessibility)
├── ios/
│   ├── appstore/           ← App Store build (Screen Time API)
│   └── sideload/           ← AltStore / direct install
├── docs/
│   ├── ARCHITECTURE.md
│   ├── REEL_DETECTION.md
│   └── STORE_SUBMISSION.md
├── .github/
│   ├── ISSUE_TEMPLATE/
│   │   ├── bug_report.md
│   │   └── feature_request.md
│   └── workflows/
│       ├── android-ci.yml
│       └── ios-ci.yml
├── CONTRIBUTING.md         (this file)
├── PRIVACY.md
├── ROADMAP.md
└── README.md
```

---

## Development Setup

### Android

**Requirements:**
- Android Studio Hedgehog (2023.1.1) or later
- JDK 17
- Android SDK 35, minimum SDK 26

```bash
git clone https://github.com/theyasirahmad/block-social-media.git
cd block-social-media/android/playstore
# Open in Android Studio or:
./gradlew assembleDebug
```

**Permissions to grant manually during development:**
1. Settings → Apps → FocusGuard → Usage Access → enable
2. Settings → Apps → FocusGuard → Display over other apps → enable
3. For sideload: Settings → Accessibility → FocusGuard → enable

### iOS

**Requirements:**
- macOS 13 (Ventura) or later
- Xcode 15 or later
- iOS 16+ target device or simulator
- Apple Developer account (free works for simulator; $99/yr for device + App Store)

```bash
cd block-social-media/ios/appstore
open FocusGuard.xcodeproj
```

**Note:** The Screen Time API (`FamilyControls` entitlement) requires a **paid Apple Developer account** even for development on a device.

---

## Pull Request Process

1. Fork the repo and create a branch: `git checkout -b feature/my-feature`
2. Make your changes with clear, atomic commits
3. Run lint: `./gradlew lint` (Android)
4. Test on a real device — simulator doesn't support UsageStatsManager
5. Update `CHANGELOG.md` if applicable
6. Submit PR against `develop` branch (not `main`)
7. Fill out the PR template
8. Wait for review — we aim to respond within 72 hours

### Commit Style
```
type(scope): short description

feat(reel-counter): add YouTube Shorts detection
fix(vpn): handle DNS timeout on IPv6-only networks
docs(readme): add iOS setup instructions
chore(deps): bump Room to 2.7.0
```

### What Gets Merged
- Passes CI (lint, build)
- Has a clear description of what and why
- Doesn't add unnecessary dependencies
- Privacy-safe — no analytics, no tracking

---

## Issue Labels

| Label | Meaning |
|---|---|
| `good first issue` | Suitable for new contributors |
| `help wanted` | We'd love external input |
| `android` | Android-specific |
| `ios` | iOS-specific |
| `reel-detection` | Scroll/reel counting feature |
| `bug` | Something broken |
| `enhancement` | New feature or improvement |
| `discussion` | Needs community input before work starts |
| `blocked` | Waiting on external dependency |

---

## Good First Issues

If you're new, here's what you can tackle without deep codebase knowledge:

- **Add a new blocked app** — add package name + domains to `SocialMediaPresets.kt`
- **Translate strings** — copy `res/values/strings.xml` to `res/values-XX/`
- **Improve onboarding copy** — `PermissionSetupScreen.kt`
- **Add a blocked domain** — `AppDatabase.kt` seed list
- **Write a unit test** — `DateUtil.kt` and `Repository.kt` have no tests yet
- **Fix a typo in docs** — this file, README, ROADMAP

---

## Architecture Overview

See [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md) for the full technical write-up.

**Short version:**

**Android blocking pipeline:**
```
UsageMonitorService (900ms poll) ──► detects foreground app
                                 ──► checks DailyUsage in Room DB
                                 ──► if limit exceeded → LockOverlayActivity
FocusVpnService (DNS proxy)      ──► blocks domains at network layer
FocusAccessibilityService        ──► counts reel swipe events
WatchdogWorker (15min)           ──► restarts services if killed
```

**iOS blocking pipeline:**
```
DeviceActivityMonitor            ──► threshold callbacks
ManagedSettings                  ──► shields apps
NetworkExtension (DNS proxy)     ──► blocks domains
```

---

## Questions?

Open a GitHub Discussion or issue. We don't use Discord/Slack — GitHub is the single source of truth.
