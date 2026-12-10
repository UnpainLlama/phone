# Dependencies and permissions

## Runtime dependencies

| Dependency | Purpose |
|---|---|
| Jetpack Compose BOM | Keeps Compose artifacts on one compatible release set. |
| Activity Compose | Hosts Compose in the launcher Activity and provides Activity Result APIs. |
| Compose UI, Foundation and Material 3 | Layout, touch handling and the app interface. |
| Lifecycle ViewModel Compose and Runtime Compose | ViewModel access and lifecycle-aware StateFlow collection. |
| Kotlin Coroutines Core | StateFlow for observable presentation state. |

Navigation Compose is omitted because three top-level tabs only require local selection state. Room, DataStore, Retrofit, OkHttp, Coil, WorkManager, analytics, crash-reporting SDKs and cloud services are omitted because this release does not need them.

## Test dependencies

- JUnit 4 for domain and ViewModel unit tests.
- AndroidX Test runner and JUnit extension for instrumentation.
- Compose UI test for the keypad-to-dialler workflow.

## Android permissions

The app manifest declares **no permissions**.

- Contact selection uses the system phone-contact picker through ACTION_PICK and reads only the URI returned by the user's selection.
- Dialling uses ACTION_DIAL, which opens the system dialler for user confirmation.

The app does not request READ_CONTACTS, READ_CALL_LOG, CALL_PHONE, INTERNET, microphone, camera, location, notification or foreground-service permissions.

Only the launcher Activity is declared as an exported app component. No app service, broadcast receiver, content provider, widget or deep-link entry point is added.
