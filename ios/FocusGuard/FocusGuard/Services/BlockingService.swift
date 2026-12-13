// MARK: - FocusGuard iOS Blocking Service
// Uses ManagedSettings to enforce app restrictions via Screen Time API
// Requires: FamilyControls entitlement from Apple

import Foundation
import FamilyControls
import ManagedSettings
import DeviceActivity
import Combine

@MainActor
final class BlockingService: ObservableObject {

    // ── Published state ───────────────────────────────────────────
    @Published var isAuthorized: Bool = false
    @Published var config: FocusConfig = FocusConfig.load()
    @Published var selectedApps: FamilyActivitySelection = FamilyActivitySelection()
    @Published var cooldownTimeRemaining: Int = 0 // minutes

    // ── ManagedSettings store ─────────────────────────────────────
    // Shared store: writable from main app + DeviceActivity extension
    private let store = ManagedSettingsStore(named: ManagedSettingsStore.Name("focusguard"))

    // ── DeviceActivity center ─────────────────────────────────────
    private let activityCenter = DeviceActivityCenter()

    // ── Cooldown timer ────────────────────────────────────────────
    private var cooldownTimer: Timer?

    // MARK: - Authorization

    /// Request Screen Time / FamilyControls authorization
    /// Must be called on first launch and shown to the user with an explanation
    func requestAuthorization() async {
        do {
            try await AuthorizationCenter.shared.requestAuthorization(for: .individual)
            isAuthorized = AuthorizationCenter.shared.authorizationStatus == .approved
        } catch {
            isAuthorized = false
            print("[FocusGuard] Authorization failed: \(error)")
        }
    }

    func checkAuthorization() {
        isAuthorized = AuthorizationCenter.shared.authorizationStatus == .approved
    }

    // MARK: - App Selection

    /// Save the user's selected apps (via FamilyActivityPicker)
    func saveSelectedApps(_ selection: FamilyActivitySelection) {
        selectedApps = selection
        // Persist selection data
        if let data = try? NSKeyedArchiver.archivedData(withRootObject: selection, requiringSecureCoding: true) {
            UserDefaults.standard.set(data, forKey: "focusguard_selected_apps")
        }
        // Re-apply blocking with new selection
        Task { await applyBlockingRules() }
    }

    func loadSelectedApps() {
        guard
            let data = UserDefaults.standard.data(forKey: "focusguard_selected_apps"),
            let selection = try? NSKeyedUnarchiver.unarchivedObject(ofClass: FamilyActivitySelection.self, from: data)
        else { return }
        selectedApps = selection
    }

    // MARK: - Blocking Rules

    /// Apply ManagedSettings restrictions for the selected apps
    func applyBlockingRules() async {
        guard isAuthorized else { return }

        // Block application launch for selected apps
        store.application.blockedApplications = selectedApps.applicationTokens
        store.webContent.blockedByFilter = .specific(BundledCategory.allCases.isEmpty ? nil : nil)

        // Block entire categories if user chose them
        store.application.blockedApplicationCategoryTokens = selectedApps.categoryTokens
    }

    /// Remove all blocking restrictions (e.g. during grace period or cooldown end)
    func removeBlockingRules() {
        store.clearAllSettings()
    }

    /// Temporarily allow access (grace period)
    func allowTemporaryAccess(durationMinutes: Int) {
        removeBlockingRules()

        // Re-apply after the grace period
        let deadline = DispatchTime.now() + .seconds(durationMinutes * 60)
        DispatchQueue.main.asyncAfter(deadline: deadline) { [weak self] in
            Task { await self?.applyBlockingRules() }
        }
    }

    // MARK: - DeviceActivity Monitoring (Time-Based Limits)

    /// Start monitoring daily usage. When the threshold is hit,
    /// the DeviceActivityMonitor extension fires and enforces the block.
    func startDailyMonitoring() throws {
        guard isAuthorized else { return }

        let schedule = DeviceActivitySchedule(
            intervalStart: DateComponents(hour: 0, minute: 0),
            intervalEnd: DateComponents(hour: 23, minute: 59),
            repeats: true
        )

        // The event fires when the app group hits the time threshold
        let timeLimitInSeconds = Double(config.dailyTimeLimitMinutes * 60)
        let event = DeviceActivityEvent(
            applications: selectedApps.applicationTokens,
            categories: selectedApps.categoryTokens,
            threshold: DateComponents(second: Int(timeLimitInSeconds)),
            includesPastActivity: false
        )

        // The reel heuristic fires at estimated-reel-count threshold
        // 100 reels × 15 seconds/reel = 1500 seconds ≈ 25 minutes
        let reelHeuristicSeconds = config.reelLimitCount * config.averageReelDurationSeconds
        let reelEvent = DeviceActivityEvent(
            applications: selectedApps.applicationTokens,
            categories: selectedApps.categoryTokens,
            threshold: DateComponents(second: reelHeuristicSeconds),
            includesPastActivity: false
        )

        let monitorName = DeviceActivityName(MonitorInterval.daily.rawValue)
        try activityCenter.startMonitoring(
            monitorName,
            during: schedule,
            events: [
                DeviceActivityEvent.Name("time_limit"): event,
                DeviceActivityEvent.Name("reel_heuristic"): reelEvent
            ]
        )
    }

    func stopDailyMonitoring() {
        activityCenter.stopMonitoring([DeviceActivityName(MonitorInterval.daily.rawValue)])
    }

    // MARK: - Cooldown

    func activateCooldown() {
        let cooldownDuration = Double(config.reelCooldownMinutes * 60)
        config.cooldownUntilEpoch = Date().timeIntervalSince1970 + cooldownDuration
        config.save()

        // Block apps during cooldown via ManagedSettings
        Task { await applyBlockingRules() }

        // Start countdown timer
        startCooldownCountdown()
    }

    func endCooldown() {
        config.cooldownUntilEpoch = 0
        config.save()
        cooldownTimer?.invalidate()
        cooldownTimeRemaining = 0

        // Decide whether to remove blocking based on time-based limit
        // (if daily time limit is also active, keep blocking)
        // For now, remove blocking — the DeviceActivity monitor will re-apply if needed
        removeBlockingRules()
    }

    private func startCooldownCountdown() {
        cooldownTimer?.invalidate()
        cooldownTimeRemaining = config.cooldownRemainingMinutes

        cooldownTimer = Timer.scheduledTimer(withTimeInterval: 60, repeats: true) { [weak self] _ in
            guard let self = self else { return }
            Task { @MainActor in
                if self.config.isCooldownActive {
                    self.cooldownTimeRemaining = self.config.cooldownRemainingMinutes
                } else {
                    self.endCooldown()
                }
            }
        }
    }

    // MARK: - PIN Protection

    func validatePin(_ pin: String) -> Bool {
        guard config.pinEnabled, !config.pinHashSHA256.isEmpty else { return true }
        let hash = sha256(pin)
        return hash == config.pinHashSHA256
    }

    func setPin(_ pin: String) {
        config.pinHashSHA256 = sha256(pin)
        config.pinEnabled = !pin.isEmpty
        config.save()
    }

    private func sha256(_ input: String) -> String {
        guard let data = input.data(using: .utf8) else { return "" }
        var hash = [UInt8](repeating: 0, count: Int(CC_SHA256_DIGEST_LENGTH))
        data.withUnsafeBytes {
            _ = CC_SHA256($0.baseAddress, CC_LONG(data.count), &hash)
        }
        return hash.map { String(format: "%02x", $0) }.joined()
    }

    // MARK: - Config Updates

    func updateConfig(_ newConfig: FocusConfig) {
        config = newConfig
        config.save()

        // Re-apply monitoring with updated limits
        try? startDailyMonitoring()
    }
}

// MARK: - CC_SHA256 bridging
// Import CommonCrypto for SHA-256 (available without additional packages)
import CommonCrypto
