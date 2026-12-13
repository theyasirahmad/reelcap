# FocusGuard — Social Media Blocker for Android

A powerful Android app that blocks social media apps (Facebook, Instagram, TikTok, Snapchat, and more) once daily usage exceeds a configurable limit (default: 30 minutes).

## Two Variants

### `playstore/` — Play Store Edition
- Uses **UsageStatsManager** (foreground polling every 900ms) for app detection
- **On-device VPN DNS proxy** blocks social media at the network layer (no data leaves the device)
- **Full-screen overlay** locks blocked apps with optional PIN protection
- **WorkManager watchdog** + **BootReceiver** for service resilience
- Compliant with Google Play Store policies

### `sideload/` — Personal / Sideload Edition
Everything in the Play Store variant, plus:
- **Device Admin** — requires 4-5 screen navigation to deactivate before uninstall (friction-based anti-bypass)
- **AccessibilityService** — second detection layer for instant reaction to window state changes
- Stronger than Android's built-in Digital Wellbeing/Screen Time

## Architecture

| Layer | Mechanism |
|-------|-----------|
| App detection | `UsageStatsManager` poll (900ms) + `AccessibilityService` (sideload) |
| Network block | `VpnService` DNS proxy — NXDOMAIN for blocked domains |
| UI lock | `SYSTEM_ALERT_WINDOW` full-screen overlay activity |
| Data | Room database — daily usage, blocked apps, config, domains |
| DI | Hilt |
| UI | Jetpack Compose |
| Resilience | WorkManager 15-min watchdog + BootReceiver |
| Anti-bypass | `SystemClock.elapsedRealtime()` delta (clock-manipulation proof) |

## Setup

1. Clone the repo
2. Open `playstore/` or `sideload/` in Android Studio
3. Grant required permissions on first launch:
   - **Usage Access** (required)
   - **Overlay** (required)
   - **Notifications** (required, Android 13+)
   - **VPN** (optional — enables browser-level blocking)

## Default Blocked Apps

Facebook, Instagram, TikTok, Snapchat, Twitter/X, YouTube Shorts, Pinterest, Reddit, LinkedIn, BeReal, Telegram, WhatsApp

> All domains and package names are configurable in Settings.

## Key Features

- 🛡️ Pool mode: shared 30-min limit across all blocked apps
- ⏱️ 5-minute grace period (counted toward usage)
- 🔑 PIN protection to disable blocker from lock screen
- 📊 Dashboard with circular progress ring and per-app bar chart
- 🌐 VPN DNS blocking covers both native apps and browsers
- 🔄 Persistent across reboots and app updates

## Package

`com.vertus.focusguard`

## License

MIT
