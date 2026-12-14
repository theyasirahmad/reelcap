import XCTest
@testable import ReelcapCore

final class ApplyPlanTests: XCTestCase {

    private let base = FocusConfig()

    private func plan(old: FocusConfig?, new: FocusConfig,
                      tokensChanged: Bool = false, hasSelection: Bool = true,
                      budget: Bool = true, daily: Bool = true,
                      cooldown: Bool = false) -> ApplyPlan {
        ApplyPlan.make(old: old, new: new, tokensChanged: tokensChanged, hasSelection: hasSelection,
                       budgetMonitoring: budget, dailyMonitoring: daily, cooldownActive: cooldown)
    }

    func testFirstSetupArmsBoth() {
        XCTAssertEqual(plan(old: nil, new: base, budget: false, daily: false),
                       ApplyPlan(rearmBudget: true, rearmDaily: true))
    }

    func testNoChangeDoesNothing() {
        XCTAssertEqual(plan(old: base, new: base), ApplyPlan())
    }

    func testDailyChangeDoesNotResetTheReelBudget() {
        var new = base
        new.dailyLimitMinutes = 20
        XCTAssertEqual(plan(old: base, new: new), ApplyPlan(rearmDaily: true))
    }

    func testReelChangeDoesNotTouchDailyLimit() {
        var new = base
        new.reelLimitCount = 80
        XCTAssertEqual(plan(old: base, new: new), ApplyPlan(rearmBudget: true))
    }

    func testCooldownLengthAloneRestartsNothing() {
        var new = base
        new.cooldownMinutes = 60
        XCTAssertEqual(plan(old: base, new: new), ApplyPlan())
    }

    func testSelectionChangeRearmsBoth() {
        XCTAssertEqual(plan(old: base, new: base, tokensChanged: true),
                       ApplyPlan(rearmBudget: true, rearmDaily: true))
    }

    func testNeverRearmsBudgetDuringCooldown() {
        var new = base
        new.reelLimitCount = 50
        let p = plan(old: base, new: new, tokensChanged: true, cooldown: true)
        XCTAssertFalse(p.rearmBudget)
        XCTAssertFalse(p.stopBudget)
        XCTAssertTrue(p.rearmDaily)
    }

    func testMissingMonitoringIsRestored() {
        XCTAssertEqual(plan(old: base, new: base, budget: false, daily: false),
                       ApplyPlan(rearmBudget: true, rearmDaily: true))
    }

    func testSwitchingOffStopsMonitoring() {
        var new = base
        new.reelLimitEnabled = false
        new.dailyLimitEnabled = false
        XCTAssertEqual(plan(old: base, new: new), ApplyPlan(stopBudget: true, stopDaily: true))
    }

    func testEmptySelectionStopsMonitoringOnly() {
        XCTAssertEqual(plan(old: base, new: base, tokensChanged: true, hasSelection: false),
                       ApplyPlan(stopBudget: true, stopDaily: true))
    }
}
