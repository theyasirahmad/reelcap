# Store Listing Copy

Ready-to-paste text for Google Play and the App Store. The app is named **Reelcap** (chosen 14 Dec 2026; no existing app by that name on either store). The closest neighbour is *Swipecap: Reels & Shorts Limit* on Google Play, so the copy leans on what Swipecap lacks: the cooldown, long-form staying open, and open source.

**Rules this copy follows (from the compliance research):**
- No medical or mental-health claims ("addiction treatment", "ADHD", "anxiety"). Otherwise Google classifies the app as Health and Apple scrutinises it as medical.
- No third-party brand names in the app name, subtitle, short description or keywords. They appear only in the long description, to say which apps are supported.
- The iPhone copy says **time-based reel budget**, never "counts reels" (App Store Guideline 2.3, accuracy).
- No "family" or "parental control" wording on iOS (`.individual` authorization is for self-management only).
- No in-app purchases in v1. On Play, monetising would publish the developer's home address.

---

## Google Play

**App name** (max 30): `Reelcap: Reel & Shorts Limit`

**Short description** (max 80):
`Set a daily reel limit. Hit it, and feeds cool down. Long videos stay open.` (76)

**Full description** (max 4,000):

```
Short videos are designed to keep you swiping. Reelcap puts a number on it.

Pick how many reels and shorts you want to watch in a day. Reelcap counts each one as you swipe. When you reach your limit, a cooldown starts: reels and feeds close for the time you chose, but long-form videos, messages and the rest of your phone still work.

HOW IT WORKS
• Reel limit: choose your number (default 100 a day). A live counter shows where you are.
• Cooldown: when you hit the limit, reels and feeds pause for 5 to 120 minutes (default 30).
• Long-form stays open: full YouTube videos still play during a cooldown. Only Shorts close.
• Daily time limit: one shared time budget across the apps you pick.
• Early warning: a heads-up at 80% so the cooldown never surprises you.
• Commitment lock: during a cooldown you can make your limits stricter, but not looser.

SUPPORTED
Reels and feeds in Instagram, Facebook, TikTok, YouTube Shorts and Snapchat Spotlight. Detection rules are open source and updated by the community when apps change.

PRIVATE BY DESIGN
• No account, no ads, no analytics, no tracking
• Everything stays on your phone. Nothing is uploaded, ever
• Free and open source (MIT). Read every line on GitHub

ACCESSIBILITY SERVICE
Reelcap uses Android's Accessibility Service to recognize when a reel or feed screen is open in the apps you choose, to count reels, and to close those screens during a cooldown. It does not read your messages, passwords or anything you type, and nothing leaves your device. You can turn it off any time.

Built by Yasir Ahmed, an independent software engineer. Bug reports and contributions are welcome on GitHub.
```

**Category:** Productivity
**Tags:** Digital wellbeing, Productivity, Focus
**Contact email:** a dedicated personal developer address (not a company domain). It is shown publicly.
**Website:** https://theyasirahmad.github.io/reelcap/
**Privacy policy:** https://theyasirahmad.github.io/reelcap/privacy/

---

## App Store

**Name** (max 30): `Reelcap` (add `: Reel Budget` if the bare name is taken, 14 characters)

**Subtitle** (max 30): `Daily reel budget & cooldown` (28)

**Promotional text** (max 170, editable without review):
`Set a daily short-video budget. When it runs out, your short-video apps pause for a cooldown. No account, no ads, nothing leaves your iPhone.` (141)

**Description** (max 4,000):

```
Short videos are designed to keep you swiping. Reelcap gives you a daily budget for them.

Choose the apps that pull you into endless short videos. Set your budget in reels: Reelcap turns it into time, at about 15 seconds per reel, so 100 reels is about 25 minutes. When your budget runs out, those apps pause for a cooldown you choose. When the cooldown ends, they open again.

HOW IT WORKS
• Reel budget: pick your number (default 100 a day), turned into a time budget.
• Cooldown: the apps you chose pause for 5 to 120 minutes (default 30).
• Early warning: a notification at 80% of your budget.
• Daily limit: an overall time cap for the apps you chose.
• Today's usage: see how much of your budget you have used.
• Commitment lock: during a cooldown you can make your limits stricter, but not looser.

GOOD TO KNOW
iPhone's Screen Time system pauses whole apps, not single tabs inside them. Reelcap can't tell a short video from a long one inside the same app. Choose the apps where you mostly scroll short videos. Long-form viewing in other apps, or in Safari, is not affected.

PRIVATE BY DESIGN
• Uses Apple's Screen Time framework. Apple only gives Reelcap anonymous tokens for the apps you pick
• No account, no ads, no analytics, no tracking
• Free and open source (MIT) on GitHub

Built by Yasir Ahmed, an independent software engineer.
```

**Keywords** (max 100, comma-separated, no spaces, no brand names, don't repeat words already in the name or subtitle):
`doomscrolling,scroll,shorts,screen,time,limit,focus,detox,blocker,habit,swipe,feed,break,digital` (96)

**Category:** Productivity (secondary: Lifestyle)
**Age rating:** 4+
**Support URL:** https://theyasirahmad.github.io/reelcap/support/
**Marketing URL:** https://theyasirahmad.github.io/reelcap/
**Privacy policy URL:** https://theyasirahmad.github.io/reelcap/privacy/
**Copyright:** `2026 Yasir Ahmed`

**App Review notes** (paste into "Notes" so the reviewer can test):
```
Reelcap uses Family Controls with .individual authorization to help the user manage their own use of short-video apps. To test: 1) complete onboarding and allow Screen Time access, 2) pick any app in the picker, 3) in Settings set the reel limit to 10 (about 2.5 minutes) and cooldown to 5 minutes, 4) use the chosen app for about 3 minutes and it will show a shield with the remaining cooldown. All data stays on the device; there is no account or server.
```

---

## Screenshots

**Play:** 2–8 phone screenshots, 1080×1920 (portrait), plus a 1024×500 feature graphic.
**App Store:** 6.9" (1320×2868) set required; the 6.5" set is optional when 6.9" is provided. No iPad set if the app is iPhone-only.

Shot list (same order on both stores):
1. Dashboard: reel counter at 63/100, with the caption "Know your number."
2. Cooldown screen: "Cooldown, 24 min left", caption "Hit your limit. Take a breath."
3. Settings: reel limit and cooldown sliders, caption "Your limits, your rules."
4. (Android) YouTube long-form playing during a cooldown, caption "Long videos stay open."
   (iOS) Usage report, caption "See where your time goes."
5. Privacy: "No account. No ads. Nothing leaves your phone."

Do not show Instagram, TikTok or YouTube logos or screenshots of their UI (App Store Guideline 5.2.1; Play impersonation policy). Use generic phone frames with blurred or illustrated content.

---

## Closed-test tester recruitment (Google Play, 12+ testers × 14 days)

Post this in your network, on r/nosurf or r/digitalminimalism (check each subreddit's self-promotion rules first), and in the GitHub README:

```
I'm building a free, open-source Android app that limits Reels/Shorts: you pick a daily reel count, and when you hit it, feeds cool down for a while (long YouTube videos still work). No account, no ads, nothing leaves your phone.

Google requires 12 testers for 14 days before I can publish it. If you'd use it, reply or join here: [Google Group link]. You'll get a Play Store link to install the test version. Please keep it installed for 2 weeks and tell me what breaks.
```

Keep a short log of feedback and the fixes made during the test. Google asks about it in the production-access application.
