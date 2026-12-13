# Store Submission Guide

> **Superseded:** the current, research-backed launch steps are in [LAUNCH_PLAN.md](LAUNCH_PLAN.md). This file is kept for reference.

This guide covers getting Reelcap published to the Google Play Store and Apple App Store.

---

## Google Play Store

### App Information

| Field | Value |
|---|---|
| Package ID | `dev.yasir.reelcap` |
| App name | Reelcap — Block Social Media |
| Short description | Block social media apps and count reels to end doom scrolling |
| Category | Health & Fitness → Tools |
| Content rating | Everyone |
| Free / paid | Free (freemium later) |

### Required Assets

- **Icon**: 512×512 PNG (use `ic_launcher` from `res/mipmap-xxxhdpi`)
- **Feature graphic**: 1024×500 PNG
- **Screenshots**: Min 2, up to 8 per device type (phone, tablet)
- **Short description**: 80 chars max
- **Full description**: 4000 chars max (see `store-assets/play-description.txt`)

### Permissions — Declaration Required

Play Store requires explicit justification for sensitive permissions.

| Permission | Justification |
|---|---|
| `PACKAGE_USAGE_STATS` | Core feature: measuring how long social media apps are used each day |
| `SYSTEM_ALERT_WINDOW` | Display block overlay when daily limit is exceeded |
| `FOREGROUND_SERVICE` | Keep usage monitor running in background |
| `RECEIVE_BOOT_COMPLETED` | Restart monitoring after device reboot |
| `BIND_VPN_SERVICE` | On-device DNS proxy to reinforce domain-level blocking (no data leaves device) |

**VPN declaration**: Play Store requires a VPN Services declaration for `BIND_VPN_SERVICE`. In the Play Console, go to **App content → VPN Services** and declare:
- The VPN is used solely for content filtering on the user's device
- No traffic is routed through any third-party server
- The VPN processes DNS queries locally and returns NXDOMAIN for blocked domains

### Sensitive Permissions — Play Store Variant

The **Play Store variant** does not include:
- Device Admin (`BIND_DEVICE_ADMIN`) — not permitted for content filtering apps
- `BIND_ACCESSIBILITY_SERVICE` for input injection — not permitted

The Play Store variant uses `UsageStatsManager` + `SYSTEM_ALERT_WINDOW` only.

### Review Process

1. Create a [Google Play Developer account](https://play.google.com/console/) ($25 one-time fee)
2. Create new app → Android → Free
3. Fill in store listing
4. Upload signed AAB: `./gradlew bundleRelease`
5. Set up signing: **Setup > App signing** (let Google manage signing key)
6. Complete **Policy > App access** — the reviewer needs to test without hitting the 30-min limit:
   - Add testing instructions: "Set daily limit to 2 minutes in Settings to trigger the block overlay quickly"
7. Complete content rating questionnaire (IARC)
8. Submit for review (typically 3–7 days)

### Potential Rejection Reasons

- **Accessibility Service** declaration on Play Store variant → remove `FocusAccessibilityService` from PlayStore `AndroidManifest.xml`
- VPN without proper declaration → complete VPN Services form
- Missing prominent disclosure for data safety → ensure Privacy Policy link is in-app AND in store listing

---

## Apple App Store

### App Information

| Field | Value |
|---|---|
| Bundle ID | `dev.yasir.reelcap` |
| App name | Reelcap — Screen Time Control |
| Subtitle | Block reels, reclaim your day |
| Primary category | Health & Fitness |
| Secondary category | Utilities |
| Price | Free |

### Required Entitlements (Apply Before Submitting)

#### 1. Family Controls Entitlement

This entitlement **requires written approval from Apple**.

Steps:
1. Go to [developer.apple.com](https://developer.apple.com) → Account → Certificates, IDs & Profiles
2. Select your App ID → Edit → Scroll to **Family Controls**
3. Click **Request** and fill in the form:
   - App name: Reelcap
   - Purpose: Parental controls and self-regulation app to block social media apps using Screen Time API
   - Use case: `individual` (user controls their own device, not a parent controlling a child's device)
4. Apple reviews in 1–5 business days

#### 2. Network Extension Entitlement

For `NEDNSProxyProvider`:
1. App ID → Edit → Network Extensions → check **DNS Proxy**
2. No separate approval needed — standard entitlement

### Xcode Setup

```
Targets required:
  Reelcap               (main app)
  ReelcapMonitor        (DeviceActivity Monitor extension)
  ReelcapShield         (Shield Configuration extension)
  ReelcapShieldAction   (Shield Action extension)
  ReelcapDNS            (Network extension)
```

All targets must be in the same Xcode project and share the App Group:
`group.dev.yasir.reelcap`

### Required Assets

- **App icon**: 1024×1024 PNG (all sizes generated from this via Xcode)
- **Screenshots**: 6.7" (iPhone 15 Pro Max), 6.5" (iPhone 14 Plus), iPad Pro 12.9"
- **App preview video**: Optional but recommended (30 sec max)

### App Review Notes

Prepare detailed review notes explaining:
1. **FamilyControls usage**: "This app uses Screen Time API (`FamilyControls`) in `individual` mode. The user authorizes their own device, no child accounts are involved."
2. **NetworkExtension**: "The DNS proxy runs entirely on-device. No traffic is routed through external servers. DNS queries for blocked domains return NXDOMAIN locally."
3. **Testing instructions**: "Set the daily limit to 2 minutes in Settings, then open Instagram for 2 minutes to see the block shield."
4. **Demo account**: Not required (all data is local, no sign-in)

### Privacy Nutrition Label

In App Store Connect, declare:

| Data category | Collected? | Used for |
|---|---|---|
| Health & Fitness | No | — |
| Usage Data | No | (processed on-device, never collected) |
| Identifiers | No | — |
| Diagnostics | Optional crash reports | App Functionality |

### Common Rejection Reasons

- Missing `NSFamilyControlsUsageDescription` in Info.plist → add it
- VPN without clear user benefit disclosure → ensure in-app onboarding explains DNS proxy
- Screen Time API without approved entitlement → wait for Apple approval before submitting
- Extensions not in same App Group → verify group identifier matches across all targets

### TestFlight Beta

Before App Store submission, distribute via TestFlight:
1. Build with `Archive` in Xcode
2. Upload to App Store Connect
3. Add up to 10,000 external testers
4. TestFlight review is faster (1–2 days)

---

## Release Checklist

### Both Platforms

- [ ] Version bumped in `build.gradle` (Android) / `Info.plist` (iOS)
- [ ] `CHANGELOG.md` updated
- [ ] Git tag created: `git tag v1.0.0 && git push origin v1.0.0`
- [ ] GitHub Release created with APK/IPA attached
- [ ] Privacy Policy at `https://github.com/theyasirahmad/reelcap/blob/main/PRIVACY.md` is current

### Android Only

- [ ] Release AAB signed with production keystore
- [ ] `build.gradle` `versionCode` incremented
- [ ] ProGuard rules tested (services not stripped)
- [ ] Tested on API 26, 30, 34

### iOS Only

- [ ] Family Controls entitlement approved
- [ ] All 5 targets build without errors
- [ ] App Group shared correctly (verify in Capabilities tab of each target)
- [ ] Tested on iOS 16, 17, 18
- [ ] Screenshots captured on required device sizes

---

## Open Source Release Notes

For each version published to the stores, also:
1. Create a GitHub Release with the APK (direct download, no Play Store required)
2. Update the AltStore source JSON for the sideload IPA
3. Post a release summary in GitHub Discussions
