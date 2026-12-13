# Reel Detection — How It Works

FocusGuard counts short-form video swipes (reels, shorts, spotlight) across each supported app. When you've seen 100 reels (configurable), the feed and reel sections are paused for a cooldown period—while long-form content remains accessible.

---

## Android — Exact Swipe Counting

Android's `AccessibilityService` fires event callbacks for every UI interaction in every app. FocusGuard listens for the specific events each platform emits on a reel swipe.

### Per-App Detection

#### TikTok (`com.zhiliaoapp.musically`)

**Signal**: `TYPE_WINDOW_STATE_CHANGED` where `className` contains `VideoPlayer`, `AwemeDetailActivity`, or `FeedVideoCard`.

Each new activity/fragment transition within TikTok's video feed = one reel loaded.

**Debounce**: 500ms — TikTok fires duplicate events on some devices.

---

#### Snapchat Spotlight (`com.snapchat.android`)

**Signal**: `TYPE_WINDOW_STATE_CHANGED` where `className` contains `Spotlight` or `StorySnapActivity`.

Snapchat Stories (which you tap through, not swipe) are excluded — only Spotlight (vertical swipe feed) is counted.

---

#### Instagram Reels (`com.instagram.android`)

**Signal**: `TYPE_VIEW_SCROLLED` on a view whose class contains `VerticalViewPager` or whose resource ID contains `clips_viewer`.

Each `fromIndex` → `toIndex` delta in a ViewPager-style pagination = that many reels scrolled. For scroll events where no index is available, one event = one reel.

Feed scrolling (infinite scroll with small deltas) is excluded. The key differentiator is the view class — the Reels viewer uses `VerticalViewPager`, the feed uses a standard `RecyclerView`.

---

#### Facebook Reels (`com.facebook.katana`)

**Signal**: `TYPE_VIEW_SCROLLED` where the view resource ID contains `reel`.

Facebook's Reels player has a distinct view ID that separates it from News Feed scrolling.

---

#### YouTube Shorts (`com.google.android.youtube`)

**Two-phase detection:**
1. **Tab entry**: `TYPE_WINDOW_STATE_CHANGED` where className contains `ShortsActivity` or `ShortsPlayerFragment` → `youtubeInShortsTab = true`, count 1 reel (entering Shorts).
2. **Within Shorts**: every subsequent `TYPE_VIEW_SCROLLED` = one more short.
3. **Tab exit**: entering any other Activity class while `youtubeInShortsTab = true` → `youtubeInShortsTab = false`.

YouTube regular videos (Watch page) are **not counted** and remain accessible during cooldown.

---

### Context Detection

Each app can be in multiple "contexts" at once (DMs, Stories, Feed, Reels). The `detectContext()` function maps `AccessibilityEvent.className` to an `AppContext` enum:

```
UNKNOWN → FEED → REELS → DMS → STORIES → LONGFORM
```

Scroll events only increment the reel counter when `currentContext == REELS`.

---

### Community-Maintained Signatures

App class names change with every major app update. FocusGuard ships a JSON file of known-good signatures:

**`shared/blocked-signatures/app-signatures.json`**

When reel detection breaks after an app update:
1. Enable accessibility logging and open the app
2. Note the new class names from `AccessibilityEvent.className`
3. Open an [App Signature Update issue](../.github/ISSUE_TEMPLATE/app_signature_update.yml)
4. Or submit a PR directly updating `app-signatures.json`

---

## iOS — Time-Based Estimation (App Store)

iOS provides no API to detect individual swipes in third-party apps. FocusGuard uses **time-based estimation**:

| Average reel watch time | Reel estimate formula |
|---|---|
| ~15–20 seconds per reel | 25 minutes in a reel app ≈ 100 reels |

`DeviceActivityEvent` is configured with a threshold of `reelLimitCount × averageReelDurationSeconds`. When the threshold is crossed, `DeviceActivityMonitor` fires and FocusGuard applies shields.

The UI surfaces this as: **"~100 reels estimated"** to be transparent about the approximation.

---

## iOS — Vision-Based Detection (Sideload Only)

The sideload IPA (AltStore) uses `RPSystemBroadcastPickerView` to request screen capture permission, then analyzes frames with the `Vision` framework:

- Detects scroll velocity and direction (fast vertical swipe = likely reel swipe)
- Identifies Reels/Shorts UI chrome (bottom progress bar, fullscreen video aspect ratio)
- Runs entirely on-device — no frames are transmitted

This requires the user to grant screen recording each session and is not permitted on the App Store.

---

## Cooldown: What's Blocked vs Allowed

When the reel limit is hit:

| Content type | Blocked during cooldown? |
|---|---|
| TikTok (whole app) | ✅ Blocked |
| Instagram Reels tab | ✅ Blocked |
| Instagram Feed | ✅ Blocked (doom scrolling is doom scrolling) |
| Instagram DMs | ✅ Blocked (open the app to send a DM after cooldown) |
| Facebook Reels | ✅ Blocked |
| Facebook Feed | ✅ Blocked |
| Snapchat Spotlight | ✅ Blocked |
| YouTube Shorts | ✅ Blocked |
| YouTube regular videos | ❌ Allowed (long-form content) |
| Spotify / music apps | ❌ Allowed |
| Wikipedia / articles | ❌ Allowed |
| Medium / Pocket | ❌ Allowed |
| Messaging apps (WhatsApp, Signal) | ❌ Allowed |

The `allowLongFormDuringCooldown` and `longFormMinDurationSeconds` config settings control the YouTube carve-out.

---

## Cooldown Timer

The dashboard shows a live countdown. After cooldown expires:
- All blocked apps re-enable automatically
- Reel count resets to 0 for the remaining daily window
- A new cooldown starts if the user immediately watches another 100 reels

At midnight, both daily usage and reel counts reset independently.

---

## Configuration

| Setting | Default | Description |
|---|---|---|
| `reelLimitCount` | 100 | Reels before cooldown triggers |
| `cooldownMinutes` | 30 | Duration of feed/reel lockout |
| `allowLongFormDuringCooldown` | true | YouTube regular videos remain accessible |
| `longFormMinDurationSeconds` | 180 | Minimum video length to qualify as long-form (3 min) |
| `poolReelCounting` | true | Count reels across all apps toward one shared limit |

With `poolReelCounting = false`, each app has its own independent 100-reel limit.
