# App Store Compliance — FocusGuard iOS

> **Update 14 Dec 2026:** the app is now named **Reelcap**. IDs are `dev.yasir.reelcap` (iOS App Group `group.dev.yasir.reelcap`), and the site is https://theyasirahmad.github.io/reelcap/. The name analysis below is kept as the record of why "FocusGuard" was dropped.

Researched December 14, 2026. App Review Guidelines last updated October 16, 2026. Sources are listed after each section. Forum threads are developer reports unless marked as Apple staff (DTS/WWDR).

---

## TL;DR

1. **iOS can't count reels.** No public API lets one app see or change another app's UI. "100 reels → cooldown" ships on iOS as a **time budget**: about 15 s per reel, so 100 reels ≈ 25 min of selected short-form apps. When the budget is spent, the apps are shielded for the cooldown period. The store listing must describe this as a time-based estimate (Guideline 2.3).
2. **These are also impossible on iOS:** blocking only the Reels tab inside Instagram, telling YouTube Shorts apart from long videos inside the YouTube app, and pre-selecting TikTok or Instagram for the user. The app gets opaque tokens from Apple's picker and has to have the user choose.
3. **Shipping on the App Store needs the Family Controls (Distribution) entitlement.** The Account Holder requests it through a form. Approval has taken anywhere from 1 day to more than a month. Apple DTS said in April–May 2026 that approval is now **team-scoped**: once granted, it covers the app and every extension bundle ID on the team. In 2026, App Review also runs an **automated 2.5.1 check** that stops submissions that use Screen Time APIs without the entitlement on every target.
4. **He can publish as an individual with no company.** An individual Apple Developer Program account costs **$99/year**, and the App Store shows his **personal legal name as the seller**. Apple explicitly says not to enter a company name.
5. **Drop the planned Network Extension (DNS proxy).** ManagedSettings already blocks web domains. A networking extension also brings VPN review risk: Guideline 5.4 says VPN services "may only be offered by developers enrolled as an organization," which conflicts with his individual-only requirement.
6. **Drop the iOS "sideload" variant.** EU alternative distribution gives no extra Screen Time or accessibility powers. It's the same sandbox, still needs notarization, and only reaches EU users.
7. **Add a Safari Web Extension in v1.1.** It hides Shorts and Reels on m.youtube.com, instagram.com, facebook.com and tiktok.com, which makes "long-form allowed during cooldown" possible on iOS. Several live App Store apps already do exactly this (Nope, ScrollGuard).
8. **Rename the app before submitting to either store.** "FocusGuard" is crowded. On the App Store there's *FocusGuard: Screen Time Coach*, a direct competitor, plus *FocusGuard AI*, *FocusGuard (287340)* and *Focus Guard +*. On Google Play, `com.codingwizards.focusguard` is an app blocker. Spot-checks found no app using **Unswipe, Thumbrest, Endfeed, Stillfeed or Reelrest**.
9. **Monetization limit (Guideline 4.10):** "You may not monetize built-in capabilities … such as … Screen Time APIs." Premium has to sell FocusGuard's own features (insights, streaks, sync, Safari rules), never "unlock blocking."

---

## 1. Family Controls entitlement (.individual authorization)

| Question | Answer | Source |
|---|---|---|
| How to request | The **Account Holder** submits https://developer.apple.com/contact/request/family-controls-distribution, or uses Certificates, Identifiers & Profiles → Identifiers → App ID → **Capability Requests** tab → Family Controls → Request. | [Requesting the Family Controls entitlement](https://developer.apple.com/documentation/familycontrols/requesting-the-family-controls-entitlement), [Capability requests](https://developer.apple.com/help/account/capabilities/capability-requests/) |
| Does each extension need its own request? | Apple's docs still say to "submit the same request for the extension" (Device Activity Monitor/Report, Shield Action/Configuration). In **April–May 2026, Apple DTS** said approval is now **team-scoped**: "You no longer need to submit a request for individual bundle IDs." Another DTS reply confirmed it covers all bundle IDs under the team, including shield and report extensions. **Recommendation:** name every bundle ID in one request, then confirm "Assigned" and check that Provisioning Support lists App Store distribution. | [Docs](https://developer.apple.com/documentation/familycontrols/requesting-the-family-controls-entitlement), [DTS thread 821964](https://developer.apple.com/forums/thread/821964), [DTS thread 828085](https://developer.apple.com/forums/thread/828085), [older per-extension answer 813073](https://developer.apple.com/forums/thread/813073) |
| Development builds | The Family Controls (Development) capability works on a **paid** team without approval. A free Personal Team **can't** use it ("Personal development teams do not support the Family Controls (Development) capability"). | [Configuring Family Controls](https://developer.apple.com/documentation/xcode/configuring-family-controls), [thread 852204](https://developer.apple.com/forums/thread/852204) |
| Turnaround | No official SLA. Developer reports range from about 1 day to "over a month." Some requests sat at "Submitted" for 10+ days with no response. One approval email arrived while the portal still showed "Submitted," which blocked submission. **Budget 2–5 weeks** and file the request on enrollment day. | [809190](https://developer.apple.com/forums/thread/809190), [821964](https://developer.apple.com/forums/thread/821964), [829398](https://developer.apple.com/forums/thread/829398), [820971](https://developer.apple.com/forums/thread/820971) |
| Individual vs organization | Nothing restricts the entitlement to organizations. The docs require only that the request come from the Account Holder, which an individual account has. There's precedent for open-source Family Controls apps on the App Store (Foqos is MIT-licensed, though its seller is a company). | [Capability requests](https://developer.apple.com/help/account/capabilities/capability-requests/), [Foqos README](https://raw.githubusercontent.com/awaseem/foqos/main/README.md) |
| `.individual` vs parental use | `.individual` covers self-control apps, which is FocusGuard's use case. Apple's entitlement terms say individual authorization "is not for parental control use cases," so v1 must **not** market a "Family/parent" mode under `.individual`. The planned $7.99 Family tier needs `.child` authorization through Family Sharing. | [thread 860738](https://developer.apple.com/forums/thread/860738) |
| New "App and Website Usage" capability (iOS 26.4) | `AuthorizationStatus.approvedWithDataAccess` gives non-tokenized usage data, but reports say App Store customers get it **only in the EU**. Adding this capability also changes the consent prompt to all-or-nothing. **Don't use it in v1.** One 2026 report found that referencing these APIs triggered the automated entitlement rejection. | [approvedWithDataAccess](https://developer.apple.com/documentation/familycontrols/authorizationstatus/approvedwithdataaccess), [849296](https://developer.apple.com/forums/thread/849296), [820283](https://developer.apple.com/forums/thread/820283), [844541](https://developer.apple.com/forums/thread/844541), [838802](https://developer.apple.com/forums/thread/838802) |

### Draft entitlement request (ready to paste)

> **App name:** Unswipe (working title; formerly FocusGuard)
> **Bundle IDs:** dev.yasir.focusguard, dev.yasir.focusguard.monitor, dev.yasir.focusguard.shieldconfig, dev.yasir.focusguard.shieldaction, dev.yasir.focusguard.report
> **Authorization type:** `.individual` (self-management only; no parental or child-supervision features)
>
> **Description:** [App] is a free, open-source (MIT) digital-wellbeing app that helps people reduce compulsive short-form video scrolling. The user chooses their own distracting apps and websites with FamilyActivityPicker. The app uses DeviceActivity to watch cumulative time in those selections against a self-chosen budget (e.g., ~25 minutes ≈ 100 short videos). When the budget is reached, ManagedSettings applies a shield for a user-chosen cooldown (e.g., 30 minutes), and DeviceActivity removes it afterward. A ShieldConfiguration extension explains the cooldown and suggests long-form alternatives. A DeviceActivityReport extension shows the user their own usage on-device.
>
> **Data handling:** All Screen Time data stays on the device. The app has no accounts, servers, analytics or third-party SDKs. Tokens are stored only in the app's App Group container. Source code: https://github.com/theyasirahmad/block-social-media
>
> **Why Family Controls is required:** Blocking apps and websites the user chose, and enforcing a time-based cooldown, can only be done through ManagedSettings and DeviceActivity, which require this entitlement.

---

## 2. Capability table for "limit Reels/Shorts, cool down after ~100 reels"

| Capability | iOS verdict | How / why | Source |
|---|---|---|---|
| Shield chosen apps (Instagram, TikTok, YouTube…) | **Possible** | `ManagedSettingsStore().shield.applications = tokens` (tokens from FamilyActivityPicker). Use shields, not `application.blockedApplications`: hiding apps has caused 2.5.1 rejections. | [ShieldSettings](https://developer.apple.com/documentation/managedsettings/shieldsettings), [776058](https://developer.apple.com/forums/thread/776058) |
| Shield app categories (e.g., Social) | **Possible** | `shield.applicationCategories = .specific(categoryTokens)` | [ShieldSettings](https://developer.apple.com/documentation/managedsettings/shieldsettings) |
| Block websites | **Possible (domain only)** | `WebDomain(domain:)` has only `domain` and `token`. **Paths like `youtube.com/shorts` can't be expressed.** `.specific(domains)` was reported not to apply to an already-open Safari tab until Safari restarts (iOS 26); `.all(except:)` behaved more reliably. | [WebDomain](https://developer.apple.com/documentation/managedsettings/webdomain), [805209](https://developer.apple.com/forums/thread/805209) |
| Daily limit / reel budget | **Approximate** | `DeviceActivityEvent(applications:categories:webDomains:threshold:includesPastActivity:)` (iOS 17.4+) fires `eventDidReachThreshold` after cumulative use within the interval. Use `includesPastActivity: false` when restarting a budget mid-day. Events that include an app also implicitly include that app's web domain. | [DeviceActivityEvent init](https://developer.apple.com/documentation/deviceactivity/deviceactivityevent/init(applications:categories:webdomains:threshold:includespastactivity:)) |
| Cooldown of N minutes | **Possible (needs care)** | Minimum monitored interval is **15 min** (`intervalTooShort`), maximum one week. Shield in `eventDidReachThreshold`. To lift it, start a non-repeating activity with `intervalStart = now + cooldown` and `intervalEnd = start + 15 min`. Remove the shield and re-arm a fresh budget in **`intervalDidStart`**, not `intervalDidEnd`, which is unreliable for short or one-shot schedules. | [intervalTooShort](https://developer.apple.com/documentation/deviceactivity/deviceactivitycenter/monitoringerror/intervaltooshort), [783153](https://developer.apple.com/forums/thread/783153), [820956](https://developer.apple.com/forums/thread/820956), [schedule init](https://developer.apple.com/documentation/deviceactivity/deviceactivityschedule/init(intervalstart:intervalend:repeats:warningtime:)) |
| 80% warning | **Possible** | A second event at 80% of the threshold posts a local notification from the monitor extension. | Same as above |
| Custom shield screen | **Possible** | ShieldConfiguration extension: title, subtitle, icon, colors, up to two buttons. ShieldAction extension handles taps (`.close` / `.defer` / `.none`). **No API lets a shield open the host app.** | [838231 (Apple WWDR)](https://developer.apple.com/forums/thread/838231) |
| Show the user their usage | **Possible (sandboxed)** | A DeviceActivityReport extension renders SwiftUI from data the host app never sees. The host app can't read raw per-app minutes outside the EU. | [849296](https://developer.apple.com/forums/thread/849296) |
| Intervene every time an app opens (one sec style) | **Approximate, user-configured** | Apple: no callback fires when another app opens. Shortcuts automations are user-created only and can't be installed programmatically. An App Intent with `.background` + `.foreground(.dynamic)` (iOS 26) avoids the re-open loop. Optional power feature with a setup guide. | [838231 (Apple WWDR)](https://developer.apple.com/forums/thread/838231), [dev.to write-up](https://dev.to/eliguzz/building-an-open-source-one-sec-alternative-breaking-the-shortcuts-infinite-loop-thanks-to-ios-26-ka4) |
| Hide Shorts/Reels on **websites** | **Possible** | Safari Web Extension (Guideline 4.4.2: request only the needed sites). Live precedents: Nope, ScrollGuard. | [Guidelines 4.4.2](https://developer.apple.com/app-store/review/guidelines/), [Nope](https://apps.apple.com/us/app/-/id6768192042), [ScrollGuard](https://apps.apple.com/us/app/scrollguard-block-reels/id6754183872) |
| **Count individual reels** | **Impossible** | No app can observe another app's UI or events. Sandboxing rules out injection or view inspection. | [explainer](https://www.dio.me/en/articles/por-que-nenhum-app-esconde-os-reels-dentro-do-app-oficial-do-instagram-no-ios-53d7811bd1d1), [2.5.1](https://developer.apple.com/app-store/review/guidelines/) |
| **Block only the Reels tab / feed inside the native Instagram app** | **Impossible** | Shields work at app, category or domain level only. Apps that seem to do it actually route users to a filtered **web wrapper** (SocialLite, StopScroll, Nope) and shield the native app. | [SocialLite](https://apps.apple.com/app/id6757661674), [StopScroll](https://apps.apple.com/us/app/-/id6760980801) |
| **Tell YouTube Shorts from long videos in the YouTube app** | **Impossible** | Same reason. Workaround: during cooldown, shield the YouTube app and let users watch long-form on m.youtube.com with Shorts hidden by the Safari extension. Test on a device whether shielding the app token also shields youtube.com. | [DeviceActivityEvent note on implicit web domains](https://developer.apple.com/documentation/deviceactivity/deviceactivityevent/init(applications:categories:webdomains:threshold:includespastactivity:)) |
| Pre-select TikTok/Instagram automatically | **Impossible** | Tokens come only from the user's picker selection. Onboarding must walk the user through picking. | [Family Controls docs](https://developer.apple.com/documentation/familycontrols) |
| Anti-uninstall | **Possible but don't** | `denyAppRemoval` exists. Under `.individual` it's a review and support risk. Leave it out of v1. | [860738](https://developer.apple.com/forums/thread/860738) |

**WWDC 2025 / WWDC 2026 changes:** Apple's iOS 27 child-safety and Screen Time work (Time Allowances, custom categories, a Screen Time redesign) is **consumer and parent-facing**. I found **no new third-party Screen Time API** in Apple's WWDC26 sessions or newsroom posts. A third-party blog claiming a "Screen Time API 3.0" with classes like `LocationActivityMonitor` could not be verified in Apple's documentation, so treat it as unreliable. The one confirmed 2026 developer change is the iOS 26.4 "App and Website Usage" capability (EU-only data access, covered above). Sources: [Apple newsroom, June 2026](https://apple.com/newsroom/2026/06/apple-previews-new-child-safety-features), [9to5Mac iOS 27 parental controls](https://9to5mac.com/2026/09/14/heres-whats-new-with-parental-control-features-in-ios-27-ipados-27-and-macos-27/), [WWDC26 session 206 (device management, no Screen Time API)](https://developer.apple.com/videos/play/wwdc2026/206/), [unverified blog](https://www.appsonair.com/blogs/wwdc-2026-apples-biggest-child-safety-parental-control-updates-explained).

---

## 3. Competitors on iOS

| App | iOS mechanism | Reels/Shorts-specific? | Source |
|---|---|---|---|
| Opal | Screen Time API: block lists, app limits, schedules, "Deep Focus." Paid tiers up to $99.99/yr. | No. Blocks whole apps or sites. | [App Store](https://apps.apple.com/us/app/1497465230) |
| one sec | User-made Shortcuts "App is opened" automation, then a breathing intervention. Developer reports the 6 MB DeviceActivityMonitor limit causes crashes. | No. | [blog](https://one-sec.app/blog/how-one-sec-works/), [823431](https://developer.apple.com/forums/thread/823431) |
| ScreenZen | Screen Time API, with a pause before opening. | No. | [App Store](https://apps.apple.com/us/app/-/id1541027222) |
| Brick / Jomo / Clearspace / Refocus | Screen Time API shields. Brick adds a physical NFC tag. | No. | [Clearspace](https://apps.apple.com/us/app/clearspace-screentime-control/id1572515807) |
| Foqos (open source, MIT) | Family Controls + NFC/QR. Targets: app, DeviceMonitor, ShieldAction, ShieldConfig, Widget. | No. **Closest open-source architectural template.** | [README](https://raw.githubusercontent.com/awaseem/foqos/main/README.md) |
| Nope (free) | Opens IG/YouTube in its own view with Reels/Shorts removed, plus a **Safari extension** on instagram.com/youtube.com. | **Yes, via web** | [App Store](https://apps.apple.com/us/app/-/id6768192042) |
| ScrollGuard | **Safari extension** hides Reels, Stories and Explore. A Shortcuts automation redirects the native app to its filtered web app. | **Yes, via web** | [App Store](https://apps.apple.com/us/app/scrollguard-block-reels/id6754183872), [blog](https://scrollguard-landing-page.pages.dev/blog/how-to-block-instagram-reels-iphone) |
| SocialLite ($9.99/mo) | Shields native apps and redirects to its **browser wrapper** of the web versions. | **Yes, via web** | [App Store](https://apps.apple.com/app/id6757661674) |
| StopScroll | Built-in browser hides Shorts/Reels/TikTok, with a "Day Limit" mode. | **Yes, via web** | [App Store](https://apps.apple.com/us/app/-/id6760980801) |

**Verdict on a Safari Web Extension:** allowed (4.4.2) and worth it. It's the only App Store-safe way to hide just Shorts or Reels while keeping long-form content. Scope it to the four sites and keep the selectors in the community-maintained signatures repo. **A built-in web wrapper (in-app browser for Instagram, etc.) is NOT recommended for v1:** it invites 4.2 ("repackaged website") and 5.2.2 (third-party terms of service, where "authorization must be provided upon request") problems, and it breaks whenever the sites change.

---

## 4. Guidelines and technical rules that apply

| Rule | What it means for FocusGuard | Source |
|---|---|---|
| **2.5.1** Public APIs, intended purpose | Use shields, not `blockedApplications` hiding. In 2026, an **automated 2.5.1 gate** halted builds that used the Screen Time API without the entitlement on every executable. Make sure all five targets are signed with profiles that include `com.apple.developer.family-controls`. | [Guidelines](https://developer.apple.com/app-store/review/guidelines/), [838802](https://developer.apple.com/forums/thread/838802), [844034](https://developer.apple.com/forums/thread/844034) |
| **2.5.4** Background services | No background audio or location tricks to stay alive. Rely on extensions. | [Guidelines](https://developer.apple.com/app-store/review/guidelines/) |
| **2.5.14** Recording user activity | Don't use ReplayKit or screen analysis to "detect reels." (This kills the previous iOS sideload/Vision idea.) | [Guidelines](https://developer.apple.com/app-store/review/guidelines/) |
| **2.3** Accurate metadata | Say "≈ 100 reels (time-based)." Never claim iOS counts reels. Keep Instagram/TikTok/YouTube out of the app name and subtitle (5.2.1 IP). Mentioning them descriptively in the description is the norm. | [Guidelines](https://developer.apple.com/app-store/review/guidelines/) |
| **4.2** Minimum functionality | Fine: the budget/cooldown engine, reports and Safari rules make it more than a wrapper. | [Guidelines](https://developer.apple.com/app-store/review/guidelines/) |
| **4.4.2** Safari extensions | Request only the needed sites, and don't interfere with Safari UI. | [Guidelines](https://developer.apple.com/app-store/review/guidelines/) |
| **4.10** Monetizing OS capabilities | You can't charge for Screen Time API capabilities themselves. Premium must be FocusGuard's own value-add. | [Guidelines](https://developer.apple.com/app-store/review/guidelines/) |
| **5.1.1** Consent | Show a pre-permission screen explaining *why* before `requestAuthorization(for: .individual)`. Never gate paid features on granting data. | [Guidelines](https://developer.apple.com/app-store/review/guidelines/) |
| **5.1.2** Data use | Data stays on-device, so there's nothing to share. (5.1.2(vi) lists HealthKit, HomeKit and others, not Screen Time. The Screen Time data rules come from the entitlement terms, which still means no off-device use.) | [Guidelines](https://developer.apple.com/app-store/review/guidelines/) |
| **5.4** VPN apps | VPN services are limited to **organization** accounts. Another reason to drop the DNS-proxy Network Extension. | [Guidelines](https://developer.apple.com/app-store/review/guidelines/) |
| **Privacy manifest** | Every target that touches UserDefaults needs `PrivacyInfo.xcprivacy` with `NSPrivacyAccessedAPICategoryUserDefaults`: **`CA92.1`** (the app's own defaults) and **`1C8F.1`** (shared App Group defaults; needed by the app and all extensions). Add `35F9.1` only if `systemUptime`/`mach_absolute_time` is used for elapsed time. App Store Connect has rejected uploads missing these reasons since May 1, 2024. | [Required reason API](https://developer.apple.com/documentation/bundleresources/describing-use-of-required-reason-api) |
| **Extension limits** | DeviceActivityMonitor is killed above about **6 MB** of memory. That's still true in 2026, with no Apple fix. Keep it Foundation + ManagedSettings + DeviceActivity only: no SwiftUI, no JSON decoding of big files, no logging frameworks. Store state as tiny App Group UserDefaults keys. Expect `eventDidReachThreshold` to sometimes fire **early or in bursts** on iOS 26. Ignore a threshold that arrives within about 60 s of `startMonitoring`, and record timestamps to verify. | [735454](https://developer.apple.com/forums/thread/735454), [823431](https://developer.apple.com/forums/thread/823431), [862167](https://developer.apple.com/forums/thread/862167), [728277](https://developer.apple.com/forums/thread/728277) |

### Draft App Privacy (nutrition label) answers

Apple: "Data that is processed only on device is not 'collected' and does not need to be disclosed" ([App privacy details](https://developer.apple.com/app-store/app-privacy-details/)).

- **Do you or your third-party partners collect data from this app?** → **No** → label shows **"Data Not Collected."**
- Conditions: no analytics or crash SDKs, no server, no accounts. If crash reporting is added later (e.g., Sentry), declare **Diagnostics → Crash Data / Performance Data, not linked to identity, not used for tracking**.
- **Tracking:** No (no ATT prompt).
- A **privacy policy URL is still required**: https://theyasirahmad.github.io/block-social-media/privacy (needs GitHub Pages enabled).
- Age rating: 4+ (no user-generated content inside the app). The Safari extension only hides elements.

---

## 5. Developer account (individual, no company)

| Item | Answer | Source |
|---|---|---|
| Cost | $99/year in local currency | [Enrollment support](https://developer.apple.com/support/enrollment/) |
| Seller name | "If you're an individual … your **personal legal name** will be listed as the seller on the App Store. Do not enter an alias, nickname, or **company name**." → The seller shows as **Yasir Ahmed** (legal name), which meets his requirement exactly. | [Enrollment support](https://developer.apple.com/support/enrollment/) |
| Verification | Pay with **his own credit card**. Otherwise Apple asks for government photo ID and enrollment is delayed. No D-U-N-S needed (that's for organizations). | [Enrollment support](https://developer.apple.com/support/enrollment/) |
| Contact in listing | Support URL can be the GitHub repo or Pages site. No company domain or email needed. | — |

---

## 6. iOS "sideload" variant: verdict **NO**

- Apps distributed in the EU through alternative marketplaces must still be **notarized** (baseline review) and use the **same iOS sandbox**. You get no accessibility service, no per-app UI access and no extra Screen Time powers. [DMA and apps in the EU](https://developer.apple.com/support/dma-and-apps-in-the-eu/)
- Only EU users can install them (with a 90-day travel grace period). Free apps owe no commission, but the effort buys nothing technically. [Apple newsroom, Aug 2026](https://apple.com/newsroom/2026/08/apple-announces-changes-for-apps-in-the-european-union)
- The planned ReplayKit + Vision reel detector conflicts with 2.5.14 and the notarization guidelines, and it would drain battery.
- **Decision:** one iOS app, App Store only. Delete `ios/sideload` from the roadmap. The power-user path is Android's `full` flavor.

---

## 7. Name

**"FocusGuard" is not safe to use**:
- App Store: [FocusGuard: Screen Time Coach](https://apps.apple.com/app/id6765502784) (a direct competitor: app blocker with AI coaching, live since May), [FocusGuard AI](https://apps.apple.com/us/app/id6754257118), [FocusGuard (287340)](https://apps.apple.com/app/id6760576679), [Focus Guard +](https://apps.apple.com/mx/app/focus-guard/id6768561241), [Focus Guardian](https://apps.apple.com/us/app/focus-guardian/id6477325074).
- Google Play: an app blocker "Focus Shield" under package [`com.codingwizards.focusguard`](https://www.similarweb.com/app/google/com.codingwizards.focusguard).
- Problems: discoverability is near zero, users will confuse it with a paid AI app, and there's trademark and 5.2.1 risk.

**Spot-checked alternatives.** These checks covered the App Store and Play only, **not trademark clearance**. Run a USPTO/WIPO/EUIPO search before committing.

| Name | Found in searches | Fit |
|---|---|---|
| **Unswipe** | Nothing ("Don't Swipe Right" is a different word) | ★ Best fit: verb-like, describes the action, works on both platforms |
| **Thumbrest** | No app found | ★ Calm brand: "give your thumb a rest" |
| **Endfeed** | No app found (only unrelated RSS "Feeds" apps) | Good. Names the outcome |
| **Stillfeed** | No app found | Good, softer tone |
| **Reelrest** | No exact app (ReelStay and ReelKeep are unrelated) | OK, but "reel" collides with fishing and video-editor results |
| ~~Swipecap~~ | **Taken**: Google Play "Swipecap: Reels & Shorts Limit" | ✗ |
| ~~ReelBrake~~ | **Taken**: Android `com.reelbrake` | ✗ |
| ~~Unreel~~ | Crowded (Unreels video editor, UNREEL TV) | ✗ |

Sources: [Unswipe search](https://apps.apple.com/us/app/id905724010), [Swipecap on Play](https://play.google.com/store/apps/details?id=app.swipecap), [ReelBrake](https://chrome-stats.com/d/com.reelbrake), [Unreels](https://apps.apple.com/app/id1595817335).

**Bundle IDs are permanent but invisible to users.** `dev.yasir.focusguard` can stay, but renaming it (e.g., `dev.yasir.unswipe`) **before the first App Store Connect record and Play upload** is cleaner and costs nothing now.

---

## 8. Recommended iOS architecture

- **Deployment target:** iOS 17.4 (needed for `includesPastActivity`). Test on iOS 26 and 27.
- **App Group:** `group.dev.yasir.focusguard`
- **Entitlement on every target:** `com.apple.developer.family-controls = true` plus the App Group.

| Target | Type | Bundle ID | Responsibility |
|---|---|---|---|
| FocusGuard | App (SwiftUI) | `dev.yasir.focusguard` | Onboarding + pre-permission screen, `AuthorizationCenter.requestAuthorization(for: .individual)`, FamilyActivityPicker for "short-form apps", budget/cooldown settings, starts DeviceActivity schedules, hosts the report view |
| Monitor | DeviceActivityMonitor ext. (`com.apple.deviceactivity.monitor-extension`) | `…focusguard.monitor` | `eventDidReachThreshold` (80% notification, 100% shield and schedule cooldown-end), `intervalDidStart` (lift cooldown, re-arm budget, midnight reset). **Stay under 6 MB.** |
| ShieldConfig | ShieldConfiguration ext. (`com.apple.ManagedSettingsUI.shield-configuration-service`) | `…focusguard.shieldconfig` | Cooldown copy ("Cooldown: 23 min left. Long-form is still open in Safari."), brand colors |
| ShieldAction | ShieldAction ext. (`com.apple.ManagedSettings.shield-action-service`) | `…focusguard.shieldaction` | Button handling: "OK" → `.close`; optional "1-minute emergency pass" (rate-limited, logged locally) |
| Report | DeviceActivityReport ext. (`com.apple.deviceactivityui.report-extension`) | `…focusguard.report` | On-device usage charts (today, 7 days) |
| *(v1.1)* SafariExt | Safari Web Extension | `…focusguard.safari` | Hide Shorts/Reels/Explore on m.youtube.com, instagram.com, m.facebook.com, tiktok.com. Selectors live in the shared signatures JSON |
| *(optional)* Widget | WidgetKit | `…focusguard.widget` | Budget remaining / cooldown countdown from App Group |
| ~~NetworkExt~~ | — | — | **Removed:** redundant with ManagedSettings web domains, and 5.4 risk |

**Budget/cooldown state machine (all in App Group UserDefaults, all on-device):**
1. `budget` activity: 00:00–23:59, repeats. Events `warn` (0.8 × budget) and `limit` (budget) on the selected tokens, `includesPastActivity: false` when re-armed.
2. `limit` fires: shield the tokens (store name `cooldown`), save `cooldownEndsAt`, start `cooldownEnd` (start = now + cooldown, end = start + 15 min, non-repeating).
3. `cooldownEnd.intervalDidStart`: clear the shield, then restart `budget` from now to 23:59 with fresh events. Guard: if fewer than 15 min remain in the day, skip the re-arm and let the midnight interval handle it.
4. Ignore any threshold arriving within 60 s of `startMonitoring` (iOS 26 early-fire bug).

**Do not link** `DeviceActivityData` or `approvedWithDataAccess` APIs.

---

## 9. Review-risk list (highest first)

1. **Entitlement delay or portal mismatch.** The single biggest schedule risk. Mitigation: file on enrollment day, list all bundle IDs, open a support case after 10 business days, and develop with the Development entitlement meanwhile.
2. **Automated 2.5.1 "Screen Time API without entitlement" halt.** Mitigation: before upload, run `codesign -d --entitlements :- <each .appex>` on the archive and confirm all five executables carry the key. Don't reference the App and Website Usage APIs.
3. **Metadata accuracy (2.3).** Don't advertise "counts reels" on iOS. Use "time-based reel budget."
4. **Using `blockedApplications` / hiding apps (2.5.1).** Use shields only.
5. **Paywall on core blocking (4.10).** Keep all blocking free (also the project's own principle).
6. **6 MB extension crashes** leading to "app doesn't work" reviews and possible rejection. Keep the extension minimal and test on an old device.
7. **Third-party brand names** in the app name or icon (5.2.1, 2.3.7). Keep them out of the name and subtitle. Generic icons only, no IG/TikTok logos in screenshots.
8. **Safari extension over-broad permissions (4.4.2).** List exactly four hosts.
9. **Parental-control framing under `.individual`.** Don't ship "Family" until `.child` is implemented.
10. **Name collision.** Rename before creating the App Store Connect record.

---

## 10. Timeline: enrollment to release

| Week | Action |
|---|---|
| Day 0 | Enroll as **Individual** ($99, own credit card, legal name). Decide the final name. Register 5 App IDs with Family Controls (Development) + App Group. |
| Day 0–1 | Account Holder submits the Family Controls (Distribution) request (text in §1). Enable GitHub Pages for privacy policy and support. |
| Weeks 1–3 | Build and test on device with Development signing: budget/cooldown engine, shield UI, report, privacy manifests. Create the App Store Connect record (name, subtitle, keywords, screenshots: 6.9" and 6.5" iPhone required, iPad if universal). |
| Approval arrives (1 day – 5 weeks) | Check "Assigned" + distribution support, regenerate profiles, archive, verify entitlements on all 5 executables. |
| +1–3 days | TestFlight internal (no review). External beta needs Beta App Review (usually about a day). |
| +1–2 weeks | Submit v1.0 for App Review. Plan for 1–2 rejection loops (typically 24–48 h each). |
| **Realistic total** | **About 3–6 weeks** from enrollment, depending on the entitlement queue. |
| v1.1 (+2–4 weeks) | Safari Web Extension (Shorts/Reels hiding), widget, optional Shortcuts intervention guide. |
