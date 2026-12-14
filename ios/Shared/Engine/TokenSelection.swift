import Foundation
import ManagedSettings
import ReelcapCore

/// The user's chosen apps, categories and websites as opaque Screen Time
/// tokens. Uses ManagedSettings types only (no FamilyControls), so the
/// memory-limited monitor extension can load it cheaply.
struct TokenSelection: Codable, Equatable {
    var applications: Set<ApplicationToken> = []
    var categories: Set<ActivityCategoryToken> = []
    var webDomains: Set<WebDomainToken> = []

    var isEmpty: Bool { applications.isEmpty && categories.isEmpty && webDomains.isEmpty }
}

enum TokenStore {
    private static let key = "tokens.v1"

    static func load() -> TokenSelection {
        guard let data = AppGroup.defaults.data(forKey: key),
              let tokens = try? PropertyListDecoder().decode(TokenSelection.self, from: data)
        else { return TokenSelection() }
        return tokens
    }

    static func save(_ tokens: TokenSelection) {
        if let data = try? PropertyListEncoder().encode(tokens) {
            AppGroup.defaults.set(data, forKey: key)
        }
    }
}
