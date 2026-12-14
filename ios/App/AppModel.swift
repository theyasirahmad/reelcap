import Combine
import FamilyControls
import Foundation
import SwiftUI
import UserNotifications
import ReelcapCore

/// App-wide state. Settings are written to the App Group so the extensions
/// can read them, then monitoring is updated through BudgetEngine.
///
/// Commitment lock: while a cooldown runs, or after the daily limit is
/// reached (until midnight), weakening changes are refused here, even if a
/// view forgets to disable a control.
@MainActor
final class AppModel: ObservableObject {

    @Published private(set) var authorizationStatus: AuthorizationStatus
    @Published private(set) var selection: FamilyActivitySelection
    @Published var config: FocusConfig
    @Published private(set) var onboardingComplete: Bool
    @Published var lastError: String?
    /// Shown briefly when a weakening change was refused.
    @Published var lockNotice: String?

    /// Settings and selection as last applied to the system.
    private var appliedConfig: FocusConfig
    private var appliedTokens: TokenSelection
    private var cancellables = Set<AnyCancellable>()

    init() {
        authorizationStatus = AuthorizationCenter.shared.authorizationStatus
        let selection = SelectionStore.load()
        let config = SharedState.config
        self.selection = selection
        self.config = config
        appliedConfig = config
        appliedTokens = selection.tokens
        onboardingComplete = SharedState.onboardingComplete

        AuthorizationCenter.shared.$authorizationStatus
            .receive(on: RunLoop.main)
            .sink { [weak self] status in self?.authorizationStatus = status }
            .store(in: &cancellables)

        // Debounced so a held-down stepper doesn't restart monitoring
        // dozens of times.
        $config
            .dropFirst()
            .removeDuplicates()
            .debounce(for: .milliseconds(800), scheduler: RunLoop.main)
            .sink { [weak self] config in self?.commit(config) }
            .store(in: &cancellables)
    }

    var isAuthorized: Bool { authorizationStatus == .approved }

    var isReady: Bool { onboardingComplete && isAuthorized }

    // MARK: Commitment lock

    func commitmentLock(now: Date = Date()) -> CommitmentLock {
        guard onboardingComplete else { return .unlocked }
        return SharedState.commitmentLock(now: now)
    }

    func isLocked(now: Date = Date()) -> Bool {
        commitmentLock(now: now).isLocked(now: now)
    }

    /// Whether a control may move in a direction right now.
    func allows(_ setting: LimitSetting, increase: Bool, now: Date = Date()) -> Bool {
        !(isLocked(now: now) && CommitmentLock.weakens(setting, increase: increase))
    }

    // MARK: Settings

    private func commit(_ requested: FocusConfig) {
        var next = requested.clamped()
        let now = Date()
        let lock = commitmentLock(now: now)
        if lock.isLocked(now: now) {
            let enforced = CommitmentLock.enforce(old: appliedConfig, new: next)
            if enforced != next {
                next = enforced
                lockNotice = "Loosening limits is paused during a cooldown or after your daily limit. \(lock.availabilityText(now: now) ?? "")."
            }
        }
        if next != config {
            config = next
        }
        guard next != appliedConfig else { return }

        let old = appliedConfig
        SharedState.config = next
        appliedConfig = next
        apply(old: old, new: next, tokensChanged: false)
    }

    // MARK: Selection

    /// Binding for FamilyActivityPicker. While locked, apps can be added but
    /// not removed: removed items are put back.
    var selectionBinding: Binding<FamilyActivitySelection> {
        Binding(
            get: { self.selection },
            set: { self.updateSelection($0) }
        )
    }

    func updateSelection(_ requested: FamilyActivitySelection) {
        var next = requested
        let now = Date()
        let lock = commitmentLock(now: now)
        if lock.isLocked(now: now) {
            let old = selection
            let removes = CommitmentLock.removesItems(from: old.applicationTokens, to: next.applicationTokens)
                || CommitmentLock.removesItems(from: old.categoryTokens, to: next.categoryTokens)
                || CommitmentLock.removesItems(from: old.webDomainTokens, to: next.webDomainTokens)
            if removes {
                next.applicationTokens = CommitmentLock.lockedSelection(old: old.applicationTokens, new: next.applicationTokens)
                next.categoryTokens = CommitmentLock.lockedSelection(old: old.categoryTokens, new: next.categoryTokens)
                next.webDomainTokens = CommitmentLock.lockedSelection(old: old.webDomainTokens, new: next.webDomainTokens)
                lockNotice = "Removing apps is paused during a cooldown or after your daily limit. \(lock.availabilityText(now: now) ?? "")."
            }
        }

        selection = next
        SelectionStore.save(next)
        let tokens = next.tokens
        guard tokens != appliedTokens else { return }
        appliedTokens = tokens
        apply(old: appliedConfig, new: appliedConfig, tokensChanged: true)
    }

    // MARK: Actions

    func requestAuthorization() async {
        do {
            try await AuthorizationCenter.shared.requestAuthorization(for: .individual)
            lastError = nil
        } catch {
            lastError = "Screen Time access wasn't granted. \(AppInfo.displayName) can't pause apps without it. (\(error.localizedDescription))"
        }
        authorizationStatus = AuthorizationCenter.shared.authorizationStatus
    }

    func requestNotificationPermission() async {
        _ = try? await UNUserNotificationCenter.current()
            .requestAuthorization(options: [.alert, .sound])
    }

    func completeOnboarding() {
        SharedState.config = config
        SelectionStore.save(selection)
        appliedConfig = config
        appliedTokens = selection.tokens
        onboardingComplete = true
        SharedState.onboardingComplete = true
        apply(old: nil, new: config, tokensChanged: true)
    }

    /// Called whenever the app comes to the foreground.
    func reconcile() {
        authorizationStatus = AuthorizationCenter.shared.authorizationStatus
        guard isReady else { return }
        BudgetEngine.reconcile()
        objectWillChange.send()
    }

    private func apply(old: FocusConfig?, new: FocusConfig, tokensChanged: Bool) {
        guard onboardingComplete, isAuthorized else { return }
        do {
            try BudgetEngine.apply(old: old, new: new, tokens: appliedTokens, tokensChanged: tokensChanged)
            lastError = nil
        } catch {
            lastError = error.localizedDescription
        }
    }
}
