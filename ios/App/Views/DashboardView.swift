import DeviceActivity
import FamilyControls
import SwiftUI
import ReelcapCore

struct DashboardView: View {
    @EnvironmentObject private var model: AppModel
    @State private var showPicker = false

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(spacing: 16) {
                    TimelineView(.periodic(from: .now, by: 1)) { context in
                        StatusCard(now: context.date, config: model.config,
                                   selection: model.selection,
                                   onChooseApps: { showPicker = true })
                    }

                    if !model.selection.isEmpty {
                        usageCard
                        budgetCard
                    }

                    if let error = model.lastError {
                        Label(error, systemImage: "exclamationmark.triangle")
                            .font(.footnote)
                            .foregroundStyle(.red)
                            .frame(maxWidth: .infinity, alignment: .leading)
                    }
                }
                .padding()
            }
            .navigationTitle("Today")
            .familyActivityPicker(isPresented: $showPicker, selection: model.selectionBinding)
        }
    }

    // MARK: Cards

    private var usageCard: some View {
        Card {
            DeviceActivityReport(.todayUsage, filter: todayFilter)
                .frame(minHeight: 240)
        }
    }

    private var budgetCard: some View {
        Card {
            VStack(alignment: .leading, spacing: 10) {
                Text("Your limits").font(.headline)
                if model.config.reelLimitEnabled {
                    LimitRow(symbol: "film.stack",
                             title: "Time-based reel budget",
                             value: "\(model.config.reelBudgetMinutes) min (≈\(model.config.reelLimitCount) reels)")
                    LimitRow(symbol: "snowflake",
                             title: "Cooldown",
                             value: "\(model.config.effectiveCooldownMinutes) min")
                }
                if model.config.dailyLimitEnabled {
                    LimitRow(symbol: "calendar",
                             title: "Daily limit",
                             value: "\(model.config.dailyLimitMinutes) min")
                }
                LimitRow(symbol: "arrow.triangle.2.circlepath",
                         title: "Cooldowns today",
                         value: "\(SharedState.cooldownsToday)")
                Text("The budget is time-based (≈\(model.config.secondsPerReel) s per reel) and counts from your last cooldown, settings change or midnight, whichever is latest.")
                    .font(.caption)
                    .foregroundStyle(.secondary)
            }
        }
    }

    private var todayFilter: DeviceActivityFilter {
        let today = Calendar.current.dateInterval(of: .day, for: Date())
            ?? DateInterval(start: Calendar.current.startOfDay(for: Date()), duration: 86_400)
        return DeviceActivityFilter(
            segment: .daily(during: today),
            users: .all,
            devices: .all,
            applications: model.selection.applicationTokens,
            categories: model.selection.categoryTokens,
            webDomains: model.selection.webDomainTokens
        )
    }
}

// MARK: - Status

private struct StatusCard: View {
    let now: Date
    let config: FocusConfig
    let selection: FamilyActivitySelection
    let onChooseApps: () -> Void

    var body: some View {
        Card {
            HStack(alignment: .top, spacing: 14) {
                Image(systemName: symbol)
                    .font(.system(size: 32))
                    .foregroundStyle(tint)
                    .frame(width: 40)
                VStack(alignment: .leading, spacing: 6) {
                    Text(title).font(.title3.bold())
                    Text(detail).font(.subheadline).foregroundStyle(.secondary)
                    if selection.isEmpty {
                        Button("Choose apps", action: onChooseApps)
                            .buttonStyle(.borderedProminent)
                            .padding(.top, 4)
                    }
                }
                Spacer(minLength: 0)
            }
        }
    }

    private var cooldownActive: Bool { SharedState.isCooldownActive(now: now) }

    private var symbol: String {
        if selection.isEmpty { return "square.dashed" }
        if cooldownActive { return "snowflake" }
        if SharedState.isDailyLimitReachedToday { return "moon.zzz.fill" }
        return "checkmark.shield.fill"
    }

    private var tint: Color {
        if cooldownActive || SharedState.isDailyLimitReachedToday { return .red }
        return .purple
    }

    private var title: String {
        if selection.isEmpty { return "No apps selected" }
        if cooldownActive { return "Cooldown: \(countdown)" }
        if SharedState.isDailyLimitReachedToday { return "Daily limit reached" }
        return "Watching \(selection.summary)"
    }

    private var detail: String {
        if selection.isEmpty {
            return "Pick the apps where you lose time to reels and feeds."
        }
        if cooldownActive {
            return "Your selected apps are paused. Long-form apps you didn't select still work."
        }
        if SharedState.isDailyLimitReachedToday {
            return "Your selected apps unlock at midnight."
        }
        return "Time-based reel budget: \(config.reelBudgetMinutes) min of use (≈\(config.reelLimitCount) reels at ≈\(config.secondsPerReel) s each), then a cooldown."
    }

    private var countdown: String {
        let remaining = Int(SharedState.cooldownRemaining(now: now))
        return String(format: "%d:%02d", remaining / 60, remaining % 60)
    }
}

// MARK: - Building blocks

struct Card<Content: View>: View {
    @ViewBuilder let content: Content

    var body: some View {
        content
            .padding()
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(Color(.secondarySystemBackground), in: RoundedRectangle(cornerRadius: 18))
    }
}

private struct LimitRow: View {
    let symbol: String
    let title: String
    let value: String

    var body: some View {
        HStack {
            Label(title, systemImage: symbol)
            Spacer()
            Text(value).foregroundStyle(.secondary).monospacedDigit()
        }
        .font(.subheadline)
    }
}
