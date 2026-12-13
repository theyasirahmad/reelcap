# FocusGuard — Product Background

> *"You are not weak for doom scrolling. You are human. The apps are designed by the world's best behavioural engineers to exploit that."*

---

## The Problem

### 1. The Attention Economy Is Winning

Social media feeds are not accidents. They are deliberate systems of compulsion, built on decades of research into operant conditioning, variable-reward schedules, and social approval signals.

Key statistics (2024–2026):
- **51% of Gen Z** and **46% of Millennials** regularly doom scroll — described as passively consuming negative or numbing content online without intent (Morning Consult, 2024).
- U.S. adults check their phones **~205 times per day** — averaging roughly one phone unlock every 5 waking minutes (Reviews.org, 2024).
- U.S. adults spend over **5 hours 16 minutes** per day on their phones.
- **38% of adults** say viewing content on their phone before bed makes their sleep worse. Among 18–24 year olds, that figure is 46% (American Academy of Sleep Medicine, 2026).
- **70% of Americans** report feeling anxious about current events — correlated with excessive social media consumption (APA, 2024).
- TikTok alone averages **2 hours per day** for teen users (Common Sense Media).

### 2. The Short-Form Loop Is Different

Long-form content (a YouTube essay, a documentary, an article) requires choice. You pick something, commit, and experience a beginning and an end.

Short-form video (Reels, TikTok, Shorts, Spotlight) requires nothing. The next video loads automatically. The swipe gesture — one thumb, 100ms — is frictionless by design. The algorithm learns your preferences faster than you can articulate them. You never choose what to watch; you only choose when to stop.

The result: users enter a dissociated state researchers call **"passive scroll mode"** — analogous to the slot-machine effect studied in gambling. Each swipe is a micro-decision with a micro-reward: sometimes the next video is funny, sometimes boring, but the anticipation keeps the loop running.

### 3. Existing Tools Fail

Built-in tools like Android's Digital Wellbeing and Apple's Screen Time have a critical design flaw: **they block the whole app**. You cannot watch a friend's birthday video on Instagram if you've hit your Reels limit. The nuance — block addictive scrolling, allow intentional use — is absent.

Third-party apps like Freedom, Opal, and ScreenZen improve on this, but:
- None count individual reels — only cumulative time.
- None distinguish between a 1-hour YouTube video (intentional) and 1 hour of Shorts (passive scroll).
- Most are iOS-only, Android-only, or paywalled.
- None are open source with community-contributed block lists.

---

## The Solution: Scroll-Aware Blocking

FocusGuard introduces **reel counting** as a first-class metric.

Instead of "you've used Instagram for 30 minutes," FocusGuard says "you've scrolled 100 reels — take a break."

This matters because:
- A user who watches a 20-minute video has made one intentional choice.
- A user who scrolled 100 reels in 20 minutes made 100 micro-choices, mostly without intent.
- The reel count is a better proxy for dopamine-loop engagement than time.

### What FocusGuard Blocks
- Short-form video feeds: Instagram Reels, TikTok, YouTube Shorts, Facebook Reels, Snapchat Spotlight
- Infinite scroll feeds: Instagram Home, Facebook News Feed, Twitter/X feed

### What FocusGuard Allows (Cooldown Mode)
- Direct Messages and Stories (social coordination, not passive consumption)
- YouTube long-form videos (intentional content)
- Search within apps (intentional navigation)
- Notifications and profile views

### The Cooldown
When the reel count limit is reached (default: 100 reels), FocusGuard activates a cooldown timer (default: 30 minutes). During cooldown:
- Feed and reel content is blocked
- An overlay informs the user of the cooldown duration
- The user can configure a PIN to prevent bypassing
- After cooldown, the counter resets

---

## Who Is FocusGuard For?

**Primary personas:**

**The Aware Scroller** — Knows they spend too much time on Reels, has tried Screen Time, keeps disabling it. Needs something harder to bypass.

**The Parent** — Wants their teenager to be able to DM friends and watch YouTube tutorials but not spend 3 hours in TikTok's feed.

**The Knowledge Worker** — Uses their phone for work messages but loses hours to Instagram. Wants long-form content allowed, not all social media.

**The Recovery-Focused User** — Trying to reduce dopamine seeking from social media as part of a broader lifestyle change. Needs something that makes the right choice easier than the wrong one.

---

## Why Open Source?

Trust is essential for a tool that monitors app usage. Users should be able to verify:
- No data is sent off-device
- No analytics or advertising frameworks are embedded
- Blocking logic is exactly what it claims to be

Open source also enables:
- Community-contributed block lists (new platforms, regional variants)
- Translations
- Platform-specific improvements (e.g. view ID detection for new Instagram builds)
- Academic researchers to build on FocusGuard's reel-detection approach

---

## The Science of Doom Scrolling

**Variable Reward Schedules** (Skinner, 1950s): The most addictive reinforcement pattern is variable ratio — rewards come unpredictably. Slot machines use this. So does the social media feed. The next post might be funny, moving, or interesting — you don't know, so you keep scrolling.

**Social Validation Loops** (Likes, shares, comments): Social approval activates dopamine pathways. Seeing engagement on your content — or seeing content that triggers "I should share this" — keeps the loop active.

**Infinite Scroll** (Aza Raskin, 2006): Originally designed to improve UX, it eliminates the natural stopping point (the bottom of a page). The designer who invented it has since called it one of his biggest regrets and advocates for digital wellness tools.

**The Regret-But-Continue Pattern**: Studies show users report feeling worse after doom scrolling sessions than before but continue anyway — a hallmark of compulsive behaviour, not preference.

FocusGuard does not shame users. It creates friction at the right moment: before the next reel loads, not after an hour has passed.

---

## Technical Philosophy

- **On-device only**: All detection, logging, and enforcement happens locally.
- **No account required**: No login, no cloud sync in the open source build.
- **PIN-hard enforcement**: The goal is to be harder to disable than to endure.
- **Minimal permissions**: We request only what we need, with clear explanations of why.
- **Transparent codebase**: Every permission, every network call (there are none), every data storage decision is auditable.

---

## Project History

FocusGuard was started in December 2026 by Yasir Ahmed as a personal tool, then open sourced immediately. The initial Android version shipped with:
- VPN-based domain blocking
- UsageStats-based app time limits
- Full-screen PIN-locked overlay
- Play Store and sideload variants

The reel counter and iOS version are in active development. Community contributions are welcome from day one.

---

*This document is part of the FocusGuard open source project: [github.com/theyasirahmad/block-social-media](https://github.com/theyasirahmad/block-social-media)*
