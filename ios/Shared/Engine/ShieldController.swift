import ManagedSettings
import ReelcapCore

extension ManagedSettingsStore.Name {
    /// Shield applied for the length of a cooldown.
    static let cooldown = Self("cooldown")
    /// Shield applied when the daily limit is reached. Cleared at midnight.
    static let daily = Self("daily")
}

/// Applies or lifts shields. Shields only: the app never hides apps
/// (`blockedApplications`), which App Review has rejected under 2.5.1.
/// Each reason has its own named store, so lifting one never removes the other.
enum ShieldController {

    static func shield(_ tokens: TokenSelection, in name: ManagedSettingsStore.Name) {
        let store = ManagedSettingsStore(named: name)
        store.shield.applications = tokens.applications.isEmpty ? nil : tokens.applications
        store.shield.applicationCategories = tokens.categories.isEmpty
            ? nil
            : ShieldSettings.ActivityCategoryPolicy.specific(tokens.categories)
        store.shield.webDomains = tokens.webDomains.isEmpty ? nil : tokens.webDomains
        store.shield.webDomainCategories = tokens.categories.isEmpty
            ? nil
            : ShieldSettings.ActivityCategoryPolicy.specific(tokens.categories)
    }

    static func clear(_ name: ManagedSettingsStore.Name) {
        ManagedSettingsStore(named: name).clearAllSettings()
    }
}
