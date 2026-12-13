// swift-tools-version:5.9
// ReelcapCore: the app's pure rules (budget math, cooldown timing, the
// early-fire guard, re-arm rule, commitment lock and apply plan).
// Foundation only, so it builds and tests anywhere:
//   swift test                                   (macOS or Linux)
//   xcodebuild test -scheme ReelcapCore -destination 'platform=iOS Simulator,...'
import PackageDescription

let package = Package(
    name: "ReelcapCore",
    platforms: [.iOS("17.4"), .macOS(.v14)],
    products: [
        .library(name: "ReelcapCore", targets: ["ReelcapCore"]),
    ],
    targets: [
        .target(name: "ReelcapCore"),
        .testTarget(name: "ReelcapCoreTests", dependencies: ["ReelcapCore"]),
    ]
)
