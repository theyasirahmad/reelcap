import XCTest
@testable import ReelcapCore

final class FocusConfigTests: XCTestCase {

    func testDefaultBudgetIs25Minutes() {
        let config = FocusConfig()
        XCTAssertEqual(config.reelLimitCount, 100)
        XCTAssertEqual(config.secondsPerReel, 15)
        XCTAssertEqual(config.reelBudgetMinutes, 25)
    }

    func testBudgetRoundsUpToWholeMinutes() {
        // 7 reels × 10 s = 70 s → 2 min
        XCTAssertEqual(FocusConfig(reelLimitCount: 7, secondsPerReel: 10).reelBudgetMinutes, 2)
        // 10 reels × 6 s = 60 s → exactly 1 min
        XCTAssertEqual(FocusConfig(reelLimitCount: 10, secondsPerReel: 6).reelBudgetMinutes, 1)
    }

    func testBudgetIsAtLeastOneMinute() {
        XCTAssertEqual(FocusConfig(reelLimitCount: 1, secondsPerReel: 1).reelBudgetMinutes, 1)
        XCTAssertEqual(FocusConfig(reelLimitCount: 0, secondsPerReel: 15).reelBudgetMinutes, 1)
    }

    func testBudgetScalesWithBothInputs() {
        XCTAssertEqual(FocusConfig(reelLimitCount: 200, secondsPerReel: 15).reelBudgetMinutes, 50)
        XCTAssertEqual(FocusConfig(reelLimitCount: 100, secondsPerReel: 30).reelBudgetMinutes, 50)
    }

    func testWarningPointsAreEightyPercent() {
        let config = FocusConfig() // 25 min budget, 30 min daily
        XCTAssertEqual(config.reelWarningMinutes, 20)
        XCTAssertEqual(config.dailyWarningMinutes, 24)
        XCTAssertEqual(config.reelsLeftAtWarning, 20)
    }

    func testNoWarningWhenItWouldCoincideWithLimit() {
        XCTAssertNil(FocusConfig.warningPoint(for: 1))
        XCTAssertEqual(FocusConfig.warningPoint(for: 2), 1)
    }

    func testClampedForcesRanges() {
        let wild = FocusConfig(reelLimitCount: 5000, secondsPerReel: 0,
                               cooldownMinutes: 1, dailyLimitMinutes: 10_000)
        let c = wild.clamped()
        XCTAssertEqual(c.reelLimitCount, FocusConfig.reelLimitRange.upperBound)
        XCTAssertEqual(c.secondsPerReel, FocusConfig.secondsPerReelRange.lowerBound)
        XCTAssertEqual(c.cooldownMinutes, FocusConfig.cooldownRange.lowerBound)
        XCTAssertEqual(c.dailyLimitMinutes, FocusConfig.dailyLimitRange.upperBound)
    }

    func testEffectiveCooldownIsClampedToRange() {
        XCTAssertEqual(FocusConfig(cooldownMinutes: 30).effectiveCooldownMinutes, 30)
        XCTAssertEqual(FocusConfig(cooldownMinutes: 1).effectiveCooldownMinutes, 5)
        XCTAssertEqual(FocusConfig(cooldownMinutes: 999).effectiveCooldownMinutes, 180)
    }

    func testDecodingMissingKeysUsesDefaults() throws {
        let json = #"{"reelLimitCount": 50}"#.data(using: .utf8)!
        let config = try JSONDecoder().decode(FocusConfig.self, from: json)
        XCTAssertEqual(config.reelLimitCount, 50)
        XCTAssertEqual(config.secondsPerReel, 15)
        XCTAssertEqual(config.cooldownMinutes, 30)
        XCTAssertTrue(config.dailyLimitEnabled)
    }

    func testRoundTripsThroughJSON() throws {
        let original = FocusConfig(reelLimitEnabled: false, reelLimitCount: 120, secondsPerReel: 20,
                                   cooldownMinutes: 45, dailyLimitEnabled: false, dailyLimitMinutes: 60)
        let data = try JSONEncoder().encode(original)
        XCTAssertEqual(try JSONDecoder().decode(FocusConfig.self, from: data), original)
    }

    func testDayKeyFormat() {
        XCTAssertEqual(DayKey.key(for: date(9, 5), calendar: utc), "2026-12-14")
        XCTAssertEqual(DayKey.key(for: date(0, 0, day: 1), calendar: utc), "2026-12-01")
    }
}
