import FamilyControls
import Foundation
import ReelcapCore

/// Stores the FamilyActivityPicker selection (so the picker can show it
/// again) and mirrors its tokens into TokenStore for the extensions.
/// Tokens are opaque: the app never learns which apps were picked.
enum SelectionStore {
    private static let key = "selection.v1"

    static func load() -> FamilyActivitySelection {
        guard let data = AppGroup.defaults.data(forKey: key),
              let selection = try? JSONDecoder().decode(FamilyActivitySelection.self, from: data)
        else { return FamilyActivitySelection() }
        return selection
    }

    static func save(_ selection: FamilyActivitySelection) {
        if let data = try? JSONEncoder().encode(selection) {
            AppGroup.defaults.set(data, forKey: key)
        }
        TokenStore.save(selection.tokens)
    }
}

extension FamilyActivitySelection {
    var tokens: TokenSelection {
        TokenSelection(applications: applicationTokens,
                       categories: categoryTokens,
                       webDomains: webDomainTokens)
    }

    var isEmpty: Bool { tokens.isEmpty }

    var summary: String {
        var parts: [String] = []
        if !applicationTokens.isEmpty {
            parts.append("\(applicationTokens.count) app\(applicationTokens.count == 1 ? "" : "s")")
        }
        if !categoryTokens.isEmpty {
            parts.append("\(categoryTokens.count) categor\(categoryTokens.count == 1 ? "y" : "ies")")
        }
        if !webDomainTokens.isEmpty {
            parts.append("\(webDomainTokens.count) website\(webDomainTokens.count == 1 ? "" : "s")")
        }
        return parts.isEmpty ? "Nothing selected" : parts.joined(separator: ", ")
    }
}
