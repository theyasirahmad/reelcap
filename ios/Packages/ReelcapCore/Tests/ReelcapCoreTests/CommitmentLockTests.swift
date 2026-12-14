import XCTest
@testable import ReelcapCore

final class CommitmentLockTests: XCTestCase {

    private let base = FocusConfig() // 100 reels, 15 s, 30 min cooldown, 30 min daily

    // MARK: When the lock applies

    func testUnlockedWithNoCooldownAndNoDailyLimit() {
        let lock = CommitmentLock(cooldownEndsAt: nil, dailyLimitReachedToday: false, now: date(12, 0), calendar: utc)
        XCTAssertFalse(lock.isLocked(now: date(12, 0)))
        XCTAssertNil(lock.availabilityText(now: date(12, 0)))
        XCTAssertEqual(lock.minutesRemaining(now: date(12, 0)), 0)
    }

    func testLockedUntilCooldownEnds() {
        let lock = CommitmentLock(cooldownEndsAt: date(12, 30), dailyLimitReachedToday: false, now: date(12, 0), calendar: utc)
        XCTAssertTrue(lock.isLocked(now: date(12, 0)))
        XCTAssertEqual(lock.until, date(12, 30))
        XCTAssertEqual(lock.availabilityText(now: date(12, 0)), "Available again in 30 min")
        XCTAssertFalse(lock.isLocked(now: date(12, 30)))
    }

    func testExpiredCooldownDoesNotLock() {
        let lock = CommitmentLock(cooldownEndsAt: date(11, 0), dailyLimitReachedToday: false, now: date(12, 0), calendar: utc)
        XCTAssertFalse(lock.isLocked(now: date(12, 0)))
    }

    func testDailyLimitLocksUntilMidnight() {
        let lock = CommitmentLock(cooldownEndsAt: nil, dailyLimitReachedToday: true, now: date(22, 0), calendar: utc)
        XCTAssertEqual(lock.until, date(0, 0, day: 15))
        XCTAssertEqual(lock.minutesRemaining(now: date(22, 0)), 120)
        XCTAssertEqual(lock.availabilityText(now: date(22, 0)), "Available again in 2 h")
        XCTAssertEqual(lock.availabilityText(now: date(22, 30)), "Available again in 90 min")
    }

    func testBothActiveUsesTheLaterEnd() {
        let lock = CommitmentLock(cooldownEndsAt: date(23, 50), dailyLimitReachedToday: true, now: date(23, 40), calendar: utc)
        XCTAssertEqual(lock.until, date(0, 0, day: 15))
        let late = CommitmentLock(cooldownEndsAt: date(0, 20, day: 15), dailyLimitReachedToday: true, now: date(23, 55), calendar: utc)
        XCTAssertEqual(late.until, date(0, 20, day: 15))
    }

    func testMinutesRemainingRoundsUp() {
        let lock = CommitmentLock(until: date(12, 10, 1))
        XCTAssertEqual(lock.minutesRemaining(now: date(12, 0)), 11)
        XCTAssertEqual(lock.minutesRemaining(now: date(12, 10, 0)), 1)
    }

    // MARK: Which changes weaken limits

    func testWeakeningChangesAreDetected() {
        XCTAssertEqual(CommitmentLock.weakenedSettings(from: base, to: with { $0.reelLimitEnabled = false }), [.reelLimitEnabled])
        XCTAssertEqual(CommitmentLock.weakenedSettings(from: base, to: with { $0.reelLimitCount = 150 }), [.reelLimitCount])
        XCTAssertEqual(CommitmentLock.weakenedSettings(from: base, to: with { $0.secondsPerReel = 20 }), [.secondsPerReel])
        XCTAssertEqual(CommitmentLock.weakenedSettings(from: base, to: with { $0.cooldownMinutes = 15 }), [.cooldownMinutes])
        XCTAssertEqual(CommitmentLock.weakenedSettings(from: base, to: with { $0.dailyLimitEnabled = false }), [.dailyLimitEnabled])
        XCTAssertEqual(CommitmentLock.weakenedSettings(from: base, to: with { $0.dailyLimitMinutes = 60 }), [.dailyLimitMinutes])
    }

    func testStrengtheningChangesAreNotWeakening() {
        let stricter = with {
            $0.reelLimitCount = 50
            $0.secondsPerReel = 10
            $0.cooldownMinutes = 60
            $0.dailyLimitMinutes = 15
        }
        XCTAssertTrue(CommitmentLock.weakenedSettings(from: base, to: stricter).isEmpty)

        var off = base
        off.reelLimitEnabled = false
        off.dailyLimitEnabled = false
        var on = off
        on.reelLimitEnabled = true
        on.dailyLimitEnabled = true
        XCTAssertTrue(CommitmentLock.weakenedSettings(from: off, to: on).isEmpty, "turning limits on is allowed")
    }

    func testDirectionRules() {
        XCTAssertTrue(CommitmentLock.weakens(.reelLimitCount, increase: true))
        XCTAssertFalse(CommitmentLock.weakens(.reelLimitCount, increase: false))
        XCTAssertTrue(CommitmentLock.weakens(.secondsPerReel, increase: true))
        XCTAssertTrue(CommitmentLock.weakens(.dailyLimitMinutes, increase: true))
        XCTAssertTrue(CommitmentLock.weakens(.cooldownMinutes, increase: false))
        XCTAssertFalse(CommitmentLock.weakens(.cooldownMinutes, increase: true))
        XCTAssertTrue(CommitmentLock.weakens(.reelLimitEnabled, increase: false))
        XCTAssertFalse(CommitmentLock.weakens(.dailyLimitEnabled, increase: true))
        XCTAssertTrue(CommitmentLock.weakens(.selection, increase: false))
        XCTAssertFalse(CommitmentLock.weakens(.selection, increase: true))
    }

    // MARK: Enforcement

    func testEnforceRevertsWeakeningAndKeepsStricterChanges() {
        let attempted = with {
            $0.reelLimitCount = 300      // weaker → reverted
            $0.cooldownMinutes = 90      // stricter → kept
            $0.dailyLimitEnabled = false // weaker → reverted
            $0.dailyLimitMinutes = 10    // stricter → kept
            $0.secondsPerReel = 10       // stricter → kept
        }
        let result = CommitmentLock.enforce(old: base, new: attempted)
        XCTAssertEqual(result.reelLimitCount, 100)
        XCTAssertEqual(result.cooldownMinutes, 90)
        XCTAssertTrue(result.dailyLimitEnabled)
        XCTAssertEqual(result.dailyLimitMinutes, 10)
        XCTAssertEqual(result.secondsPerReel, 10)
        XCTAssertTrue(CommitmentLock.weakenedSettings(from: base, to: result).isEmpty)
    }

    func testEnforceIsIdentityForAllowedChanges() {
        let stricter = with { $0.reelLimitCount = 60 }
        XCTAssertEqual(CommitmentLock.enforce(old: base, new: stricter), stricter)
    }

    func testSelectionCanGrowButNotShrink() {
        let old: Set<String> = ["tiktok", "instagram"]
        XCTAssertFalse(CommitmentLock.removesItems(from: old, to: ["tiktok", "instagram", "youtube"]))
        XCTAssertTrue(CommitmentLock.removesItems(from: old, to: ["tiktok"]))
        XCTAssertTrue(CommitmentLock.removesItems(from: old, to: []))

        // Removing instagram while adding youtube keeps youtube and restores instagram.
        XCTAssertEqual(CommitmentLock.lockedSelection(old: old, new: ["tiktok", "youtube"]),
                       ["tiktok", "instagram", "youtube"])
    }

    private func with(_ change: (inout FocusConfig) -> Void) -> FocusConfig {
        var c = base
        change(&c)
        return c
    }
}
