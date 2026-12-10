# Phone app scope

## Product direction

A lightweight Android default-phone interface inspired by the supplied iPhone 17 call-screen reference in the repository. The visual approach is white/light, near-black text, thin separators, green call actions and minimal icons. Android Telecom remains the authority for actual call state and operations.

## User-facing screens

- **Favorites:** locally saved references to contacts, with call and message actions.
- **Recents:** Android call history, All/Missed filter, call back and call details.
- **Contacts:** searchable phone contacts, favorite toggle, message/call, and system Contacts creation flow.
- **Keypad:** dial string entry, DTMF keys, leading plus, delete/clear and call action. Ordinary USSD requests have a separate result/error dialog; reserved MMI/supplementary-service sequences are delegated to Android Telecom.
- **Voicemail:** available voicemail call-log entries and provider-delegated playback when a voicemail URI is exposed.
- **Incoming call:** full-screen notification entry with caller details and answer/decline.
- **Ongoing call:** timer, mute, DTMF keypad, speaker, hold/resume, add-call hand-off and multiple-call display.

## Calling flow

1. The user can request the Android default phone/dialler role from the app.
2. When role holder, the app calls through `TelecomManager.placeCall` and displays its Telecom-backed in-call activity.
3. When not default, the entered number is handed to the currently selected default dialler using `ACTION_DIAL`; Phone does not silently place calls.
4. Incoming and ongoing calls are delivered to `PhoneInCallService` by Android Telecom. Answering, rejecting, disconnecting, holding, DTMF, SIM/account selection, conference eligibility and audio route changes operate on framework `Call` objects.

## Architecture

- `domain/model`: telephone string validation.
- `data`: Android Contacts and Call Log provider readers; local favorite references.
- `telecom`: Telecom call store and the system-bound `InCallService`.
- `presentation`: five-tab Compose screens and full-screen in-call activity.
- `integration/gate`: provisional app callback responsibilities pending the production CPANEL API.

## Data and permissions

Contacts and call history are queried on an IO dispatcher only after their respective runtime permissions are granted. Phone rows use unique Contacts Provider data IDs for UI identity, while contact-level favorites use the provider lookup key. Favorite references are stored in app-private SharedPreferences; raw address-book entries and call history are not copied into a local database. The app requests no broad write access to contacts or the call log.

The app keeps no custom call database, voicemail store, caller-ID network, media assets, analytics, advertising, third-party tracking, or app-managed scheduled work. System Contacts, SMS and voicemail handlers are used for workflows best owned by those providers.

## Platform and integration boundaries

Android Telecom owns call routing, call lifecycle, audio focus, emergency call routing and interactions with SIM and third-party calling services. The preloaded system dialler handles emergency calls even when Phone is selected as default.

The native in-call service has to remain declared and bindable to satisfy Android's default-dialler role. The production CPANEL shared-library API has not yet been exposed by the CPANEL repository. Its OFF-mode behavior for OS-bound incoming-call callbacks therefore remains an integration blocker; no local duplicate NORMAL/OFF state or substitute receiver has been added. See `CPANEL_INTEGRATION.md` and `ANDROID_TELECOM.md`.

## Not claimed as complete

- USSD requests use the current default mobile subscription. SIM-specific USSD selection and interactive carrier USSD menu sessions are not implemented.
- Carrier-independent voicemail retrieval/playback is not possible; the screen depends on provider-exposed records and URIs.
- In-app video-call rendering is not implemented.
- Call log deletion, call recording, call screening, caller-ID networking and write access to address-book/call-log records are intentionally excluded.
- Real-device validation is required for default-role grants, full-screen notification policy, restricted call-log permission, ringtone behavior, dual-call flows, Bluetooth routing and OEM Telecom variations.
