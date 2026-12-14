# Changelog

All notable changes are documented here. Format: [Keep a Changelog](https://keepachangelog.com/en/1.1.0/). Versioning: [SemVer](https://semver.org/).

## [Unreleased]: toward 1.0.0

### Changed
- **Renamed from FocusGuard to Reelcap** (the old name was taken on the App Store). IDs: Android `dev.yasir.reelcap` / `dev.yasir.reelcap.full`; iOS `dev.yasir.reelcap` + 4 extensions; App Group `group.dev.yasir.reelcap`.
- Android: the separate `playstore/` and `sideload/` projects are now one `android/` project with `play` and `full` flavors.
- Android `play`: all enforcement runs in the accessibility service with an accessibility overlay. No foreground service, overlay permission, VPN, Device Admin, QUERY_ALL_PACKAGES or INTERNET.
- Target API 36.

### Added
- Android: reel counting from community signatures (`shared/blocked-signatures/app-signatures.json`), 80% warning, cooldown that closes reel and feed screens while keeping YouTube long-form open, daily time limit from Usage access, commitment lock, prominent-disclosure consent screen, Android 13+ restricted-settings guidance (`full`).
- iOS: SwiftUI app with Monitor, ShieldConfiguration, ShieldAction and Report extensions. Time-based reel budget (reels × 15 s), cooldown shield, daily limit, 80% warning, commitment lock, usage report, privacy manifests in every target.
- Tests: 43 JVM unit tests per Android flavor; 46 XCTest cases in `ReelcapCore`, run on an iOS Simulator in CI.
- CI: Android matrix build, test and lint with a Play-manifest guard; iOS build + tests on macOS; signature validation; GitHub Pages deploy.
- Website with privacy policy and support page; store listing copy; Play Store and App Store compliance research; launch plan; MIT LICENSE.

### Removed
- iOS Network Extension and the planned iOS sideload variant.
- Company references: Reelcap is an independent project by Yasir Ahmed.
