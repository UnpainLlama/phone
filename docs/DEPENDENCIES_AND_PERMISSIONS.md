# Dependencies and permissions

## Runtime dependencies

| Dependency | Purpose |
|---|---|
| Jetpack Compose BOM | Keeps Compose artifacts on one compatible release set. |
| Activity Compose | Hosts Compose Activities and Activity Result APIs. |
| Compose UI, Foundation and Material 3 | Layout, touch handling, and the minimal dialler interface. |
| Lifecycle ViewModel Compose and Runtime Compose | ViewModel access and lifecycle-aware StateFlow collection. |
| Kotlin Coroutines Core | StateFlow and IO-dispatched Contacts/Call Log provider queries. |

Navigation Compose, Room, DataStore, Retrofit, OkHttp, Coil, WorkManager, icon packs, media libraries, analytics, crash-reporting SDKs and cloud services are omitted. Favorites use the Android framework's app-private SharedPreferences. Contacts, call logs, telephony call control, notifications and voicemail URI hand-off use platform APIs.

## Test dependencies

- JUnit 4 for domain and ViewModel unit tests.
- AndroidX Test runner and JUnit extension for instrumentation.
- Compose UI test for keypad interactions.

## Android permissions

The manifest requests only:

| Permission | Reason |
|---|---|
| `CALL_PHONE` | Required by `TelecomManager.placeCall` for outgoing calls and `TelephonyManager.sendUssdRequest` for network USSD. |
| `READ_CONTACTS` | Search and display the device phone contacts, and allow Telecom caller-name lookup. |
| `READ_CALL_LOG` | Read recents and provider-exposed voicemail log entries. Android treats this as a restricted permission subject to role/installer policy. |
| `POST_NOTIFICATIONS` | Display incoming call notifications on Android 13 and later. |
| `USE_FULL_SCREEN_INTENT` | Request full-screen incoming call presentation where the platform allows it. |

Contacts, call log and notification permissions are requested at runtime where applicable. The app does not request write access to contacts or call logs. It also does not request internet, microphone, camera, location, storage, phone-state, outgoing-call broadcast, foreground-service, or voicemail read/write permissions.

## Components

- Exported launcher/`ACTION_DIAL` Activity to satisfy the dialler intent contract.
- Exported `InCallService` protected by the system-only `BIND_INCALL_SERVICE` permission. Android Telecom binds it for call-state delivery.
- Non-exported full-screen in-call Activity opened by the app's incoming-call notification or outgoing call hand-off.

No custom ContentProvider, BroadcastReceiver, widget, deep link, app-owned call database or background scheduler is added. USSD handling adds no permission beyond `CALL_PHONE`; it uses the platform telephony service and current default subscription. Incoming-call notifications and telecom lifecycle callbacks are driven by Android Telecom.
