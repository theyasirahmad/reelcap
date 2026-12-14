# Reelcap

**Put a number on the scroll.** Reelcap counts the short videos you swipe through and, when you hit your daily limit, starts a cooldown. Reels and feeds pause. Long videos, messages and the rest of your phone keep working.

> Free and open source (MIT) · Android + iOS · No account · No analytics · Nothing leaves your device

**Status:** pre-release. Both apps build and pass their tests in CI. Neither has been tested on a real device yet, and the store submissions haven't started. See [docs/LAUNCH_PLAN.md](docs/LAUNCH_PLAN.md).

---

## Why

Time limits are the wrong unit for short-form video: 25 minutes can mean 100 reels without you noticing. Reelcap limits the thing you actually do, swiping, and lets you keep the parts of these apps that aren't a slot machine.

Background: [docs/PRODUCT_BACKGROUND.md](docs/PRODUCT_BACKGROUND.md)

## What it does

| | Android: Google Play | Android: GitHub / F-Droid | iPhone |
|---|---|---|---|
| Reel limit (default 100/day) | Counts each reel | Counts each reel | Time-based estimate (≈15 s per reel)¹ |
| Cooldown after the limit (default 30 min) | Closes reel and feed screens | Closes reel and feed screens | Pauses the selected apps |
| Long YouTube videos during cooldown | ✅ Only Shorts close | ✅ Only Shorts close | ❌ Whole app pauses¹ |
| Daily time limit | ✅ | ✅ | ✅ |
| 80% warning | ✅ | ✅ | ✅ |
| Commitment lock (can't loosen limits mid-cooldown) | ✅ | ✅ | ✅ |
| Website blocking in browsers | — | ✅ On-device DNS filter | ✅ Domains you pick |
| Uninstall friction (Device Admin) | — | ✅ Optional | — |

¹ iOS's Screen Time API can't see inside other apps, so it can't count individual reels or close just the Shorts tab. See [docs/APP_STORE_COMPLIANCE.md](docs/APP_STORE_COMPLIANCE.md).

**Detected on Android:** Instagram (Reels + feed), YouTube Shorts, TikTok, Facebook (Reels + feed), Snapchat Spotlight, X, Reddit. The screen signatures live in [`shared/blocked-signatures/app-signatures.json`](shared/blocked-signatures/app-signatures.json). They're seed values that still need on-device verification, and apps change them often, so community updates are the most useful contribution.

---

## Build

### Android

One Gradle project in `android/` with two product flavors:

| Flavor | Application ID | Distribution | What's inside |
|---|---|---|---|
| `play` | `dev.yasir.reelcap` | Google Play | The accessibility service does all enforcement (reel counting, cooldown, accessibility overlay), plus Usage access for the daily limit. No foreground service, overlay permission, VPN, Device Admin or INTERNET permission. |
| `full` | `dev.yasir.reelcap.full` | GitHub Releases / F-Droid | Everything in `play`, plus the on-device DNS filter, optional Device Admin, and a fallback monitor for when Accessibility is off. |

```bash
git clone https://github.com/theyasirahmad/reelcap
cd reelcap/android
./gradlew assemblePlayDebug assembleFullDebug   # APKs in app/build/outputs/apk/
./gradlew testPlayDebugUnitTest lintPlayDebug    # unit tests + lint
```

minSdk 26 (Android 8) · targetSdk 36 (Android 16) · JDK 17. CI also runs `.github/scripts/check_play_build.py`, which fails the build if a Play-forbidden permission or component reaches the `play` manifest.

Sideloading the `full` APK on Android 13+: App info → ⋮ → **Allow restricted settings** before turning on the accessibility service. The in-app setup explains it.

Release signing reads `android/keystore.properties` (never committed) or the `REELCAP_KEYSTORE_FILE`, `REELCAP_KEYSTORE_PASSWORD`, `REELCAP_KEY_ALIAS` and `REELCAP_KEY_PASSWORD` environment variables. Tagging `v*` builds a Play `.aab` and a `full` APK into a draft GitHub release.

### iOS

An XcodeGen project with the app plus four Screen Time extensions (Monitor, Shield Configuration, Shield Action, Report). iOS 17.4+.

```bash
brew install xcodegen
cd ios && xcodegen generate && open Reelcap.xcodeproj
```

Running on a device needs a paid Apple Developer account (Family Controls doesn't work with a free personal team), and the Screen Time APIs do nothing in the Simulator. The pure budget, cooldown and lock rules live in `ios/Packages/ReelcapCore` and are tested with `swift test`. Full guide: [ios/README.md](ios/README.md).

---

## Documentation

| Document | What's in it |
|---|---|
| [docs/LAUNCH_PLAN.md](docs/LAUNCH_PLAN.md) | Step-by-step path to Google Play and the App Store |
| [docs/PLAY_STORE_COMPLIANCE.md](docs/PLAY_STORE_COMPLIANCE.md) | Google Play policy verdict for every feature, with sources |
| [docs/APP_STORE_COMPLIANCE.md](docs/APP_STORE_COMPLIANCE.md) | App Store and Screen Time API verdicts, with sources |
| [docs/STORE_LISTING.md](docs/STORE_LISTING.md) | Listing copy, screenshots plan, tester recruitment |
| [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) | How both apps are built |
| [docs/REEL_DETECTION.md](docs/REEL_DETECTION.md) | How reels are recognised per app |
| [docs/COMPETITIVE_ANALYSIS.md](docs/COMPETITIVE_ANALYSIS.md) | How Reelcap compares with Opal, ScreenZen, one sec and others |
| [docs/MONETIZATION.md](docs/MONETIZATION.md) | Possible future premium features; blocking stays free |
| [ROADMAP.md](ROADMAP.md) · [CHANGELOG.md](CHANGELOG.md) | What's next and what changed |

## Contributing

The most useful contributions right now:
- **Verified screen signatures.** Run `adb shell uiautomator dump` while a reel plays and submit the IDs with the "App signature update" issue template.
- **Testing on real devices**, especially Xiaomi, Oppo, Vivo and Samsung, which kill background apps.
- **Translations.** The UI is English only.

See [CONTRIBUTING.md](CONTRIBUTING.md) and the [Code of Conduct](CODE_OF_CONDUCT.md). Report security issues privately: [SECURITY.md](SECURITY.md).

## Privacy

No account, no server, no analytics, no ads. Usage counts and settings stay on your device. The one exception is the optional DNS filter in the `full` Android build, which forwards lookups for websites that aren't blocked to a public DNS resolver. Full policy: https://theyasirahmad.github.io/reelcap/privacy/ (source: [PRIVACY.md](PRIVACY.md)).

## License

[MIT](LICENSE) © 2026 Yasir Ahmed
