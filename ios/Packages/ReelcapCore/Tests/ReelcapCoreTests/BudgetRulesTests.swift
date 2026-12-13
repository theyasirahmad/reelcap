import XCTest
@testable import ReelcapCore

final class BudgetRulesTests: XCTestCase {

    // MARK: Cooldown window

    func testCooldownEndsAfterConfiguredMinutes() {
        let start = date(14, 0)
        let window = BudgetRules.cooldown(startingAt: start, config: FocusConfig(cooldownMinutes: 30))
        XCTAssertEqual(window.start, start)
        XCTAssertEqual(window.end, date(14, 30))
        XCTAssertEqual(window.windowEnd, date(14, 45), "monitored window is 15 min past the cooldown's end")
    }

    func testShortCooldownStillGetsAFifteenMinuteWindow() {
        let window = BudgetRules.cooldown(startingAt: date(10, 0), config: FocusConfig(cooldownMinutes: 5))
        XCTAssertEqual(window.end, date(10, 5))
        XCTAssertEqual(window.windowEnd.timeIntervalSince(window.end), 15 * 60)
    }

    func testCooldownCrossesMidnight() {
        let window = BudgetRules.cooldown(startingAt: date(23, 50), config: FocusConfig(cooldownMinutes: 30))
        XCTAssertEqual(window.end, date(0, 20, day: 15))
    }

    func testCooldownUsesClampedLength() {
        let window = BudgetRules.cooldown(startingAt: date(10, 0), config: FocusConfig(cooldownMinutes: 1))
        XCTAssertEqual(window.end, date(10, 5))
    }

    // MARK: Early-fire guard

    func testBudgetEventWithinSixtySecondsIsIgnored() {
        XCTAssertTrue(BudgetRules.shouldIgnoreThreshold(isBudgetEvent: true, armedAt: date(9, 0, 0), now: date(9, 0, 30)))
        XCTAssertTrue(BudgetRules.shouldIgnoreThreshold(isBudgetEvent: true, armedAt: date(9, 0, 0), now: date(9, 0, 59)))
    }

    func testBudgetEventAtOrAfterSixtySecondsIsAccepted() {
        XCTAssertFalse(BudgetRules.shouldIgnoreThreshold(isBudgetEvent: true, armedAt: date(9, 0, 0), now: date(9, 1, 0)))
        XCTAssertFalse(BudgetRules.shouldIgnoreThreshold(isBudgetEvent: true, armedAt: date(9, 0, 0), now: date(9, 25, 0)))
    }

    func testDailyEventsAreNeverIgnored() {
        XCTAssertFalse(BudgetRules.shouldIgnoreThreshold(isBudgetEvent: false, armedAt: date(9, 0, 0), now: date(9, 0, 1)))
    }

    func testUnknownArmTimeIsAccepted() {
        XCTAssertFalse(BudgetRules.shouldIgnoreThreshold(isBudgetEvent: true, armedAt: nil, now: date(9, 0)))
    }

    func testArmTimeInTheFutureIsAccepted() {
        // Clock changed backwards: don't drop a real event forever.
        XCTAssertFalse(BudgetRules.shouldIgnoreThreshold(isBudgetEvent: true, armedAt: date(10, 0), now: date(9, 0)))
    }

    // MARK: Re-arm rule

    func testMinutesLeftToday() {
        XCTAssertEqual(BudgetRules.minutesLeftToday(now: date(23, 0), calendar: utc), 59)
        XCTAssertEqual(BudgetRules.minutesLeftToday(now: date(23, 59, 59), calendar: utc), 0)
        XCTAssertEqual(BudgetRules.minutesLeftToday(now: date(0, 0), calendar: utc), 1439)
    }

    func testRearmsWhenFifteenOrMoreMinutesRemain() {
        XCTAssertTrue(BudgetRules.shouldRearmAfterCooldown(now: date(12, 0), calendar: utc))
        XCTAssertTrue(BudgetRules.shouldRearmAfterCooldown(now: date(23, 44, 59), calendar: utc)) // exactly 15 min left
    }

    func testSkipsRearmWithUnderFifteenMinutesLeft() {
        XCTAssertFalse(BudgetRules.shouldRearmAfterCooldown(now: date(23, 45, 0), calendar: utc)) // 14 min 59 s left
        XCTAssertFalse(BudgetRules.shouldRearmAfterCooldown(now: date(23, 50), calendar: utc))
        XCTAssertFalse(BudgetRules.shouldRearmAfterCooldown(now: date(23, 59, 30), calendar: utc))
    }

    func testNextMidnight() {
        XCTAssertEqual(BudgetRules.nextMidnight(after: date(14, 0), calendar: utc), date(0, 0, day: 15))
        XCTAssertEqual(BudgetRules.nextMidnight(after: date(0, 0), calendar: utc), date(0, 0, day: 15))
    }
}
