# Phone for Android

A lightweight Android dialler UI inspired by the iPhone 17 call-screen reference stored in this repository. The implementation uses Jetpack Compose and Android platform Telecom/Contacts/Call Log APIs, with no icon, database, navigation, analytics or networking dependency added.

## App surfaces

- Favorites, Recents, Contacts, Keypad and Voicemail tabs.
- Real Contacts Provider lookup and search, with call/message actions and contact creation delegated to Android Contacts.
- Favorites backed by app-private references to Contacts Provider lookup keys.
- Real call-history reader with All/Missed filtering and call detail, callback and message actions.
- Keypad with standard digit/letter layout, star/hash, leading plus, clear and delete.
- Network USSD requests through `TelephonyManager.sendUssdRequest` on API 26+ with response/error display; reserved device/carrier MMI codes are routed through Telecom instead.
- Android default dialler role request and TelecomManager outgoing call placement.
- Telecom InCallService for incoming and ongoing call states, full-screen incoming notification, answer/decline, SIM/calling-account selection, mute, DTMF, API 34+ audio endpoints, hold/resume, call waiting and conference merging.
- Distinct Contacts Provider phone-row keys and contact-level favorite lookup keys.
- Carrier/provider voicemail entries are shown when exposed by the platform; playback is delegated to provider URIs when provided.
- Light and dark system themes; a minimal white/light interface based on the repository reference.

## Build requirements

- JDK 17
- Android SDK Platform 37.2 (API 37)
- Android Build Tools 37.0.0
- Android Gradle Plugin 9.5.0
- Kotlin / Compose compiler version 2.4.10
- Gradle wrapper 9.6.1
- Minimum Android API 24

Linux/macOS:

    sh ./gradlew --no-daemon :app:testDebugUnitTest :app:assembleDebug

Windows:

    gradlew.bat --no-daemon :app:testDebugUnitTest :app:assembleDebug

Run the Compose UI instrumentation test on a connected emulator/device:

    sh ./gradlew :app:connectedDebugAndroidTest

## Permissions

The app requests `CALL_PHONE`, `READ_CONTACTS`, `READ_CALL_LOG`, `POST_NOTIFICATIONS` and `USE_FULL_SCREEN_INTENT` for its corresponding dialler, contacts, recents and incoming-call functions. Contacts and call-log permissions are requested at runtime. Call-log access is restricted by Android role/installer policy. Full-screen incoming-call presentation is subject to platform/user policy. The app does not request write access to contacts or call logs.

No third-party database, icons, media, analytics, advertisements, networking, navigation framework, call-recording or caller-ID libraries are included. Favorites are stored in app-private SharedPreferences. Contact and call log data is queried from Android only when permitted.

## Android platform integration

See:
- `docs/ANDROID_TELECOM.md` for Telecom, incoming/active calls, permissions and platform limitations.
- `docs/APP_SCOPE.md` for user-visible features and exclusions.
- `docs/DEPENDENCIES_AND_PERMISSIONS.md` for dependency/permission inventory.
- `docs/CPANEL_INTEGRATION.md` for the production shared-library integration blocker.

The app does not implement its own calling stack. Android Telecom remains responsible for call routing, SIM/VoIP interoperability, call lifecycle and emergency routing. The preloaded system dialler handles emergency calls.

## CPANEL

The production CPANEL shared-library callback contract is not yet available in the inspected CPANEL repository. The app therefore does not add a parallel NORMAL/OFF state, protocol receiver or substitute restoration path. The OFF semantics for OS-bound Telecom events must be settled and verified against the production library before release.

## AGP 9 built-in Kotlin note

AGP 9.5 includes built-in Kotlin support, so this project does not apply the separate `org.jetbrains.kotlin.android` plugin. The Compose compiler Gradle plugin remains pinned to Kotlin version 2.4.10. Gradle 9.6.1 and JDK 17 follow the CPANEL project baseline.

References:
- https://developer.android.com/build/releases/agp-9-5-0-release-notes
- https://developer.android.com/build/migrate-to-built-in-kotlin
- https://kotlinlang.org/docs/compose-compiler-migration-guide.html

## Validation

CI runs unit tests and builds the debug APK. The instrumentation workflow can be run on a connected emulator/device. This repository has not yet been validated on physical devices or OEM/carrier-specific Telecom stacks. Review `docs/ANDROID_TELECOM.md` before using it as the default dialler on a primary phone.
