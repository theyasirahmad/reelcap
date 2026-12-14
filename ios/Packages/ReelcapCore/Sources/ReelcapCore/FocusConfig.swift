import Foundation

/// User settings shared by the app and every extension through the App Group.
///
/// iOS can't see individual reel swipes, so the reel budget is time-based:
/// `reelLimitCount × secondsPerReel` of use in the selected apps
/// (default ≈100 reels × ≈15 s = 25 minutes).
public struct FocusConfig: Codable, Equatable {

    // Reel budget → cooldown
    public var reelLimitEnabled: Bool = true
    public var reelLimitCount: Int = 100
    public var secondsPerReel: Int = 15
    public var cooldownMinutes: Int = 30

    // Daily limit
    public var dailyLimitEnabled: Bool = true
    public var dailyLimitMinutes: Int = 30

    // MARK: Ranges (mirrors the Android settings where the platform allows)

    public static let reelLimitRange = 10...300
    public static let secondsPerReelRange = 5...60
    public static let cooldownRange = 5...180
    public static let dailyLimitRange = 5...480

    /// DeviceActivity refuses monitored intervals shorter than 15 minutes.
    /// The cooldown itself can be any length: its end is detected by the
    /// *start* of a 15-minute `cooldownEnd` window scheduled in the future.
    public static let monitoredWindowMinutes = 15

    // MARK: Derived values

    /// Minutes of selected-app use that approximate `reelLimitCount` reels.
    public var reelBudgetMinutes: Int {
        let seconds = Double(reelLimitCount * secondsPerReel)
        return max(1, Int((seconds / 60).rounded(.up)))
    }

    /// Cooldown length actually scheduled (clamped to `cooldownRange`).
    public var effectiveCooldownMinutes: Int {
        cooldownMinutes.clamped(to: Self.cooldownRange)
    }

    /// 80% warning point for the reel budget, if it's distinct from the limit.
    public var reelWarningMinutes: Int? { Self.warningPoint(for: reelBudgetMinutes) }

    /// 80% warning point for the daily limit, if it's distinct from the limit.
    public var dailyWarningMinutes: Int? { Self.warningPoint(for: dailyLimitMinutes) }

    /// Reels remaining after the warning fires (for notification copy).
    public var reelsLeftAtWarning: Int {
        max(1, reelLimitCount - Int(Double(reelLimitCount) * 0.8))
    }

    public static func warningPoint(for limit: Int) -> Int? {
        let warning = Int(Double(limit) * 0.8)
        return (warning >= 1 && warning < limit) ? warning : nil
    }

    /// Returns a copy with every value forced into its supported range.
    public func clamped() -> FocusConfig {
        var c = self
        c.reelLimitCount = c.reelLimitCount.clamped(to: Self.reelLimitRange)
        c.secondsPerReel = c.secondsPerReel.clamped(to: Self.secondsPerReelRange)
        c.cooldownMinutes = c.cooldownMinutes.clamped(to: Self.cooldownRange)
        c.dailyLimitMinutes = c.dailyLimitMinutes.clamped(to: Self.dailyLimitRange)
        return c
    }

    // MARK: Codable with defaults, so adding a field never wipes saved settings

    public init(reelLimitEnabled: Bool = true,
                reelLimitCount: Int = 100,
                secondsPerReel: Int = 15,
                cooldownMinutes: Int = 30,
                dailyLimitEnabled: Bool = true,
                dailyLimitMinutes: Int = 30) {
        self.reelLimitEnabled = reelLimitEnabled
        self.reelLimitCount = reelLimitCount
        self.secondsPerReel = secondsPerReel
        self.cooldownMinutes = cooldownMinutes
        self.dailyLimitEnabled = dailyLimitEnabled
        self.dailyLimitMinutes = dailyLimitMinutes
    }

    public init(from decoder: Decoder) throws {
        let c = try decoder.container(keyedBy: CodingKeys.self)
        let d = FocusConfig()
        reelLimitEnabled = try c.decodeIfPresent(Bool.self, forKey: .reelLimitEnabled) ?? d.reelLimitEnabled
        reelLimitCount = try c.decodeIfPresent(Int.self, forKey: .reelLimitCount) ?? d.reelLimitCount
        secondsPerReel = try c.decodeIfPresent(Int.self, forKey: .secondsPerReel) ?? d.secondsPerReel
        cooldownMinutes = try c.decodeIfPresent(Int.self, forKey: .cooldownMinutes) ?? d.cooldownMinutes
        dailyLimitEnabled = try c.decodeIfPresent(Bool.self, forKey: .dailyLimitEnabled) ?? d.dailyLimitEnabled
        dailyLimitMinutes = try c.decodeIfPresent(Int.self, forKey: .dailyLimitMinutes) ?? d.dailyLimitMinutes
    }
}

extension Comparable {
    public func clamped(to range: ClosedRange<Self>) -> Self {
        min(max(self, range.lowerBound), range.upperBound)
    }
}
