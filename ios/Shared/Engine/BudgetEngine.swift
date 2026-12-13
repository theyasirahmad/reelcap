import DeviceActivity
import Foundation
import ManagedSettings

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
enum BudgetEngine {

    enum EngineError: LocalizedError {
        case nothingSelected
        var errorDescription: String? { "Choose at least one app, category or website first." }
    }

    /// Ignore budget thresholds that arrive this soon after arming.
    static let earlyFireGuard: TimeInterval = 60

    private static var center: DeviceActivityCenter { DeviceActivityCenter() }

    static var allDay: DeviceActivitySchedule {
        DeviceActivitySchedule(
            intervalStart: DateComponents(hour: 0, minute: 0, second: 0),
            intervalEnd: DateComponents(hour: 23, minute: 59, second: 59),
            repeats: true
        )
    }

    // MARK: Setup (called by the app)

    /// Applies the current settings. Leaves a running cooldown alone unless
    /// the reel budget was switched off.
    static func applyAll(config: FocusConfig = SharedState.config,
                         tokens: TokenSelection = TokenStore.load()) throws {
        center.stopMonitoring([.budget, .daily])

        guard !tokens.isEmpty else {
            stopAll()
            throw EngineError.nothingSelected
        }

        try armDaily(config: config, tokens: tokens)

        if !config.reelLimitEnabled {
            endCooldown(rearm: false)
        } else if !SharedState.isCooldownActive() {
            try armBudget(config: config, tokens: tokens)
        }
    }

    static func stopAll() {
        center.stopMonitoring()
        ShieldController.clear(.cooldown)
        ShieldController.clear(.daily)
        SharedState.cooldownEndsAt = nil
        SharedState.cooldownStartedAt = nil
        SharedState.clearDailyLimitReached()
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

    /// Daily limit counts all of today's use, including use before arming,
    /// so an immediate threshold after arming is expected and is NOT ignored.
    static func armDaily(config: FocusConfig = SharedState.config,
                         tokens: TokenSelection = TokenStore.load()) throws {
        center.stopMonitoring([.daily])
        ShieldController.clear(.daily)
        SharedState.clearDailyLimitReached()
        guard config.dailyLimitEnabled, !tokens.isEmpty else { return }

        var events: [DeviceActivityEvent.Name: DeviceActivityEvent] = [
            .dailyLimit: event(tokens, minutes: config.dailyLimitMinutes, includesPastActivity: true)
        ]
        if let warning = config.dailyWarningMinutes {
            events[.dailyWarn] = event(tokens, minutes: warning, includesPastActivity: true)
        }
        SharedState.setArmedAt("daily")
        try center.startMonitoring(.daily, during: allDay, events: events)
    }

    // MARK: Cooldown

    /// Shields the selected tokens and schedules the cooldown's end.
    static func beginCooldown(config: FocusConfig = SharedState.config,
                              tokens: TokenSelection = TokenStore.load(),
                              now: Date = Date()) {
        let end = now.addingTimeInterval(TimeInterval(config.effectiveCooldownMinutes * 60))
        let windowEnd = end.addingTimeInterval(TimeInterval(FocusConfig.monitoredWindowMinutes * 60))

        ShieldController.shield(tokens, in: .cooldown)
        SharedState.cooldownStartedAt = now
        SharedState.cooldownEndsAt = end
        SharedState.recordCooldownStarted()

        let parts: Set<Calendar.Component> = [.year, .month, .day, .hour, .minute, .second]
        let calendar = Calendar.current
        let schedule = DeviceActivitySchedule(
            intervalStart: calendar.dateComponents(parts, from: end),
            intervalEnd: calendar.dateComponents(parts, from: windowEnd),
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

    /// Lifts the cooldown shield and, if `rearm`, restarts the budget from now.
    static func endCooldown(rearm: Bool = true, now: Date = Date()) {
        ShieldController.clear(.cooldown)
        SharedState.cooldownEndsAt = nil
        SharedState.cooldownStartedAt = nil
        center.stopMonitoring([.cooldownEnd])

        guard rearm else { return }
        // Fewer than 15 minutes left today: the existing repeating `budget`
        // schedule starts a fresh interval at midnight on its own.
        guard minutesLeftToday(now: now) >= FocusConfig.monitoredWindowMinutes else { return }
        try? armBudget()
    }

    // MARK: Event handling (called by the monitor extension)

    /// Returns false if the event was ignored by the early-fire guard.
    @discardableResult
    static func handleThreshold(_ event: DeviceActivityEvent.Name,
                                activity: DeviceActivityName,
                                now: Date = Date()) -> Bool {
        if activity == .budget,
           let armed = SharedState.armedAt("budget"),
           now.timeIntervalSince(armed) < earlyFireGuard {
            SharedState.recordEvent(event.rawValue, accepted: false, at: now)
            return false
        }
        SharedState.recordEvent(event.rawValue, accepted: true, at: now)

        let config = SharedState.config
        switch event {
        case .limit:
            guard !SharedState.isCooldownActive(now: now) else { return true }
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
            SharedState.markDailyLimitReached()
            Notifier.post(
                id: "daily-limit",
                title: "Daily limit reached",
                body: "You've used your \(config.dailyLimitMinutes) minutes for today. Your selected apps unlock at midnight."
            )
        case .dailyWarn:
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
            // New day: lift yesterday's daily-limit shield.
            ShieldController.clear(.daily)
            SharedState.clearDailyLimitReached()
        case .cooldownEnd:
            endCooldown(rearm: true, now: now)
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
    /// phone was off as a cooldown ended.
    static func reconcile(now: Date = Date()) {
        let tokens = TokenStore.load()
        guard !tokens.isEmpty else { return }
        let config = SharedState.config

        if let end = SharedState.cooldownEndsAt, end <= now {
            endCooldown(rearm: true, now: now)
        }

        let active = Set(center.activities)
        if config.dailyLimitEnabled, !active.contains(.daily) {
            try? armDaily(config: config, tokens: tokens)
        }
        if config.reelLimitEnabled, !SharedState.isCooldownActive(now: now), !active.contains(.budget) {
            try? armBudget(config: config, tokens: tokens)
        }
    }

    // MARK: Helpers

    static func minutesLeftToday(now: Date = Date(), calendar: Calendar = .current) -> Int {
        guard let endOfDay = calendar.date(bySettingHour: 23, minute: 59, second: 59, of: now) else { return 0 }
        return max(0, Int(endOfDay.timeIntervalSince(now) / 60))
    }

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
