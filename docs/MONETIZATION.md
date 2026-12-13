# FocusGuard — Monetization Strategy

*Last updated: December 2026 | Status: Pre-revenue. No payment implementation yet.*

---

## Philosophy

FocusGuard is an open source project. The core will always be free. Any premium model must:

1. **Never degrade the free tier** — premium adds features; it does not lock existing ones behind a paywall.
2. **Never conflict with user trust** — no ads, no analytics, no data collection.
3. **Be a one-time decision for the user** — not a monthly reminder that they need help.

---

## Why We'll Eventually Need Revenue

Open source doesn't pay for:
- Apple Developer Account ($99/year mandatory)
- Play Store account ($25 one-time, free after)
- Domain + privacy policy hosting
- Core maintainer time
- Security audits
- Marketing (App Store screenshots, preview video production)

A project without sustainable funding becomes abandoned software. The goal is to create a model that funds maintenance without compromising the mission.

---

## Recommended Model: Freemium + One-Time Lifetime Premium

### Free Tier (Always Free, Open Source)
Everything that solves the core problem:
- App blocking (time-based)
- Domain-level blocking (VPN/DNS proxy)
- Reel counter with cooldown
- PIN protection
- Play Store + sideload variants
- Full Android support
- Basic iOS support (Screen Time API)

### Premium Tier — "FocusGuard Plus" (One-Time Purchase)
Features that require additional infrastructure or development effort:

| Feature | Rationale |
|---------|-----------|
| **Family / Parental Mode** | Multi-device config, remote management via shared PIN — requires backend relay for sync (privacy-preserving, E2E encrypted) |
| **Hard Commit Mode** | Blocks all bypass routes for a configurable period (1–72 hours), including uninstalling the app — requires Device Admin + Device Policy |
| **Custom Blocklist Packs** — curated domain + app packs by category | Community-maintained; premium gets verified, frequently updated packs |
| **Cross-device Sync** | Encrypted sync of your FocusGuard config across Android + iOS — requires optional cloud backend |
| **Detailed Usage Analytics** | Per-app reel count history, weekly trends, longest streak data |
| **Schedule Profiles** | "Work mode," "Evening mode," "Weekend mode" — auto-switching block schedules |
| **Accountability Partner** | Weekly digest emailed to a trusted contact (opt-in, no data leaves device except the digest) |

### Pricing Benchmarks

| Competitor | Price | Notes |
|------------|-------|-------|
| Opal | $99.99/yr | Premium feel; high churn |
| Freedom | $39.99/yr | Power users; medium retention |
| Jomo | $4.99/mo ($60/yr) | High churn |
| Forest | $3.99 one-time | Low ceiling |
| **FocusGuard Plus (recommended)** | **$19.99 one-time** | Sweet spot — affordable, closes the decision loop |

**Research basis:**
- Annual retention in this category: 44.1% (vs monthly 17.4%)
- Lifetime pricing resolves the "subscription for self-control" psychological conflict
- $20–$30 one-time is the most common conversion sweet spot for utility apps
- The user pays once, considers the problem solved, and continues using the app indefinitely

### Why Not Annual Subscription?
"$5/month to help me not use my phone" is a psychologically awkward framing. The user thinks: "If I succeed, I'll stop doom scrolling, and I'll cancel. If I fail, I deserve to pay. Neither feels right."

A one-time lifetime purchase reframes it: "I'm buying a tool. Tools don't have subscriptions. $20 is what a good tool costs."

---

## Revenue Projections (Illustrative)

These are aspirational benchmarks based on comparable open-source-to-premium apps in the productivity category:

| Scenario | Monthly Active Users | Conversion Rate | Revenue/User | Monthly Revenue |
|----------|---------------------|-----------------|--------------|-----------------|
| Year 1 (Android MVP) | 5,000 | 2% | $19.99 lifetime | ~$2,000 MRR equivalent |
| Year 2 (iOS + reel counter) | 25,000 | 3% | $19.99 lifetime | ~$15,000 |
| Year 3 (community growth) | 100,000 | 4% | $19.99 lifetime | ~$80,000 |

*Note: Lifetime models produce lumpier revenue than subscriptions. The above represents cumulative revenue, not recurring.*

---

## Community Funding Model (Supplementary)

Before premium features are built:

1. **GitHub Sponsors** — Enable for the repo. Even $5–$50/month from power users helps.
2. **Open Collective** — Better for community projects; transparent financials.
3. **Ko-fi / Buy Me a Coffee** — Low friction for one-time donations.

Frame: *"If FocusGuard saved you an hour a day, consider buying me a coffee."*

---

## What We Will Never Do

- **No ads** — Advertising is antithetical to a focus app.
- **No selling usage data** — We don't collect it; we can't sell it.
- **No freemium that makes the free tier worse over time** — This destroys trust.
- **No dark patterns** — No "your trial ends in 3 days" guilt prompts.
- **No paywalling the reel counter** — It's the core feature. Free forever.
- **No subscription for the base product** — One-time only.

---

## Implementation Timeline

| Milestone | When |
|-----------|------|
| Enable GitHub Sponsors | After first 100 stars |
| Open Collective setup | After 500 MAU |
| Premium features spec | After iOS launch |
| Payment integration | After 1,000 MAU Android |
| Pricing experiment | A/B test $14.99 vs $19.99 vs $24.99 |

*All prices are USD. Regional pricing (India, Pakistan, Southeast Asia) will be ~40–60% lower.*

---

## Payment Stack (When Ready)

- **RevenueCat** — Cross-platform subscription + one-time purchase management (Play Store + App Store) with no custom backend needed.
- **Stripe** (future) — For web purchases if a landing page with direct payment is added.
- **Privacy-preserving**: RevenueCat stores only anonymous purchase receipts. No PII required.

---

*This document is part of the FocusGuard open source project: [github.com/theyasirahmad/block-social-media](https://github.com/theyasirahmad/block-social-media)*
