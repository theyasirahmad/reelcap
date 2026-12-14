import DeviceActivity
import ManagedSettings
import SwiftUI
import ReelcapCore

/// Renders today's usage of the selected apps inside the Reelcap app.
/// iOS runs this extension in a sandbox: it can show usage data but cannot
/// send it to the app or anywhere else.
@main
struct ReelcapReportExtension: DeviceActivityReportExtension {
    var body: some DeviceActivityReportScene {
        TodayUsageReport { summary in
            TodayUsageView(summary: summary)
        }
    }
}

struct AppUsage: Identifiable {
    let id: String
    let name: String
    let duration: TimeInterval
    let pickups: Int
}

struct UsageSummary {
    var total: TimeInterval = 0
    var apps: [AppUsage] = []
    var secondsPerReel: Int = 15

    var estimatedReels: Int {
        guard secondsPerReel > 0 else { return 0 }
        return Int(total) / secondsPerReel
    }
}

struct TodayUsageReport: DeviceActivityReportScene {
    let context: DeviceActivityReport.Context = .todayUsage
    let content: (UsageSummary) -> TodayUsageView

    func makeConfiguration(representing data: DeviceActivityResults<DeviceActivityData>) async -> UsageSummary {
        var summary = UsageSummary()
        summary.secondsPerReel = SharedState.config.secondsPerReel

        var byApp: [String: AppUsage] = [:]
        for await deviceData in data {
            for await segment in deviceData.activitySegments {
                summary.total += segment.totalActivityDuration
                for await category in segment.categories {
                    for await report in category.applications {
                        let app = report.application
                        let name = app.localizedDisplayName ?? app.bundleIdentifier ?? "App"
                        let key = app.bundleIdentifier ?? name
                        let previous = byApp[key]
                        byApp[key] = AppUsage(
                            id: key,
                            name: name,
                            duration: (previous?.duration ?? 0) + report.totalActivityDuration,
                            pickups: (previous?.pickups ?? 0) + report.numberOfPickups
                        )
                    }
                }
            }
        }
        summary.apps = byApp.values
            .filter { $0.duration >= 1 }
            .sorted { $0.duration > $1.duration }
        return summary
    }
}

struct TodayUsageView: View {
    let summary: UsageSummary

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack(alignment: .firstTextBaseline) {
                VStack(alignment: .leading, spacing: 2) {
                    Text(format(summary.total))
                        .font(.system(size: 34, weight: .bold, design: .rounded))
                    Text("in your selected apps today")
                        .font(.footnote)
                        .foregroundStyle(.secondary)
                }
                Spacer()
                VStack(alignment: .trailing, spacing: 2) {
                    Text("≈\(summary.estimatedReels)")
                        .font(.system(size: 22, weight: .semibold, design: .rounded))
                    Text("reels, time-based")
                        .font(.caption)
                        .foregroundStyle(.secondary)
                }
            }

            if summary.apps.isEmpty {
                Text("No use of your selected apps yet today.")
                    .font(.subheadline)
                    .foregroundStyle(.secondary)
            } else {
                let longest = summary.apps.first?.duration ?? 1
                ForEach(summary.apps.prefix(8)) { app in
                    VStack(alignment: .leading, spacing: 4) {
                        HStack {
                            Text(app.name).font(.subheadline)
                            Spacer()
                            Text(format(app.duration))
                                .font(.subheadline.monospacedDigit())
                                .foregroundStyle(.secondary)
                        }
                        GeometryReader { geo in
                            Capsule()
                                .fill(Color.purple.opacity(0.8))
                                .frame(width: max(4, geo.size.width * app.duration / max(longest, 1)))
                        }
                        .frame(height: 6)
                    }
                }
            }
        }
        .padding()
    }

    private func format(_ interval: TimeInterval) -> String {
        let minutes = Int(interval) / 60
        if minutes >= 60 {
            return "\(minutes / 60)h \(minutes % 60)m"
        }
        return "\(minutes)m"
    }
}
