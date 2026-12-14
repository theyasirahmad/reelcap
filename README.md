# FocusGuard 🛡️

**Break the doom scroll loop.** FocusGuard blocks social media when you've hit your daily time limit — and counts individual reels so you can set a scroll quota, not just a timer.

> Open source · Android + iOS · No account required · All data stays on your device

---

## Why FocusGuard?

The average person checks their phone 205 times a day and spends 5+ hours on it. 51% of Gen Z report doom scrolling regularly. Every existing app limits by time — but time is the wrong unit. You can burn 100 reels in 25 minutes without noticing.

FocusGuard counts the reels. When you hit 100 (configurable), a cooldown kicks in. You can still use long-form content, messages, maps — just not the feed.

→ Full background: [docs/PRODUCT_BACKGROUND.md](docs/PRODUCT_BACKGROUND.md)

---

## Features

| Feature | Android (Play Store) | Android (Sideload) | iOS |
|---|---|---|---|
| Daily time limit | ✅ | ✅ | ✅ |
| Reel counter | ✅ | ✅ | Heuristic* |
| App blocking | ✅ | ✅ (VPN+overlay) | ✅ (Screen Time) |
| Feed blocking, DMs allowed | ❌ | ✅ | ❌ |
| PIN protection | ✅ | ✅ | ✅ |
| Clock-cheat resistant | ✅ | ✅ | N/A |
| No account required | ✅ | ✅ | ✅ |
| No data leaves device | ✅ | ✅ | ✅ |

*iOS cannot count exact reels due to Screen Time API limitations. Time ÷ 15s/reel is used as an estimate. See [ios/README.md](ios/README.md).

---

## Platforms

### Android

One Gradle project in `android/` with two product flavors:

| Flavor | Application ID | Distribution | What's inside |
|---|---|---|---|
| `play` | `dev.yasir.reelcap` | Google Play | AccessibilityService reel counter and cooldowns, daily limit from Usage access, accessibility overlay. No foreground service, overlay permission, VPN, Device Admin or INTERNET permission. |
| `full` | `dev.yasir.reelcap.full` | GitHub Releases / F-Droid | Everything in `play`, plus an on-device DNS filter for browsers, optional Device Admin uninstall friction, and a fallback monitor for when Accessibility is off. |

```
minSdk 26 (Android 8) · targetSdk 36 (Android 16) · JDK 17
```

**Build and test:**
```bash
git clone https://github.com/theyasirahmad/reelcap
cd reelcap/android
./gradlew assemblePlayDebug assembleFullDebug   # APKs in app/build/outputs/apk/
./gradlew testPlayDebugUnitTest lintPlayDebug    # unit tests + lint
```

Sideloading the `full` APK on Android 13+: open App info → ⋮ → **Allow restricted settings**
before turning on the accessibility service. The in-app setup walks you through it.

Signed release builds read `android/keystore.properties` (never committed) or the
`REELCAP_KEYSTORE_FILE`, `REELCAP_KEYSTORE_PASSWORD`, `REELCAP_KEY_ALIAS` and
`REELCAP_KEY_PASSWORD` environment variables. Tagging `v*` builds a Play `.aab` and a
`full` APK into a draft GitHub release.

### iOS
Uses Apple's Screen Time API (`FamilyControls` + `ManagedSettings` + `DeviceActivity`).

```
Minimum iOS: 16.0
Xcode: 15+
Requires FamilyControls entitlement from Apple (see docs/STORE_SUBMISSION.md)
```

**Quick start:**
```
1. Open ios/FocusGuard/FocusGuard.xcodeproj in Xcode
2. Set your Team in Signing & Capabilities
3. Add "Family Controls" capability
4. Build & run on a real device (Screen Time API does not work in Simulator)
```

→ Full iOS guide: [ios/README.md](ios/README.md)

---

## Supported Apps

Reels / short-form content is blocked on:

- **TikTok** — full feed
- **Instagram** — Reels tab + main feed
- **YouTube** — Shorts tab (long-form videos still play)
- **Facebook** — Reels + main feed
- **Snapchat** — Discover / Spotlight
- **Reddit** — video feed

Long-form content, messaging, navigation apps remain unaffected during cooldown.

---

## Documentation

| Document | Description |
|---|---|
| [docs/PRODUCT_BACKGROUND.md](docs/PRODUCT_BACKGROUND.md) | Why doom scrolling is a design problem, not a willpower problem |
| [docs/COMPETITIVE_ANALYSIS.md](docs/COMPETITIVE_ANALYSIS.md) | How FocusGuard differs from Opal, Freedom, ScreenZen, Forest and others |
| [docs/MONETIZATION.md](docs/MONETIZATION.md) | Planned freemium model, pricing research, what will stay free forever |
| [docs/STORE_SUBMISSION.md](docs/STORE_SUBMISSION.md) | Step-by-step checklists for Play Store and App Store submission |
| [ROADMAP.md](ROADMAP.md) | Planned phases: reel counter → iOS → cross-device sync → family mode |
| [CONTRIBUTING.md](CONTRIBUTING.md) | How to contribute code, issues, translations |
| [SECURITY.md](SECURITY.md) | Vulnerability reporting policy and known limitations |
| [CHANGELOG.md](CHANGELOG.md) | What changed in each release |

---

## Contributing

FocusGuard is open to contributions of all kinds — bug fixes, new platform detection patterns, translations, design feedback.

**High-priority areas:**
- Detecting reels in Facebook's Android native app (view ID patterns change frequently)
- YouTube Shorts detection improvements (accessibility node IDs after app updates)
- iOS SwiftUI design polish
- Translations (the UI is English only right now)

See [CONTRIBUTING.md](CONTRIBUTING.md) to get started. All contributors must follow our [Code of Conduct](CODE_OF_CONDUCT.md).

---

## Privacy

FocusGuard collects nothing. No analytics, no crash reporting, no account, no server.

All usage data lives in your device's local Room database (Android) or UserDefaults (iOS). It is never transmitted anywhere.

→ Full policy: [PRIVACY.md](PRIVACY.md)

---

## License

[MIT License](LICENSE) — free to use, modify, and distribute.

---

## Status

This project is in active development. The Android sideload variant is the most complete. iOS and the Play Store variant are in progress. 

If you find it useful, ⭐ star the repo — it helps others find it.
