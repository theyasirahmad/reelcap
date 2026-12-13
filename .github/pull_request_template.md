## Summary

<!-- One paragraph: what this PR does and why -->

## Type of change

- [ ] Bug fix (non-breaking change that fixes an issue)
- [ ] New feature (non-breaking change that adds functionality)
- [ ] Breaking change (fix or feature that would cause existing functionality to not work as expected)
- [ ] Documentation update
- [ ] Reel detection update (view IDs, class names, app version compatibility)

## Platform

- [ ] Android (Play Store variant)
- [ ] Android (Sideload variant — AccessibilityService / Device Admin)
- [ ] iOS
- [ ] Both
- [ ] Not platform-specific (docs, CI, governance)

## Testing

<!-- Describe how you tested this change -->

**Device / OS tested on:**
- Device: 
- OS version: 
- App version tested in target app (e.g. Instagram build number):

**Test scenarios:**
- [ ] Reel count increments correctly
- [ ] Cooldown activates at the limit
- [ ] Cooldown ends correctly
- [ ] PIN bypass works
- [ ] App survives reboot (BootReceiver)
- [ ] VPN/blocking enforced after cooldown starts
- [ ] No crash on Android 8.0 (API 26)

## Reel Detection Changes (if applicable)

If this PR updates view IDs, class names, or detection logic for any app:

| App | Old value | New value | Verified on version |
|-----|-----------|-----------|---------------------|
| | | | |

**Reference:** Attach a screen recording or Hierarchy Viewer screenshot showing the detected view.

## Checklist

- [ ] Code follows the project's style (Kotlin: ktlint, Swift: swiftformat)
- [ ] No new permissions added without justification comment in AndroidManifest / entitlements
- [ ] No data is sent off-device (I checked all network calls)
- [ ] PR title starts with a type: `fix:`, `feat:`, `docs:`, `chore:`, `reel:`
- [ ] I updated `CHANGELOG.md` or the PR description covers the change sufficiently
- [ ] I haven't introduced any analytics or advertising SDKs

## Related Issues

Closes #

---

*By submitting this PR, I confirm that my contributions are made under the MIT License.*
