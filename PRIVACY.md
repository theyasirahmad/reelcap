# Privacy Policy — FocusGuard

**Last updated:** December 2026  
**Author:** Yasir Ahmed ([@theyasirahmad](https://github.com/theyasirahmad))

---

## Summary

FocusGuard is an open source, privacy-first screen-time management tool. **All data stays on your device.** We collect nothing, transmit nothing, and store nothing outside your phone.

---

## What FocusGuard Accesses

| Permission | Why | Leaves your device? |
|---|---|---|
| Usage Access | Know which apps are open and for how long | ❌ Never |
| Overlay (SYSTEM_ALERT_WINDOW) | Show lock screen over blocked apps | ❌ Never |
| VPN (Android) | On-device DNS proxy to block domains at network layer | ❌ Never |
| Accessibility Service | Count reel/scroll events inside apps | ❌ Never |
| Device Admin (sideload only) | Prevent easy uninstall | ❌ Never |
| Notifications | Service status and usage alerts | ❌ Never |
| Screen Time API (iOS) | App blocking and time limits | ❌ Never |

---

## Data We Store (On-Device Only)

- Daily usage per app (milliseconds)
- Reel/scroll count per session
- Blocked app list and domains
- Configuration (time limits, PIN hash)
- Cooldown state

All data is stored in a local Room database (Android) / CoreData (iOS). **It is never uploaded, synced, or shared.**

---

## Data We Do NOT Collect

- Personal information (name, email, age)
- Location data
- Browsing history or content of your apps
- Contacts or messages
- Advertising identifiers

---

## Analytics

FocusGuard contains **zero analytics, telemetry, or crash reporting SDKs** in the open source build. If a future premium version adds optional crash reporting, it will be opt-in and clearly disclosed.

---

## VPN Notice (Android)

The VPN permission is used to create an **on-device DNS proxy only**. It does not route your traffic through any external server. No data leaves your device. This is equivalent to a local ad-blocker — only DNS queries for blocked domains are intercepted and answered with NXDOMAIN.

---

## Accessibility Service Notice (Android)

The Accessibility Service monitors window state changes and scroll events to count reels and detect foreground app switches. It does **not** read screen content, capture text, or record anything. It only counts gesture events.

---

## Screen Time API Notice (iOS)

FocusGuard uses Apple's FamilyControls / ManagedSettings / DeviceActivity frameworks. All enforcement happens through Apple's on-device system. No data is transmitted to us.

---

## Children

FocusGuard does not knowingly collect data from children. Parents may use it to manage children's screen time, but no data about the child is transmitted to us.

---

## Changes

This policy may be updated. Changes are posted in this file on GitHub. Continued use after a change means acceptance of the new terms.

---

## Contact

Yasir Ahmed  
GitHub: https://github.com/theyasirahmad  
Issues: https://github.com/theyasirahmad/block-social-media/issues
