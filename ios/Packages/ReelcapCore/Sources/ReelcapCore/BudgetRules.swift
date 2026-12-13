import Foundation

/// Timing rules for the time-based reel budget and cooldowns.
public enum BudgetRules {

    /// iOS 26 sometimes fires a threshold right after `startMonitoring`.
    /// Budget events this soon after arming are ignored.
    public static let earlyFireGuard: TimeInterval = 60

    /// A cooldown and the monitored window whose *start* ends it.
    /// iOS needs monitored windows of at least 15 minutes, so the window runs
    /// `monitoredWindowMinutes` past the cooldown's end.
    public struct CooldownWindow: Equatable {
        public let start: Date
        public let end: Date
        public let windowEnd: Date
    }

    public static func cooldown(startingAt now: Date, config: FocusConfig) -> CooldownWindow {
        let end = now.addingTimeInterval(TimeInterval(config.effectiveCooldownMinutes * 60))
        let windowEnd = end.addingTimeInterval(TimeInterval(FocusConfig.monitoredWindowMinutes * 60))
        return CooldownWindow(start: now, end: end, windowEnd: windowEnd)
    }

    /// Whether to drop a threshold event. Only budget events are guarded: the
    /// daily limit counts earlier use, so an immediate threshold there is real.
    public static func shouldIgnoreThreshold(isBudgetEvent: Bool,
                                             armedAt: Date?,
                                             now: Date,
                                             guardInterval: TimeInterval = earlyFireGuard) -> Bool {
        guard isBudgetEvent, let armedAt else { return false }
        let elapsed = now.timeIntervalSince(armedAt)
        return elapsed >= 0 && elapsed < guardInterval
    }

    /// End of the current monitored day (23:59:59, matching the schedule).
    public static func endOfDay(for now: Date, calendar: Calendar) -> Date {
        calendar.date(bySettingHour: 23, minute: 59, second: 59, of: now) ?? now
    }

    /// Midnight at the start of the next day.
    public static func nextMidnight(after now: Date, calendar: Calendar) -> Date {
        let start = calendar.startOfDay(for: now)
        return calendar.date(byAdding: .day, value: 1, to: start) ?? now.addingTimeInterval(86_400)
    }

    /// Whole minutes left before the day's monitored interval ends.
    public static func minutesLeftToday(now: Date, calendar: Calendar) -> Int {
        max(0, Int(endOfDay(for: now, calendar: calendar).timeIntervalSince(now) / 60))
    }

    /// After a cooldown, re-arm the budget only if at least 15 minutes remain
    /// today. Otherwise the repeating schedule starts fresh at midnight.
    public static func shouldRearmAfterCooldown(now: Date, calendar: Calendar) -> Bool {
        minutesLeftToday(now: now, calendar: calendar) >= FocusConfig.monitoredWindowMinutes
    }
}
