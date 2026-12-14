import ManagedSettings
import ManagedSettingsUI
import UIKit
import ReelcapCore

/// Builds the screen iOS shows over a shielded app or website.
/// It reads the reason (cooldown or daily limit) from the App Group.
class ShieldConfigurationExtension: ShieldConfigurationDataSource {

    override func configuration(shielding application: Application) -> ShieldConfiguration {
        makeConfiguration(name: application.localizedDisplayName)
    }

    override func configuration(shielding application: Application,
                                in category: ActivityCategory) -> ShieldConfiguration {
        makeConfiguration(name: application.localizedDisplayName)
    }

    override func configuration(shielding webDomain: WebDomain) -> ShieldConfiguration {
        makeConfiguration(name: webDomain.domain)
    }

    override func configuration(shielding webDomain: WebDomain,
                                in category: ActivityCategory) -> ShieldConfiguration {
        makeConfiguration(name: webDomain.domain)
    }

    // MARK: -

    private func makeConfiguration(name: String?) -> ShieldConfiguration {
        let config = SharedState.config
        let subject = name ?? "This app"
        let title: String
        let subtitle: String

        if SharedState.isCooldownActive() {
            let minutes = Int((SharedState.cooldownRemaining() / 60).rounded(.up))
            title = "Cooldown: \(max(1, minutes)) min left"
            subtitle = """
            \(subject) is paused. You used your time-based reel budget (≈\(config.reelLimitCount) reels at ≈\(config.secondsPerReel) s each).

            Long-form apps you didn't select still work. A podcast, an article or a short walk are good options.
            """
        } else if SharedState.cooldownEndsAt != nil {
            // The cooldown time is up but iOS hasn't lifted the shield yet.
            title = "Cooldown ending"
            subtitle = "\(subject) unlocks in a moment. iOS lifts shields on its own schedule, so it can take a minute or two."
        } else if SharedState.isDailyLimitReachedToday {
            title = "Daily limit reached"
            subtitle = """
            You've used your \(config.dailyLimitMinutes) minutes for today. \(subject) unlocks at midnight.
            """
        } else {
            title = "Paused by \(AppInfo.displayName)"
            subtitle = "\(subject) is paused right now."
        }

        return ShieldConfiguration(
            backgroundBlurStyle: .systemUltraThinMaterialDark,
            backgroundColor: UIColor(red: 0.10, green: 0.07, blue: 0.20, alpha: 1),
            icon: UIImage(systemName: "hourglass"),
            title: ShieldConfiguration.Label(text: title, color: .white),
            subtitle: ShieldConfiguration.Label(text: subtitle, color: UIColor(white: 0.85, alpha: 1)),
            primaryButtonLabel: ShieldConfiguration.Label(text: "OK", color: .white),
            primaryButtonBackgroundColor: UIColor(red: 0.49, green: 0.23, blue: 0.93, alpha: 1),
            secondaryButtonLabel: nil
        )
    }
}
