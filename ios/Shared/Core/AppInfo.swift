import Foundation
import ReelcapCore

/// The app's name and identifiers, read from Info.plist at runtime.
///
/// The values come from build settings in ios/project.yml
/// (APP_DISPLAY_NAME, BUNDLE_ID_PREFIX, APP_GROUP_ID). To rename the app,
/// change them there; nothing user-facing is hardcoded in Swift.
/// Every target's Info.plist carries the `AppDisplayName` and
/// `AppGroupIdentifier` keys, so this works inside extensions too.
enum AppInfo {
    static let displayName: String = string(for: "AppDisplayName") ?? "App"

    static let appGroupIdentifier: String? = string(for: "AppGroupIdentifier")

    private static func string(for key: String) -> String? {
        guard let value = Bundle.main.object(forInfoDictionaryKey: key) as? String,
              !value.isEmpty, !value.contains("$(") else { return nil }
        return value
    }
}
