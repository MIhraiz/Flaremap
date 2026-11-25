This is a Kotlin Multiplatform project targeting Android, iOS, Desktop (JVM).

* [/iosApp](./iosApp/iosApp) contains an iOS application. Even if you’re sharing your UI with Compose Multiplatform,
  you need this entry point for your iOS app. This is also where you should add SwiftUI code for your project.

* [/composeApp](./composeApp/src) is the multiplatform composition root: the app's root composable and the iOS framework.
    - [commonMain](./composeApp/src/commonMain/kotlin) is for code that’s common for all targets.
    - [iosMain](./composeApp/src/iosMain/kotlin) is for code compiled for iOS only; other platform folders work the same way.

### Running the apps

Use the run configurations provided by the run widget in your IDE's toolbar. You can also use these commands and
options:

- Android app: `./gradlew :androidApp:assembleDebug`
- Desktop app:
    - Hot reload: `./gradlew :desktopApp:hotRun --auto`
    - Standard run: `./gradlew :desktopApp:run`
- iOS app: open the [/iosApp](./iosApp) directory in Xcode and run it from there.

### Running tests

Use the run button in your IDE's editor gutter, or run tests using Gradle tasks:

- Common and desktop tests: `./gradlew :composeApp:jvmTest`
- iOS tests (on a Mac): `./gradlew :composeApp:iosSimulatorArm64Test`

---

Learn more about [Kotlin Multiplatform](https://www.jetbrains.com/help/kotlin-multiplatform-dev/get-started.html)…