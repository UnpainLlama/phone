# Phone app scope

## Product direction

Phone is a lightweight Android calling front-end with a restrained layout inspired by the iPhone 17 Phone app. It delegates telephone operations to Android instead of reimplementing operating-system call handling.

## First increment

### Screens

- **Recents:** a clearly labelled placeholder until Android call-history requirements are specified.
- **Contacts:** opens Android's phone-contact picker and reads only the selected phone-number URI.
- **Keypad:** enters digits, star, hash and a leading plus; supports deletion and clearing; validates the number; and opens the system dialler with ACTION_DIAL.

### First workflow

1. Open Keypad or Contacts.
2. Enter a number or select a phone number from the system picker.
3. Review or edit the number on the keypad.
4. Tap the green call control.
5. Android opens the system dialler with the number filled in. The user confirms the call there.

This app does not place a call directly and does not need CALL_PHONE.

## Navigation and presentation

The three primary destinations use a small local tab selection. Navigation Compose is not included because this flow does not need a separate navigation dependency. The Compose interface follows a neutral iOS-inspired layout with a green call action and system light/dark theme.

## Architecture

- domain/model: phone-number parsing and validation.
- presentation/navigation: the three top-level tabs.
- presentation/viewmodel: observable UI state and saved keypad state.
- presentation/screens: Compose UI.
- integration/gate: app-owned callback responsibilities isolated from a future production CPANEL adapter.

## Data and storage

No app database is required in this increment. The only retained values are transient keypad input and selected tab, held with SavedStateHandle so Android can restore them when recreating the Activity after process death. No app-owned contacts, favourites, call records, credentials or durable user settings exist yet.

Room and DataStore should be introduced only when a concrete user-owned dataset or setting requires persistence.

## Not implemented

- Default dialler role and native InCallService.
- Incoming-call UI, active-call controls, call waiting and conference calls.
- Readable call history and call-detail screens.
- Favourites and voicemail.
- Contact search or local contact cache.
- App-owned background tasks.

These features require explicit requirements, an Android Telecom design and a permission/privacy review before implementation.
