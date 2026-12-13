import FamilyControls
import SwiftUI

/// Mirrors the Android settings: reel limit, cooldown and daily limit.
struct SettingsView: View {
    @EnvironmentObject private var model: AppModel
    @State private var showPicker = false

    var body: some View {
        NavigationStack {
            Form {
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
                } header: {
                    Text("What to limit")
                } footer: {
                    Text("iOS pauses whole apps. If you rely on an app for long-form content (for example YouTube for lectures), leave it out.")
                }

                Section {
                    Toggle("Time-based reel budget", isOn: $model.config.reelLimitEnabled)
                    if model.config.reelLimitEnabled {
                        Stepper(value: $model.config.reelLimitCount,
                                in: FocusConfig.reelLimitRange, step: 10) {
                            LabeledContent("Budget", value: "≈\(model.config.reelLimitCount) reels")
                        }
                        Stepper(value: $model.config.secondsPerReel,
                                in: FocusConfig.secondsPerReelRange) {
                            LabeledContent("Seconds per reel", value: "\(model.config.secondsPerReel) s")
                        }
                        Stepper(value: $model.config.cooldownMinutes,
                                in: FocusConfig.cooldownRange, step: 5) {
                            LabeledContent("Cooldown", value: "\(model.config.cooldownMinutes) min")
                        }
                    }
                } header: {
                    Text("Reel budget")
                } footer: {
                    if model.config.reelLimitEnabled {
                        Text("Time-based: ≈\(model.config.reelLimitCount) reels × ≈\(model.config.secondsPerReel) s = \(model.config.reelBudgetMinutes) min of use in your selected apps, then a \(model.config.effectiveCooldownMinutes)-minute cooldown. On iPhone the budget is measured in time, not individual reels.")
                    }
                }

                Section {
                    Toggle("Daily limit", isOn: $model.config.dailyLimitEnabled)
                    if model.config.dailyLimitEnabled {
                        Stepper(value: $model.config.dailyLimitMinutes,
                                in: FocusConfig.dailyLimitRange, step: 5) {
                            LabeledContent("Per day", value: "\(model.config.dailyLimitMinutes) min")
                        }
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
            .navigationTitle("Settings")
            .familyActivityPicker(isPresented: $showPicker, selection: $model.selection)
        }
    }

    private var appVersion: String {
        let version = Bundle.main.object(forInfoDictionaryKey: "CFBundleShortVersionString") as? String ?? "?"
        let build = Bundle.main.object(forInfoDictionaryKey: "CFBundleVersion") as? String ?? "?"
        return "\(version) (\(build))"
    }
}

/// Plain statement of what the iOS version can and can't do.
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
