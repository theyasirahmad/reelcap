import DeviceActivity
import Foundation
import ManagedSettings
import ReelcapCore

/// Called by iOS, out of process, when a monitored interval starts or ends
/// or a usage threshold is reached.
///
/// iOS kills this extension above about 6 MB of memory. It links only
/// Foundation, DeviceActivity, ManagedSettings and UserNotifications (no
/// SwiftUI, no FamilyControls) and reads only small App Group values.
/// All logic lives in BudgetEngine.
class DeviceActivityMonitorExtension: DeviceActivityMonitor {

    override func intervalDidStart(for activity: DeviceActivityName) {
        super.intervalDidStart(for: activity)
        BudgetEngine.handleIntervalStart(activity)
    }

    override func eventDidReachThreshold(_ event: DeviceActivityEvent.Name,
                                         activity: DeviceActivityName) {
        super.eventDidReachThreshold(event, activity: activity)
        BudgetEngine.handleThreshold(event, activity: activity)
    }
}
