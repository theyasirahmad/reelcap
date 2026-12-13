// MARK: - FocusGuard iOS Main UI
// SwiftUI — requires iOS 16+
// Architecture: MVVM with @StateObject / @ObservedObject

import SwiftUI
import FamilyControls

struct ContentView: View {
    @StateObject private var blockingService = BlockingService()
    @State private var selectedTab: Tab = .dashboard

    enum Tab: String, CaseIterable {
        case dashboard = "Dashboard"
        case settings = "Settings"
        case about = "About"

        var iconName: String {
            switch self {
            case .dashboard: return "shield.fill"
            case .settings: return "gearshape.fill"
            case .about: return "info.circle.fill"
            }
        }
    }

    var body: some View {
        Group {
            if !blockingService.isAuthorized {
                PermissionSetupView(service: blockingService)
            } else {
                TabView(selection: $selectedTab) {
                    DashboardView(service: blockingService)
                        .tabItem {
                            Label("Dashboard", systemImage: "shield.fill")
                        }
                        .tag(Tab.dashboard)

                    SettingsView(service: blockingService)
                        .tabItem {
                            Label("Settings", systemImage: "gearshape.fill")
                        }
                        .tag(Tab.settings)

                    AboutView()
                        .tabItem {
                            Label("About", systemImage: "info.circle.fill")
                        }
                        .tag(Tab.about)
                }
                .accentColor(.indigo)
            }
        }
        .onAppear {
            blockingService.checkAuthorization()
            blockingService.loadSelectedApps()
        }
    }
}

// MARK: - Permission Setup

struct PermissionSetupView: View {
    let service: BlockingService

    var body: some View {
        VStack(spacing: 32) {
            Spacer()

            Image(systemName: "shield.lefthalf.filled")
                .font(.system(size: 80))
                .foregroundColor(.indigo)

            VStack(spacing: 12) {
                Text("FocusGuard")
                    .font(.largeTitle.bold())

                Text("Block doom scrolling. Count reels. Reclaim your time.")
                    .font(.body)
                    .foregroundColor(.secondary)
                    .multilineTextAlignment(.center)
                    .padding(.horizontal, 32)
            }

            VStack(alignment: .leading, spacing: 16) {
                PermissionRow(icon: "clock.arrow.circlepath", text: "Track time spent in social apps")
                PermissionRow(icon: "play.rectangle.fill", text: "Estimate reels watched (time ÷ avg duration)")
                PermissionRow(icon: "lock.shield.fill", text: "Block apps when your limit is reached")
                PermissionRow(icon: "iphone.slash", text: "No data leaves your device — ever")
            }
            .padding(24)
            .background(Color(.systemGray6))
            .cornerRadius(16)
            .padding(.horizontal)

            Button {
                Task { await service.requestAuthorization() }
            } label: {
                Text("Allow Screen Time Access")
                    .font(.headline)
                    .foregroundColor(.white)
                    .frame(maxWidth: .infinity)
                    .padding()
                    .background(Color.indigo)
                    .cornerRadius(14)
            }
            .padding(.horizontal)

            Text("FocusGuard uses Apple's Screen Time API (FamilyControls) to enforce limits. All data stays on your device.")
                .font(.caption)
                .foregroundColor(.secondary)
                .multilineTextAlignment(.center)
                .padding(.horizontal, 32)

            Spacer()
        }
    }
}

struct PermissionRow: View {
    let icon: String
    let text: String

    var body: some View {
        HStack(spacing: 16) {
            Image(systemName: icon)
                .foregroundColor(.indigo)
                .frame(width: 28)
            Text(text)
                .font(.subheadline)
        }
    }
}

// MARK: - Dashboard

struct DashboardView: View {
    @ObservedObject var service: BlockingService
    @State private var showingAppPicker = false

    var body: some View {
        NavigationView {
            ScrollView {
                VStack(spacing: 20) {

                    // ── Status Card ───────────────────────────────
                    StatusCard(service: service)

                    // ── Reel Counter Card ─────────────────────────
                    ReelCounterCard(service: service)

                    // ── App Picker ────────────────────────────────
                    AppPickerCard(service: service, showingPicker: $showingAppPicker)

                    // ── Quick Actions ─────────────────────────────
                    QuickActionsCard(service: service)
                }
                .padding()
            }
            .navigationTitle("FocusGuard")
            .navigationBarTitleDisplayMode(.large)
        }
        .familyActivityPicker(isPresented: $showingAppPicker, selection: $service.selectedApps)
        .onChange(of: service.selectedApps) { newSelection in
            service.saveSelectedApps(newSelection)
        }
    }
}

struct StatusCard: View {
    @ObservedObject var service: BlockingService

    var body: some View {
        VStack(spacing: 12) {
            HStack {
                VStack(alignment: .leading, spacing: 4) {
                    Text(service.config.isCooldownActive ? "Cooldown Active" : "Monitoring Active")
                        .font(.headline)
                    Text(service.config.isCooldownActive
                         ? "Apps blocked for \(service.cooldownTimeRemaining) more min"
                         : "Tracking your social media usage")
                        .font(.caption)
                        .foregroundColor(.secondary)
                }
                Spacer()
                Circle()
                    .fill(service.config.isCooldownActive ? Color.red : Color.green)
                    .frame(width: 14, height: 14)
            }
        }
        .padding()
        .background(Color(.systemGray6))
        .cornerRadius(16)
    }
}

struct ReelCounterCard: View {
    @ObservedObject var service: BlockingService

    // Note: On iOS, we cannot count individual reels via Screen Time API.
    // We show the estimated count based on time ÷ avg reel duration.
    var estimatedReelCount: Int {
        // Placeholder — in a real implementation, this would read
        // from DeviceActivity usage data via the shared app group
        return 0
    }

    var body: some View {
        VStack(spacing: 12) {
            HStack {
                Text("Estimated Reels Today")
                    .font(.headline)
                Spacer()
                Image(systemName: "play.circle.fill")
                    .foregroundColor(.indigo)
            }

            HStack(alignment: .firstTextBaseline, spacing: 4) {
                Text("\(estimatedReelCount)")
                    .font(.system(size: 48, weight: .bold, design: .rounded))
                Text("/ \(service.config.reelLimitCount)")
                    .font(.title3)
                    .foregroundColor(.secondary)
            }

            ProgressView(value: Double(estimatedReelCount),
                        total: Double(service.config.reelLimitCount))
                .progressViewStyle(.linear)
                .tint(estimatedReelCount > Int(Double(service.config.reelLimitCount) * 0.8) ? .red : .indigo)

            Text("⚠️ iOS estimates reels from time spent. Install on Android for exact reel counting.")
                .font(.caption2)
                .foregroundColor(.secondary)
                .multilineTextAlignment(.center)
        }
        .padding()
        .background(Color(.systemGray6))
        .cornerRadius(16)
    }
}

struct AppPickerCard: View {
    @ObservedObject var service: BlockingService
    @Binding var showingPicker: Bool

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            Text("Blocked Apps")
                .font(.headline)

            if service.selectedApps.applicationTokens.isEmpty &&
               service.selectedApps.categoryTokens.isEmpty {
                Text("No apps selected. Tap to choose which apps to block.")
                    .font(.caption)
                    .foregroundColor(.secondary)
            } else {
                Text("\(service.selectedApps.applicationTokens.count) apps selected")
                    .font(.subheadline)
                    .foregroundColor(.indigo)
            }

            Button {
                showingPicker = true
            } label: {
                HStack {
                    Image(systemName: "plus.circle.fill")
                    Text("Choose Apps to Block")
                }
                .font(.subheadline.bold())
                .foregroundColor(.white)
                .frame(maxWidth: .infinity)
                .padding(.vertical, 12)
                .background(Color.indigo)
                .cornerRadius(10)
            }
        }
        .padding()
        .background(Color(.systemGray6))
        .cornerRadius(16)
    }
}

struct QuickActionsCard: View {
    @ObservedObject var service: BlockingService

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            Text("Quick Actions")
                .font(.headline)

            HStack(spacing: 12) {
                Button {
                    Task { await service.applyBlockingRules() }
                } label: {
                    QuickActionButton(title: "Block Now", icon: "lock.fill", color: .red)
                }

                Button {
                    service.allowTemporaryAccess(durationMinutes: 5)
                } label: {
                    QuickActionButton(title: "5 min Grace", icon: "clock.fill", color: .orange)
                }

                if service.config.isCooldownActive {
                    Button {
                        // Requires PIN to end cooldown early
                        service.endCooldown()
                    } label: {
                        QuickActionButton(title: "End Cooldown", icon: "checkmark.circle.fill", color: .green)
                    }
                }
            }
        }
        .padding()
        .background(Color(.systemGray6))
        .cornerRadius(16)
    }
}

struct QuickActionButton: View {
    let title: String
    let icon: String
    let color: Color

    var body: some View {
        VStack(spacing: 8) {
            Image(systemName: icon)
                .font(.title2)
                .foregroundColor(color)
            Text(title)
                .font(.caption.bold())
                .foregroundColor(.primary)
        }
        .frame(maxWidth: .infinity)
        .padding(.vertical, 12)
        .background(color.opacity(0.1))
        .cornerRadius(10)
    }
}

// MARK: - Settings

struct SettingsView: View {
    @ObservedObject var service: BlockingService
    @State private var showingPinSetup = false

    var body: some View {
        NavigationView {
            Form {
                Section("Time Limits") {
                    Toggle("Time-based blocking", isOn: $service.config.timeLimitEnabled)

                    if service.config.timeLimitEnabled {
                        Stepper("Daily limit: \(service.config.dailyTimeLimitMinutes) min",
                                value: $service.config.dailyTimeLimitMinutes,
                                in: 5...480, step: 5)
                    }
                }

                Section("Reel Counter (Estimated)") {
                    Toggle("Reel counting", isOn: $service.config.reelLimitEnabled)

                    if service.config.reelLimitEnabled {
                        Stepper("Reel limit: \(service.config.reelLimitCount)",
                                value: $service.config.reelLimitCount,
                                in: 10...500, step: 10)

                        Stepper("Avg reel duration: \(service.config.averageReelDurationSeconds)s",
                                value: $service.config.averageReelDurationSeconds,
                                in: 5...60, step: 5)

                        Stepper("Cooldown: \(service.config.reelCooldownMinutes) min",
                                value: $service.config.reelCooldownMinutes,
                                in: 5...120, step: 5)
                    }
                }

                Section("PIN Protection") {
                    Toggle("PIN required to disable", isOn: $service.config.pinEnabled)

                    if service.config.pinEnabled {
                        Button("Change PIN") {
                            showingPinSetup = true
                        }
                    }
                }

                Section {
                    Button("Save Settings") {
                        service.updateConfig(service.config)
                    }
                    .foregroundColor(.indigo)
                }
            }
            .navigationTitle("Settings")
        }
    }
}

// MARK: - About

struct AboutView: View {
    var body: some View {
        NavigationView {
            List {
                Section("FocusGuard") {
                    Label("Version 1.0.0", systemImage: "info.circle")
                    Link(destination: URL(string: "https://github.com/theyasirahmad/block-social-media")!) {
                        Label("Source Code (GitHub)", systemImage: "chevron.left.forwardslash.chevron.right")
                    }
                    Link(destination: URL(string: "https://theyasirahmad.github.io/block-social-media/privacy")!) {
                        Label("Privacy Policy", systemImage: "lock.shield")
                    }
                }

                Section("iOS Limitations") {
                    Label {
                        VStack(alignment: .leading, spacing: 4) {
                            Text("Reel counting is estimated on iOS")
                                .font(.subheadline.bold())
                            Text("Apple's Screen Time API does not expose scroll events. We estimate reel count from time spent ÷ average reel duration. Install on Android for exact per-reel counting.")
                                .font(.caption)
                                .foregroundColor(.secondary)
                        }
                    } icon: {
                        Image(systemName: "exclamationmark.triangle.fill")
                            .foregroundColor(.orange)
                    }

                    Label {
                        VStack(alignment: .leading, spacing: 4) {
                            Text("Cannot block specific features")
                                .font(.subheadline.bold())
                            Text("iOS blocks entire apps, not individual features (Reels vs DMs). This is an Apple platform limitation.")
                                .font(.caption)
                                .foregroundColor(.secondary)
                        }
                    } icon: {
                        Image(systemName: "xmark.circle.fill")
                            .foregroundColor(.red)
                    }
                }

                Section("Open Source") {
                    Text("FocusGuard is open source and community-driven. Contributions welcome on GitHub.")
                        .font(.caption)
                        .foregroundColor(.secondary)
                }
            }
            .navigationTitle("About")
        }
    }
}

#Preview {
    ContentView()
}
