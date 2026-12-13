import Foundation

/// What to restart after the settings or the selection change.
///
/// Settings changes never end a running cooldown: there is deliberately no
/// field for it. A cooldown ends only when its scheduled window starts (or,
/// as a fallback, when the app opens after its end time).
public struct ApplyPlan: Equatable {
    /// Restart the reel budget (its count starts again from zero).
    public var rearmBudget = false
    /// Stop budget monitoring (reel budget switched off).
    public var stopBudget = false
    /// Restart the daily limit (it still counts all of today's use).
    public var rearmDaily = false
    /// Stop daily-limit monitoring (daily limit switched off).
    public var stopDaily = false

    public init(rearmBudget: Bool = false, stopBudget: Bool = false,
                rearmDaily: Bool = false, stopDaily: Bool = false) {
        self.rearmBudget = rearmBudget
        self.stopBudget = stopBudget
        self.rearmDaily = rearmDaily
        self.stopDaily = stopDaily
    }

    /// - Parameters:
    ///   - old: settings currently applied, or nil on first setup.
    ///   - tokensChanged: the selection changed.
    ///   - hasSelection: at least one app, category or website is selected.
    ///   - budgetMonitoring / dailyMonitoring: iOS currently monitors them.
    ///   - cooldownActive: a cooldown is running (the budget is re-armed when it ends).
    public static func make(old: FocusConfig?,
                            new: FocusConfig,
                            tokensChanged: Bool,
                            hasSelection: Bool,
                            budgetMonitoring: Bool,
                            dailyMonitoring: Bool,
                            cooldownActive: Bool) -> ApplyPlan {
        var plan = ApplyPlan()

        guard hasSelection else {
            plan.stopBudget = budgetMonitoring
            plan.stopDaily = dailyMonitoring
            return plan
        }

        // Daily limit
        if !new.dailyLimitEnabled {
            plan.stopDaily = dailyMonitoring
        } else {
            let dailyChanged = old.map {
                $0.dailyLimitEnabled != new.dailyLimitEnabled || $0.dailyLimitMinutes != new.dailyLimitMinutes
            } ?? true
            plan.rearmDaily = dailyChanged || tokensChanged || !dailyMonitoring
        }

        // Reel budget. The cooldown length alone doesn't restart the count:
        // it only affects the next cooldown.
        if !new.reelLimitEnabled {
            plan.stopBudget = budgetMonitoring
        } else if !cooldownActive {
            let budgetChanged = old.map {
                $0.reelLimitEnabled != new.reelLimitEnabled
                    || $0.reelLimitCount != new.reelLimitCount
                    || $0.secondsPerReel != new.secondsPerReel
            } ?? true
            plan.rearmBudget = budgetChanged || tokensChanged || !budgetMonitoring
        }
        return plan
    }
}
