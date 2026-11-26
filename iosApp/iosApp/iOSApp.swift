import SwiftUI
import ComposeApp

@main
struct iOSApp: App {
    init() {
        StartFlaremapKt.startFlaremap()
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
        }
    }
}
