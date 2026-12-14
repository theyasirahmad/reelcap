import Foundation

/// A setting that the commitment lock can protect.
public enum LimitSetting: String, CaseIterable, Hashable {
    case reelLimitEnabled
    case reelLimitCount
    case secondsPerReel
    case cooldownMinutes
    case dailyLimitEnabled
    case dailyLimitMinutes
    case selection
}

/// While a cooldown is running, or after the daily limit is reached (until
/// midnight), changes that weaken limits are refused. Changes that make
/// limits stricter are always allowed.
///
/// Weakening means: turning the reel budget or daily limit off, raising the
/// reel limit, raising seconds-per-reel (more time per budget), raising the
/// daily limit, shortening the cooldown, or removing apps, categories or
/// websites from the selection.
public struct CommitmentLock: Equatable {

    /// When the lock lifts. nil means unlocked.
    public let until: Date?

    public init(until: Date?) {
        self.until = until
    }

    public init(cooldownEndsAt: Date?,
                dailyLimitReachedToday: Bool,
                now: Date,
                calendar: Calendar) {
        var candidates: [Date] = []
        if let end = cooldownEndsAt, end > now {
            candidates.append(end)
        }
        if dailyLimitReachedToday {
            candidates.append(BudgetRules.nextMidnight(after: now, calendar: calendar))
        }
        until = candidates.max()
    }

    public static let unlocked = CommitmentLock(until: nil)

    public func isLocked(now: Date) -> Bool {
        guard let until else { return false }
        return until > now
    }

    /// Whole minutes until the lock lifts, rounded up (0 when unlocked).
    public func minutesRemaining(now: Date) -> Int {
        guard let until, until > now else { return 0 }
        return Int((until.timeIntervalSince(now) / 60).rounded(.up))
    }

    /// "Available again in N min", or nil when unlocked.
    public func availabilityText(now: Date) -> String? {
        guard isLocked(now: now) else { return nil }
        let minutes = minutesRemaining(now: now)
        if minutes >= 120 {
            let hours = Int((Double(minutes) / 60).rounded(.up))
            return "Available again in \(hours) h"
        }
        return "Available again in \(minutes) min"
    }

    // MARK: Rules

    /// Whether changing `setting` in the given direction weakens limits.
    /// For toggles, `increase == false` means switching off.
    public static func weakens(_ setting: LimitSetting, increase: Bool) -> Bool {
        switch setting {
        case .reelLimitEnabled, .dailyLimitEnabled, .selection:
            return !increase
        case .reelLimitCount, .secondsPerReel, .dailyLimitMinutes:
            return increase
        case .cooldownMinutes:
            return !increase
        }
    }

    /// Settings that `new` weakens compared with `old`.
    public static func weakenedSettings(from old: FocusConfig, to new: FocusConfig) -> Set<LimitSetting> {
        var result = Set<LimitSetting>()
        if old.reelLimitEnabled && !new.reelLimitEnabled { result.insert(.reelLimitEnabled) }
        if new.reelLimitCount > old.reelLimitCount { result.insert(.reelLimitCount) }
        if new.secondsPerReel > old.secondsPerReel { result.insert(.secondsPerReel) }
        if new.cooldownMinutes < old.cooldownMinutes { result.insert(.cooldownMinutes) }
        if old.dailyLimitEnabled && !new.dailyLimitEnabled { result.insert(.dailyLimitEnabled) }
        if new.dailyLimitMinutes > old.dailyLimitMinutes { result.insert(.dailyLimitMinutes) }
        return result
    }

    /// `new` with every weakening change reverted to `old`. Stricter changes
    /// are kept.
    public static func enforce(old: FocusConfig, new: FocusConfig) -> FocusConfig {
        var result = new
        for setting in weakenedSettings(from: old, to: new) {
            switch setting {
            case .reelLimitEnabled: result.reelLimitEnabled = old.reelLimitEnabled
            case .reelLimitCount: result.reelLimitCount = old.reelLimitCount
            case .secondsPerReel: result.secondsPerReel = old.secondsPerReel
            case .cooldownMinutes: result.cooldownMinutes = old.cooldownMinutes
            case .dailyLimitEnabled: result.dailyLimitEnabled = old.dailyLimitEnabled
            case .dailyLimitMinutes: result.dailyLimitMinutes = old.dailyLimitMinutes
            case .selection: break
            }
        }
        return result
    }

    /// Whether `new` drops anything that was in `old`.
    public static func removesItems<T: Hashable>(from old: Set<T>, to new: Set<T>) -> Bool {
        !old.isSubset(of: new)
    }

    /// While locked, a selection can grow but not shrink: keep the additions
    /// and put back anything removed.
    public static func lockedSelection<T: Hashable>(old: Set<T>, new: Set<T>) -> Set<T> {
        new.union(old)
    }
}
