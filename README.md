# Phone for Android

A lightweight Android calling front-end with a minimal interface inspired by the iPhone 17 Phone app. This first increment focuses on one workflow: enter or select a number, then hand it to Android's system dialler.

## Features in this increment

- Compose UI with Recents, Contacts and Keypad tabs.
- Numeric keypad with star, hash, leading plus, delete and clear.
- Contact selection through Android's user-mediated phone picker.
- Number validation and ACTION_DIAL hand-off to the installed system dialler.
- Saved keypad and selected-tab state through SavedStateHandle.
- Light and dark system themes.
- No manifest permissions and no app-managed background work.

The Recents screen is intentionally labelled as not connected. This version is not a default dialler and does not handle incoming calls or own the in-call screen.

## Build requirements

- JDK 17
- Android SDK Platform 37.2 (API 37)
- Android Build Tools 37.0.0
- Android Gradle Plugin 9.5.0
- Kotlin Gradle plugin version 2.4.10
- Gradle wrapper 9.6.1
- Minimum Android API 24

Linux/macOS:

    sh ./gradlew --no-daemon :app:testDebugUnitTest :app:assembleDebug

Windows:

    gradlew.bat --no-daemon :app:testDebugUnitTest :app:assembleDebug

Run the Compose UI instrumentation test on a connected emulator/device:

    sh ./gradlew :app:connectedDebugAndroidTest

The wrapper JAR is stored as base64 text in gradle/wrapper/gradle-wrapper.jar.b64, following the CPANEL prototype approach. The checked-in wrapper scripts reconstruct the JAR locally and verify its SHA-256 before running Gradle. The generated binary JAR is ignored by Git.

## Architecture

- domain/model: dial-number validation.
- presentation: Compose screens, tab navigation and ViewModel state.
- integration/gate: provisional boundary for app-specific CPANEL callbacks.
- docs/APP_SCOPE.md: scope, data model and remaining functionality.
- docs/DEPENDENCIES_AND_PERMISSIONS.md: dependency and permission inventory.
- docs/CPANEL_INTEGRATION.md: shared-library integration points and constraints.

## AGP 9 built-in Kotlin note

AGP 9.5 includes built-in Kotlin support. The Kotlin Gradle plugin version 2.4.10 remains pinned centrally, and the Compose compiler plugin is applied at the same version. The separate org.jetbrains.kotlin.android plugin is declared centrally but is not applied to the Android app module, because AGP 9+ already supplies Kotlin compilation and applying that plugin in the module causes a build failure. Gradle 9.6.1 and JDK 17 are retained from the CPANEL prototype. See the Android migration guide and Kotlin Compose compiler migration guide for the required configuration.

References:
- https://developer.android.com/build/releases/agp-9-5-0-release-notes
- https://developer.android.com/build/migrate-to-built-in-kotlin
- https://kotlinlang.org/docs/compose-compiler-migration-guide.html

## Testing status

The first CI run reached the Gradle build and failed at plugin application because the module applied org.jetbrains.kotlin.android alongside AGP 9.5 built-in Kotlin. The source has been adjusted to use built-in Kotlin; the follow-up CI run is the build verification. No APK or device result is included until CI produces one.
