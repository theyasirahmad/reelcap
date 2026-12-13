import Combine
import FamilyControls
import Foundation
import UserNotifications

/// App-wide state. Settings are written to the App Group so the extensions
/// can read them, then monitoring is re-applied.
@MainActor
final class AppModel: ObservableObject {

    @Published private(set) var authorizationStatus: AuthorizationStatus
    @Published var selection: FamilyActivitySelection
    @Published var config: FocusConfig
    @Published var onboardingComplete: Bool
    @Published var lastError: String?

    private var cancellables = Set<AnyCancellable>()

    init() {
        authorizationStatus = AuthorizationCenter.shared.authorizationStatus
        selection = SelectionStore.load()
        config = SharedState.config
        onboardingComplete = SharedState.onboardingComplete

        AuthorizationCenter.shared.$authorizationStatus
            .receive(on: RunLoop.main)
            .sink { [weak self] status in self?.authorizationStatus = status }
            .store(in: &cancellables)

        // Persist and re-apply when the user changes settings. Debounced so a
        // stepper held down doesn't restart monitoring dozens of times.
        $config
            .dropFirst()
            .removeDuplicates()
            .debounce(for: .milliseconds(800), scheduler: RunLoop.main)
            .sink { [weak self] config in
                SharedState.config = config
                self?.applySchedules()
            }
            .store(in: &cancellables)

        $selection
            .dropFirst()
            .removeDuplicates()
            .sink { [weak self] selection in
                SelectionStore.save(selection)
                self?.applySchedules()
            }
            .store(in: &cancellables)
    }

    var isAuthorized: Bool { authorizationStatus == .approved }

    var isReady: Bool { onboardingComplete && isAuthorized }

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
        onboardingComplete = true
        SharedState.onboardingComplete = true
        applySchedules()
    }

    func applySchedules() {
        guard onboardingComplete, isAuthorized else { return }
        do {
            try BudgetEngine.applyAll(config: config, tokens: selection.tokens)
            lastError = nil
        } catch {
            lastError = error.localizedDescription
        }
    }

    /// Called whenever the app comes to the foreground.
    func reconcile() {
        authorizationStatus = AuthorizationCenter.shared.authorizationStatus
        guard isReady else { return }
        BudgetEngine.reconcile()
        objectWillChange.send()
    }
}
