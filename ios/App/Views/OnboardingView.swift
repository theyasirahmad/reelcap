import FamilyControls
import SwiftUI
import ReelcapCore

/// Explains what Reelcap does and what iOS allows, then asks for Screen
/// Time access and lets the user choose apps.
struct OnboardingView: View {
    @EnvironmentObject private var model: AppModel
    @State private var page = 0
    @State private var showPicker = false
    @State private var isRequesting = false

    private let lastPage = 3

    var body: some View {
        VStack(spacing: 0) {
            TabView(selection: $page) {
                introPage.tag(0)
                howItWorksPage.tag(1)
                privacyPage.tag(2)
                setupPage.tag(3)
            }
            .tabViewStyle(.page(indexDisplayMode: .always))
            .indexViewStyle(.page(backgroundDisplayMode: .always))

            footer
                .padding(.horizontal, 24)
                .padding(.bottom, 24)
        }
        .familyActivityPicker(isPresented: $showPicker, selection: model.selectionBinding)
    }

    // MARK: Pages

    private var introPage: some View {
        OnboardingPage(
            symbol: "hourglass",
            title: "Win back your attention",
            text: "\(AppInfo.displayName) puts a ceiling on short-form scrolling. When you use up your time-based reel budget, the apps you chose pause for a cooldown. You can also set a daily time limit."
        )
    }

    private var howItWorksPage: some View {
        OnboardingPage(
            symbol: "iphone",
            title: "How it works on iPhone",
            text: """
            iOS pauses whole apps, not just the Reels or Shorts tab, and it doesn't show any app individual reels.

            So the reel budget is time-based: ≈100 reels at ≈15 seconds each is 25 minutes in the apps you choose. When it's used up, those apps pause for your cooldown.
            """
        )
    }

    private var privacyPage: some View {
        OnboardingPage(
            symbol: "lock.shield",
            title: "Private by design",
            text: "\(AppInfo.displayName) uses Apple's Screen Time framework. Your app choices are stored as anonymous tokens, usage stays on this iPhone, and \(AppInfo.displayName) has no account, no server and no analytics."
        )
    }

    private var setupPage: some View {
        VStack(spacing: 20) {
            Spacer()
            Image(systemName: model.isAuthorized ? "checkmark.seal.fill" : "hand.raised.fill")
                .font(.system(size: 56))
                .foregroundStyle(.purple)
            Text("Set it up")
                .font(.largeTitle.bold())

            VStack(alignment: .leading, spacing: 14) {
                SetupStep(number: 1,
                          title: "Allow Screen Time access",
                          done: model.isAuthorized)
                SetupStep(number: 2,
                          title: "Choose apps to limit (\(model.selection.summary))",
                          done: !model.selection.isEmpty)
            }
            .padding()
            .background(.thinMaterial, in: RoundedRectangle(cornerRadius: 16))

            if let error = model.lastError {
                Text(error)
                    .font(.footnote)
                    .foregroundStyle(.red)
                    .multilineTextAlignment(.center)
            }
            Spacer()
        }
        .padding(.horizontal, 24)
    }

    // MARK: Footer

    @ViewBuilder
    private var footer: some View {
        if page < lastPage {
            Button {
                withAnimation { page += 1 }
            } label: {
                Text("Continue").frame(maxWidth: .infinity)
            }
            .buttonStyle(.borderedProminent)
            .controlSize(.large)
        } else if !model.isAuthorized {
            Button {
                isRequesting = true
                Task {
                    await model.requestAuthorization()
                    isRequesting = false
                }
            } label: {
                Group {
                    if isRequesting { ProgressView() } else { Text("Allow Screen Time access") }
                }
                .frame(maxWidth: .infinity)
            }
            .buttonStyle(.borderedProminent)
            .controlSize(.large)
            .disabled(isRequesting)
        } else if model.selection.isEmpty {
            Button {
                showPicker = true
            } label: {
                Text("Choose apps").frame(maxWidth: .infinity)
            }
            .buttonStyle(.borderedProminent)
            .controlSize(.large)
        } else {
            VStack(spacing: 10) {
                Button {
                    Task {
                        await model.requestNotificationPermission()
                        model.completeOnboarding()
                    }
                } label: {
                    Text("Start").frame(maxWidth: .infinity)
                }
                .buttonStyle(.borderedProminent)
                .controlSize(.large)

                Button("Change apps") { showPicker = true }
                    .font(.subheadline)
            }
        }
    }
}

private struct OnboardingPage: View {
    let symbol: String
    let title: String
    let text: String

    var body: some View {
        VStack(spacing: 20) {
            Spacer()
            Image(systemName: symbol)
                .font(.system(size: 64))
                .foregroundStyle(.purple)
            Text(title)
                .font(.largeTitle.bold())
                .multilineTextAlignment(.center)
            Text(text)
                .font(.body)
                .foregroundStyle(.secondary)
                .multilineTextAlignment(.center)
            Spacer()
            Spacer()
        }
        .padding(.horizontal, 28)
    }
}

private struct SetupStep: View {
    let number: Int
    let title: String
    let done: Bool

    var body: some View {
        HStack(spacing: 12) {
            Image(systemName: done ? "checkmark.circle.fill" : "\(number).circle")
                .font(.title2)
                .foregroundStyle(done ? .green : .secondary)
            Text(title)
                .font(.body)
            Spacer(minLength: 0)
        }
    }
}
