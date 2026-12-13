// MARK: - FocusGuard iOS App Entry Point
// Minimum deployment target: iOS 16.0
// Requires Xcode 15+
//
// Required capabilities in Signing & Capabilities:
//   - Family Controls (requires Apple entitlement request)
//   - Push Notifications (for cooldown alerts)
//   - App Groups: group.com.vertus.focusguard (shared with Extension)
//
// Info.plist entries required:
//   NSUserNotificationsUsageDescription — "FocusGuard sends alerts when your screen time limit is reached."
//   NSFaceIDUsageDescription (optional) — if adding Face ID for PIN

import SwiftUI
import FamilyControls
import UserNotifications

@main
struct FocusGuardApp: App {

    @UIApplicationDelegateAdaptor(AppDelegate.self) var appDelegate

    var body: some Scene {
        WindowGroup {
            ContentView()
        }
    }
}

// MARK: - App Delegate

final class AppDelegate: NSObject, UIApplicationDelegate, UNUserNotificationCenterDelegate {

    func application(
        _ application: UIApplication,
        didFinishLaunchingWithOptions launchOptions: [UIApplication.LaunchOptionsKey: Any]? = nil
    ) -> Bool {

        // Request notification permission for cooldown alerts
        requestNotificationPermission()

        // Listen for pending notifications from the extension (via App Group)
        checkPendingNotificationsFromExtension()

        return true
    }

    private func requestNotificationPermission() {
        UNUserNotificationCenter.current().delegate = self
        UNUserNotificationCenter.current().requestAuthorization(
            options: [.alert, .sound, .badge]
        ) { granted, error in
            if let error = error {
                print("[FocusGuard] Notification permission error: \(error)")
            }
        }
    }

    /// The DeviceActivity extension writes notifications to a shared App Group.
    /// We pick them up here and post them via UNUserNotificationCenter.
    func checkPendingNotificationsFromExtension() {
        let defaults = UserDefaults(suiteName: "group.com.vertus.focusguard")
        guard
            let pending = defaults?.dictionary(forKey: "pending_notification"),
            let title = pending["title"] as? String,
            let body = pending["body"] as? String
        else { return }

        let content = UNMutableNotificationContent()
        content.title = title
        content.body = body
        content.sound = .default

        let request = UNNotificationRequest(
            identifier: UUID().uuidString,
            content: content,
            trigger: nil // deliver immediately
        )

        UNUserNotificationCenter.current().add(request) { _ in
            defaults?.removeObject(forKey: "pending_notification")
        }
    }

    func userNotificationCenter(
        _ center: UNUserNotificationCenter,
        willPresent notification: UNNotification,
        withCompletionHandler completionHandler: @escaping (UNNotificationPresentationOptions) -> Void
    ) {
        // Show notification even when app is in foreground
        completionHandler([.banner, .sound])
    }
}
