# Competitive Analysis — FocusGuard

*Last updated: December 2026*

---

## Overview

The screen-time / app-blocking category has matured on iOS and remains fragmented on Android. No existing app combines reel counting, cross-platform support, and open source governance.

---

## Competitor Matrix

| App | Platform | Price | Reel Counting | Open Source | Strictness | Key Gap |
|-----|----------|-------|---------------|-------------|------------|---------|
| **Opal** | iOS only | $99.99/yr | ❌ | ❌ | High | iOS only, expensive, no reel count |
| **Freedom** | iOS, Android, Desktop | $39.99/yr | ❌ | ❌ | Medium | No reel count; blocks whole apps |
| **ScreenZen** | iOS, Android | Free (donations) | ❌ | ❌ | Medium | Weak Android; no reel count |
| **Forest** | iOS, Android | $3.99 one-time | ❌ | ❌ | Low | Gamified; no blocking |
| **One Sec** | iOS only | $2.99/mo | ❌ | ❌ | Low | Friction-only; no enforcement |
| **AppBlock** | Android only | Freemium | ❌ | ❌ | Medium | Android only; no reel count |
| **Jomo** | iOS only | $4.99/mo | ❌ | ❌ | Medium | iOS only |
| **Clearspace** | iOS only | $4.99/mo | ❌ | ❌ | Medium | iOS only; awareness only |
| **Brick** | iOS only | $49 hardware | ❌ | ❌ | Very High | Requires physical device; iOS only |
| **Mindful** | Android only | Free | ❌ | ✅ (Flutter) | Medium | No reel count; Flutter (slower) |
| **Digital Wellbeing** | Android built-in | Free | ❌ | ❌ | Low | App-level only; trivial to bypass |
| **Screen Time** | iOS built-in | Free | ❌ | ❌ | Low | App-level only; PIN bypass exists |
| **FocusGuard** | Android ✅ iOS 🔨 | Free (OSS) | ✅ | ✅ | High | — (this project) |

---

## Deep Dives

### Opal (iOS, $99.99/yr)
**Strengths:** Polished UI, Deep Focus mode, session-based blocking, Chrome extension, work/life balance features, strong retention.  
**Weaknesses:** iOS only. No reel counting. $100/year for a self-control tool is psychologically taxing ("a subscription that reminds you of your weakness"). No Android equivalent.  
**Gap FocusGuard fills:** Cross-platform, reel-aware, free and open source.

### Freedom ($39.99/yr)
**Strengths:** Works across iOS, Android, macOS, Windows, Chrome. Session-based blocking. Syncs across devices.  
**Weaknesses:** Network-layer blocking only (VPN/DNS). No reel counting. App-level blocking on mobile. Requires a subscription.  
**Gap FocusGuard fills:** Reel counting; on-device; open source; no recurring cost.

### ScreenZen (Free, donation-supported)
**Strengths:** Friction-based approach (must set an intention before opening blocked apps). Android + iOS. Free.  
**Weaknesses:** No reel counting. Android implementation is weaker. No hardened blocking — user can dismiss friction. Very low enforcement ceiling.  
**Gap FocusGuard fills:** Hard enforcement; reel counting; PIN protection.

### One Sec (iOS, $2.99/mo)
**Strengths:** Psychological friction (1-second delay + prompt to reconsider). App Shortcuts integration. Good UX.  
**Weaknesses:** iOS only. Friction only — not enforcement. No counting. 1 second of delay doesn't stop doom scrolling, it delays it.  
**Gap FocusGuard fills:** Real enforcement with hard cooldown; Android; reel counting.

### Mindful (Android, Free, Open Source — Flutter)
**Strengths:** Genuinely open source. Local VPN approach (similar to FocusGuard's sideload variant). No account required.  
**Weaknesses:** Flutter (smaller ecosystem, harder for native Android contributors). No reel counting. No iOS.  
**Gap FocusGuard fills:** Reel counting; iOS roadmap; Kotlin/native Android codebase; community governance structure.

---

## Pricing Benchmarks

| Model | Example | Notes |
|-------|---------|-------|
| Annual subscription | Opal $99.99/yr, Freedom $39.99/yr | High churn; psychological conflict ("paying for self-control") |
| Monthly subscription | Jomo $4.99/mo, Clearspace $4.99/mo | Very high churn |
| One-time | Forest $3.99, Brick $49 | Strong retention once purchased; limited revenue ceiling |
| Freemium + lifetime | ScreenZen, AppBlock | Lifetime trending; converts users who want to "close the loop" |
| Free / donation | ScreenZen | Sustainable only with strong community |

**Research finding:** Annual subscription retention in this category is ~44.1%, monthly retention drops to ~17%. Users who choose "subscription for self-control" often churn when they feel their usage is under control — the success case kills the business.

**Recommended FocusGuard model:** Free open source core + optional lifetime premium (see `MONETIZATION.md`).

---

## Positioning Gaps

### Gap 1: No app counts individual reels
Every competitor counts time, not scroll events. This is the single biggest differentiator. A user who watches one 30-minute YouTube video and a user who scrolled 300 reels in 30 minutes look identical to every existing app.

### Gap 2: No strong cross-platform open source option
Mindful is open source but Android-only. Everything cross-platform is closed source and paid. FocusGuard can be the first legitimate open source cross-platform screen-time tool.

### Gap 3: No app distinguishes short-form from long-form within the same app
Instagram = Reels (block) + DMs (allow) + Stories (allow) + long-form video (allow). Every existing app treats Instagram as one monolithic entity. FocusGuard's feed/reel detection changes this.

### Gap 4: Price sensitivity in the category
"Social media blocker subscription" creates psychological conflict. The user is paying monthly for something that restricts them. Lifetime pricing ($20–$30 one-time) resolves this — the user pays once to solve a problem, then it's done.

### Gap 5: No community-contributed blocklist model
FocusGuard can adopt a model similar to uBlock Origin's filter lists — community contributors submit new short-form platforms, regional variants, and bypass detection rules.

---

## Competitive Moats FocusGuard Should Build

1. **Reel counter accuracy** — The view ID approach requires maintenance per Instagram/TikTok build. We build the community infra to update these quickly (like adblock rules).
2. **Community governance** — Open source with an active community is harder to replicate than a closed-source app with a head start.
3. **Trust through transparency** — Our biggest moat against commercial competitors is "you can read every line of code." Especially important for parental controls.
4. **Cross-platform parity** — The first good open source iOS + Android solution with feature parity will own the category for years.

---

*This document is part of the FocusGuard open source project.*
