# Changelog

All notable changes to FocusGuard will be documented here.

The format follows [Keep a Changelog](https://keepachangelog.com/en/1.0.0/), and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

---

## [Unreleased]

### Android
- Reel counter via AccessibilityService (Instagram, TikTok, YouTube Shorts, Facebook, Snapchat, Reddit)
- Three detection methods: vertical swipe events, reel container scroll, Shorts tab detection
- Cooldown overlay with allowed-apps list (long-form content, messaging, navigation)
- ReelSession tracking with per-app daily totals
- Pool mode: shared reel quota across all monitored apps

### iOS
- Initial SwiftUI app with FamilyControls integration
- Time-based reel heuristic (100 reels ≈ 25 min of short-form content)
- DeviceActivity monitor extension for out-of-process limit enforcement
- FamilyActivityPicker for user-driven app selection
- PIN protection via SHA-256

---

## [0.1.0] — 2024-12-01 (Pre-release)

### Added
- **Android Play Store variant** (`playstore/`) — UsageStatsManager-based daily time limit with 30-minute default
- **Android sideload variant** (`sideload/`) — Full VPN + AccessibilityService + Device Admin blocking
- On-device VPN DNS proxy (NXDOMAIN for blocked domains, forward to 8.8.8.8 for all else)
- Full-screen overlay (`SYSTEM_ALERT_WINDOW`) when blocked app is foregrounded
- PIN protection with SHA-256 storage, brute-force lockout
- 5-minute grace period for forgetting to disable block before a session
- Room Database with entities: `DailyUsage`, `BlockedApp`, `BlockConfig`, `BlockedDomain`
- Hilt DI, Jetpack Compose UI, WorkManager for midnight quota reset
- BootReceiver for persistence across device reboots
- Clock-manipulation-resistant timing via `SystemClock.elapsedRealtime()`
- Pre-bundled block list: Facebook, Instagram, TikTok, Snapchat, Twitter/X, Reddit, Pinterest, BeReal
- Pre-bundled domain block list: 50+ social media domains and CDNs
- `CONTRIBUTING.md`, `ROADMAP.md`, `PRIVACY.md`, `README.md`
- GitHub Actions CI: Android build validation, iOS build validation, signature verification
- Bug report and feature request issue templates

[Unreleased]: https://github.com/theyasirahmad/block-social-media/compare/v0.1.0...HEAD
[0.1.0]: https://github.com/theyasirahmad/block-social-media/releases/tag/v0.1.0
