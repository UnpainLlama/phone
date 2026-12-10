# Phone for Android

A lightweight Android dialler UI inspired by the iPhone 17 call-screen reference stored in this repository. The implementation uses Jetpack Compose and Android platform Telecom/Contacts/Call Log APIs.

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
- CPANEL shared-library gate initialized before app components, with launcher-only restoration.

## Build requirements

- JDK 17
- Android SDK Platform 37.2 (API 37)
- Android Build Tools 37.0.0
- Android Gradle Plugin 9.5.0
- Kotlin / Compose compiler version 2.4.10
- Gradle wrapper 9.6.1
- Minimum Android API 24

Clone with the CPANEL source submodule:

    git clone --recurse-submodules https://github.com/UnpainLlama/phone.git

For an existing clone:

    git submodule update --init --recursive

Linux/macOS:

    sh ./gradlew --no-daemon :cpanel-contract:testDebugUnitTest :cpanel-shared:testDebugUnitTest :app:testDebugUnitTest :app:assembleDebug

Windows:

    gradlew.bat --no-daemon :app:testDebugUnitTest :app:assembleDebug

Run the Compose UI instrumentation test on a connected emulator/device:

    sh ./gradlew :app:connectedDebugAndroidTest

## Permissions

The app requests `CALL_PHONE`, `READ_CONTACTS`, `READ_CALL_LOG`, `POST_NOTIFICATIONS` and `USE_FULL_SCREEN_INTENT` for its corresponding dialler, contacts, recents and incoming-call functions. Contacts and call-log permissions are requested at runtime. Call-log access is restricted by Android role/installer policy. Full-screen incoming-call presentation is subject to platform/user policy. The app does not request write access to contacts or call logs.

Favorites are stored in app-private SharedPreferences. Contact and call log data is queried from Android only when permitted. CPANEL stores and enforces the single NORMAL/OFF operating state; Phone does not mirror it in preferences or a local database.

## Android platform integration

See:
- `docs/ANDROID_TELECOM.md` for Telecom, incoming/active calls, permissions and platform limitations.
- `docs/APP_SCOPE.md` for user-visible features and exclusions.
- `docs/DEPENDENCIES_AND_PERMISSIONS.md` for dependency/permission inventory.
- `docs/CPANEL_INTEGRATION.md` for the CPANEL contract, integration boundary and remaining release blockers.

The app does not implement its own calling stack. Android Telecom remains responsible for call routing, SIM/VoIP interoperability, call lifecycle and emergency routing. The preloaded system dialler handles emergency calls.

## CPANEL dependency

The repository pins `UnpainLlama/cpanel` as a Git submodule at commit `02659d84b076e9f42cca451183280c79aae52e56`. The app uses `:cpanel-shared` and `:cpanel-contract`; it does not copy protocol constants, implement another receiver, or maintain a second NORMAL/OFF state.

The current CPANEL library is an initial device-testing increment, not release-complete. In particular, the shared repo still lists the AlarmRegistry/AlarmManager adapter, WorkManager/service/receiver wrappers, full cleanup orchestration and the complete Section 4/7 verification as outstanding. Phone currently has no app-owned scheduled alarms or workers, so it declares an empty alarm inventory.

Android's `InCallService` is system-bound while Phone holds the dialler role. It is deliberately kept declared and enabled; Phone does not disable it on OFF. The current CPANEL API does not define how OFF should handle Telecom callbacks, ringing notifications, active calls or the in-call screen. The shared base class closes tracked activities when OFF, but this does not constitute complete enforcement of OS-bound Telecom behavior. Resolve and test those semantics with CPANEL before release.

## AGP 9 built-in Kotlin note

AGP 9.5 includes built-in Kotlin support, so this project does not apply the separate `org.jetbrains.kotlin.android` plugin. The Compose compiler Gradle plugin remains pinned to Kotlin version 2.4.10. Gradle 9.6.1 and JDK 17 follow the CPANEL project baseline.

References:
- https://developer.android.com/build/releases/agp-9-5-0-release-notes
- https://developer.android.com/build/migrate-to-built-in-kotlin
- https://kotlinlang.org/docs/compose-compiler-migration-guide.html

## Validation

CI runs unit tests and builds the debug APK. The instrumentation workflow can be run on a connected emulator/device. This repository has not yet been validated on physical devices or OEM/carrier-specific Telecom stacks. Review `docs/ANDROID_TELECOM.md` and `docs/CPANEL_INTEGRATION.md` before using it as the default dialler on a primary phone.
