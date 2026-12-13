# FocusGuard Marketing Strategy

> This is a living document. It covers positioning, messaging, target personas, channel strategy, and launch approach. It assumes FocusGuard launches as a free open source app with an optional one-time premium upgrade.

---

## 1. Positioning

### The One-Line Pitch

**"FocusGuard counts your reels — not just your minutes."**

### Why This Positioning Works

Every competing app (Opal, Freedom, ScreenZen, Forest) uses time as the unit of measurement. This is intuitive but wrong. The harm from doom scrolling comes from the reel loop itself — the variable reward from each swipe — not from minutes elapsed. You can sit with an app open and read long-form content for an hour. You can destroy your dopamine baseline in 25 minutes of fast scrolling.

FocusGuard is the first app that counts the scroll, not the clock. This is a defensible positioning gap that is also genuinely true.

### Positioning Statement

For people who want to break the doom scroll habit, FocusGuard is a phone control app that counts the individual reels they watch and enforces cooldowns when they've had enough — unlike time-limit apps, which are gamed by screen-time tricks and punish productive phone use alongside mindless scrolling.

---

## 2. Target Personas

### Primary: The Aware Doom Scroller (25–34)

**Who they are:** They know they spend too much time on TikTok and Instagram. They've probably tried Screen Time, maybe even Opal. Screen Time was easily bypassed. Opal felt expensive for what it was. They feel genuine distress about the habit but haven't found something that stuck.

**What they're searching for:** "how to stop doom scrolling", "best app to block instagram", "tiktok addiction", "phone screen time limit that actually works"

**What they respond to:** Honesty about why willpower isn't the issue. Proof that the app is harder to bypass than Screen Time. The reel counter being a genuinely new idea they haven't seen before.

**Where they are:** Reddit (r/nosurf, r/digitalminimalism, r/productivity), YouTube, Twitter/X, word of mouth.

### Secondary: The Productivity-Oriented Professional (28–42)

**Who they are:** They've read Cal Newport, maybe tried deep work. They see phone distraction as a productivity problem as much as a health problem. They're more likely to pay for a solution.

**What they're searching for:** "deep work tools", "distraction blocker productivity", "best app blocker for phone"

**What they respond to:** Technical credibility (open source, no cloud, no account), comparison to desktop tools like Freedom, the idea of scheduled blocking.

**Where they are:** Hacker News, newsletters (Ali Abdaal, Cal Newport), LinkedIn, Twitter/X.

### Tertiary: Concerned Parents (35–50)

**Who they are:** Watching their teenagers spend hours on TikTok. Looking for tools that work on their child's phone or through family controls.

**What they respond to:** Family mode, the science of variable reward and teen brain development, the fact that it works system-level rather than relying on the teen's cooperation.

**Where they are:** Facebook groups, parenting subreddits, Apple App Store search.

---

## 3. Core Messaging

### Headline Options

1. **"Count reels, not minutes."** — Clearest differentiation from time-limit apps.
2. **"You didn't choose doom scrolling. You can choose to stop."** — Addresses self-blame, non-judgmental.
3. **"The scroll counter your phone doesn't have."** — Positions as filling a gap in native tools.
4. **"Every 100 reels: take a break."** — Makes the product concrete immediately.

### Message Pillars

**Pillar 1: Different unit of measurement**
Time limits punish everything equally. Reel limits target the actual problem: the loop. FocusGuard lets you watch a 2-hour YouTube documentary and blocks you after 100 TikToks. Same app, opposite purpose, different treatment.

**Pillar 2: Actually hard to bypass**
Screen Time has a passcode your future self will disable. FocusGuard's PIN is SHA-256 hashed and optionally enforced by a Device Admin lock (Android sideload). The overlay cannot be dismissed without the PIN. We document the known bypass methods honestly — but we close them one by one.

**Pillar 3: Open source = no dark patterns**
You can read the entire codebase. It doesn't collect data. There's no server. It doesn't serve you ads for a premium subscription every time you open it. The community can audit and improve it.

**Pillar 4: Free, with optional premium later**
The core product — reel counter, PIN, app blocking — is and will stay free. Premium is for people who want harder-commitment modes, family controls, or multi-device sync. This is not gated, nagging, or degrading.

### Tone of Voice

- Direct, not preachy. Never lecture the user about their phone use.
- Honest about limitations (especially iOS constraints).
- Technical without being inaccessible. Users who care about privacy appreciate specifics.
- Slightly wry. "Every 100 reels: take a break." not "Reclaim your life from dopamine addiction."

---

## 4. Channel Strategy

### Phase 1: Organic Community (0–1,000 stars)

**Goal:** Seed Reddit, Hacker News, and ProductHunt. Find the first 1,000 users who will give honest feedback.

**Channels:**

*Reddit* — r/nosurf, r/digitalminimalism, r/productivity, r/androidapps, r/iosapps, r/opensourcesoftware. Post launch thread with screenshots showing the reel counter. Be upfront that it's open source and free. These communities respect technical honesty and distrust marketing language.

*Hacker News* — "Show HN: FocusGuard – counts reels instead of minutes, Android + iOS, open source." The technical differentiation (AccessibilityService reel detection, DNS-level blocking on Android) plays well here.

*ProductHunt* — Launch with maker commentary explaining the reel counter idea vs. time limits. Aim for top-5 of the day. Gather early reviews.

*GitHub* — The repo itself is a marketing channel. Clear README, working CI badges, good issue templates, responsive to PRs. Stars from the developer community lead to blog posts and word of mouth.

**What to avoid in Phase 1:** Paid ads, influencer partnerships, cold email. These cost money and require more polish than a v0.1 product has.

### Phase 2: Content (1,000–5,000 stars / users)

**Goal:** Establish owned content that ranks for search terms around doom scrolling and phone addiction.

**Blog / GitHub Pages:**
- "Why we count reels, not minutes" — explains the product philosophy, links to the doom scrolling research
- "How Instagram's algorithm keeps you scrolling (and how to fight it)" — educational, SEO value, links to FocusGuard
- "FocusGuard vs Opal vs Screen Time: an honest comparison" — the competitor gap analysis made public-facing
- "How the reel counter works (technical deep dive)" — developer audience, Hacker News bait

**YouTube / TikTok (ironic but effective):**
- 60-second demo showing reel counter hitting 100, cooldown activating
- "I tried to bypass every phone app blocker" — test of Screen Time vs Opal vs FocusGuard

**Creator outreach:**
- Cal Newport (Deep Work) — aligns with his philosophy exactly
- Ali Abdaal — large productivity audience, covers apps frequently
- Matt D'Avella — minimalism/intentional living aesthetic matches the product
- CGP Grey — has covered phone distraction, technically-minded audience

Do not pay for endorsements initially. Send a cold message with the GitHub link, explain it's open source and free. Some will cover it without payment if the product is genuinely interesting.

### Phase 3: Paid + Community (5,000+ users)

**Goal:** Sustain growth, build community channels, consider first revenue.

**GitHub Sponsors:** Enable after 100 stars. No subscription pressure — just a "if this helped you" link.

**Discord:** Open after the app reaches a stable state with active contributors. Too early before that — a ghost Discord damages credibility more than it helps.

**Reddit Ads:** Targeted to r/nosurf, r/productivity, r/digitalminimalism. The organic posts will tell you which headlines and screenshots convert — run paid versions of those.

**Apple Search Ads + Google UAC:** Only after iOS and Play Store listings are live. App Store keywords to target: "screen time limit", "social media blocker", "doom scrolling", "app blocker". Google Play: same set.

---

## 5. App Store Optimization (ASO)

### iOS Keywords (Primary)
screen time, app blocker, social media limit, doom scrolling, focus timer, digital wellbeing, instagram blocker, tiktok limit

### iOS Keywords (Secondary)
phone addiction, mindful screen, reel counter, focus mode, distraction blocker, parental controls, family screen time

### Android Keywords
app usage limit, social media blocker, focus guard, screen time limit, block apps, digital detox, phone addiction app, instagram timer

### Screenshots Priority (iOS)
1. Dashboard showing reel counter at 87/100 with progress ring
2. Cooldown screen: "Break time — 100 reels reached. 23 minutes remaining."
3. App picker showing blocked apps
4. Settings screen (clean, minimal)
5. What you can still do during cooldown (messaging, maps, music)

### Screenshots Priority (Android)
1. Reel counter overlay appearing on Instagram
2. Block overlay with PIN entry screen
3. Dashboard with daily usage graph
4. Settings — reel limit, time limit, cooldown duration

---

## 6. Launch Checklist

**Before launch:**
- [ ] App works reliably on 3+ Android devices (sideload) and 2+ Android devices (Play Store)
- [ ] iOS TestFlight build available for 10+ external testers
- [ ] README has clear screenshots and install instructions
- [ ] Privacy policy live at a URL (required for both stores)
- [ ] Store listing copy written and reviewed

**Launch day:**
- [ ] ProductHunt post live (coordinate submission for 12:01 AM Pacific)
- [ ] Reddit posts in r/nosurf, r/androidapps, r/iosapps
- [ ] Hacker News Show HN thread
- [ ] Tweet / X thread with screenshots + GitHub link
- [ ] Response plan for feedback in first 48 hours

**Week 1 post-launch:**
- [ ] Respond to every GitHub issue within 24 hours
- [ ] Fix any critical bugs in hotfix release
- [ ] Screenshot and share positive reviews / comments
- [ ] Note all feature requests for ROADMAP update

---

## 7. Metrics to Track

**Community health:**
- GitHub stars (momentum indicator)
- Open issues / response time (contributor experience)
- Pull request velocity (is the community engaging?)

**App health:**
- Crash-free rate (Android: Firebase, iOS: Xcode Organizer — but only after opting in to crash reporting, which is optional)
- Retention at day 7 and day 30 (most critical metric for a habit-change app)
- Reel limit hit rate (are users actually hitting the limit? If <20% are, the defaults are wrong)

**Store:**
- Play Store rating and review sentiment
- App Store rating and review sentiment
- Keyword rankings for target terms

**Community channels:**
- Reddit upvotes / comments on FocusGuard posts
- Organic mentions on Twitter/X

---

## 8. What We're Not Doing

- **Email list (at launch):** Adds complexity without value at this stage. Add after 500+ users who opt in.
- **Influencer paid placements:** The product is free and open source; any paid review without clear disclosure undermines trust with the exact audience that cares most.
- **Press releases:** Tech journalists do not cover free apps. Focus on community channels and developer audiences who write voluntarily.
- **A/B testing paywalls:** The monetization philosophy is to earn trust first. Paywalls, upgrade prompts, and feature removal all damage that.
