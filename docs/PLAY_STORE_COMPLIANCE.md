# Google Play Compliance Review — FocusGuard (Android)

> **Update 14 Dec 2026:** the app is now named **Reelcap**. IDs are `dev.yasir.reelcap` (iOS App Group `group.dev.yasir.reelcap`), and the site is https://theyasirahmad.github.io/reelcap/. The name analysis below is kept as the record of why "FocusGuard" was dropped.

Researched 13–14 Dec 2026 against Google's live Play Console Help and developer.android.com pages. Each verdict cites its source. Items marked *(not re-verified)* come from Android platform docs I could not re-fetch in this pass, so confirm them in the build.

---

## TL;DR

1. **Reel counting through AccessibilityService can ship on Google Play.** It needs the Accessibility declaration, a separate in-app disclosure with an explicit consent tap, and a demo video. Several Play apps do exactly this today, including Scrolless, Reels Blocker and **Thumbo: Reel Counter & Limit**, which is our concept almost exactly (released Oct 2026). Reel counting therefore belongs in the shared `main` source set, not only in `full`.
2. **Keep the VPN/DNS filter out of `play`, in `full` only.** Play limits VpnService to apps whose core function is VPN, or to listed exceptions that need a remote server. It also requires traffic to the tunnel endpoint to be encrypted. Our plain-UDP forwarding to 8.8.8.8 fails that rule and would also count as sending browsing data off the device. Freedom, the best-known blocker, uses Accessibility on Play for website blocking too.
3. **Keep Device Admin anti-uninstall in `full` only.** Play has no outright ban, but Play Protect's unwanted-software rules say uninstalling "should be clear." It adds review risk for little benefit.
4. **Drop QUERY_ALL_PACKAGES and use `<queries>` instead.** Digital wellbeing is not one of its permitted uses.
5. **Target API 36 is mandatory now.** It has applied to new apps since 31 Aug 2026, with extensions only to 1 Nov 2026. Set `targetSdk = 36`.
6. **Yasir's personal account needs a closed test before launch:** at least 12 testers, opted in for 14 consecutive days, then a production-access application, which Google says is usually reviewed within 7 days. **Plan roughly 4–5 weeks from account creation to production.**
7. **Publishing as an individual is fine.** The listing publicly shows his legal name, country and developer email, with no company. His full address appears only if he ever monetizes on Play, and his phone only if he declares trader status (EEA/UK).
8. **Do not launch under the name "FocusGuard."** The space is crowded: two iOS apps already use it, and App Store names must be unique. Rename before creating store listings. Alternatives are in §9.

Nothing blocks publication. The gating items are the 14-day closed test, the Accessibility declaration video, and the name.

---

## 1. Per-feature verdict table

| Feature / API | Verdict | Flavor | Source |
|---|---|---|---|
| AccessibilityService for reel/feed detection, counting and closing screens (`isAccessibilityTool=false`) | **Allowed with declaration** (form + prominent disclosure + video) | `main` (both) | [Use of the AccessibilityService API](https://support.google.com/googleplay/android-developer/answer/10964491?hl=en) |
| Browser URL detection via Accessibility to block social sites in Chrome and other browsers | **Allowed with declaration** (same Accessibility declaration; list it in the use case) | `main` | same as above; this is Freedom's approach ([Freedom setup](https://support.freedom.to/en/articles/4523583-how-to-install-freedom-for-android)) |
| VpnService as an on-device DNS filter that forwards to 8.8.8.8 | **Not allowed as built / Risky** | `full` only | [VpnService policy](https://support.google.com/googleplay/android-developer/answer/12564964?hl=en) |
| Foreground service (usage monitor), type `specialUse` | **Allowed with declaration** (App content → FGS declaration + video per type) | `main` if kept (see §3 Option A to drop it) | [FGS & full-screen intent requirements](https://support.google.com/googleplay/android-developer/answer/13392821), [FGS types](https://developer.android.com/develop/background-work/services/fgs/service-types) |
| `PACKAGE_USAGE_STATS` (Usage access) | **Allowed** (special access granted by the user; not a Play-restricted permission) | `main` | [Permissions & sensitive APIs](https://support.google.com/googleplay/android-developer/answer/16585319) (not listed as restricted) |
| `SYSTEM_ALERT_WINDOW` (overlay) | **Allowed but avoid** (prefer the accessibility overlay or an activity launched from the bound accessibility service) | optional | Device & Network Abuse has no overlay ban ([9888379](https://support.google.com/googleplay/android-developer/answer/9888379?hl=en)); Android 15 restricts it for sideloaded apps ([Android Authority](https://androidauthority.com/android-15-restricted-settings-sideloading-3481098)) |
| `QUERY_ALL_PACKAGES` | **Not allowed for our use case** → use `<queries>` with explicit package names | remove | [QUERY_ALL_PACKAGES policy](https://support.google.com/googleplay/android-developer/answer/10158779?hl=en) |
| `BIND_DEVICE_ADMIN` to resist uninstall | **Risky** | `full` only | [Mobile Unwanted Software](https://developers.google.com/android/play-protect/mobile-unwanted-software): "Uninstall, where applicable, should be clear." Freedom offers it optionally on Play, but it adds review and Play Protect risk |
| `RECEIVE_BOOT_COMPLETED` | **Allowed.** At targetSdk 35+, some FGS types can't start from BOOT_COMPLETED; dataSync is one of them, `specialUse` is not on the documented list | `main` | [FGS types](https://developer.android.com/develop/background-work/services/fgs/service-types) |
| `POST_NOTIFICATIONS` | **Allowed** (runtime permission, standard) | `main` | standard runtime permission |
| PIN lock on settings | **Allowed** | `main` | — |
| Community `app-signatures.json` bundled in assets | **Allowed** (no remote code) | `main` | — |
| Remote download of updated signatures (future) | **Allowed if data-only JSON** (no executable code) | later | Device & Network Abuse bans downloading executable code from outside Play ([9888379](https://support.google.com/googleplay/android-developer/answer/9888379?hl=en)) |

**A risk on the horizon:** Android 17 Beta 2 cuts off Accessibility for apps that are not accessibility tools, but **only while Advanced Protection Mode is on**. Ordinary users are not affected. Add a graceful fallback: whole-app time limits through UsageStats when Accessibility is unavailable. ([The Hacker News, Mar 2026](https://thehackernews.com/2026/03/android-17-blocks-non-accessibility.html?hl=en))

---

## 2. Live Play apps that do what we do (evidence the review passes)

| App | Package | What it does | Mechanism |
|---|---|---|---|
| **Thumbo: Reel Counter & Limit** | `app.thumbo` | Counts each Reel or Short on Instagram, YouTube, TikTok, Snapchat and Facebook; daily and per-app limits; pause screen at the limit. First release Oct 2026. | Accessibility, "only to detect a new Reel or Short" ([listing](https://play.google.com/store/apps/details?id=app.thumbo)) |
| **Scrolless – Block Reels Shorts** (open source) | `com.scrolless.app` | Blocks or limits short-form feeds, with daily limits and interval timers; supports TikTok, IG Reels, YT Shorts, FB Reels, Snapchat | Accessibility, used to identify short-form screens; declares no data collected ([listing](https://play.google.com/store/apps/details?id=com.scrolless.app)) |
| **Reels Blocker: Block Shorts** | `com.amy.blocky` | Sends you back out of short-video players | Accessibility; declares no data collected ([listing](https://play.google.com/store/apps/details?id=com.amy.blocky)) |
| **Freedom** | `to.freedom.android2` | App and website blocking; optional Device Admin | Accessibility (required) + optional Device Admin ([support](https://support.freedom.to/en/articles/4523583-how-to-install-freedom-for-android)) |
| **Focus Shield** (formerly the `com.codingwizards.focusguard` package) | `com.codingwizards.focusguard` | Focus sessions, uninstall protection, parental controls | Accessibility ([Similarweb](https://www.similarweb.com/app/google/com.codingwizards.focusguard)) |

Others in the same niche: Focsy, Decafly, Scrolln't and the F-Droid app `com.resolvecommunity.awaydoomscrollin`. The niche is crowded, so our edge has to be **open source + reel *count* → timed cooldown + long-form allowed**, not blocking alone.

---

## 3. Foreground service: recommendation

**Option A (recommended for `play`): no FGS.** A bound AccessibilityService is already a long-lived, system-held component. It sees `TYPE_WINDOW_STATE_CHANGED` for every foreground switch, so it can track per-app time and enforce limits itself. `UsageStatsManager.queryEvents()` supplies accurate daily totals on demand for the dashboard. This avoids the FGS declaration, its video and the battery cost, and it removes one more Play review item. A bound accessibility service is also exempt from background activity-launch limits, so it can open the lock screen without `SYSTEM_ALERT_WINDOW` *(not re-verified)*.

**Option B: keep the 900 ms polling FGS.** If kept, it must:
- declare `android:foregroundServiceType="specialUse"` plus the `FOREGROUND_SERVICE` and `FOREGROUND_SERVICE_SPECIAL_USE` permissions, with a `<property android:name="android.app.PROPERTY_SPECIAL_USE_FGS_SUBTYPE" android:value="…"/>` ([FGS types](https://developer.android.com/develop/background-work/services/fgs/service-types));
- be declared in Play Console → App content → Foreground service permissions, with a description, the user impact if deferred, and a **video link** ([13392821](https://support.google.com/googleplay/android-developer/answer/13392821));
- be user-started, user-visible and user-stoppable from the notification ([Device & Network Abuse](https://support.google.com/googleplay/android-developer/answer/9888379?hl=en)).

Do not use `dataSync` (it can't start from BOOT_COMPLETED at API 35+, and it describes the wrong use case) or `systemExempted` (only device admins, VPN apps, exact-alarm holders and similar qualify, and it would invite scrutiny).

Draft `PROPERTY_SPECIAL_USE_FGS_SUBTYPE` value:
> Digital wellbeing: a user-enabled daily limit that measures time spent in the social apps the user selected and shows a lock screen when the user's own limit is reached. Started by the user, visible as a persistent notification, and stoppable from the notification or app settings.

---

## 4. Recommended `play` vs `full` split

| Capability | `play` | `full` (GitHub Releases / F-Droid) |
|---|---|---|
| Usage-time limits (UsageStats) | ✅ | ✅ |
| Accessibility reel counter, feed/reel cooldown, long-form allow-list | ✅ | ✅ |
| Accessibility browser URL blocking (social sites in Chrome, Firefox, Samsung Internet, Brave) | ✅ | ✅ |
| Lock screen launched by the accessibility service | ✅ | ✅ |
| PIN-protected settings | ✅ | ✅ |
| Prominent disclosure screen before the Accessibility settings intent | ✅ (required) | ✅ (keep; good practice) |
| Foreground usage monitor (specialUse) | ❌ (Option A) | optional |
| VpnService DNS filter | ❌ | ✅ (switch forwarding to DoH/DoT, or document clearly) |
| Device Admin anti-uninstall | ❌ | ✅ (optional, off by default) |
| `SYSTEM_ALERT_WINDOW` | ❌ | optional |
| `QUERY_ALL_PACKAGES` | ❌ (`<queries>`) | ❌ (`<queries>` works everywhere) |

**Notes for the `full` APK:**
- Android 13+ "restricted settings" block Accessibility (and on Android 15 also Usage access, overlay and Device Admin) for apps installed from a file or a browser download. Users must open App info → ⋮ → **Allow restricted settings**. Installs through a session-based installer (app stores, F-Droid's client) are exempt ([Android Authority](https://androidauthority.com/android-15-restricted-settings-sideloading-3481098), [Google help](https://support.google.com/android/answer/12623953?hl=en)). Show these steps in onboarding.
- **Android developer verification** took effect on 30 Sep 2026 in Brazil, Indonesia, Singapore and Thailand. It covers apps from seven participating stores on certified devices; direct APK downloads and F-Droid are **not** checked yet. A worldwide rollout is planned for 2027 with no single date announced, and is expected to reach apps distributed outside stores. A full-distribution account costs $25 plus ID verification; a free limited-distribution account allows up to 20 devices; power users get an "advanced flow" (24-hour wait) or ADB ([Gadget Hacks](https://android.gadgethacks.com/news/google-android-sideloading-restrictions-sept-30-explained/)). **Action:** register the `full` package name under the same verified developer identity once registration opens for his region, so GitHub-distributed APKs keep installing after 2027. F-Droid signs with its own keys; follow F-Droid's guidance when the global rollout lands.

---

## 5. Target API & build requirements

- **New apps and updates must target API 36 (Android 16)** for phones and tablets. This has applied since 31 Aug 2026, with an extension available to 1 Nov 2026 ([target-sdk](https://developer.android.com/google/play/requirements/target-sdk?hl=en), [Play help 11926878](https://support.google.com/googleplay/android-developer/answer/11926878?hl=en)). Set `compileSdk = 36` and `targetSdk = 36`. No API 37 deadline has been announced.
- Coming in Jan 2027 for apps targeting API 37: location-button and contacts-picker rules. These don't affect us ([16585319](https://support.google.com/googleplay/android-developer/answer/16585319)).
- **16 KB page size:** since 1 Nov 2025, new apps and updates targeting Android 15+ must support 16 KB pages *if they ship native `.so` libraries* ([Android Developers Blog](https://android-developers.googleblog.com/2025/05/prepare-play-apps-for-devices-with-16kb-page-size.html?hl=en)). Kotlin, Compose, Hilt and Room on framework SQLite ship no native code, so **this is not relevant unless someone adds `sqlite-bundled`, ML Kit or another NDK dependency.** Check by confirming the AAB has no `lib/` folder (APK Analyzer), and add that check to CI.

---

## 6. Developer account (personal, individual, no company)

- **Required at sign-up:** developer name, legal name and address (from the linked Google payments profile, which must be verified), contact email, contact phone, developer email, and trader status where required. D-U-N-S is only for organizations ([13628312](https://support.google.com/googleplay/android-developer/answer/13628312?hl=en)).
- **Shown publicly:** developer name, legal name, country and developer email. The phone is shown only with trader status. **The full address is shown if he monetizes on Google Play** ([13628312](https://support.google.com/googleplay/android-developer/answer/13628312?hl=en)). Keep v1 free, with no IAP, to avoid exposing his address. Revisit before adding the paid tier, which would also require a payments-merchant profile.
- **Recommended setup:** developer name "Yasir Ahmed", a dedicated developer email (not a company domain), non-trader. **Yes, he can publish as an individual under his own name with no company.**
- **Testing requirement** (personal accounts created after 13 Nov 2023): a closed test with **≥12 testers opted in for 14 consecutive days**; testers who opt out early don't count. Then Dashboard → **Apply for production**, which asks about the test (recruitment, engagement, feedback), the app (audience, value, first-year installs) and readiness (changes made). Google says review usually takes 7 days or less ([14151465](https://support.google.com/googleplay/android-developer/answer/14151465?hl=en)).

---

## 7. Play Console declarations: ready-to-paste drafts

### 7a. Accessibility API declaration (App content → Sensitive permissions → Accessibility)
- **Why does your app need the AccessibilityService API?** → *App functionality*
- **Does it collect or share personal or sensitive data through the API?** → **No.** Detection runs entirely on the device; only counts and timestamps are stored locally, and nothing is transmitted.
- **Use-case description (free text):**
> FocusGuard is a digital-wellbeing app that helps people limit short-form video scrolling. With the user's consent, its AccessibilityService (1) detects when a short-video player or social feed is on screen in apps the user selected (Instagram Reels, YouTube Shorts, TikTok, Facebook Reels, Snapchat Spotlight), (2) counts each new short video so the user sees how many they have watched, and (3) when the user's own limit is reached, closes that screen with the Back action and shows a cooldown screen. Regular long-form YouTube videos stay available. It also detects visits to the same social sites in supported browsers so the limit can't be bypassed. The service reads only window class names and view identifiers needed to recognise these screens. It does not read message text, passwords or typed input, makes no autonomous decisions, and sends no data off the device. Users turn it off at any time in Settings.
- **Video link** (unlisted YouTube, 1–2 min). It must show: (1) app launch; (2) navigation to the disclosure screen, with the whole text visible; (3) tapping **Agree**, then granting the Accessibility permission; (4) tapping **Not now**, and how the disclosure is shown again later; (5) the core feature: scroll Instagram Reels, watch the counter rise, hit the limit, see the cooldown screen, then open a regular YouTube video and see that it plays. Add captions. ([10964491](https://support.google.com/googleplay/android-developer/answer/10964491?hl=en))

### 7b. In-app prominent disclosure (shown before sending the user to Accessibility settings)
Rules: in the app, during normal use, not combined with other disclosures, requires an affirmative tap, and Back or Home ≠ consent; nothing starts before consent ([User Data policy](https://support.google.com/googleplay/android-developer/answer/10144311?), [10964491](https://support.google.com/googleplay/android-developer/answer/10964491?hl=en)).

> **Use of Accessibility Service**
> FocusGuard uses Android's Accessibility Service to recognise when a short-video feed (Instagram Reels, YouTube Shorts, TikTok, Facebook Reels, Snapchat Spotlight) or a social site in your browser is on screen. It uses this to count the short videos you scroll and to close those screens when your own limit or cooldown is active.
> FocusGuard only checks which screen is open. It does not read your messages, passwords or anything you type. Everything stays on your phone and nothing is sent anywhere.
> You can turn this off any time in Settings → Accessibility.
> **[ Agree and continue ]   [ Not now ]**

Only **Agree** may open `Settings.ACTION_ACCESSIBILITY_SETTINGS`. **Not now** leaves the reel counter off and shows the disclosure again the next time the user turns the feature on.

### 7c. Foreground service declaration (only if Option B)
- Type: **Special use**. Description: use the subtype text in §3. User impact if deferred or interrupted: *"Time limits stop being enforced until the service restarts; the user's limit could be exceeded without the lock screen appearing."* Video: the user turns on Blocking → the persistent notification appears → the limit is reached → the lock screen shows → the user stops the service from the notification.

### 7d. Other App content items
- **Privacy policy:** required even when no data is collected. It must be an active, public, non-geofenced, non-PDF, non-editable URL and also be linked in the app; label it "Privacy Policy", name the app/developer, describe data handling, retention and deletion, and give a contact. **GitHub Pages (`https://theyasirahmad.github.io/block-social-media/privacy`) meets all of this.** Avoid linking a raw, editable `PRIVACY.md` in the repo ([10144311](https://support.google.com/googleplay/android-developer/answer/10144311?)).
- **Health apps declaration:** must be completed by every app. Answer **"My app doesn't provide any health features."** The categories cover fitness, sleep, stress and medical uses; a screen-time limiter is none of these as long as we make no mental-health claims ([14738291](https://support.google.com/googleplay/android-developer/answer/14738291)). **Keep store copy free of words like "addiction treatment" or "ADHD"** so the app isn't classed as Mental and Behavioral Health.
- **Content rating (IARC questionnaire):** no violence, sexual content, gambling, user-to-user communication or location sharing → expect *Everyone / PEGI 3*.
- **Target audience:** pick **13–15, 16–17 and 18+**; do **not** pick any under-13 band, which would trigger the Families policy. The app is not designed for children.
- **Ads:** "No ads."
- **Account deletion:** not applicable (no accounts).
- **VPN declaration:** not needed in `play` (no VpnService there).

---

## 8. Data safety form: draft answers (`play` flavor)

Google counts data as "collected" only when it is transmitted off the device; data processed locally doesn't need declaring. Apps that collect nothing still fill in the form and link a privacy policy ([10787469](https://support.google.com/googleplay/android-developer/answer/10787469?hl=en)).

| Question | Answer |
|---|---|
| Does your app collect or share any of the required user data types? | **No** |
| (Follow-up encryption/deletion questions) | Not shown when the answer is No |
| Privacy policy URL | GitHub Pages URL (see §7d) |

Resulting label: "No data collected · No data shared with third parties", the same as Scrolless and Reels Blocker.

**Keep this true:**
- No Firebase, Crashlytics, analytics or ads SDKs in `play`. If crash reporting is wanted, use opt-in manual reports (share sheet).
- The `full` flavor's VPN sends DNS queries to 8.8.8.8, which **would** be data shared off-device. That is one more reason to keep the VPN out of `play`.
- If signature updates are ever fetched remotely, fetching a static JSON from GitHub sends no user data, but the request still exposes the user's IP. Mention it in the privacy policy.

---

## 9. Name check: "FocusGuard"

**Verdict: risky. Rename before creating store listings.**
- App Store: **"FocusGuard: Screen Time Coach"** ([id6765502784](https://apps.apple.com/app/id6765502784)) and **"FocusGuard"** ([id6760576679](https://apps.apple.com/app/id6760576679)) already exist. App Store names must be unique, so "FocusGuard" alone can't be used there.
- Google Play / Android: "Focus Guard" is listed on [BlueStacks](https://www.bluestacks.com/apps/productivity/focus-guard-on-pc.html); the package `com.codingwizards.focusguard` exists (now "Focus Shield"); a "FocusGuard" privacy policy is hosted at [sites.google.com/view/focusguardpp](https://sites.google.com/view/focusguardpp/). The name is crowded, gives no differentiation, and invites confusion or trademark complaints.
- Category noise is also heavy: ScrollGuard, Scroll Limit, Scroll Counts, StopScroll, Scrollout, Noreel, Scroll Break and others ([search results](https://apps.apple.com/us/app/scrollguard-block-reels/id6754183872)).

**Five alternatives, spot-checked by web search (no app with the exact name found):**

| Name | Idea | Spot-check |
|---|---|---|
| **Thumbrest** | "Give your thumb a rest." Friendly, not punitive | No app found under this name |
| **Reelcap** | A cap on reels; says exactly what it does | Only unrelated ReelCraft, ReelCam and Reel Maker |
| **Swipecap** | A cap on swipes; covers feeds too, not only reels | Only unrelated Swipecart and SwipSwap |
| **Reel Ration** | A daily reel ration, then cooldown | No match; only unrelated "Reel…" apps |
| **Thumbstop** | Stop the thumb | No exact match; nearby Thumbo, Doomstop and Thumb Timer exist (some confusion risk) |

**Avoid:** Unreel (UNREEL TV and Unreels editor exist), ReelBrake (Android package `com.reelbrake` exists), Scroll Break (taken on iOS and Android).

**Before committing:** (1) reserve the name in App Store Connect, which enforces uniqueness and is the hard test; (2) search Play Console; (3) run a quick USPTO/WIPO search; (4) check for a matching `.app` domain and GitHub repo name. Changing `applicationId` after publishing is impossible, but the display name can change. Keep `dev.yasir.focusguard` as the internal ID only if that's acceptable; otherwise pick the final ID now, before the first upload.

---

## 10. Timeline: account creation to production (personal account)

| Day | Step |
|---|---|
| 0 | Create a personal Play Console account ($25), developer name "Yasir Ahmed", non-trader; verify identity (payments profile). Verification can take a few days. |
| 0–3 | Finalize the name. Set `targetSdk 36`, remove QUERY_ALL_PACKAGES, move VPN and Device Admin to `full`, add the disclosure screen. Build a signed `play` AAB (enroll in Play App Signing). Publish the privacy policy on GitHub Pages. |
| 3 | Create the app. Complete App content: privacy policy, ads = No, content rating, target audience (13+), Data safety = No data, Health = none, **Accessibility declaration + video**, FGS declaration only with Option B. Draft the store listing (no medical claims). |
| 3–4 | Upload to **Internal testing** for a fast smoke test, then promote to **Closed testing**. Recruit **≥12 testers** (Google Group or email list; friends, r/nosurf or r/digitalminimalism volunteers, the GitHub community). The first review of a sensitive-permission build can take several days. |
| 4–18 | **14 consecutive days** with ≥12 testers opted in. Push 1–2 updates in response to feedback and keep notes; they feed the production application. |
| ~18 | Dashboard → **Apply for production** (closed test, app and readiness answers). |
| ~18–25 | Production-access review, usually ≤7 days. |
| ~25–30 | Submit the production release (staged rollout 10% → 100%). |

**Plan for about 4–5 weeks.** The critical path is the 14-day test. Start recruiting testers now.
