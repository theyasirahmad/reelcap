import DeviceActivity
import Foundation
import ManagedSettings
import ReelcapCore

extension DeviceActivityName {
    /// 00:00–23:59, repeating. Time-based reel budget (`warn`, `limit`).
    static let budget = Self("budget")
    /// One-off 15-minute window that *starts* when a cooldown should end.
    static let cooldownEnd = Self("cooldownEnd")
    /// 00:00–23:59, repeating. Daily limit (`dailyWarn`, `dailyLimit`).
    static let daily = Self("daily")
}

extension DeviceActivityEvent.Name {
    static let warn = Self("warn")
    static let limit = Self("limit")
    static let dailyWarn = Self("dailyWarn")
    static let dailyLimit = Self("dailyLimit")
}

/// The budget/cooldown state machine. Used by the app (setup and settings
/// changes) and by the monitor extension (event callbacks). All state is
/// small App Group UserDefaults values on the device.
///
/// 1. `budget` runs 00:00–23:59 and repeats. It has two events on the
///    selected tokens: `warn` at 80% and `limit` at 100% of the time-based
///    reel budget (≈100 reels × ≈15 s = 25 min), with
///    `includesPastActivity: false`, so it counts from when it was armed.
/// 2. `limit` fires: shield the tokens in the `cooldown` store, save
///    `cooldownEndsAt`, and schedule `cooldownEnd`, a non-repeating window
///    from `now + cooldown` to `now + cooldown + 15 min`. (iOS needs
///    monitored windows of at least 15 minutes. The window's start marks the
///    cooldown's end, so the cooldown itself can be any length.)
/// 3. `cooldownEnd.intervalDidStart`: clear the shield and re-arm `budget`
///    from now with fresh events. If fewer than 15 minutes remain today,
///    skip the re-arm and let the midnight interval start a fresh budget.
///    `intervalDidStart` is used because `intervalDidEnd` is unreliable for
///    short one-off schedules.
/// 4. iOS 26 sometimes fires a threshold right after `startMonitoring`. A
///    `budget` event within 60 s of arming is ignored and recorded.
///
/// Settings changes go through `ApplyPlan`, which can't end a running
/// cooldown or lift a daily-limit shield. Only the `cooldownEnd` window (or
/// `reconcile` after the end time has passed) ends a cooldown, and only
/// midnight lifts the daily limit. The pure rules live in ReelcapCore and
/// are unit-tested.
enum BudgetEngine {

    enum EngineError: LocalizedError {
        case nothingSelected
        var errorDescription: String? { "Choose at least one app, category or website first." }
    }

    private static var center: DeviceActivityCenter { DeviceActivityCenter() }

    static var allDay: DeviceActivitySchedule {
        DeviceActivitySchedule(
            intervalStart: DateComponents(hour: 0, minute: 0, second: 0),
            intervalEnd: DateComponents(hour: 23, minute: 59, second: 59),
            repeats: true
        )
    }

    // MARK: Applying settings (called by the app)

    /// Applies new settings or a new selection. `old` is nil on first setup.
    /// Never ends a running cooldown and never lifts a reached daily limit.
    static func apply(old: FocusConfig?,
                      new: FocusConfig,
                      tokens: TokenSelection,
                      tokensChanged: Bool,
                      now: Date = Date()) throws {
        let active = Set(center.activities)
        let plan = ApplyPlan.make(old: old,
                                  new: new,
                                  tokensChanged: tokensChanged,
                                  hasSelection: !tokens.isEmpty,
                                  budgetMonitoring: active.contains(.budget),
                                  dailyMonitoring: active.contains(.daily),
                                  cooldownActive: SharedState.isCooldownActive(now: now))

        if plan.stopBudget { center.stopMonitoring([.budget]) }
        if plan.stopDaily { stopDaily() }
        if plan.rearmDaily { try armDaily(config: new, tokens: tokens) }
        if plan.rearmBudget { try armBudget(config: new, tokens: tokens) }

        if tokens.isEmpty { throw EngineError.nothingSelected }
    }

    // MARK: Budget

    /// (Re)starts the time-based reel budget, counting from now.
    static func armBudget(config: FocusConfig = SharedState.config,
                          tokens: TokenSelection = TokenStore.load()) throws {
        center.stopMonitoring([.budget])
        guard config.reelLimitEnabled, !tokens.isEmpty else { return }

        var events: [DeviceActivityEvent.Name: DeviceActivityEvent] = [
            .limit: event(tokens, minutes: config.reelBudgetMinutes, includesPastActivity: false)
        ]
        if let warning = config.reelWarningMinutes {
            events[.warn] = event(tokens, minutes: warning, includesPastActivity: false)
        }
        SharedState.setArmedAt("budget")
        try center.startMonitoring(.budget, during: allDay, events: events)
    }

    // MARK: Daily limit

    /// (Re)starts the daily limit. It counts all of today's use, including use
    /// before arming, so an immediate threshold is expected and isn't ignored.
    /// If the limit was already reached today, the shield stays up.
    static func armDaily(config: FocusConfig = SharedState.config,
                         tokens: TokenSelection = TokenStore.load()) throws {
        center.stopMonitoring([.daily])
        guard config.dailyLimitEnabled, !tokens.isEmpty else { return }

        if SharedState.isDailyLimitReachedToday {
            // Keep the shield; refresh it in case apps were added.
            ShieldController.shield(tokens, in: .daily)
        }

        var events: [DeviceActivityEvent.Name: DeviceActivityEvent] = [
            .dailyLimit: event(tokens, minutes: config.dailyLimitMinutes, includesPastActivity: true)
        ]
        if let warning = config.dailyWarningMinutes {
            events[.dailyWarn] = event(tokens, minutes: warning, includesPastActivity: true)
        }
        SharedState.setArmedAt("daily")
        try center.startMonitoring(.daily, during: allDay, events: events)
    }

    /// Stops daily monitoring. Only reachable when the daily limit hasn't been
    /// reached today (the commitment lock blocks it otherwise), so there's no
    /// active daily shield to keep.
    private static func stopDaily() {
        center.stopMonitoring([.daily])
        if !SharedState.isDailyLimitReachedToday {
            ShieldController.clear(.daily)
        }
    }

    // MARK: Cooldown

    /// Shields the selected tokens and schedules the cooldown's end.
    static func beginCooldown(config: FocusConfig = SharedState.config,
                              tokens: TokenSelection = TokenStore.load(),
                              now: Date = Date()) {
        let window = BudgetRules.cooldown(startingAt: now, config: config)

        ShieldController.shield(tokens, in: .cooldown)
        SharedState.cooldownStartedAt = window.start
        SharedState.cooldownEndsAt = window.end
        SharedState.recordCooldownStarted()

        let parts: Set<Calendar.Component> = [.year, .month, .day, .hour, .minute, .second]
        let calendar = Calendar.current
        let schedule = DeviceActivitySchedule(
            intervalStart: calendar.dateComponents(parts, from: window.end),
            intervalEnd: calendar.dateComponents(parts, from: window.windowEnd),
            repeats: false
        )
        center.stopMonitoring([.cooldownEnd])
        do {
            try center.startMonitoring(.cooldownEnd, during: schedule)
        } catch {
            // If iOS refuses the window, the app lifts the shield the next
            // time it's opened after `cooldownEndsAt` (see `reconcile`).
        }
    }

    /// Lifts the cooldown shield and re-arms the budget. Called only when the
    /// cooldown's time is up: from the `cooldownEnd` window or `reconcile`.
    private static func finishCooldown(now: Date) {
        ShieldController.clear(.cooldown)
        SharedState.cooldownEndsAt = nil
        SharedState.cooldownStartedAt = nil
        center.stopMonitoring([.cooldownEnd])

        // Fewer than 15 minutes left today: the repeating `budget` schedule
        // starts a fresh interval at midnight on its own.
        guard BudgetRules.shouldRearmAfterCooldown(now: now, calendar: .current) else { return }
        try? armBudget()
    }

    // MARK: Event handling (called by the monitor extension)

    /// Returns false if the event was ignored by the early-fire guard.
    @discardableResult
    static func handleThreshold(_ event: DeviceActivityEvent.Name,
                                activity: DeviceActivityName,
                                now: Date = Date()) -> Bool {
        if BudgetRules.shouldIgnoreThreshold(isBudgetEvent: activity == .budget,
                                             armedAt: SharedState.armedAt("budget"),
                                             now: now) {
            SharedState.recordEvent(event.rawValue, accepted: false, at: now)
            return false
        }
        SharedState.recordEvent(event.rawValue, accepted: true, at: now)

        let config = SharedState.config
        switch event {
        case .limit:
            guard config.reelLimitEnabled, !SharedState.isCooldownActive(now: now) else { return true }
            beginCooldown(config: config, now: now)
            Notifier.post(
                id: "cooldown-started",
                title: "Time for a break",
                body: "You used your time-based reel budget (≈\(config.reelLimitCount) reels). Your selected apps are paused for \(config.effectiveCooldownMinutes) minutes."
            )
        case .warn:
            Notifier.post(
                id: "budget-warning",
                title: "Reel budget almost used",
                body: "About \(config.reelsLeftAtWarning) reels' worth of time left (≈\(config.secondsPerReel) s per reel). A \(config.effectiveCooldownMinutes)-minute cooldown starts after that."
            )
        case .dailyLimit:
            ShieldController.shield(TokenStore.load(), in: .daily)
            let alreadyReached = SharedState.isDailyLimitReachedToday
            SharedState.markDailyLimitReached()
            if !alreadyReached {
                Notifier.post(
                    id: "daily-limit",
                    title: "Daily limit reached",
                    body: "You've used your \(config.dailyLimitMinutes) minutes for today. Your selected apps unlock at midnight."
                )
            }
        case .dailyWarn:
            guard !SharedState.isDailyLimitReachedToday else { return true }
            let left = config.dailyLimitMinutes - (config.dailyWarningMinutes ?? config.dailyLimitMinutes)
            Notifier.post(
                id: "daily-warning",
                title: "\(left) minutes left today",
                body: "You're close to your daily limit."
            )
        default:
            break
        }
        return true
    }

    /// Midnight and cooldown-end handling.
    static func handleIntervalStart(_ activity: DeviceActivityName, now: Date = Date()) {
        switch activity {
        case .daily:
            // Fires at midnight, and also when monitoring is (re)started during
            // the day. Lift the daily shield only if it belongs to an earlier day.
            if let day = SharedState.dailyLimitReachedDay, day != DayKey.key(for: now) {
                ShieldController.clear(.daily)
                SharedState.clearDailyLimitReached()
            }
        case .cooldownEnd:
            // Guard against an early start: only finish once the time is up.
            guard let end = SharedState.cooldownEndsAt, end <= now.addingTimeInterval(60) else { return }
            finishCooldown(now: now)
            Notifier.post(
                id: "cooldown-ended",
                title: "Cooldown over",
                body: "Your apps are unlocked. Your reel budget starts again from zero."
            )
        default:
            break
        }
    }

    // MARK: Safety net (called by the app when it becomes active)

    /// Fixes state if an extension callback was missed, for example when the
    /// phone was off as a cooldown or the day ended.
    static func reconcile(now: Date = Date()) {
        if let end = SharedState.cooldownEndsAt, end <= now {
            finishCooldown(now: now)
        }
        if let day = SharedState.dailyLimitReachedDay, day != DayKey.key(for: now) {
            ShieldController.clear(.daily)
            SharedState.clearDailyLimitReached()
        }

        let tokens = TokenStore.load()
        guard !tokens.isEmpty else { return }
        let config = SharedState.config
        let active = Set(center.activities)
        if config.dailyLimitEnabled, !active.contains(.daily) {
            try? armDaily(config: config, tokens: tokens)
        }
        if config.reelLimitEnabled, !SharedState.isCooldownActive(now: now), !active.contains(.budget) {
            try? armBudget(config: config, tokens: tokens)
        }
    }

    // MARK: Helpers

    static func event(_ tokens: TokenSelection, minutes: Int, includesPastActivity: Bool) -> DeviceActivityEvent {
        DeviceActivityEvent(
            applications: tokens.applications,
            categories: tokens.categories,
            webDomains: tokens.webDomains,
            threshold: DateComponents(minute: max(1, minutes)),
            includesPastActivity: includesPastActivity
        )
    }
}
