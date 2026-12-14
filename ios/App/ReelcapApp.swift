import SwiftUI
import ReelcapCore

@main
struct ReelcapApp: App {
    @StateObject private var model = AppModel()

    var body: some Scene {
        WindowGroup {
            RootView()
                .environmentObject(model)
                .tint(.purple)
        }
    }
}

struct RootView: View {
    @EnvironmentObject private var model: AppModel
    @Environment(\.scenePhase) private var scenePhase

    var body: some View {
        Group {
            if model.isReady {
                MainTabView()
            } else {
                OnboardingView()
            }
        }
        .onChange(of: scenePhase) { _, phase in
            if phase == .active { model.reconcile() }
        }
    }
}

struct MainTabView: View {
    @EnvironmentObject private var model: AppModel

    var body: some View {
        TabView {
            DashboardView()
                .tabItem { Label("Today", systemImage: "hourglass") }
            SettingsView()
                .tabItem { Label("Settings", systemImage: "slider.horizontal.3") }
        }
        .alert("Limit locked",
               isPresented: Binding(get: { model.lockNotice != nil },
                                    set: { if !$0 { model.lockNotice = nil } })) {
            Button("OK", role: .cancel) { model.lockNotice = nil }
        } message: {
            Text(model.lockNotice ?? "")
        }
    }
}
