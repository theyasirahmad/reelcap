# Reelcap Launch Plan: Google Play + App Store

The single source of truth for getting Reelcap published. It's built from the compliance research in [PLAY_STORE_COMPLIANCE.md](PLAY_STORE_COMPLIANCE.md) and [APP_STORE_COMPLIANCE.md](APP_STORE_COMPLIANCE.md); listing text is in [STORE_LISTING.md](STORE_LISTING.md).

**Publisher:** Yasir Ahmed, as an individual (no company) on both stores.
**IDs:** Android `dev.yasir.reelcap` (Play) and `dev.yasir.reelcap.full` (GitHub/F-Droid build). iOS `dev.yasir.reelcap` plus `.monitor`, `.shieldconfig`, `.shieldaction`, `.report`; App Group `group.dev.yasir.reelcap`.
**Public URLs:** site https://theyasirahmad.github.io/reelcap/, privacy policy `/privacy/`, support `/support/`.

---

## Critical path

```
Day 0 ── accounts + entitlement request + tester recruiting   (Yasir)
   │
   ├─ ANDROID ─ Day 1–3 device test, video, Play Console setup ─ Day 3 closed test starts
   │            └─ Day 3–17: 14 days × ≥12 testers ─ Day ~18 apply for production ─ Day ~25 live
   │
   └─ iOS ───── Day 1+ device test with Development entitlement ─ wait for Distribution approval
                └─ (1 day to 5+ weeks) ─ TestFlight ─ App Review (1–2 rounds) ─ live
```

Both clocks start only when the accounts exist, so **Day 0 is the most valuable day.** Realistic: Android about 4–5 weeks, iOS about 3–6 weeks.

---

## Day 0: only Yasir can do these

| # | Action | Where | Notes |
|---|---|---|---|
| 1 | Rename the repo `block-social-media` → `reelcap` | GitHub → Settings → General | Old links redirect. Do this before step 2, because the Pages URL follows the repo name and does not redirect. |
| 2 | Turn on GitHub Pages | Settings → Pages → Source: **GitHub Actions**, then Actions → "Website (GitHub Pages)" → Run workflow | Check that https://theyasirahmad.github.io/reelcap/privacy/ loads. Both stores require it. |
| 3 | Create a dedicated developer email | e.g. a new Gmail | Shown publicly on Google Play. Don't use a company domain. |
| 4 | Google Play Console, **personal** account ($25) | play.google.com/console | Developer name "Yasir Ahmed", **non-trader**, verify identity. No monetisation in v1, so your address stays hidden. |
| 5 | Apple Developer Program, **Individual** ($99/yr) | developer.apple.com/programs/enroll | Pay with your own card, legal name. Apple lists your legal name as the seller. |
| 6 | Request the **Family Controls (Distribution)** entitlement | developer.apple.com/contact/request/family-controls-distribution | Paste the request from APP_STORE_COMPLIANCE.md §1, using the name Reelcap and the five `dev.yasir.reelcap*` IDs. **The biggest schedule risk; file it the same day.** Open a support case after 10 business days with no answer. |
| 7 | Register the 5 App IDs + App Group | Certificates, Identifiers & Profiles | Enable Family Controls (Development) and App Groups on each. |
| 8 | Start recruiting **≥12 Android testers** | Google Group + the message in STORE_LISTING.md | They must stay opted in for **14 consecutive days**. Recruit 15–20 to absorb drop-outs. |

---

## Android: Day 1 → production

1. **Build and test on real phones.** At least a Samsung, a Pixel or stock device, and a Xiaomi or Oppo (aggressive battery killers). Check every supported app: Instagram Reels and feed, YouTube Shorts vs a long video, TikTok, Facebook Reels, Snapchat Spotlight. Confirm the counter, the 80% warning, the cooldown, the long-form exception and the commitment lock. If an app's screen names differ, update `shared/blocked-signatures/app-signatures.json`.
2. **Create the upload key** (and back it up in two places; losing it means a support ticket):
   `keytool -genkeypair -v -keystore reelcap-upload.jks -alias upload -keyalg RSA -keysize 4096 -validity 10000`
   Enroll in **Play App Signing** when creating the release. For CI-signed releases, add the keystore and passwords as repository secrets (see android/README or the release job in `android-ci.yml`).
3. **Record the Accessibility declaration video** (1–2 min, unlisted YouTube). Show: app launch → disclosure screen with the full text → **Agree** → enabling the service → **Not now** path → core feature (count rises, limit, cooldown screen, long YouTube video still plays). Script in PLAY_STORE_COMPLIANCE.md §7a.
4. **Play Console → Create app** "Reelcap", free, app. Then fill in **App content**:
   - Privacy policy URL
   - Ads: none
   - Content rating (IARC): expect Everyone
   - Target audience: 13–15, 16–17, 18+ only
   - Data safety: no data collected
   - Health: no health features
   - **Accessibility declaration** (text in §7a) plus the video link
   - No VPN declaration and no foreground-service declaration, because the `play` build has neither.
5. **Store listing:** paste from STORE_LISTING.md. Add the 512×512 icon, the 1024×500 feature graphic and 4–5 screenshots.
6. **Internal testing:** upload the `play` release AAB for a quick smoke test with your own account.
7. **Closed testing:** promote, add the tester Google Group, and send testers the opt-in link. Day 1 of the 14 starts when ≥12 are opted in.
8. **During the 14 days:** ship 1–2 updates based on feedback and keep a dated log of feedback and fixes. Google asks about both.
9. **Apply for production:** Dashboard → Apply for production. Answer from the log. Review usually takes 7 days or less.
10. **Production:** staged rollout 10% → 50% → 100% over about a week, watching Android vitals (crashes, ANRs).

**GitHub/F-Droid `full` build:** attach the `full` APK to a GitHub Release (CI does this on tags). Onboarding explains Android 13+ "Allow restricted settings". F-Droid inclusion can come later via a merge request to fdroiddata, since the app is already FOSS with no proprietary dependencies.

---

## iOS: Day 1 → App Store

1. **Development builds** (needs the paid account; free personal teams can't use Family Controls):
   ```
   brew install xcodegen
   cd ios && xcodegen generate && open Reelcap.xcodeproj
   ```
   Set your team on all 5 targets and run on a real iPhone. The Screen Time APIs do nothing in the Simulator.
2. **Device test with short settings:** a reel limit of 10 (≈2.5 min) and a 5-minute cooldown. Check the shield appears, the countdown text, the shield lifting, the 80% notification, the commitment lock, the usage report and a midnight reset. Test on the oldest iPhone you can find, because the monitor extension is killed above about 6 MB.
3. **When the Distribution entitlement shows "Assigned":** regenerate the provisioning profiles and archive. Before upload, run this on every executable in the archive:
   `codesign -d --entitlements :- <path>.appex` and confirm `com.apple.developer.family-controls` is present in all 5. **App Store Connect automatically halts builds that are missing it.**
4. **App Store Connect → New App:** name "Reelcap" (this reserves it). Bundle `dev.yasir.reelcap`, primary category Productivity. App Privacy: **Data Not Collected**. Age rating 4+. Then paste the listing from STORE_LISTING.md, including the reviewer notes.
5. **Screenshots:** 6.9" iPhone set (1320×2868). No third-party app logos or UI.
6. **TestFlight:** internal testers first (no review), then optionally an external group (Beta App Review, about a day).
7. **Submit for review.** Plan for 1–2 rejection rounds of 24–48 h each. The likeliest issues are wording that overclaims ("counts reels") and the entitlement on the extensions.

---

## Pre-submission checklist

**Both stores**
- [ ] Privacy policy URL loads and matches the shipped permissions
- [ ] No company names anywhere in the repo, the app or the listings (the project is published by Yasir Ahmed as an individual)
- [ ] No analytics, ads or crash SDKs (keeps "no data collected" true)
- [ ] No medical claims or third-party logos in the listing or screenshots
- [ ] Version 1.0.0, build number 1, CHANGELOG entry

**Google Play (`play` build)**
- [ ] targetSdk 36
- [ ] Manifest has no QUERY_ALL_PACKAGES, VPN, device admin, SYSTEM_ALERT_WINDOW or foreground service
- [ ] Prominent disclosure: a stand-alone screen with an explicit "Agree"; Back doesn't count as consent
- [ ] `accessibility_service_config` has `isAccessibilityTool=false` and a clear description
- [ ] Accessibility declaration video uploaded
- [ ] 14-day closed test with ≥12 testers completed

**App Store**
- [ ] Family Controls (Distribution) is "Assigned" and all 5 executables carry the entitlement
- [ ] PrivacyInfo.xcprivacy in every target (UserDefaults: CA92.1, 1C8F.1)
- [ ] Copy says "time-based reel budget", never "counts reels"; no family or parental wording
- [ ] Tested on a real device, including the oldest one available

---

## After launch (v1.1+)
- iOS Safari Web Extension that hides Shorts and Reels on the mobile websites, so long-form stays usable during a cooldown
- Android: browser URL detection, so the social sites can't be used to bypass the limit in Chrome
- Home-screen widgets (counter and cooldown)
- Localisation (Urdu, Hindi, Spanish, Portuguese, Indonesian)
- Monetisation only for features of our own (streaks, insights), never for blocking itself (App Store 4.10). Adding a paid tier on Play makes your address public, so decide on a merchant setup before then.
