// MARK: - FocusGuard iOS Models
// Using FamilyControls + ManagedSettings + DeviceActivity (Screen Time API)
// iOS 15.0+, requires com.apple.developer.family-controls entitlement

import Foundation
import FamilyControls
import ManagedSettings

// MARK: - Block Configuration

/// User-configurable settings stored in UserDefaults (device-local, no cloud sync)
struct FocusConfig: Codable {

    // ── Time-based blocking ───────────────────────────────────────
    var dailyTimeLimitMinutes: Int = 30
    var timeLimitEnabled: Bool = true

    // ── Reel counting ─────────────────────────────────────────────
    // Note: iOS Screen Time API does not expose scroll events.
    // We use a time-based heuristic: average reel is ~15 seconds.
    // 100 reels ≈ 25 minutes of Shorts/Reels content.
    // This is approximate — the Android version counts exactly.
    var reelLimitEnabled: Bool = true
    var reelLimitCount: Int = 100
    var averageReelDurationSeconds: Int = 15 // used to estimate reel count from time
    var reelCooldownMinutes: Int = 30

    // ── App selection ─────────────────────────────────────────────
    // Stored as an encoded FamilyActivitySelection (ManagedSettings framework)
    // Cannot store ApplicationToken directly (not Codable) — stored separately
    // via AppStorageHelper

    // ── PIN protection ─────────────────────────────────────────────
    var pinEnabled: Bool = true
    var pinHashSHA256: String = "" // SHA-256 of user's 4–6 digit PIN

    // ── Cooldown state ─────────────────────────────────────────────
    var cooldownUntilEpoch: Double = 0 // TimeInterval / epoch seconds

    var isCooldownActive: Bool {
        Date().timeIntervalSince1970 < cooldownUntilEpoch
    }

    var cooldownRemainingMinutes: Int {
        guard isCooldownActive else { return 0 }
        let remaining = cooldownUntilEpoch - Date().timeIntervalSince1970
        return max(0, Int(remaining / 60))
    }

    // ── Persistence ───────────────────────────────────────────────
    static let userDefaultsKey = "focusguard_config"

    static func load() -> FocusConfig {
        guard
            let data = UserDefaults.standard.data(forKey: userDefaultsKey),
            let config = try? JSONDecoder().decode(FocusConfig.self, from: data)
        else { return FocusConfig() }
        return config
    }

    func save() {
        guard let data = try? JSONEncoder().encode(self) else { return }
        UserDefaults.standard.set(data, forKey: FocusConfig.userDefaultsKey)
    }
}

// MARK: - Daily Usage Record

struct DailyUsage: Codable, Identifiable {
    var id: String { "\(dateKey)-\(bundleId)" }
    let bundleId: String
    let dateKey: String // "2026-12-14"
    var totalMinutes: Int
    var estimatedReelCount: Int
    var cooldownActivatedAt: Double? // epoch seconds

    static func todayKey() -> String {
        let f = DateFormatter()
        f.dateFormat = "yyyy-MM-dd"
        return f.string(from: Date())
    }
}

// MARK: - Supported Short-Form Apps
// These are the apps FocusGuard targets on iOS.
// Add bundle IDs here as new platforms emerge.

struct ShortFormApp: Identifiable, Hashable {
    let id = UUID()
    let name: String
    let bundleId: String
    let iconSystemName: String
    let supportsReelCounting: Bool // iOS: always time-based heuristic

    static let defaultApps: [ShortFormApp] = [
        ShortFormApp(name: "TikTok",             bundleId: "com.zhiliaoapp.musically",    iconSystemName: "music.note",         supportsReelCounting: true),
        ShortFormApp(name: "Instagram",           bundleId: "com.burbn.instagram",         iconSystemName: "camera.fill",        supportsReelCounting: true),
        ShortFormApp(name: "YouTube",             bundleId: "com.google.ios.youtube",      iconSystemName: "play.rectangle.fill", supportsReelCounting: true),
        ShortFormApp(name: "Facebook",            bundleId: "com.facebook.Facebook",       iconSystemName: "person.2.fill",      supportsReelCounting: true),
        ShortFormApp(name: "Snapchat",            bundleId: "com.toyopagroup.picaboo",     iconSystemName: "camera.on.rectangle", supportsReelCounting: true),
        ShortFormApp(name: "Twitter / X",         bundleId: "com.atebits.Tweetie2",        iconSystemName: "bubble.left.fill",   supportsReelCounting: false),
        ShortFormApp(name: "Reddit",              bundleId: "com.reddit.Reddit",           iconSystemName: "arrow.up.circle.fill", supportsReelCounting: false),
        ShortFormApp(name: "Pinterest",           bundleId: "pinterest",                   iconSystemName: "photo.on.rectangle", supportsReelCounting: false),
        ShortFormApp(name: "BeReal",              bundleId: "com.bereal.BeRealApp",        iconSystemName: "circle.fill",        supportsReelCounting: false),
    ]
}

// MARK: - Device Activity Monitor Interval Keys
// Used to identify DeviceActivity monitoring intervals in the extension

enum MonitorInterval: String {
    case daily = "focusguard.daily"
    case cooldown = "focusguard.cooldown"
    case reelHeuristic = "focusguard.reel_heuristic"
}
