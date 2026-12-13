# Security Policy

## Supported Versions

| Version | Supported |
|---------|-----------|
| Latest (main branch) | ✅ |
| Previous release | ✅ (security fixes only) |
| Older releases | ❌ |

## Reporting a Vulnerability

**Please do not report security vulnerabilities as public GitHub issues.**

Report vulnerabilities privately via one of these methods:

1. **GitHub Private Security Advisories** (preferred): Go to [Security → Advisories → New draft](https://github.com/theyasirahmad/block-social-media/security/advisories/new) in this repo.

2. **Email:** security@vertus.app (PGP key available on request)

### What to include

- Description of the vulnerability
- Steps to reproduce
- Affected versions
- Potential impact
- Suggested fix (if known)

### Response timeline

- **24 hours:** Acknowledgment that we received your report
- **72 hours:** Initial assessment (is this a confirmed vulnerability?)
- **14 days:** Fix ready (or status update if more time needed)
- **30 days:** Public disclosure (coordinated with reporter)

## Security Design Principles

FocusGuard is designed with the following security properties:

### On-Device Only
- No data is transmitted to external servers in the open source build
- No analytics SDKs (Firebase Analytics, Crashlytics enabled only for crash reporting with minimal data)
- No advertising SDKs

### PIN Protection
- PIN stored as SHA-256 hash in local storage
- 5-minute lockout after 5 failed attempts (sideload variant)
- PIN required to disable blocking or change settings

### VPN Service (Android)
- Local VPN intercepts DNS queries only
- DNS responses forwarded to 8.8.8.8 (or user-configurable DNS)
- No traffic content is inspected beyond domain name
- VPN keys never leave the device

### Accessibility Service (Sideload only)
- Used exclusively for detecting reel swipe events
- Does NOT read text content, passwords, or sensitive UI data
- Event filter restricts to reel-hosting package names only
- Source code is auditable — the accessibility filter is in `accessibility_service_config.xml`

### Permissions
- Each permission in `AndroidManifest.xml` is commented with its purpose
- We request the minimum permissions necessary
- `QUERY_ALL_PACKAGES` is used only for the user's block list setup screen

## Known Limitations

- **PIN bypass (sideload variant):** A technically sophisticated user can bypass the PIN by clearing app data via ADB or the Settings app. This is a known limitation of Android's security model — there is no way to prevent Settings-level access without Device Owner (enterprise MDM) mode.
- **iOS cooldown bypass:** A user can toggle off Screen Time in iOS Settings using their own Apple ID. FocusGuard's iOS variant does not have bypass-resistant enforcement at the same level as Android's Device Admin / Device Policy Manager.
- **VPN can be disabled:** Android allows the user to revoke VPN permission from Settings. The UsageStats overlay provides a secondary enforcement layer.

These limitations are documented in [docs/PRODUCT_BACKGROUND.md](docs/PRODUCT_BACKGROUND.md). They are not vulnerabilities — they are inherent platform constraints.

## Scope

Security reports are in scope for:
- Bypass of blocking enforcement
- Data exfiltration or unintended network calls
- Privilege escalation via accessibility service
- PIN bypass that doesn't require Settings-level access

Out of scope:
- Settings-level bypass (intentional; see Known Limitations)
- Social engineering attacks
- Issues requiring physical device access + ADB

---

*This policy applies to the open source FocusGuard codebase at [github.com/theyasirahmad/block-social-media](https://github.com/theyasirahmad/block-social-media).*
