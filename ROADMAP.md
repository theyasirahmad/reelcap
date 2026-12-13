# FocusGuard Roadmap

**Author:** Yasir Ahmed ([@theyasirahmad](https://github.com/theyasirahmad))  
**Status:** Open Source, community-driven  
**Last updated:** December 2026

---

## Vision

> Block the scroll. Reclaim your time.

The internet's most addictive interfaces — short-form video feeds — are engineered to trigger dopamine loops. FocusGuard gives users real control: not just app-level time limits, but **scroll-aware intelligence** that counts reels, enforces cooldowns, and allows genuinely productive content while blocking the addictive kind.

---

## Guiding Principles

1. **Privacy first** — no data leaves the device, ever (in the open source build)
2. **Harder to bypass than it is to enable** — friction must be asymmetric
3. **Nuanced blocking** — block reels, not YouTube; block feeds, not DMs
4. **Open source forever** — the core will never be paywalled
5. **No dark patterns** — if we add premium features, the free tier doesn't degrade

---

## Phase 1 — Foundation (Android) ✅ Shipped Dec 2026

- [x] UsageStatsManager foreground polling (900ms)
- [x] On-device VPN DNS proxy (NXDOMAIN for blocked domains)
- [x] Full-screen lock overlay with PIN protection
- [x] Room database (usage, config, domains)
- [x] Jetpack Compose UI (Dashboard, Settings, Lock, Permission wizard)
- [x] WorkManager 15-min watchdog
- [x] BootReceiver (auto-restart after reboot)
- [x] Play Store variant + sideload variant (Device Admin + AccessibilityService)
- [x] Open source repo published: github.com/theyasirahmad/block-social-media

---

## Phase 2 — Reel Counter (Android) 🔨 In Progress

The core differentiator. No other blocker counts individual reels.

- [ ] **Reel swipe detection** via AccessibilityService
  - Instagram Reels: `com.instagram.android` — `TYPE_VIEW_SCROLLED` on `com.instagram.mainactivity.ReelViewerFragment`
  - TikTok: `com.zhiliaoapp.musically` — `TYPE_WINDOW_STATE_CHANGED` + position delta
  - YouTube Shorts: `com.google.android.youtube` — detect Shorts tab + swipe events
  - Facebook Reels: `com.facebook.katana` — reel view container class detection
  - Snapchat Spotlight: `com.snapchat.android`
- [ ] **ReelSession database table** (date, appPackage, reelCount, cooldownUntil)
- [ ] **Cooldown mode** — after N reels, lock feed/reels for X minutes
- [ ] **Allow list during cooldown** — long-form YouTube, podcast apps, article apps
- [ ] **Long-form detection** — YouTube: allow if video duration > 3 min; block if in Shorts tab
- [ ] **Reel count dashboard** — per-app reel count with cooldown countdown
- [ ] **Notifications** — "You've watched 80 reels today. 20 until cooldown."

**Target:** Q1 2027

---

## Phase 3 — iOS App 📱 Planned

Full feature parity on iOS. Separate native Swift/SwiftUI implementation.

- [ ] Screen Time API integration (FamilyControls + ManagedSettings + DeviceActivity)
  - App blocking when time limit reached
  - App shielding UI (matches lock screen on Android)
  - Per-category and per-app limits
- [ ] Network Extension (NEDNSProxyProvider) for domain-level blocking
  - Mirror of Android VPN DNS proxy approach
  - On-device only, no external servers
- [ ] Reel detection (iOS-specific approach)
  - iOS Shortcuts automation hooks (limited)
  - Screen Time DeviceActivity thresholds per app
  - Note: iOS cannot directly count individual reel swipes without Screen Recording entitlement (App Store restriction)
  - Alternative: time-based reel estimate (if 10 mins in TikTok ≈ ~30 reels at avg 20s/reel)
- [ ] SwiftUI dashboard matching Android design language
- [ ] iCloud sync for settings across devices (optional, opt-in)
- [ ] iOS App Store submission

**iOS Sideload variant (AltStore):**
- Remove FamilyControls restriction (can customize blocking more aggressively)
- Screen Recording-based reel detection (can count actual swipes)
- Publish to AltStore Source

**Target:** Q2 2027

---

## Phase 4 — Cross-Platform Hardening 🔒 Planned

Making bypass harder.

- [ ] **Android hardening**
  - Detect and block ADB `disable-accessibility` commands
  - Detect safe mode (accessibility services disabled) → alert user
  - Block uninstall via Device Admin without PIN
  - Tamper detection: check if accessibility service is still active every 60s
- [ ] **iOS hardening**
  - Screen Time passcode support (parent controls their child's device)
  - Detect Screen Time API bypass via Settings → Screen Time → Change Passcode
- [ ] **Clock manipulation detection** — extended: detect timezone changes mid-session
- [ ] **VPN bypass detection** — if user enables another VPN, warn or block

**Target:** Q2 2027

---

## Phase 5 — Smart Blocking (AI-Assisted) 🧠 Planned

Move from time-based to behavior-based blocking.

- [ ] **Doom scroll pattern detection**
  - If user has scrolled > 50 times in 5 minutes → trigger early cooldown regardless of reel count
  - Velocity-based detection (fast scrolling = doom scrolling)
- [ ] **Context-aware blocking**
  - Scheduled focus sessions (block everything 9am–12pm)
  - Location-based rules (at work → stricter; at home → relaxed)
  - Calendar integration (block during meeting times)
- [ ] **App-category awareness**
  - Distinguish Reels from DMs, Stories from Posts
  - Allow Instagram DMs during cooldown
  - Block only the addictive surfaces
- [ ] **Weekly review**
  - On-device ML to show your worst doom scroll sessions
  - Trend: "Your reel count dropped 40% this week"

**Target:** Q3 2027

---

## Phase 6 — Premium Features (Optional, Freemium) 💰 Planned

The core app stays free and open source forever. Premium adds:

**Potential premium features:**
- [ ] **Streaks & achievements** — gamified focus streaks, badges
- [ ] **Detailed analytics** — hourly usage heatmap, weekly trends, exported CSV
- [ ] **Multiple profiles** — work mode, study mode, weekend mode
- [ ] **Family dashboard** — parent account sees child's usage (child's device stays private to them)
- [ ] **Cloud backup** — encrypted settings backup (opt-in)
- [ ] **Accountability partner** — share weekly stats with a friend or coach (opt-in)

**Pricing model (tentative):**
- Free: core blocking, reel counter, cooldowns
- Premium ($2.99/month or $19.99/year): analytics, streaks, profiles, family
- One-time ($29.99): all current premium features, no subscription

**Note:** Premium features will be added to a separate `premium/` branch. The open source `main` branch will always be fully functional without payment.

**Target:** Q4 2027

---

## Phase 7 — Platform & Ecosystem 🌐 Planned

- [ ] **Browser extensions** — Chrome/Firefox/Safari extension to block feeds on desktop
- [ ] **Apple Watch companion** — usage glances, session start/stop
- [ ] **Wear OS companion** — same
- [ ] **Widget** — today's reel count + cooldown status (Android/iOS home screen widget)
- [ ] **Tasker plugin** (Android) — advanced automation for power users
- [ ] **Apple Shortcuts** (iOS) — trigger focus modes via Shortcuts
- [ ] **API** — allow third-party apps to integrate with FocusGuard rules

**Target:** 2028

---

## Store Submission Checklist

### Google Play Store
- [ ] App signing keystore generated and stored securely
- [ ] Privacy policy URL added to Play Console
- [ ] Data safety form completed (declare: no data collected, no data shared)
- [ ] Content rating questionnaire (Everyone)
- [ ] Accessibility service declaration form (Play Console → App Content)
- [ ] High-res icon (512x512 PNG)
- [ ] Feature graphic (1024x500 PNG)
- [ ] Screenshots: phone + 7-inch tablet
- [ ] Short description (80 chars)
- [ ] Full description (4000 chars)
- [ ] Release notes
- [ ] AAB (not APK) for submission

### Apple App Store
- [ ] Apple Developer account ($99/year)
- [ ] FamilyControls entitlement requested from Apple (requires justification)
- [ ] Network Extension entitlement (NEDNSProxyProvider)
- [ ] App Review notes explaining Screen Time API usage
- [ ] Privacy Nutrition Labels completed in App Store Connect
- [ ] 6.5" and 5.5" iPhone screenshots
- [ ] iPad screenshots (if universal)
- [ ] App icon 1024x1024 PNG (no alpha)
- [ ] App Store description + keywords
- [ ] Privacy policy URL
- [ ] Support URL

---

## Community Goals

- [ ] 100 GitHub stars — first community milestone
- [ ] 10 contributors — diverse platform coverage (need iOS devs especially)
- [ ] Translation into 5 languages (Urdu, Arabic, Spanish, German, Hindi prioritized)
- [ ] 1,000 active installs from GitHub releases
- [ ] Play Store listing live
- [ ] App Store listing live

---

## What We Won't Build

To keep focus:
- ❌ Parental monitoring / spying features (this is for self-control, not surveillance)
- ❌ Screen recording or content capture
- ❌ Social features / leaderboards (gamification that creates its own addiction)
- ❌ AI content filtering based on what you're watching (privacy violation)
- ❌ Ads — ever, in any variant

---

## Get Involved

- GitHub: https://github.com/theyasirahmad/block-social-media
- Issues: https://github.com/theyasirahmad/block-social-media/issues
- Discussions: https://github.com/theyasirahmad/block-social-media/discussions
- Author: Yasir Ahmed — open source developer, senior software engineer
