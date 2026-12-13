import FamilyControls
import SwiftUI
import ReelcapCore

/// Mirrors the Android settings: reel limit, cooldown and daily limit.
///
/// Commitment lock: during a cooldown, or after the daily limit is reached
/// (until midnight), controls that would loosen limits are disabled and show
/// when they're available again. Stricter changes stay allowed. AppModel
/// enforces the same rules, so this is the visible half of the lock.
struct SettingsView: View {
    @EnvironmentObject private var model: AppModel
    @State private var showPicker = false

    var body: some View {
        NavigationStack {
            TimelineView(.periodic(from: .now, by: 30)) { context in
                form(now: context.date)
            }
            .navigationTitle("Settings")
            .familyActivityPicker(isPresented: $showPicker, selection: model.selectionBinding)
        }
    }

    @ViewBuilder
    private func form(now: Date) -> some View {
        let lock = model.commitmentLock(now: now)
        let lockText = lock.availabilityText(now: now)
        let config = model.config

        Form {
            if let lockText {
                Section {
                    Label {
                        VStack(alignment: .leading, spacing: 4) {
                            Text("Commitment lock is on").font(.headline)
                            Text("While a cooldown runs or after your daily limit, you can make limits stricter but not looser. \(lockText).")
                                .font(.footnote)
                                .foregroundStyle(.secondary)
                        }
                    } icon: {
                        Image(systemName: "lock.fill").foregroundStyle(.purple)
                    }
                }
            }

            Section {
                Button {
                    showPicker = true
                } label: {
                    HStack {
                        Label("Apps & websites", systemImage: "apps.iphone")
                        Spacer()
                        Text(model.selection.summary).foregroundStyle(.secondary)
                    }
                }
                if let lockText {
                    LockCaption(text: "You can add apps. Removing them: \(lockText.lowercasedFirst)")
                }
            } header: {
                Text("What to limit")
            } footer: {
                Text("iOS pauses whole apps. If you rely on an app for long-form content (for example YouTube for lectures), leave it out.")
            }

            Section {
                LockableToggle(title: "Time-based reel budget",
                               isOn: config.reelLimitEnabled,
                               canTurnOff: model.allows(.reelLimitEnabled, increase: false, now: now),
                               lockText: lockText) { model.config.reelLimitEnabled = $0 }
                if config.reelLimitEnabled {
                    LockableStepper(title: "Budget",
                                    value: "≈\(config.reelLimitCount) reels",
                                    current: config.reelLimitCount,
                                    range: FocusConfig.reelLimitRange,
                                    step: 10,
                                    setting: .reelLimitCount,
                                    lockText: lockText,
                                    now: now) { model.config.reelLimitCount = $0 }
                    LockableStepper(title: "Seconds per reel",
                                    value: "≈\(config.secondsPerReel) s",
                                    current: config.secondsPerReel,
                                    range: FocusConfig.secondsPerReelRange,
                                    step: 1,
                                    setting: .secondsPerReel,
                                    lockText: lockText,
                                    now: now) { model.config.secondsPerReel = $0 }
                    LockableStepper(title: "Cooldown",
                                    value: "\(config.cooldownMinutes) min",
                                    current: config.cooldownMinutes,
                                    range: FocusConfig.cooldownRange,
                                    step: 5,
                                    setting: .cooldownMinutes,
                                    lockText: lockText,
                                    now: now) { model.config.cooldownMinutes = $0 }
                }
            } header: {
                Text("Reel budget")
            } footer: {
                if config.reelLimitEnabled {
                    Text("Time-based: ≈\(config.reelLimitCount) reels × ≈\(config.secondsPerReel) s = \(config.reelBudgetMinutes) min of use in your selected apps, then a \(config.effectiveCooldownMinutes)-minute cooldown. On iPhone the budget is measured in time, not individual reels.")
                }
            }

            Section {
                LockableToggle(title: "Daily limit",
                               isOn: config.dailyLimitEnabled,
                               canTurnOff: model.allows(.dailyLimitEnabled, increase: false, now: now),
                               lockText: lockText) { model.config.dailyLimitEnabled = $0 }
                if config.dailyLimitEnabled {
                    LockableStepper(title: "Per day",
                                    value: "\(config.dailyLimitMinutes) min",
                                    current: config.dailyLimitMinutes,
                                    range: FocusConfig.dailyLimitRange,
                                    step: 5,
                                    setting: .dailyLimitMinutes,
                                    lockText: lockText,
                                    now: now) { model.config.dailyLimitMinutes = $0 }
                }
            } header: {
                Text("Daily limit")
            } footer: {
                Text("Total time across your selected apps. They unlock at midnight.")
            }

            Section("About") {
                NavigationLink {
                    LimitationsView()
                } label: {
                    Label("What iOS allows", systemImage: "info.circle")
                }
                Link(destination: AppLinks.support) {
                    Label("Help & support", systemImage: "questionmark.circle")
                }
                Link(destination: AppLinks.privacyPolicy) {
                    Label("Privacy policy", systemImage: "hand.raised")
                }
                Link(destination: AppLinks.sourceCode) {
                    Label("Source code", systemImage: "chevron.left.forwardslash.chevron.right")
                }
                Link(destination: AppLinks.reportIssue) {
                    Label("Report a problem", systemImage: "exclamationmark.bubble")
                }
                LabeledContent("Version", value: appVersion)
            }
        }
    }

    private var appVersion: String {
        let version = Bundle.main.object(forInfoDictionaryKey: "CFBundleShortVersionString") as? String ?? "?"
        let build = Bundle.main.object(forInfoDictionaryKey: "CFBundleVersion") as? String ?? "?"
        return "\(version) (\(build))"
    }
}

// MARK: - Lockable controls

/// A stepper whose loosening direction is disabled while the lock is on.
private struct LockableStepper: View {
    @EnvironmentObject private var model: AppModel
    let title: String
    let value: String
    let current: Int
    let range: ClosedRange<Int>
    let step: Int
    let setting: LimitSetting
    let lockText: String?
    let now: Date
    let set: (Int) -> Void

    var body: some View {
        let canUp = current < range.upperBound && model.allows(setting, increase: true, now: now)
        let canDown = current > range.lowerBound && model.allows(setting, increase: false, now: now)
        let lockedDirection = !model.allows(setting, increase: true, now: now)
            || !model.allows(setting, increase: false, now: now)

        let increment: () -> Void = { set(min(current + step, range.upperBound)) }
        let decrement: () -> Void = { set(max(current - step, range.lowerBound)) }

        VStack(alignment: .leading, spacing: 4) {
            Stepper(label: { LabeledContent(title, value: value) },
                    onIncrement: canUp ? increment : nil,
                    onDecrement: canDown ? decrement : nil)
            if lockedDirection, let lockText {
                LockCaption(text: "\(CommitmentLock.weakens(setting, increase: true) ? "Raising" : "Lowering") it: \(lockText.lowercasedFirst)")
            }
        }
    }
}

/// A toggle that can't be switched off while the lock is on.
private struct LockableToggle: View {
    let title: String
    let isOn: Bool
    let canTurnOff: Bool
    let lockText: String?
    let set: (Bool) -> Void

    var body: some View {
        VStack(alignment: .leading, spacing: 4) {
            Toggle(title, isOn: Binding(get: { isOn }, set: { set($0) }))
                .disabled(isOn && !canTurnOff)
            if isOn, !canTurnOff, let lockText {
                LockCaption(text: "Turning it off: \(lockText.lowercasedFirst)")
            }
        }
    }
}

struct LockCaption: View {
    let text: String

    var body: some View {
        Label(text, systemImage: "lock.fill")
            .font(.caption)
            .foregroundStyle(.secondary)
    }
}

extension String {
    var lowercasedFirst: String {
        prefix(1).lowercased() + dropFirst()
    }
}

struct LimitationsView: View {
    var body: some View {
        List {
            Section("What works") {
                Bullet("Pauses the apps, categories and websites you choose once you reach your reel budget or daily limit.")
                Bullet("Cooldowns lift on their own, even if you never open \(AppInfo.displayName).")
                Bullet("Shows today's time in your selected apps, privately on this iPhone.")
            }
            Section("What iOS doesn't allow") {
                Bullet("Pausing only the Reels, Shorts or feed tab. iOS pauses the whole app.")
                Bullet("Seeing individual reels. The reel budget is time-based (≈15 s per reel by default).")
                Bullet("Allowing long YouTube videos while blocking Shorts. If YouTube is selected, all of it pauses during a cooldown.")
                Bullet("Exact timing. iOS lifts a shield on its own schedule, so a cooldown can run a minute or two long.")
            }
            Section("Android") {
                Bullet("Android gives apps more access, so the Android version can apply limits to specific screens inside an app.")
            }
        }
        .navigationTitle("What iOS allows")
    }
}

private struct Bullet: View {
    let text: String
    init(_ text: String) { self.text = text }

    var body: some View {
        Text(text).font(.subheadline)
    }
}
