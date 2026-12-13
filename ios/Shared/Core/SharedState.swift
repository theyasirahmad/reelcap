import Foundation
import ReelcapCore

/// The identifier comes from APP_GROUP_ID in ios/project.yml (via Info.plist).
enum AppGroup {
    static var identifier: String? { AppInfo.appGroupIdentifier }

    /// Falls back to `.standard` only when the App Group is missing
    /// (for example an unsigned simulator build), so nothing crashes.
    static var defaults: UserDefaults {
        guard let identifier else { return .standard }
        return UserDefaults(suiteName: identifier) ?? .standard
    }
}

/// Small values in App Group UserDefaults, written by the monitor extension
/// and read by the app and the shield UI. Plain Foundation only, so it stays
/// cheap inside the memory-limited monitor extension. Nothing leaves the device.
enum SharedState {

    private static var defaults: UserDefaults { AppGroup.defaults }

    // MARK: Settings

    static var config: FocusConfig {
        get {
            guard let data = defaults.data(forKey: "config.v1"),
                  let config = try? JSONDecoder().decode(FocusConfig.self, from: data)
            else { return FocusConfig() }
            return config
        }
        set {
            if let data = try? JSONEncoder().encode(newValue.clamped()) {
                defaults.set(data, forKey: "config.v1")
            }
        }
    }

    static var onboardingComplete: Bool {
        get { defaults.bool(forKey: "onboardingComplete") }
        set { defaults.set(newValue, forKey: "onboardingComplete") }
    }

    // MARK: Cooldown

    static var cooldownStartedAt: Date? {
        get { date(for: "cooldownStartedAt") }
        set { setDate(newValue, for: "cooldownStartedAt") }
    }

    /// When the current cooldown ends. nil when no cooldown is running.
    static var cooldownEndsAt: Date? {
        get { date(for: "cooldownEndsAt") }
        set { setDate(newValue, for: "cooldownEndsAt") }
    }

    static func isCooldownActive(now: Date = Date()) -> Bool {
        guard let end = cooldownEndsAt else { return false }
        return end > now
    }

    static func cooldownRemaining(now: Date = Date()) -> TimeInterval {
        guard let end = cooldownEndsAt else { return 0 }
        return max(0, end.timeIntervalSince(now))
    }

    /// Number of cooldowns started today.
    static var cooldownsToday: Int {
        defaults.string(forKey: "cooldownsDay") == DayKey.key()
            ? defaults.integer(forKey: "cooldownsCount")
            : 0
    }

    static func recordCooldownStarted() {
        let count = cooldownsToday + 1
        defaults.set(DayKey.key(), forKey: "cooldownsDay")
        defaults.set(count, forKey: "cooldownsCount")
    }

    // MARK: Daily limit

    static var isDailyLimitReachedToday: Bool {
        defaults.string(forKey: "dailyLimitReachedDay") == DayKey.key()
    }

    /// The day key on which the daily limit was last reached, if any.
    static var dailyLimitReachedDay: String? {
        defaults.string(forKey: "dailyLimitReachedDay")
    }

    static func markDailyLimitReached() {
        defaults.set(DayKey.key(), forKey: "dailyLimitReachedDay")
    }

    static func clearDailyLimitReached() {
        defaults.removeObject(forKey: "dailyLimitReachedDay")
    }

    // MARK: Commitment lock

    /// Weakening settings is refused until this lock lifts.
    static func commitmentLock(now: Date = Date(), calendar: Calendar = .current) -> CommitmentLock {
        CommitmentLock(cooldownEndsAt: cooldownEndsAt,
                       dailyLimitReachedToday: isDailyLimitReachedToday,
                       now: now,
                       calendar: calendar)
    }

    // MARK: Arming and event timestamps (for the early-fire guard and debugging)

    /// When `startMonitoring` was last called for an activity.
    static func armedAt(_ activity: String) -> Date? { date(for: "armed.\(activity)") }

    static func setArmedAt(_ activity: String, _ date: Date? = Date()) {
        setDate(date, for: "armed.\(activity)")
    }

    /// Records when a threshold event arrived and whether it was acted on.
    static func recordEvent(_ event: String, accepted: Bool, at date: Date = Date()) {
        setDate(date, for: "event.\(event).last")
        let key = accepted ? "event.\(event).accepted" : "event.\(event).ignored"
        defaults.set(defaults.integer(forKey: key) + 1, forKey: key)
    }

    static func lastEvent(_ event: String) -> Date? { date(for: "event.\(event).last") }

    // MARK: Helpers

    private static func date(for key: String) -> Date? {
        let t = defaults.double(forKey: key)
        return t > 0 ? Date(timeIntervalSince1970: t) : nil
    }

    private static func setDate(_ date: Date?, for key: String) {
        if let date {
            defaults.set(date.timeIntervalSince1970, forKey: key)
        } else {
            defaults.removeObject(forKey: key)
        }
    }
}
