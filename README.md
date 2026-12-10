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
- Kotlin Android plugin 2.4.10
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

## Build-tool compatibility note

The project preserves the versions pinned by the CPANEL prototype. Android's AGP 9.5 documentation sets Gradle 9.6.0 as the minimum and requires JDK 17. Kotlin's published compatibility table lists Kotlin Gradle Plugin 2.4.0–2.4.10 as fully supported through AGP 9.1.0 and Gradle 9.5.0, while Android's AGP documentation also includes a Kotlin 2.4.10 example with AGP 9.5.0. This version combination is pinned as requested, but the exact combined toolchain must be confirmed by an actual Gradle build; no compatibility result is claimed here.

References:
- https://developer.android.com/build/releases/agp-9-5-0-release-notes
- https://developer.android.com/build/releases/about-agp
- https://kotlinlang.org/docs/gradle-configure-project.html

## Testing status

Tests are included for number parsing, ViewModel state, saved-state recreation and the keypad-to-dialler UI workflow. Unit tests and APK assembly must be executed in Android CI or on an Android development machine before they can be marked as passed. No APK or device result is included with this source change.
