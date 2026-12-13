// MARK: - FocusGuard DeviceActivity Monitor Extension
// This extension runs OUT OF PROCESS (Apple's security sandbox)
// It is invoked by the system when usage thresholds are reached.
// It can apply ManagedSettings restrictions WITHOUT needing the main app to be running.
//
// Add this as a "Device Activity Monitor Extension" target in Xcode.
// Bundle ID: com.vertus.focusguard.monitor
// Parent app: com.vertus.focusguard

import DeviceActivity
import ManagedSettings
import Foundation

@objc(FocusGuardMonitor)
final class FocusGuardMonitor: DeviceActivityMonitor {

    // The store name MUST match the one used in the main app's BlockingService
    private let store = ManagedSettingsStore(named: ManagedSettingsStore.Name("focusguard"))

    // MARK: - DeviceActivity Callbacks

    /// Called when a DeviceActivityEvent threshold is reached
    override func eventDidReachThreshold(
        _ event: DeviceActivityEvent.Name,
        activity: DeviceActivityName
    ) {
        switch event.rawValue {
        case "time_limit":
            // Daily time limit reached — block apps
            handleTimeLimitReached()

        case "reel_heuristic":
            // Estimated reel count reached — activate cooldown
            handleReelLimitReached()

        default:
            break
        }
    }

    /// Called at the start of a new monitoring interval (midnight reset)
    override func intervalDidStart(for activity: DeviceActivityName) {
        // New day — clear cooldown if it's from yesterday
        clearExpiredCooldown()
    }

    /// Called at the end of a monitoring interval (11:59 PM)
    override func intervalDidEnd(for activity: DeviceActivityName) {
        // Interval ended — restrictions lift automatically at midnight
        // No action needed; the next intervalDidStart will be a clean slate
    }

    // MARK: - Enforcement Logic

    private func handleTimeLimitReached() {
        let config = FocusConfig.load()
        guard config.timeLimitEnabled else { return }

        // Load persisted app selection
        guard let data = UserDefaults.standard.data(forKey: "focusguard_selected_apps"),
              let selection = try? NSKeyedUnarchiver.unarchivedObject(
                ofClass: FamilyActivitySelection.self, from: data
              ) else { return }

        // Block the selected apps via ManagedSettings
        // This takes effect immediately without user interaction
        store.application.blockedApplications = selection.applicationTokens
        store.application.blockedApplicationCategoryTokens = selection.categoryTokens

        // Post a local notification
        postNotification(
            title: "FocusGuard — Time Limit Reached",
            body: "You've reached your daily limit for social media. Apps are blocked until midnight."
        )
    }

    private func handleReelLimitReached() {
        let config = FocusConfig.load()
        guard config.reelLimitEnabled else { return }

        // Activate cooldown
        var mutableConfig = config
        let cooldownDuration = Double(config.reelCooldownMinutes * 60)
        mutableConfig.cooldownUntilEpoch = Date().timeIntervalSince1970 + cooldownDuration
        mutableConfig.save()

        // Block apps during cooldown
        guard let data = UserDefaults.standard.data(forKey: "focusguard_selected_apps"),
              let selection = try? NSKeyedUnarchiver.unarchivedObject(
                ofClass: FamilyActivitySelection.self, from: data
              ) else { return }

        store.application.blockedApplications = selection.applicationTokens
        store.application.blockedApplicationCategoryTokens = selection.categoryTokens

        postNotification(
            title: "FocusGuard — Reel Limit Reached",
            body: "You've estimated ~\(config.reelLimitCount) reels. Apps are blocked for \(config.reelCooldownMinutes) minutes."
        )
    }

    private func clearExpiredCooldown() {
        var config = FocusConfig.load()
        if !config.isCooldownActive {
            config.cooldownUntilEpoch = 0
            config.save()
            // Clear blocking restrictions — new day
            store.clearAllSettings()
        }
    }

    // MARK: - Local Notifications

    private func postNotification(title: String, body: String) {
        // Note: DeviceActivity extensions CAN post local notifications
        // by writing to a shared container that the main app reads.
        // UNUserNotificationCenter.current() is NOT available in extensions directly.
        // Use App Groups to communicate to the main app for notification posting.

        let defaults = UserDefaults(suiteName: "group.com.vertus.focusguard")
        defaults?.set([
            "title": title,
            "body": body,
            "timestamp": Date().timeIntervalSince1970
        ], forKey: "pending_notification")
    }
}
