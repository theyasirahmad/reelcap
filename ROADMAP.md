# Roadmap

Reelcap's aim: help people watch what they choose, not what the feed chooses. Blocking and limits stay free forever.

## v1.0: first store release (in progress)

**Built** (compiles, unit-tested in CI):
- [x] Android: one project with `play` and `full` flavors; accessibility-only enforcement in `play`
- [x] Android: reel counting, 80% warning, cooldown that closes reel and feed screens, long-form YouTube allowed, daily time limit, commitment lock
- [x] Android `full`: on-device DNS filter, optional Device Admin, fallback monitor
- [x] iOS: app + Monitor, ShieldConfiguration, ShieldAction and Report extensions
- [x] iOS: time-based reel budget, cooldown shield, daily limit, commitment lock, usage report
- [x] Privacy policy and support site, store listing copy, compliance research for both stores

**Left before submission:**
- [ ] Capture real reel-screen signatures on devices (`app-signatures.json` holds unverified seed values)
- [ ] Real-device testing: Android (Samsung, Pixel, Xiaomi/Oppo) and iPhone (including an older model)
- [ ] App icon, Play feature graphic, screenshots
- [ ] Accessibility declaration video (Play)
- [ ] Family Controls distribution entitlement (Apple)
- [ ] 14-day closed test with ≥12 testers (Play)

The full sequence is in [docs/LAUNCH_PLAN.md](docs/LAUNCH_PLAN.md).

## v1.1: closing the gaps

- [ ] **iOS Safari Web Extension** that hides Shorts, Reels and Explore on the mobile websites, so long-form stays usable in Safari during a cooldown
- [ ] **Android browser detection**: recognise the same social sites in Chrome, Firefox, Samsung Internet and others through the accessibility service, so the browser isn't a loophole in the Play build
- [ ] **Long-form by length**: use the video duration (where the screen exposes it) in addition to the screen type
- [ ] Home-screen widgets: today's count and cooldown countdown
- [ ] 7-day history on both platforms
- [ ] Translations: Urdu, Hindi, Spanish, Portuguese, Indonesian

## v1.2 and later

- [ ] Signature updates without an app update (a static JSON fetched from GitHub; opt-in, disclosed in the privacy policy, `full` build first)
- [ ] F-Droid listing for the `full` build
- [ ] Optional premium for features of our own (streaks, deeper insights, themes). Never for blocking itself (App Store Guideline 4.10). Note: a paid tier on Google Play publishes the developer's address, so set up a merchant identity first.
- [ ] Supervised mode for parents. This needs iOS `.child` authorization through Family Sharing and its own design. It is **not** possible under the current `.individual` authorization.

## Decided against

| Idea | Why not |
|---|---|
| iOS sideload/AltStore variant | No extra capabilities over the App Store build; EU-only reach. See APP_STORE_COMPLIANCE.md §6. |
| iOS Network Extension (DNS proxy) | ManagedSettings already blocks domains; Apple restricts VPN apps to organisation accounts. |
| VPN website blocking in the Play build | Play's VPN policy requires encrypted tunnels and VPN-core apps; the filter stays in `full`. |
| Screen recording + Vision to count reels on iOS | Battery cost, per-session consent and App Review risk. |
| Accounts or cloud sync in v1 | Would end "no data collected" on both stores; not needed for the core product. |
