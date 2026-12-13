# Privacy Policy — FocusGuard

**Effective:** 14 December 2026 · Applies to FocusGuard for Android and iOS
**Published version:** https://theyasirahmad.github.io/block-social-media/privacy/ (this file and that page must stay identical in meaning; edit both together)

## The short version

FocusGuard has no account, no analytics, no advertising and no server. Everything it records about your phone use is stored on your device and is never sent to the developer or to anyone else.

## Who we are

FocusGuard is a free, open-source app built and maintained by Yasir Ahmed, an independent software engineer. Source code: https://github.com/theyasirahmad/block-social-media

## What FocusGuard stores on your device

- How long you used each app you chose to limit, per day
- How many short videos (reels) you scrolled, per app, per day
- Your settings: limits, cooldown length, the apps you selected, and a hashed version of your PIN if you set one
- Whether a cooldown is running and when it ends

This data stays in the app's private storage on your phone. Uninstalling the app deletes all of it.

## What FocusGuard never collects

Your name, email, phone number, contacts, location, photos, messages, passwords, the text or images on your screen, what you watch, your browsing history, and advertising identifiers. FocusGuard contains no analytics, crash-reporting or advertising code.

## Permissions and why they are needed

### Android

| Permission | What it is used for |
|---|---|
| Usage access | To see which app is open and for how long, so the daily limit can be enforced. |
| Accessibility service | To recognize when a reel or feed screen is showing in the apps you selected, count each new reel, and take you back out during a cooldown. It looks only at the names of on-screen layout elements (for example, the type of video player). It does not read text you type or see, take screenshots, or record anything. It is active only in the apps on your FocusGuard list. |
| Display over other apps | To show the limit and cooldown screens on top of a blocked app. |
| Notifications | To warn you before a limit is reached and tell you when a cooldown starts and ends. |
| Run at startup | To restart protection after your phone reboots. |
| VPN (only if you turn on website blocking) | Creates a filter on your phone that refuses to look up the websites of the apps you blocked. Lookups for every other website are passed to a public DNS resolver, the same kind your phone normally uses. FocusGuard does not keep a record of the websites you visit, and none of your traffic goes to the developer. |
| Device admin (GitHub/F-Droid build only) | Makes FocusGuard harder to uninstall in a weak moment. It does not lock, wipe or control your device. |

### iPhone

FocusGuard uses Apple's Screen Time frameworks (Family Controls, Managed Settings and Device Activity). You choose the apps in Apple's own picker. Apple gives FocusGuard only anonymous tokens for those apps, not their names or your activity, and all limits are enforced by iOS on your device. Usage charts are drawn by an Apple-sandboxed extension that cannot send data off your phone.

## Sharing

FocusGuard does not sell, rent or share any data, because it has none outside your device. If you report a bug on GitHub, only what you choose to write in the report is shared, and it's public.

## Children

FocusGuard is meant for teenagers and adults managing their own screen time. It is not directed at children under 13 and does not knowingly collect information from anyone.

## Your choices

You can turn off any permission in your phone's settings at any time, and clear FocusGuard's data from your phone's app settings or by uninstalling it. Because the developer holds no data about you, there is nothing to request, export or delete on our side.

## Changes

If this policy changes, the new version is posted with a new effective date. The full history is public in this repository.

## Contact

Open an issue at https://github.com/theyasirahmad/block-social-media/issues, or report something sensitive privately through a GitHub security advisory: https://github.com/theyasirahmad/block-social-media/security/advisories/new
