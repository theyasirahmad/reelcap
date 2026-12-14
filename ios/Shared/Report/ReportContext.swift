import DeviceActivity
import SwiftUI
import ReelcapCore

// Shared by the app (which embeds the report) and the report extension
// (which renders it). The raw values must match.
extension DeviceActivityReport.Context {
    static let todayUsage = Self("Today Usage")
}
