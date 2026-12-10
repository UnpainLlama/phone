# Android Telecom implementation

## Dialler role and calling

Phone declares an `ACTION_DIAL` activity with both generic and `tel:` filters. On Android 10 and later, the user can grant `RoleManager.ROLE_DIALER`; earlier supported releases use the platform default-dialler change intent.

When the app holds the dialler role and has the required call permission, outgoing calls are placed through `TelecomManager.placeCall(Uri, Bundle)`. When it is not the selected default, Phone hands the number to the currently selected system dialler with `ACTION_DIAL`. Emergency-call routing remains platform-owned; Android always uses its preloaded dialler for emergency calls.

`PhoneInCallService` is registered with `BIND_INCALL_SERVICE`, declares the in-call UI and ringtone metadata, and receives call state from Telecom. It does not register a Phone-owned `ConnectionService` or create a separate calling stack. The call controls operate on the `Call` instances supplied by Telecom.

## Screens and call controls

- Main app: Favorites, Recents, Contacts, Keypad and Voicemail.
- Incoming call: high-priority call notification with full-screen intent, system ringtone channel, answer and decline actions.
- Ongoing call: caller identity, call state and duration, mute, keypad/DTMF, speaker routing, hold/resume, add-call hand-off and multiple-call visibility.
- Call history: the Android Call Log provider, newest first, with All/Missed filtering and call detail actions.
- Contacts: the Android Contacts Provider, search, messaging hand-off, favorites and contact creation through the system Contacts app.
- Voicemail: entries are shown only when exposed by the device call-log/provider implementation. Playback is delegated to the provider URI handler when one exists.

Telecom owns call state, call concurrency, audio focus, SIM/VoIP call routing, emergency routing and call lifecycle. Phone stores only the display/favorite UI state it owns.

## Permissions

The manifest declares:

- `CALL_PHONE`: required by `TelecomManager.placeCall` for initiating calls.
- `READ_CONTACTS`: user-granted access for Contacts and contact-name resolution.
- `READ_CALL_LOG`: restricted permission needed for recent-call history. Role eligibility and installer/platform policy determine whether it can be granted.
- `POST_NOTIFICATIONS`: user-granted on Android 13 and later for incoming-call alerts.
- `USE_FULL_SCREEN_INTENT`: requests full-screen incoming-call UI eligibility on supported Android versions. On Android 14 and later, Phone checks `NotificationManager.canUseFullScreenIntent()` and opens the system's app-specific full-screen-intent settings once when access is unavailable. Platform policy and user/system settings may still limit it.

No `WRITE_CONTACTS`, `WRITE_CALL_LOG`, `READ_PHONE_STATE`, `PROCESS_OUTGOING_CALLS`, `MANAGE_OWN_CALLS`, internet, microphone, camera, location, or storage permission is requested. Contact creation/editing, messaging, and voicemail playback are handed to system/provider apps rather than duplicated locally.

## Platform limitations

- Telecom and carrier implementations vary by device, SIM, region and Android version. Test incoming, outgoing, held, rejected, conference and Bluetooth/wired audio states on physical devices and multiple API levels.
- A device may deny or suppress full-screen notifications. In that case Android still controls call delivery, and the user may see a heads-up/system call UI instead.
- Carrier voicemail is provider-specific. There is no universal third-party API that guarantees message retrieval or playback for every carrier.
- The dialler UI is audio-call focused. Telecom video state is retained by the framework, but this release does not implement an in-app camera/video surface.
- A debug APK is not a Play-policy or OEM certification. Default-dialler role acquisition and restricted permissions must be validated on the installation channel and target devices.

## Android documentation

- https://developer.android.com/develop/connectivity/telecom/dialer-app
- https://developer.android.com/reference/android/telecom/InCallService
- https://developer.android.com/reference/android/telecom/TelecomManager
- https://developer.android.com/reference/android/telecom/Call
- https://developer.android.com/reference/android/provider/CallLog.Calls
- https://developer.android.com/reference/android/provider/ContactsContract.CommonDataKinds.Phone
- https://developer.android.com/reference/android/app/role/RoleManager
